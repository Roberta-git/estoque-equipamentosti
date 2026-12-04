package br.edu.unifan.estoqueti;

import br.edu.unifan.estoqueti.exception.RegraNegocioException;
import br.edu.unifan.estoqueti.exception.ValidacaoException;
import br.edu.unifan.estoqueti.model.Categoria;
import br.edu.unifan.estoqueti.model.EquipamentoTI;
import br.edu.unifan.estoqueti.model.Fornecedor;
import br.edu.unifan.estoqueti.model.ItemEstoque;
import br.edu.unifan.estoqueti.model.LicencaSoftware;
import br.edu.unifan.estoqueti.model.PerifericoConsumivel;
import br.edu.unifan.estoqueti.model.Tag;
import br.edu.unifan.estoqueti.model.enums.StatusItem;
import br.edu.unifan.estoqueti.model.enums.TipoMovimentacao;
import br.edu.unifan.estoqueti.service.CadastroAuxiliarService;
import br.edu.unifan.estoqueti.service.EstoqueService;
import br.edu.unifan.estoqueti.service.MovimentacaoService;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Testa CRUD, validações, unicidade, relacionamento N:N e polimorfismo de ItemEstoque.
 */
class EstoqueServiceTest extends BaseTestH2 {

    private EstoqueService estoqueService;
    private CadastroAuxiliarService cadastroService;

    @BeforeAll
    static void setupClass() {
        inicializarBancoTeste();
    }

    @BeforeEach
    void setup() {
        limparBancoTeste();
        estoqueService = new EstoqueService();
        cadastroService = new CadastroAuxiliarService();
    }

    @Test
    void deveSalvarEquipamentoEPerifericoComTagsECalcularKPIs() {
        Categoria catHw = cadastroService.salvarCategoria(new Categoria("Notebooks", "Computadores portáteis"));
        Categoria catPer = cadastroService.salvarCategoria(new Categoria("Periféricos", "Acessórios de TI"));
        Fornecedor forn = cadastroService.salvarFornecedor(new Fornecedor("TechDist", "12.345.678/0001-99", "ti@techdist.com"));
        Tag tagUrgente = cadastroService.salvarTag(new Tag("Crítico"));
        Tag tagMatriz = cadastroService.salvarTag(new Tag("Matriz VB"));

        EquipamentoTI eq = new EquipamentoTI();
        eq.setNome("Notebook Dell Latitude");
        eq.setCategoria(catHw);
        eq.setFornecedor(forn);
        eq.setPatrimonio("PAT-100");
        eq.setNumeroSerie("SN-ABC-100");
        eq.setMarca("Dell");
        eq.setModelo("5440");
        eq.setFimGarantia(LocalDate.now().plusYears(2));
        eq.setValorUnitario(new BigDecimal("4500.00"));
        eq.setTags(Set.of(tagMatriz));
        estoqueService.salvar(eq);

        PerifericoConsumivel perf = new PerifericoConsumivel();
        perf.setNome("Mouse USB");
        perf.setCategoria(catPer);
        perf.setCodigoSku("SKU-MSE-01");
        perf.setQuantidadeAtual(3);
        perf.setEstoqueMinimo(5);
        perf.setUnidadeMedida("UN");
        perf.setValorUnitario(new BigDecimal("45.00"));
        perf.setTags(Set.of(tagUrgente, tagMatriz));
        estoqueService.salvar(perf);

        List<ItemEstoque> itens = estoqueService.listarTodos();
        assertEquals(2, itens.size());

        ItemEstoque eqSalvo = itens.stream().filter(i -> i instanceof EquipamentoTI).findFirst().orElseThrow();
        ItemEstoque perfSalvo = itens.stream().filter(i -> i instanceof PerifericoConsumivel).findFirst().orElseThrow();

        assertEquals("PAT-100", eqSalvo.obterCodigoRastreio());
        assertFalse(eqSalvo.isEstoqueCritico());
        assertEquals(1, eqSalvo.getQuantidadeDisponivel());

        assertEquals("SKU-MSE-01", perfSalvo.obterCodigoRastreio());
        assertTrue(perfSalvo.isEstoqueCritico());
        assertEquals(2, perfSalvo.getTags().size());

        EstoqueService.DashboardKPIs kpis = estoqueService.calcularKPIs();
        assertEquals(2, kpis.totalItens());
        assertEquals(2, kpis.disponiveis());
        assertEquals(0, kpis.emUso());
        assertEquals(1, kpis.alertasCriticos());
    }

