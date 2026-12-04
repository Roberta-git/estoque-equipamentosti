package br.edu.unifan.estoqueti.service;

import br.edu.unifan.estoqueti.dao.ItemEstoqueDAO;
import br.edu.unifan.estoqueti.dao.MovimentacaoDAO;
import br.edu.unifan.estoqueti.exception.EntidadeNaoEncontradaException;
import br.edu.unifan.estoqueti.exception.RegraNegocioException;
import br.edu.unifan.estoqueti.exception.ValidacaoException;
import br.edu.unifan.estoqueti.model.EquipamentoTI;
import br.edu.unifan.estoqueti.model.ItemEstoque;
import br.edu.unifan.estoqueti.model.LicencaSoftware;
import br.edu.unifan.estoqueti.model.Movimentacao;
import br.edu.unifan.estoqueti.model.PerifericoConsumivel;
import br.edu.unifan.estoqueti.model.enums.StatusItem;
import br.edu.unifan.estoqueti.model.enums.TipoMovimentacao;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;

/**
 * Regras de negócio, validações, sincronização automática com movimentações e KPIs.
 */
public class EstoqueService {

    private final ItemEstoqueDAO itemDAO = new ItemEstoqueDAO();
    private final MovimentacaoDAO movimentacaoDAO = new MovimentacaoDAO();

    public record DashboardKPIs(long totalItens, long disponiveis, long emUso, long alertasCriticos) {
    }

    public List<ItemEstoque> listarTodos() {
        return itemDAO.listarTodosComRelacionamentos();
    }

    public ItemEstoque buscarPorId(Long id) {
        return itemDAO.buscarPorIdComRelacionamentos(id)
                .orElseThrow(() -> new EntidadeNaoEncontradaException("Item de estoque não encontrado (ID " + id + ")."));
    }

    public ItemEstoque salvar(ItemEstoque item) {
        validarComum(item);
        if (item instanceof EquipamentoTI eq) {
            validarEquipamento(eq);
        } else if (item instanceof PerifericoConsumivel perf) {
            validarPeriferico(perf);
        } else if (item instanceof LicencaSoftware lic) {
            validarLicenca(lic);
        }

        StatusItem statusAnterior = null;
        boolean ehNovo = item.getId() == null;
        if (!ehNovo) {
            statusAnterior = itemDAO.buscarPorId(item.getId()).map(ItemEstoque::getStatus).orElse(null);
        }

        ItemEstoque salvo = ehNovo ? itemDAO.salvar(item) : itemDAO.atualizar(item);
        sincronizarMovimentacaoPorStatus(salvo, ehNovo, statusAnterior);
        return salvo;
    }

    /**
     * Registra movimentação automática quando um item entra ou muda para Manutenção/Em Uso.
     */
    private void sincronizarMovimentacaoPorStatus(ItemEstoque item, boolean ehNovo, StatusItem anterior) {
        StatusItem novo = item.getStatus();
        if (novo == null || novo == anterior) {
            return;
        }

        TipoMovimentacao tipoAuto = null;
        String obs = null;

        if (novo == StatusItem.MANUTENCAO) {
            tipoAuto = TipoMovimentacao.ENVIO_MANUTENCAO;
            obs = ehNovo ? "Cadastro inicial em Manutenção (sincronizado)" : "Status alterado para Manutenção no Estoque";
        } else if (anterior == StatusItem.MANUTENCAO && novo == StatusItem.DISPONIVEL) {
            tipoAuto = TipoMovimentacao.RETORNO_MANUTENCAO;
            obs = "Retorno de Manutenção registrado no Estoque";
        } else if (novo == StatusItem.EM_USO) {
            tipoAuto = TipoMovimentacao.EMPRESTIMO;
            obs = ehNovo ? "Cadastro inicial Em Uso (sincronizado)" : "Status alterado para Em Uso no Estoque";
        } else if (anterior == StatusItem.EM_USO && novo == StatusItem.DISPONIVEL) {
            tipoAuto = TipoMovimentacao.DEVOLUCAO;
            obs = "Devolução registrada pela alteração de status no Estoque";
        }

        if (tipoAuto != null) {
            Movimentacao mov = new Movimentacao();
            mov.setItem(item);
            mov.setTipo(tipoAuto);
            mov.setQuantidade(1);
            mov.setDataHora(LocalDateTime.now());
            mov.setObservacao(obs);
            movimentacaoDAO.salvar(mov);
        }
    }

