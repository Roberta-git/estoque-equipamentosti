package br.edu.unifan.estoqueti;

import br.edu.unifan.estoqueti.util.H2ConsoleUtil;
import org.h2.tools.Server;

import java.sql.Connection;
import java.sql.DriverManager;

/**
 * Abre o Console Web do H2 já conectado diretamente nas tabelas do banco local.
 */
public final class ConsoleH2Launcher {

    private ConsoleH2Launcher() {
    }

    public static void main(String[] args) throws Exception {
        try (Connection conn = DriverManager.getConnection(H2ConsoleUtil.getJdbcUrlAbsoluta(), "sa", "")) {
            Server.startWebServer(conn);
        }
    }
}