    @Test
    void deveBloquearPatrimonioDuplicadoECamposObrigatorios() {
        Categoria cat = cadastroService.salvarCategoria(new Categoria("Desktops", null));

        EquipamentoTI eq1 = new EquipamentoTI();
        eq1.setNome("Desktop Lenovo");
        eq1.setCategoria(cat);
        eq1.setPatrimonio("PAT-200");
        eq1.setNumeroSerie("SN-200");
        estoqueService.salvar(eq1);

        EquipamentoTI eqDuplicado = new EquipamentoTI();
        eqDuplicado.setNome("Outro Desktop");
        eqDuplicado.setCategoria(cat);
        eqDuplicado.setPatrimonio("PAT-200");
        eqDuplicado.setNumeroSerie("SN-201");

        assertThrows(RegraNegocioException.class, () -> estoqueService.salvar(eqDuplicado));

        EquipamentoTI semNome = new EquipamentoTI();
        semNome.setCategoria(cat);
        semNome.setPatrimonio("PAT-201");
        semNome.setNumeroSerie("SN-202");
        assertThrows(ValidacaoException.class, () -> estoqueService.salvar(semNome));
    }

    @Test
    void deveImpedirExclusaoDeCategoriaEmUsoEAtualizarStatus() {
        Categoria cat = cadastroService.salvarCategoria(new Categoria("Monitores", null));

        EquipamentoTI monitor = new EquipamentoTI();
        monitor.setNome("Monitor LG 24");
        monitor.setCategoria(cat);
        monitor.setPatrimonio("PAT-300");
        monitor.setNumeroSerie("SN-300");
        EquipamentoTI salvo = (EquipamentoTI) estoqueService.salvar(monitor);

        assertThrows(RegraNegocioException.class, () -> cadastroService.excluirCategoria(cat.getId()));

        salvo.setStatus(StatusItem.BAIXADO);
        estoqueService.salvar(salvo);
        estoqueService.excluir(salvo.getId());
        assertTrue(estoqueService.listarTodos().isEmpty());

        cadastroService.excluirCategoria(cat.getId());
        assertTrue(cadastroService.listarCategorias().isEmpty());
    }

    @Test
    void deveSalvarLicencaSoftwareEValidarChaveUnicaEAssentos() {
        Categoria catSoft = cadastroService.salvarCategoria(new Categoria("Licenças", "Softwares corporativos"));

        LicencaSoftware office = new LicencaSoftware();
        office.setNome("Microsoft 365 Business");
        office.setCategoria(catSoft);
        office.setChaveLicenca("KEY-M365-001");
        office.setFabricante("Microsoft");
        office.setTotalAssentos(5);
        office.setAssentosEmUso(2);
        office.setDataExpiracao(LocalDate.now().plusDays(90));
        estoqueService.salvar(office);

        ItemEstoque salva = estoqueService.listarTodos().get(0);
        assertEquals("KEY-M365-001", salva.obterCodigoRastreio());
        assertEquals(3, salva.getQuantidadeDisponivel());
        assertFalse(salva.isEstoqueCritico());

        LicencaSoftware duplicada = new LicencaSoftware();
        duplicada.setNome("Outra Licença");
        duplicada.setCategoria(catSoft);
        duplicada.setChaveLicenca("KEY-M365-001");
        duplicada.setTotalAssentos(2);
        assertThrows(RegraNegocioException.class, () -> estoqueService.salvar(duplicada));
    }

    @Test
    void deveSincronizarManutencaoComMovimentacaoDuplicarEExcluirComHistorico() {
        Categoria cat = cadastroService.salvarCategoria(new Categoria("Impressoras", null));
        MovimentacaoService movService = new MovimentacaoService();

        EquipamentoTI imp = new EquipamentoTI();
        imp.setNome("Impressora Zebra ZD220");
        imp.setCategoria(cat);
        imp.setPatrimonio("PAT-IMP-01");
        imp.setNumeroSerie("ZBR-100");
        imp.setStatus(StatusItem.MANUTENCAO);
        ItemEstoque salva = estoqueService.salvar(imp);

        // Cadastro já em manutenção deve gerar ENVIO_MANUTENCAO automático
        var movs = movService.listarRecentes();
        assertEquals(1, movs.size());
        assertEquals(TipoMovimentacao.ENVIO_MANUTENCAO, movs.get(0).getTipo());

        // Retorno para disponível gera RETORNO_MANUTENCAO automático
        salva.setStatus(StatusItem.DISPONIVEL);
        estoqueService.salvar(salva);
        assertEquals(2, movService.listarRecentes().size());
        assertEquals(TipoMovimentacao.RETORNO_MANUTENCAO, movService.listarRecentes().get(0).getTipo());

        // Duplicar cria cópia independente
        ItemEstoque copia = estoqueService.duplicar(salva.getId());
        assertEquals("PAT-IMP-01-CP1", copia.obterCodigoRastreio());
        assertEquals(2, estoqueService.listarTodos().size());

        // Excluir item original com todo o histórico
        estoqueService.excluirComHistorico(salva.getId());
        assertEquals(1, estoqueService.listarTodos().size());
        assertTrue(movService.listarRecentes().isEmpty());
    }
}