    public ItemEstoque duplicar(Long id) {
        ItemEstoque origem = buscarPorId(id);
        ItemEstoque copia;

        if (origem instanceof EquipamentoTI eq) {
            EquipamentoTI novoEq = new EquipamentoTI();
            novoEq.setPatrimonio(gerarCodigoCopiaPatrimonio(eq.getPatrimonio()));
            novoEq.setNumeroSerie(eq.getNumeroSerie() + "-CP");
            novoEq.setMarca(eq.getMarca());
            novoEq.setModelo(eq.getModelo());
            novoEq.setFimGarantia(eq.getFimGarantia());
            copia = novoEq;
        } else if (origem instanceof PerifericoConsumivel perf) {
            PerifericoConsumivel novoPerf = new PerifericoConsumivel();
            novoPerf.setCodigoSku(gerarCodigoCopiaSku(perf.getCodigoSku()));
            novoPerf.setQuantidadeAtual(perf.getQuantidadeAtual());
            novoPerf.setEstoqueMinimo(perf.getEstoqueMinimo());
            novoPerf.setUnidadeMedida(perf.getUnidadeMedida());
            copia = novoPerf;
        } else if (origem instanceof LicencaSoftware lic) {
            LicencaSoftware novaLic = new LicencaSoftware();
            novaLic.setChaveLicenca(gerarCodigoCopiaChave(lic.getChaveLicenca()));
            novaLic.setFabricante(lic.getFabricante());
            novaLic.setTotalAssentos(lic.getTotalAssentos());
            novaLic.setAssentosEmUso(0);
            novaLic.setDataExpiracao(lic.getDataExpiracao());
            copia = novaLic;
        } else {
            throw new RegraNegocioException("Tipo de item não suportado para cópia.");
        }

        copia.setNome(origem.getNome() + " (Cópia)");
        copia.setDescricao(origem.getDescricao());
        copia.setStatus(StatusItem.DISPONIVEL);
        copia.setValorUnitario(origem.getValorUnitario());
        copia.setLocalizacao(origem.getLocalizacao());
        copia.setCategoria(origem.getCategoria());
        copia.setFornecedor(origem.getFornecedor());
        copia.setTags(new HashSet<>(origem.getTags()));

        return itemDAO.salvar(copia);
    }

    public void excluir(Long id) {
        if (itemDAO.possuiMovimentacoes(id)) {
            throw new RegraNegocioException(
                    "Não é possível excluir um item com histórico de movimentações. Altere o status para 'Baixado'.");
        }
        itemDAO.excluir(id);
    }

    public void excluirComHistorico(Long id) {
        movimentacaoDAO.excluirPorItem(id);
        itemDAO.excluir(id);
    }

    public DashboardKPIs calcularKPIs() {
        List<ItemEstoque> todos = itemDAO.listarTodosComRelacionamentos();
        long total = todos.size();
        long disponiveis = todos.stream().filter(i -> i.getStatus() == StatusItem.DISPONIVEL).count();
        long emUso = todos.stream().filter(i -> i.getStatus() == StatusItem.EM_USO).count();
        long criticos = todos.stream().filter(ItemEstoque::isEstoqueCritico).count();
        return new DashboardKPIs(total, disponiveis, emUso, criticos);
    }

    private String gerarCodigoCopiaPatrimonio(String base) {
        int i = 1;
        while (itemDAO.buscarPorPatrimonio(base + "-CP" + i).isPresent()) {
            i++;
        }
        return base + "-CP" + i;
    }

    private String gerarCodigoCopiaSku(String base) {
        int i = 1;
        while (itemDAO.buscarPorSku(base + "-CP" + i).isPresent()) {
            i++;
        }
        return base + "-CP" + i;
    }

