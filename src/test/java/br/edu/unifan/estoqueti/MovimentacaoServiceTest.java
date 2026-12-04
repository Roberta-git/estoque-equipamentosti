package br.edu.unifan.estoqueti;

import br.edu.unifan.estoqueti.exception.EstoqueInsuficienteException;
import br.edu.unifan.estoqueti.exception.RegraNegocioException;
import br.edu.unifan.estoqueti.exception.ValidacaoException;
import br.edu.unifan.estoqueti.model.Categoria;
import br.edu.unifan.estoqueti.model.EquipamentoTI;
import br.edu.unifan.estoqueti.model.ItemEstoque;
import br.edu.unifan.estoqueti.model.LicencaSoftware;
import br.edu.unifan.estoqueti.model.PerifericoConsumivel;
import br.edu.unifan.estoqueti.model.Responsavel;
import br.edu.unifan.estoqueti.model.enums.StatusItem;
import br.edu.unifan.estoqueti.model.enums.TipoMovimentacao;
import br.edu.unifan.estoqueti.service.CadastroAuxiliarService;
import br.edu.unifan.estoqueti.service.EstoqueService;
import br.edu.unifan.estoqueti.service.MovimentacaoService;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Testa o ciclo transacional de movimentações, atualizações de status/saldo e exceções.
 */
class MovimentacaoServiceTest extends BaseTestH2 {

