package br.edu.unifan.estoqueti.util;

import br.edu.unifan.estoqueti.exception.RegraNegocioException;
import org.h2.tools.Server;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;

/**
 * Abre o Console Web do H2 já conectado ao banco local, pulando a tela de login.
 */
public final class H2ConsoleUtil {

    private H2ConsoleUtil() {
    }

    public static String getJdbcUrlAbsoluta() {
        String caminho = Path.of("data", "estoque_ti").toAbsolutePath().toString().replace("\\", "/");
        return "jdbc:h2:file:" + caminho + ";AUTO_SERVER=TRUE";
    }

    public static void abrirConectadoNoNavegador() {
        Thread thread = new Thread(() -> {
            try (Connection conn = DriverManager.getConnection(getJdbcUrlAbsoluta(), "sa", "")) {
                Server.startWebServer(conn);
            } catch (Exception e) {
                throw new RegraNegocioException("Falha ao abrir Console H2: " + e.getMessage(), e);
            }
        }, "h2-console-thread");
        thread.setDaemon(true);
        thread.start();
    }

    public static void parar() {
        // Threads daemon são encerradas automaticamente ao fechar a aplicação.
    }
}