    private String gerarCodigoCopiaChave(String base) {
        int i = 1;
        while (itemDAO.buscarPorChaveLicenca(base + "-CP" + i).isPresent()) {
            i++;
        }
        return base + "-CP" + i;
    }

    private void validarComum(ItemEstoque item) {
        if (item == null) {
            throw new ValidacaoException("Item inválido.");
        }
        if (item.getNome() == null || item.getNome().isBlank()) {
            throw new ValidacaoException("O nome do item é obrigatório.");
        }
        if (item.getCategoria() == null) {
            throw new ValidacaoException("Selecione uma categoria para o item.");
        }
        if (item.getValorUnitario() != null && item.getValorUnitario().compareTo(BigDecimal.ZERO) < 0) {
            throw new ValidacaoException("O valor unitário não pode ser negativo.");
        }
        item.setNome(item.getNome().trim());
        if (item.getValorUnitario() == null) {
            item.setValorUnitario(BigDecimal.ZERO);
        }
    }

    private void validarEquipamento(EquipamentoTI eq) {
        if (eq.getPatrimonio() == null || eq.getPatrimonio().isBlank()) {
            throw new ValidacaoException("O número de patrimônio é obrigatório para equipamentos.");
        }
        if (eq.getNumeroSerie() == null || eq.getNumeroSerie().isBlank()) {
            throw new ValidacaoException("O número de série é obrigatório para equipamentos.");
        }
        String pat = eq.getPatrimonio().trim();
        Optional<EquipamentoTI> existente = itemDAO.buscarPorPatrimonio(pat);
        if (existente.isPresent() && !existente.get().getId().equals(eq.getId())) {
            throw new RegraNegocioException("Já existe um equipamento cadastrado com o patrimônio '" + pat + "'.");
        }
        eq.setPatrimonio(pat);
        eq.setNumeroSerie(eq.getNumeroSerie().trim());
    }

    private void validarPeriferico(PerifericoConsumivel perf) {
        if (perf.getCodigoSku() == null || perf.getCodigoSku().isBlank()) {
            throw new ValidacaoException("O código SKU é obrigatório para periféricos e consumíveis.");
        }
        if (perf.getQuantidadeAtual() < 0) {
            throw new ValidacaoException("A quantidade atual não pode ser negativa.");
        }
        if (perf.getEstoqueMinimo() < 0) {
            throw new ValidacaoException("O estoque mínimo não pode ser negativo.");
        }
        if (perf.getUnidadeMedida() == null || perf.getUnidadeMedida().isBlank()) {
            perf.setUnidadeMedida("UN");
        }
        String sku = perf.getCodigoSku().trim();
        Optional<PerifericoConsumivel> existente = itemDAO.buscarPorSku(sku);
        if (existente.isPresent() && !existente.get().getId().equals(perf.getId())) {
            throw new RegraNegocioException("Já existe um periférico/consumível com o SKU '" + sku + "'.");
        }
        perf.setCodigoSku(sku);
        perf.setUnidadeMedida(perf.getUnidadeMedida().trim().toUpperCase());
    }

    private void validarLicenca(LicencaSoftware lic) {
        if (lic.getChaveLicenca() == null || lic.getChaveLicenca().isBlank()) {
            throw new ValidacaoException("A chave da licença é obrigatória.");
        }
        if (lic.getTotalAssentos() < 1) {
            throw new ValidacaoException("O total de assentos deve ser pelo menos 1.");
        }
        if (lic.getAssentosEmUso() < 0 || lic.getAssentosEmUso() > lic.getTotalAssentos()) {
            throw new ValidacaoException("Os assentos em uso devem estar entre 0 e o total de assentos.");
        }
        String chave = lic.getChaveLicenca().trim();
        Optional<LicencaSoftware> existente = itemDAO.buscarPorChaveLicenca(chave);
        if (existente.isPresent() && !existente.get().getId().equals(lic.getId())) {
            throw new RegraNegocioException("Já existe uma licença cadastrada com a chave '" + chave + "'.");
        }
        lic.setChaveLicenca(chave);
        if (lic.getFabricante() != null) {
            lic.setFabricante(lic.getFabricante().trim());
        }
    }
}
