package br.edu.unifan.estoqueti.service;

import br.edu.unifan.estoqueti.dao.ItemEstoqueDAO;
import br.edu.unifan.estoqueti.exception.ValidacaoException;
import br.edu.unifan.estoqueti.model.Categoria;
import br.edu.unifan.estoqueti.model.EquipamentoTI;
import br.edu.unifan.estoqueti.model.Fornecedor;
import br.edu.unifan.estoqueti.model.ItemEstoque;
import br.edu.unifan.estoqueti.model.LicencaSoftware;
import br.edu.unifan.estoqueti.model.PerifericoConsumivel;
import br.edu.unifan.estoqueti.model.Responsavel;
import br.edu.unifan.estoqueti.model.dto.ResultadoImportacao;
import br.edu.unifan.estoqueti.model.enums.StatusItem;
import br.edu.unifan.estoqueti.model.enums.TipoMovimentacao;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Importa automaticamente arquivos Excel (.xlsx, .xls, .xlsm), CSV e TXT por reconhecimento de palavras-chave.
 */
public class ImportadorArquivoService {

    private static final Pattern PADRAO_CHAVE_VALOR = Pattern.compile(
            "([A-Za-zÀ-ÿ0-9_/ ]{2,30})\\s*:\\s*([^|;\n]+)");
    private static final Pattern PADRAO_CODIGO = Pattern.compile("\\b(PAT|SKU|KEY|SN)-[A-Za-z0-9-]+\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern PADRAO_INTEIRO = Pattern.compile("\\b(?:qtd|quantidade|assentos|unidades)?\\s*[:=]?\\s*(\\d{1,5})\\b", Pattern.CASE_INSENSITIVE);

    private final EstoqueService estoqueService = new EstoqueService();
    private final MovimentacaoService movimentacaoService = new MovimentacaoService();
    private final CadastroAuxiliarService cadastroService = new CadastroAuxiliarService();
    private final ItemEstoqueDAO itemDAO = new ItemEstoqueDAO();

    public ResultadoImportacao importar(Path arquivo, boolean priorizarMovimentacao) {
        if (arquivo == null || !Files.exists(arquivo) || !Files.isRegularFile(arquivo)) {
            throw new ValidacaoException("Selecione um arquivo válido para importar.");
        }

        String nomeArq = arquivo.getFileName().toString().toLowerCase(Locale.ROOT);
        List<Map<String, String>> registros;

        if (nomeArq.endsWith(".xlsx") || nomeArq.endsWith(".xls") || nomeArq.endsWith(".xlsm")) {
            registros = lerExcel(arquivo);
        } else {
            registros = lerTextoOuCsv(arquivo);
        }

        if (registros.isEmpty()) {
            throw new ValidacaoException("Nenhum registro reconhecido no arquivo selecionado.");
        }

        return processarRegistros(registros, priorizarMovimentacao);
    }

    private List<Map<String, String>> lerExcel(Path arquivo) {
        List<Map<String, String>> registros = new ArrayList<>();
        DataFormatter formatter = new DataFormatter(Locale.forLanguageTag("pt-BR"));

        try (InputStream is = Files.newInputStream(arquivo); Workbook wb = WorkbookFactory.create(is)) {
            for (int s = 0; s < wb.getNumberOfSheets(); s++) {
                Sheet sheet = wb.getSheetAt(s);
                if (sheet == null || sheet.getPhysicalNumberOfRows() == 0) continue;

                int linhaCabecalhoIdx = encontrarLinhaCabecalhoExcel(sheet, formatter);
                if (linhaCabecalhoIdx >= 0) {
                    Row headerRow = sheet.getRow(linhaCabecalhoIdx);
                    Map<Integer, String> mapaColunas = mapearCabecalhoExcel(headerRow, formatter);
                    for (int r = linhaCabecalhoIdx + 1; r <= sheet.getLastRowNum(); r++) {
                        Row row = sheet.getRow(r);
                        if (row == null) continue;
                        Map<String, String> dados = new LinkedHashMap<>();
                        mapaColunas.forEach((colIdx, campo) -> {
                            String val = lerCelula(row.getCell(colIdx), formatter);
                            if (!val.isBlank()) {
                                dados.put(campo, val);
                            }
                        });
                        if (!dados.isEmpty()) {
                            registros.add(dados);
                        }
                    }
                } else {
                    for (Row row : sheet) {
                        StringBuilder linhaTexto = new StringBuilder();
                        for (Cell cell : row) {
                            String val = lerCelula(cell, formatter);
                            if (!val.isBlank()) {
                                if (!linhaTexto.isEmpty()) linhaTexto.append(" | ");
                                linhaTexto.append(val);
                            }
                        }
                        if (!linhaTexto.isEmpty()) {
                            Map<String, String> dados = extrairPorTextoLivre(linhaTexto.toString());
                            if (!dados.isEmpty()) registros.add(dados);
                        }
                    }
                }
            }
        } catch (IOException e) {
            throw new ValidacaoException("Erro ao ler planilha Excel: " + e.getMessage());
        }
        return registros;
    }

    private int encontrarLinhaCabecalhoExcel(Sheet sheet, DataFormatter formatter) {
        int limite = Math.min(sheet.getLastRowNum(), 10);
        for (int r = 0; r <= limite; r++) {
            Row row = sheet.getRow(r);
            if (row == null) continue;
            int acertos = 0;
            for (Cell cell : row) {
                if (identificarCampoPorCabecalho(lerCelula(cell, formatter)) != null) {
                    acertos++;
                }
            }
            if (acertos >= 2) {
                return r;
            }
        }
        return -1;
    }

    private Map<Integer, String> mapearCabecalhoExcel(Row headerRow, DataFormatter formatter) {
        Map<Integer, String> mapa = new LinkedHashMap<>();
        for (Cell cell : headerRow) {
            String campo = identificarCampoPorCabecalho(lerCelula(cell, formatter));
            if (campo != null) {
                mapa.put(cell.getColumnIndex(), campo);
            }
        }
        return mapa;
    }

    private String lerCelula(Cell cell, DataFormatter formatter) {
        if (cell == null) return "";
        return formatter.formatCellValue(cell).trim();
    }

    private List<Map<String, String>> lerTextoOuCsv(Path arquivo) {
        List<String> linhas = lerLinhasComFallbackCharset(arquivo);
        List<String> naoVazias = linhas.stream()
                .map(String::trim)
                .filter(l -> !l.isEmpty() && !l.startsWith("#"))
                .toList();
        if (naoVazias.isEmpty()) return List.of();

        String primeira = removerBom(naoVazias.get(0));
        String delimitador = detectarDelimitador(primeira);

        if (delimitador != null) {
            String[] cabecalhosBrutos = primeira.split(Pattern.quote(delimitador), -1);
            boolean pareceChaveValor = primeira.contains(":");
            Map<Integer, String> mapaCols = new LinkedHashMap<>();
            for (int i = 0; i < cabecalhosBrutos.length; i++) {
                if (cabecalhosBrutos[i].contains(":")) {
                    continue;
                }
                String campo = identificarCampoPorCabecalho(cabecalhosBrutos[i]);
                if (campo != null) mapaCols.put(i, campo);
            }

            if (!pareceChaveValor && mapaCols.size() >= 2) {
                List<Map<String, String>> registros = new ArrayList<>();
                for (int l = 1; l < naoVazias.size(); l++) {
                    String[] valores = naoVazias.get(l).split(Pattern.quote(delimitador), -1);
                    Map<String, String> dados = new LinkedHashMap<>();
                    mapaCols.forEach((idx, campo) -> {
                        if (idx < valores.length && !valores[idx].isBlank()) {
                            dados.put(campo, valores[idx].trim().replaceAll("^\"|\"$", ""));
                        }
                    });
                    if (!dados.isEmpty()) registros.add(dados);
                }
                return registros;
            }
        }

        List<Map<String, String>> registros = new ArrayList<>();
        for (String linha : naoVazias) {
            Map<String, String> dados = extrairPorTextoLivre(removerBom(linha));
            if (!dados.isEmpty()) {
                registros.add(dados);
            }
        }
        return registros;
    }

    private List<String> lerLinhasComFallbackCharset(Path arquivo) {
        try {
            return Files.readAllLines(arquivo, StandardCharsets.UTF_8);
        } catch (IOException e) {
            try {
                return Files.readAllLines(arquivo, StandardCharsets.ISO_8859_1);
            } catch (IOException ex) {
                throw new ValidacaoException("Erro ao ler arquivo texto: " + ex.getMessage());
            }
        }
    }

    private String detectarDelimitador(String linha) {
        for (String sep : List.of(";", "\t", "|", ",")) {
            if (linha.contains(sep)) return sep;
        }
        return null;
    }

    private Map<String, String> extrairPorTextoLivre(String linha) {
        Map<String, String> dados = new LinkedHashMap<>();

        // Tenta extrair pares "Chave: Valor"
        Matcher m = PADRAO_CHAVE_VALOR.matcher(linha);
        while (m.find()) {
            String campo = identificarCampoPorCabecalho(m.group(1));
            String valor = m.group(2).trim();
            if (campo != null && !valor.isBlank()) {
                dados.put(campo, valor);
            }
        }

        if (!dados.isEmpty()) {
            return dados;
        }

        // Modo totalmente livre por palavras-chave soltas
        String norm = normalizar(linha);
        if (norm.contains("manutencao") || norm.contains("conserto") || norm.contains("reparo") || norm.contains("defeito")) {
            dados.put("status", "MANUTENCAO");
            dados.put("movimentacao", "ENVIO_MANUTENCAO");
        } else if (norm.contains("emprestimo") || norm.contains("alocado") || norm.contains("em uso")) {
            dados.put("status", "EM_USO");
            dados.put("movimentacao", "EMPRESTIMO");
        } else if (norm.contains("devolucao") || norm.contains("retorno")) {
            dados.put("movimentacao", "DEVOLUCAO");
        } else if (norm.contains("saida") || norm.contains("baixa")) {
            dados.put("movimentacao", "SAIDA");
        } else if (norm.contains("entrada") || norm.contains("compra") || norm.contains("nf")) {
            dados.put("movimentacao", "ENTRADA");
        }

        Matcher codMatcher = PADRAO_CODIGO.matcher(linha);
        while (codMatcher.find()) {
            String cod = codMatcher.group().toUpperCase(Locale.ROOT);
            if (cod.startsWith("PAT-")) dados.putIfAbsent("codigo", cod);
            else if (cod.startsWith("SKU-")) {
                dados.putIfAbsent("codigo", cod);
                dados.putIfAbsent("tipo", "PERIFERICO");
            } else if (cod.startsWith("KEY-")) {
                dados.putIfAbsent("codigo", cod);
                dados.putIfAbsent("tipo", "LICENCA");
            } else if (cod.startsWith("SN-")) {
                dados.putIfAbsent("serie", cod);
            }
        }

        Matcher qtdMatcher = PADRAO_INTEIRO.matcher(linha);
        if (qtdMatcher.find()) {
            dados.putIfAbsent("quantidade", qtdMatcher.group(1));
        }

        String nomeLimpo = linha.replaceAll("\\s*\\|.*", "").trim();
        if (!nomeLimpo.isBlank()) {
            dados.put("nome", nomeLimpo.length() > 130 ? nomeLimpo.substring(0, 130) : nomeLimpo);
        }
        return dados;
    }

    private String identificarCampoPorCabecalho(String cabecalho) {
        String n = normalizar(cabecalho);
        if (n.isBlank()) return null;

        if (n.contains("patrimonio") || n.equals("pat") || n.equals("sku") || n.contains("codigo")
                || n.contains("chave") || n.equals("tag") || n.equals("asset")) return "codigo";
        if (n.contains("serie") || n.equals("sn") || n.equals("serial")) return "serie";
        if (n.contains("nome") || n.contains("item") || n.contains("produto") || n.contains("equipamento")) return "nome";
        if (n.contains("descricao") || n.equals("desc")) return "descricao";
        if (n.equals("tipo") || n.contains("classe")) return "tipo";
        if (n.contains("categoria") || n.contains("grupo")) return "categoria";
        if (n.contains("fornecedor") || n.contains("distribuidor") || n.contains("loja")) return "fornecedor";
        if (n.contains("fabricante") || n.contains("marca")) return "marca";
        if (n.contains("modelo")) return "modelo";
        if (n.contains("status") || n.contains("situacao")) return "status";
        if (n.contains("valor") || n.contains("preco") || n.contains("custo")) return "valor";
        if (n.contains("minimo") || n.contains("min")) return "minimo";
        if (n.contains("qtd") || n.contains("quant") || n.contains("saldo") || n.contains("assento")) return "quantidade";
        if (n.contains("unidade") || n.equals("un")) return "unidade";
        if (n.contains("local") || n.contains("sala") || n.contains("rack")) return "localizacao";
        if (n.contains("garantia") || n.contains("expira") || n.contains("validade")) return "garantia";
        if (n.contains("movimentacao") || n.contains("operacao") || n.contains("acao")) return "movimentacao";
        if (n.contains("responsavel") || n.contains("colaborador") || n.contains("usuario")) return "responsavel";
        if (n.contains("setor") || n.contains("departamento")) return "setor";
        if (n.contains("obs") || n.contains("motivo") || n.contains("chamado")) return "observacao";
        return null;
    }

    private ResultadoImportacao processarRegistros(List<Map<String, String>> registros, boolean priorizarMovimentacao) {
        Map<String, Categoria> mapaCategorias = carregarMapaCategorias();
        Map<String, Fornecedor> mapaFornecedores = carregarMapaFornecedores();
        List<String> avisos = new ArrayList<>();

        int cadastrados = 0;
        int atualizados = 0;
        int movs = 0;

        for (int i = 0; i < registros.size(); i++) {
            Map<String, String> row = registros.get(i);
            String nome = row.getOrDefault("nome", row.getOrDefault("descricao", "")).trim();
            if (nome.isBlank()) {
                avisos.add("Linha " + (i + 1) + " ignorada: nome/item não identificado.");
                continue;
            }

            try {
                TipoMovimentacao tipoMov = detectarTipoMovimentacao(row);
                StatusItem statusDetectado = detectarStatus(row, tipoMov);
                String codigo = row.get("codigo");
                String tipoItem = inferirTipoItem(row, nome, codigo);

                Optional<ItemEstoque> existente = localizarItemExistente(codigo, nome);
                ItemEstoque item;
                boolean ehNovo = existente.isEmpty();

                if (ehNovo) {
                    item = construirNovoItem(row, nome, tipoItem, codigo, statusDetectado, mapaCategorias, mapaFornecedores);
                    item = estoqueService.salvar(item);
                    cadastrados++;
                    if (item.getStatus() == StatusItem.MANUTENCAO || item.getStatus() == StatusItem.EM_USO) {
                        movs++; // EstoqueService já registrou movimentação sincronizada
                    }
                } else {
                    item = existente.get();
                    atualizarDadosBasicos(item, row, mapaCategorias, mapaFornecedores);
                    item = estoqueService.salvar(item);
                    atualizados++;
                }

                // Se houver comando explícito de movimentação (e não for duplicidade do sync automático)
                boolean precisaMovExtra = (tipoMov != null && !(ehNovo && (statusDetectado == StatusItem.MANUTENCAO || statusDetectado == StatusItem.EM_USO)))
                        || (priorizarMovimentacao && tipoMov == null && statusDetectado == StatusItem.DISPONIVEL);

                if (precisaMovExtra) {
                    TipoMovimentacao tipoFinal = tipoMov != null ? tipoMov : TipoMovimentacao.ENTRADA;
                    int qtdMov = Math.max(1, parseIntSeguro(row.get("quantidade"), 1));
                    if (item instanceof EquipamentoTI) qtdMov = 1;

                    Responsavel resp = obterOuCriarResponsavel(row.get("responsavel"), row.get("setor"));
                    String obs = row.getOrDefault("observacao", "Importado automaticamente via arquivo");
                    movimentacaoService.registrar(item.getId(), tipoFinal, qtdMov, resp, obs);
                    movs++;
                }
            } catch (Exception ex) {
                avisos.add("Linha " + (i + 1) + " ('" + nome + "'): " + ex.getMessage());
            }
        }
        return new ResultadoImportacao(cadastrados, atualizados, movs, avisos);
    }

    private Optional<ItemEstoque> localizarItemExistente(String codigo, String nome) {
        if (codigo != null && !codigo.isBlank()) {
            Optional<EquipamentoTI> eq = itemDAO.buscarPorPatrimonio(codigo);
            if (eq.isPresent()) return Optional.of(eq.get());
            Optional<PerifericoConsumivel> perf = itemDAO.buscarPorSku(codigo);
            if (perf.isPresent()) return Optional.of(perf.get());
            Optional<LicencaSoftware> lic = itemDAO.buscarPorChaveLicenca(codigo);
            if (lic.isPresent()) return Optional.of(lic.get());
        }
        return itemDAO.listarTodosComRelacionamentos().stream()
                .filter(it -> it.getNome().equalsIgnoreCase(nome.trim()))
                .findFirst();
    }

    private ItemEstoque construirNovoItem(Map<String, String> row, String nome, String tipoItem, String codigo,
                                          StatusItem status, Map<String, Categoria> cats, Map<String, Fornecedor> forns) {
        String textoCompleto = normalizar(nome + " " + row.getOrDefault("categoria", ""));
        Categoria categoria = obterOuCriarCategoria(row.get("categoria"), textoCompleto, tipoItem, cats);
        Fornecedor fornecedor = obterOuCriarFornecedor(row.get("fornecedor"), forns);

        ItemEstoque item;
        if ("PERIFERICO".equals(tipoItem)) {
            PerifericoConsumivel p = new PerifericoConsumivel();
            p.setCodigoSku(codigo != null && !codigo.isBlank() ? codigo : gerarCodigo("SKU"));
            p.setQuantidadeAtual(Math.max(0, parseIntSeguro(row.get("quantidade"), 1)));
            p.setEstoqueMinimo(Math.max(0, parseIntSeguro(row.get("minimo"), 5)));
            p.setUnidadeMedida(row.getOrDefault("unidade", "UN").toUpperCase(Locale.ROOT));
            item = p;
        } else if ("LICENCA".equals(tipoItem)) {
            LicencaSoftware l = new LicencaSoftware();
            l.setChaveLicenca(codigo != null && !codigo.isBlank() ? codigo : gerarCodigo("KEY"));
            l.setFabricante(row.get("marca"));
            l.setTotalAssentos(Math.max(1, parseIntSeguro(row.get("quantidade"), 1)));
            l.setAssentosEmUso(0);
            l.setDataExpiracao(parseDataSeguro(row.get("garantia")));
            item = l;
        } else {
            EquipamentoTI e = new EquipamentoTI();
            e.setPatrimonio(codigo != null && !codigo.isBlank() ? codigo : gerarCodigo("PAT"));
            e.setNumeroSerie(row.getOrDefault("serie", gerarCodigo("SN")));
            e.setMarca(row.get("marca"));
            e.setModelo(row.get("modelo"));
            e.setFimGarantia(parseDataSeguro(row.get("garantia")));
            item = e;
        }

        item.setNome(nome);
        item.setDescricao(row.get("descricao"));
        item.setStatus(status);
        item.setValorUnitario(parseValorSeguro(row.get("valor")));
        item.setLocalizacao(row.get("localizacao"));
        item.setCategoria(categoria);
        item.setFornecedor(fornecedor);
        return item;
    }

    private void atualizarDadosBasicos(ItemEstoque item, Map<String, String> row,
                                       Map<String, Categoria> cats, Map<String, Fornecedor> forns) {
        if (row.containsKey("localizacao")) item.setLocalizacao(row.get("localizacao"));
        if (row.containsKey("descricao")) item.setDescricao(row.get("descricao"));
        if (row.containsKey("valor")) item.setValorUnitario(parseValorSeguro(row.get("valor")));
        if (row.containsKey("fornecedor")) item.setFornecedor(obterOuCriarFornecedor(row.get("fornecedor"), forns));
        if (row.containsKey("categoria")) {
            item.setCategoria(obterOuCriarCategoria(row.get("categoria"), normalizar(item.getNome()), "EQUIPAMENTO", cats));
        }
    }

    private String inferirTipoItem(Map<String, String> row, String nome, String codigo) {
        String tipoBruto = normalizar(row.getOrDefault("tipo", ""));
        if (tipoBruto.contains("licenca") || tipoBruto.contains("software")) return "LICENCA";
        if (tipoBruto.contains("periferico") || tipoBruto.contains("consumivel") || tipoBruto.contains("cabo") || tipoBruto.contains("suprimento")) {
            return "PERIFERICO";
        }
        if (tipoBruto.contains("equipamento") || tipoBruto.contains("hardware")) return "EQUIPAMENTO";

        if (codigo != null) {
            String c = codigo.toUpperCase(Locale.ROOT);
            if (c.startsWith("SKU")) return "PERIFERICO";
            if (c.startsWith("KEY")) return "LICENCA";
        }

        String n = normalizar(nome + " " + row.getOrDefault("categoria", ""));
        if (n.contains("licenca") || n.contains("office") || n.contains("windows") || n.contains("antivirus") || n.contains("adobe")) {
            return "LICENCA";
        }
        if (n.contains("mouse") || n.contains("teclado") || n.contains("cabo") || n.contains("toner")
                || n.contains("ssd") || n.contains("memoria") || n.contains("headset") || n.contains("patch")
                || n.contains("suprimento") || n.contains("periferico")) {
            return "PERIFERICO";
        }
        return "EQUIPAMENTO";
    }

    private TipoMovimentacao detectarTipoMovimentacao(Map<String, String> row) {
        String raw = normalizar(row.getOrDefault("movimentacao", "") + " " + row.getOrDefault("status", ""));
        if (raw.contains("retorno") && raw.contains("manut")) return TipoMovimentacao.RETORNO_MANUTENCAO;
        if (raw.contains("manut") || raw.contains("conserto") || raw.contains("defeito") || raw.contains("reparo")) {
            return TipoMovimentacao.ENVIO_MANUTENCAO;
        }
        if (raw.contains("devol")) return TipoMovimentacao.DEVOLUCAO;
        if (raw.contains("emprest") || raw.contains("aloc")) return TipoMovimentacao.EMPRESTIMO;
        if (raw.contains("saida") || raw.contains("baix")) return TipoMovimentacao.SAIDA;
        if (raw.contains("entrada") || raw.contains("compra") || raw.contains("repos")) return TipoMovimentacao.ENTRADA;
        return null;
    }

    private StatusItem detectarStatus(Map<String, String> row, TipoMovimentacao tipoMov) {
        String s = normalizar(row.getOrDefault("status", ""));
        if (s.contains("manut") || tipoMov == TipoMovimentacao.ENVIO_MANUTENCAO) return StatusItem.MANUTENCAO;
        if (s.contains("uso") || s.contains("aloc") || s.contains("emprest")) return StatusItem.EM_USO;
        if (s.contains("baix")) return StatusItem.BAIXADO;
        return StatusItem.DISPONIVEL;
    }

    private Categoria obterOuCriarCategoria(String nomeInformado, String texto, String tipoItem, Map<String, Categoria> cats) {
        if (nomeInformado != null && !nomeInformado.isBlank()) {
            String key = normalizar(nomeInformado);
            if (cats.containsKey(key)) return cats.get(key);
            Categoria nova = cadastroService.salvarCategoria(new Categoria(nomeInformado.trim(), "Importada automaticamente"));
            cats.put(key, nova);
            return nova;
        }
        // Casamento por palavra-chave com as categorias existentes
        String alvo = "equipamentos";
        if (texto.contains("notebook") || texto.contains("laptop")) alvo = "notebooks";
        else if (texto.contains("desktop") || texto.contains("computador") || texto.contains("pc")) alvo = "desktops e workstations";
        else if (texto.contains("monitor")) alvo = "monitores";
        else if (texto.contains("impressora") || texto.contains("coletor")) alvo = "impressoras e coletores";
        else if (texto.contains("switch") || texto.contains("roteador") || texto.contains("wifi") || texto.contains("rede")) alvo = "redes e conectividade";
        else if (texto.contains("nobreak") || texto.contains("bateria")) alvo = "energia e nobreaks";
        else if (texto.contains("toner") || texto.contains("cartucho")) alvo = "suprimentos de impressao";
        else if (texto.contains("cabo") || texto.contains("hdmi") || texto.contains("patch")) alvo = "cabos e conectores";
        else if ("LICENCA".equals(tipoItem)) alvo = "licencas de software";
        else if ("PERIFERICO".equals(tipoItem)) alvo = "perifericos";

        if (cats.containsKey(alvo)) return cats.get(alvo);
        if (!cats.isEmpty()) return cats.values().iterator().next();

        Categoria padrao = cadastroService.salvarCategoria(new Categoria("Geral TI", "Categoria padrão de importação"));
        cats.put(normalizar(padrao.getNome()), padrao);
        return padrao;
    }

    private Fornecedor obterOuCriarFornecedor(String nome, Map<String, Fornecedor> forns) {
        if (nome == null || nome.isBlank()) return null;
        String key = normalizar(nome);
        if (forns.containsKey(key)) return forns.get(key);
        Fornecedor novo = cadastroService.salvarFornecedor(new Fornecedor(nome.trim(), null, "Importado"));
        forns.put(key, novo);
        return novo;
    }

    private Responsavel obterOuCriarResponsavel(String nome, String setor) {
        if ((nome == null || nome.isBlank()) && (setor == null || setor.isBlank())) {
            return null;
        }
        String nomeFinal = (nome != null && !nome.isBlank()) ? nome.trim() : "Equipe / Coordenação";
        String setorFinal = (setor != null && !setor.isBlank()) ? setor.trim() : "Tecnologia da Informação (TI)";

        for (Responsavel r : cadastroService.listarResponsaveis()) {
            if (r.getNome().equalsIgnoreCase(nomeFinal) && r.getSetor().equalsIgnoreCase(setorFinal)) {
                return r;
            }
            if (nome != null && !nome.isBlank() && r.getNome().equalsIgnoreCase(nomeFinal)) {
                return r;
            }
        }
        return cadastroService.salvarResponsavel(new Responsavel(nomeFinal, setorFinal, null));
    }

    private Map<String, Categoria> carregarMapaCategorias() {
        Map<String, Categoria> map = new HashMap<>();
        for (Categoria c : cadastroService.listarCategorias()) {
            map.put(normalizar(c.getNome()), c);
        }
        return map;
    }

    private Map<String, Fornecedor> carregarMapaFornecedores() {
        Map<String, Fornecedor> map = new HashMap<>();
        for (Fornecedor f : cadastroService.listarFornecedores()) {
            map.put(normalizar(f.getNome()), f);
        }
        return map;
    }

    private String gerarCodigo(String prefixo) {
        return prefixo + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase(Locale.ROOT);
    }

    private int parseIntSeguro(String val, int fallback) {
        if (val == null || val.isBlank()) return fallback;
        try {
            return Integer.parseInt(val.replaceAll("[^0-9-]", ""));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private BigDecimal parseValorSeguro(String val) {
        if (val == null || val.isBlank()) return BigDecimal.ZERO;
        try {
            String limpo = val.replaceAll("[R$\\s]", "").replace(".", "").replace(",", ".");
            if (val.contains(".") && !val.contains(",")) {
                limpo = val.replaceAll("[R$\\s]", "");
            }
            return new BigDecimal(limpo);
        } catch (Exception e) {
            return BigDecimal.ZERO;
        }
    }

    private LocalDate parseDataSeguro(String val) {
        if (val == null || val.isBlank()) return null;
        for (String fmt : List.of("dd/MM/yyyy", "yyyy-MM-dd", "dd-MM-yyyy")) {
            try {
                return LocalDate.parse(val.trim(), DateTimeFormatter.ofPattern(fmt));
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    private String normalizar(String s) {
        if (s == null) return "";
        String semAcento = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return semAcento.toLowerCase(Locale.ROOT).trim();
    }

    private String removerBom(String s) {
        return s.startsWith("\uFEFF") ? s.substring(1) : s;
    }
}
