package br.edu.unifan.estoqueti;

import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Garante que todos os arquivos FXML e seus Controllers inicializam sem erros de binding ou FXMLLoader.
 */
class JavaFxViewsSmokeTest extends BaseTestH2 {

    @BeforeAll
    static void initToolkit() throws Exception {
        inicializarBancoTeste();
        CountDownLatch latch = new CountDownLatch(1);
        try {
            Platform.startup(latch::countDown);
        } catch (IllegalStateException alreadyStarted) {
            latch.countDown();
        }
        assertTrue(latch.await(10, TimeUnit.SECONDS));
    }

    @Test
    void deveCarregarTodasAsTelasFxmlSemErros() throws Exception {
        List<String> fxmls = List.of(
                "/fxml/MainLayout.fxml",
                "/fxml/DashboardView.fxml",
                "/fxml/ItemEstoqueView.fxml",
                "/fxml/MovimentacaoView.fxml",
                "/fxml/CadastrosAuxiliaresView.fxml",
                "/fxml/RelatorioBackupView.fxml"
        );

        AtomicReference<Throwable> erro = new AtomicReference<>();
        CountDownLatch latch = new CountDownLatch(1);

        Platform.runLater(() -> {
            try {
                for (String path : fxmls) {
                    Object root = FXMLLoader.load(Objects.requireNonNull(getClass().getResource(path)));
                    assertNotNull(root, "Falha ao carregar " + path);
                }
            } catch (Throwable t) {
                erro.set(t);
            } finally {
                latch.countDown();
            }
        });

        assertTrue(latch.await(15, TimeUnit.SECONDS));
        if (erro.get() != null) {
            fail("Erro ao inicializar FXML: " + erro.get().getMessage(), erro.get());
        }
    }
}
