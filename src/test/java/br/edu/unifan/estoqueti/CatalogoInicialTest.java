package br.edu.unifan.estoqueti;

import br.edu.unifan.estoqueti.model.Categoria;
import br.edu.unifan.estoqueti.model.Fornecedor;
import br.edu.unifan.estoqueti.service.CadastroAuxiliarService;
import br.edu.unifan.estoqueti.service.EstoqueService;
import br.edu.unifan.estoqueti.util.CatalogoInicialUtil;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Testa a pré-carga incremental e idempotente de categorias, fornecedores de Goiânia-GO e tags padrão.
 */
class CatalogoInicialTest extends BaseTestH2 {

    private CadastroAuxiliarService cadastroService;
    private EstoqueService estoqueService;

    @BeforeAll
    static void setupClass() {
        inicializarBancoTeste();
    }

    @BeforeEach
    void setup() {
        limparBancoTeste();
        cadastroService = new CadastroAuxiliarService();
        estoqueService = new EstoqueService();
    }

    @Test
    void devePopularCatalogoPadraoSemDuplicarESemCriarItensDeEstoque() {
        cadastroService.salvarCategoria(new Categoria("Notebooks", "Existente"));
        cadastroService.salvarFornecedor(new Fornecedor("Genesys Distribuição", null, "Existente"));

        CatalogoInicialUtil.garantirCatalogoPadrao();

        assertEquals(20, cadastroService.listarCategorias().size());
        assertEquals(25, cadastroService.listarFornecedores().size());
        assertEquals(16, cadastroService.listarTags().size());
        assertEquals(16, cadastroService.listarResponsaveis().size());
        assertTrue(estoqueService.listarTodos().isEmpty());

        // Execução repetida não pode duplicar registros
        CatalogoInicialUtil.garantirCatalogoPadrao();
        assertEquals(20, cadastroService.listarCategorias().size());
        assertEquals(25, cadastroService.listarFornecedores().size());
        assertEquals(16, cadastroService.listarTags().size());
        assertEquals(16, cadastroService.listarResponsaveis().size());
    }
}
