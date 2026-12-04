package br.edu.unifan.estoqueti;

import br.edu.unifan.estoqueti.model.Categoria;
import br.edu.unifan.estoqueti.model.PerifericoConsumivel;
import br.edu.unifan.estoqueti.service.BackupService;
import br.edu.unifan.estoqueti.service.CadastroAuxiliarService;
import br.edu.unifan.estoqueti.service.EstoqueService;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Valida backup online (SCRIPT TO) e restauração completa (RUNSCRIPT FROM) no H2.
 */
class BackupServiceTest extends BaseTestH2 {

    private CadastroAuxiliarService cadastroService;
    private EstoqueService estoqueService;
    private BackupService backupService;

    @BeforeAll
    static void setupClass() {
        inicializarBancoTeste();
    }

    @BeforeEach
    void setup() {
        limparBancoTeste();
        cadastroService = new CadastroAuxiliarService();
        estoqueService = new EstoqueService();
        backupService = new BackupService();
    }

    @Test
    void deveGerarBackupERestaurarDadosAposLimpeza(@TempDir Path tempDir) {
        Categoria cat = cadastroService.salvarCategoria(new Categoria("Redes", "Ativos de rede"));
        PerifericoConsumivel patch = new PerifericoConsumivel();
        patch.setNome("Patch Cord Cat6 1.5m");
        patch.setCategoria(cat);
        patch.setCodigoSku("SKU-PATCH-01");
        patch.setQuantidadeAtual(15);
        patch.setEstoqueMinimo(5);
        patch.setUnidadeMedida("UN");
        estoqueService.salvar(patch);

        Path arquivoBackup = tempDir.resolve("backup_teste.sql");
        backupService.realizarBackup(arquivoBackup);
        assertTrue(Files.exists(arquivoBackup));

        // Simula perda de dados
        limparBancoTeste();
        assertTrue(estoqueService.listarTodos().isEmpty());

        // Restaura backup
        backupService.restaurarBackup(arquivoBackup);
        assertEquals(1, estoqueService.listarTodos().size());
        assertEquals("SKU-PATCH-01", estoqueService.listarTodos().get(0).obterCodigoRastreio());
    }
}