    private EstoqueService estoqueService;
    private CadastroAuxiliarService cadastroService;
    private MovimentacaoService movimentacaoService;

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
    }

    @Test
    void deveExecutarCicloCompletoDeEquipamentoEmprestimoDevolucaoManutencao() {
        Categoria cat = cadastroService.salvarCategoria(new Categoria("Coletores", null));
        Responsavel resp = cadastroService.salvarResponsavel(new Responsavel("Carlos Silva", "Expedição", "Ramal 210"));

        EquipamentoTI coletor = new EquipamentoTI();
        coletor.setNome("Coletor Zebra TC21");
        coletor.setCategoria(cat);
        coletor.setPatrimonio("PAT-COL-01");
        coletor.setNumeroSerie("ZBR-999");
        Long id = estoqueService.salvar(coletor).getId();

        // Empréstimo exige responsável
        assertThrows(ValidacaoException.class,
                () -> movimentacaoService.registrar(id, TipoMovimentacao.EMPRESTIMO, 1, null, "Teste"));

        movimentacaoService.registrar(id, TipoMovimentacao.EMPRESTIMO, 1, resp, "Turno A");
        assertEquals(StatusItem.EM_USO, estoqueService.buscarPorId(id).getStatus());

        // Não pode emprestar novamente enquanto em uso
        assertThrows(RegraNegocioException.class,
                () -> movimentacaoService.registrar(id, TipoMovimentacao.EMPRESTIMO, 1, resp, "Duplicado"));

        movimentacaoService.registrar(id, TipoMovimentacao.DEVOLUCAO, 1, resp, "Fim turno");
        assertEquals(StatusItem.DISPONIVEL, estoqueService.buscarPorId(id).getStatus());

        movimentacaoService.registrar(id, TipoMovimentacao.ENVIO_MANUTENCAO, 1, null, "Tela trincada");
        assertEquals(StatusItem.MANUTENCAO, estoqueService.buscarPorId(id).getStatus());

        movimentacaoService.registrar(id, TipoMovimentacao.RETORNO_MANUTENCAO, 1, null, "Reparado");
        assertEquals(StatusItem.DISPONIVEL, estoqueService.buscarPorId(id).getStatus());

        // Histórico impede exclusão física
        assertThrows(RegraNegocioException.class, () -> estoqueService.excluir(id));
    }

    @Test
    void deveAtualizarSaldoDePerifericoEBloquearSaldoInsuficiente() {
        Categoria cat = cadastroService.salvarCategoria(new Categoria("Cabos", null));
        PerifericoConsumivel cabo = new PerifericoConsumivel();
        cabo.setNome("Cabo HDMI 2m");
        cabo.setCategoria(cat);
        cabo.setCodigoSku("SKU-HDMI-2M");
        cabo.setQuantidadeAtual(4);
        cabo.setEstoqueMinimo(2);
        cabo.setUnidadeMedida("UN");
        Long id = estoqueService.salvar(cabo).getId();

        movimentacaoService.registrar(id, TipoMovimentacao.ENTRADA, 6, null, "Compra NF 123");
        assertEquals(10, estoqueService.buscarPorId(id).getQuantidadeDisponivel());

        movimentacaoService.registrar(id, TipoMovimentacao.SAIDA, 8, null, "Instalação salas");
        assertEquals(2, estoqueService.buscarPorId(id).getQuantidadeDisponivel());
        assertTrue(estoqueService.buscarPorId(id).isEstoqueCritico());

        assertThrows(EstoqueInsuficienteException.class,
                () -> movimentacaoService.registrar(id, TipoMovimentacao.SAIDA, 5, null, "Excesso"));
        assertEquals(2, estoqueService.buscarPorId(id).getQuantidadeDisponivel());
    }

    @Test
    void deveControlarAssentosDeLicencaEBloquearManutencaoFisica() {
        Categoria cat = cadastroService.salvarCategoria(new Categoria("Softwares", null));
        Responsavel resp = cadastroService.salvarResponsavel(new Responsavel("Mariana", "RH", "rh@vb.com"));

        LicencaSoftware lic = new LicencaSoftware();
        lic.setNome("Antivírus Corporativo");
        lic.setCategoria(cat);
        lic.setChaveLicenca("AV-CORP-2026");
        lic.setTotalAssentos(2);
        lic.setAssentosEmUso(0);
        Long id = estoqueService.salvar(lic).getId();

        movimentacaoService.registrar(id, TipoMovimentacao.EMPRESTIMO, 2, resp, "Ativação RH");
        ItemEstoque atualizada = estoqueService.buscarPorId(id);
        assertEquals(0, atualizada.getQuantidadeDisponivel());
        assertEquals(StatusItem.EM_USO, atualizada.getStatus());

        assertThrows(EstoqueInsuficienteException.class,
                () -> movimentacaoService.registrar(id, TipoMovimentacao.EMPRESTIMO, 1, resp, "Sem assento"));

        assertThrows(RegraNegocioException.class,
                () -> movimentacaoService.registrar(id, TipoMovimentacao.ENVIO_MANUTENCAO, 1, null, "Inválido"));

        movimentacaoService.registrar(id, TipoMovimentacao.DEVOLUCAO, 1, resp, "Liberação de assento");
        assertEquals(1, estoqueService.buscarPorId(id).getQuantidadeDisponivel());
    }

    @Test
    void deveEditarDuplicarEExcluirMovimentacao() {
        Categoria cat = cadastroService.salvarCategoria(new Categoria("Cabos", null));
        Responsavel resp = cadastroService.salvarResponsavel(new Responsavel("Pedro", "TI", "ti@vb.com"));

        PerifericoConsumivel cabo = new PerifericoConsumivel();
        cabo.setNome("Patch Cord Cat6");
        cabo.setCategoria(cat);
        cabo.setCodigoSku("SKU-PC-01");
        cabo.setQuantidadeAtual(10);
        cabo.setEstoqueMinimo(2);
        Long itemId = estoqueService.salvar(cabo).getId();

        var mov = movimentacaoService.registrar(itemId, TipoMovimentacao.SAIDA, 2, resp, "Sala 01");
        var editada = movimentacaoService.atualizar(mov.getId(), TipoMovimentacao.SAIDA, 2, resp, "Sala 02");
        assertEquals("Sala 02", editada.getObservacao());

        var copia = movimentacaoService.duplicar(editada.getId());
        assertNotEquals(editada.getId(), copia.getId());
        assertTrue(copia.getObservacao().startsWith("Cópia:"));
        assertEquals(2, movimentacaoService.listarRecentes().size());
        assertEquals(6, estoqueService.buscarPorId(itemId).getQuantidadeDisponivel());

        movimentacaoService.excluir(copia.getId());
        assertEquals(1, movimentacaoService.listarRecentes().size());
    }
}
