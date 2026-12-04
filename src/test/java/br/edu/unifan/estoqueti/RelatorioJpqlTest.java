package br.edu.unifan.estoqueti;

import br.edu.unifan.estoqueti.model.Categoria;
import br.edu.unifan.estoqueti.model.EquipamentoTI;
import br.edu.unifan.estoqueti.model.Movimentacao;
import br.edu.unifan.estoqueti.model.PerifericoConsumivel;
import br.edu.unifan.estoqueti.model.Responsavel;
import br.edu.unifan.estoqueti.model.dto.ResumoCategoriaDTO;
import br.edu.unifan.estoqueti.model.enums.TipoMovimentacao;
import br.edu.unifan.estoqueti.service.CadastroAuxiliarService;
import br.edu.unifan.estoqueti.service.EstoqueService;
import br.edu.unifan.estoqueti.service.MovimentacaoService;
import br.edu.unifan.estoqueti.service.RelatorioService;
import br.edu.unifan.estoqueti.util.ExportadorCsv;
import br.edu.unifan.estoqueti.util.ExportadorTxt;
import br.edu.unifan.estoqueti.util.GeradorTermoResponsabilidade;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Valida as 4 consultas JPQL de relatório e a exportação polimórfica em CSV e TXT.
 */
class RelatorioJpqlTest extends BaseTestH2 {

    private EstoqueService estoqueService;
    private CadastroAuxiliarService cadastroService;
    private MovimentacaoService movimentacaoService;
    private RelatorioService relatorioService;

    @BeforeAll
    static void setupClass() {
        inicializarBancoTeste();
    }

    @BeforeEach
    void setup() {
        limparBancoTeste();
        estoqueService = new EstoqueService();
        cadastroService = new CadastroAuxiliarService();
        movimentacaoService = new MovimentacaoService();
        relatorioService = new RelatorioService();
    }

    @Test
    void deveExecutarAsQuatroConsultasJpqlEExportarArquivos(@TempDir Path tempDir) throws Exception {
        Categoria catHw = cadastroService.salvarCategoria(new Categoria("Hardware", null));
        Categoria catSup = cadastroService.salvarCategoria(new Categoria("Suprimentos", null));
        Responsavel resp = cadastroService.salvarResponsavel(new Responsavel("Ana Paula", "Faturamento", "ana@vb.com"));

        EquipamentoTI eq = new EquipamentoTI();
        eq.setNome("Notebook HP ProBook");
        eq.setCategoria(catHw);
        eq.setPatrimonio("PAT-HP-01");
        eq.setNumeroSerie("HP-001");
        eq.setFimGarantia(LocalDate.now().plusDays(15));
        eq.setValorUnitario(new BigDecimal("3500.00"));
        Long eqId = estoqueService.salvar(eq).getId();

        PerifericoConsumivel toner = new PerifericoConsumivel();
        toner.setNome("Toner Brother TN-1060");
        toner.setCategoria(catSup);
        toner.setCodigoSku("SKU-TONER-01");
        toner.setQuantidadeAtual(1);
        toner.setEstoqueMinimo(3);
        toner.setUnidadeMedida("UN");
        toner.setValorUnitario(new BigDecimal("120.00"));
        Long tonerId = estoqueService.salvar(toner).getId();

        movimentacaoService.registrar(eqId, TipoMovimentacao.EMPRESTIMO, 1, resp, "Uso diário");
        movimentacaoService.registrar(tonerId, TipoMovimentacao.ENTRADA, 1, null, "Reposição parcial");

        // JPQL 1: Estoque Crítico (saldo 2 <= mínimo 3)
        List<PerifericoConsumivel> criticos = relatorioService.gerarRelatorioEstoqueCritico();
        assertEquals(1, criticos.size());
        assertEquals("SKU-TONER-01", criticos.get(0).getCodigoSku());

        // JPQL 2: Equipamentos Em Uso por Responsável
        List<Movimentacao> emUso = relatorioService.gerarRelatorioEquipamentosEmUso();
        assertEquals(1, emUso.size());
        assertEquals("Faturamento", emUso.get(0).getResponsavel().getSetor());

        // JPQL 3: Histórico por Período e Tipo
        List<Movimentacao> historico = relatorioService.gerarHistoricoMovimentacoes(
                LocalDate.now(), LocalDate.now(), TipoMovimentacao.EMPRESTIMO);
        assertEquals(1, historico.size());

        // JPQL 4: Resumo por Categoria
        List<ResumoCategoriaDTO> resumo = relatorioService.gerarResumoPorCategoria();
        assertEquals(2, resumo.size());

        // JPQL 5: Garantias vencendo em 30 dias
        List<EquipamentoTI> garantias = relatorioService.gerarRelatorioGarantiasVencendo(30);
        assertEquals(1, garantias.size());
        assertEquals("PAT-HP-01", garantias.get(0).getPatrimonio());

        // Termo de Responsabilidade
        Path termoPath = tempDir.resolve("termo.txt");
        GeradorTermoResponsabilidade.gerarTermo(emUso.get(0), termoPath);
        assertTrue(Files.exists(termoPath) && Files.readString(termoPath).contains("Ana Paula"));

        // Exportação polimórfica CSV e TXT
        Path csvPath = tempDir.resolve("resumo.csv");
        Path txtPath = tempDir.resolve("resumo.txt");
        List<String> cabecalhos = List.of("Categoria", "Itens");
        List<List<String>> linhas = resumo.stream()
                .map(r -> List.of(r.categoria(), String.valueOf(r.totalItens())))
                .toList();

        relatorioService.exportar(new ExportadorCsv(), csvPath, "Resumo", cabecalhos, linhas);
        relatorioService.exportar(new ExportadorTxt(), txtPath, "Resumo", cabecalhos, linhas);

        assertTrue(Files.exists(csvPath) && Files.readString(csvPath).contains("Hardware;1"));
        assertTrue(Files.exists(txtPath) && Files.readString(txtPath).contains("VB ALIMENTOS"));
    }
}
