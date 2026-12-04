package br.edu.unifan.estoqueti.service;

import br.edu.unifan.estoqueti.exception.RegraNegocioException;
import br.edu.unifan.estoqueti.exception.ValidacaoException;
import br.edu.unifan.estoqueti.util.JpaUtil;
import jakarta.persistence.EntityManager;
import org.hibernate.Session;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Statement;

/**
 * Executa cópia de segurança (SCRIPT TO) e restauração consistente do banco H2 embarcado.
 */
public class BackupService {

    public void realizarBackup(Path arquivoDestino) {
        if (arquivoDestino == null) {
            throw new ValidacaoException("Informe o caminho de destino para o backup.");
        }
        try {
            if (arquivoDestino.getParent() != null) {
                Files.createDirectories(arquivoDestino.getParent());
            }
            String caminhoSql = normalizarCaminhoH2(arquivoDestino);
            try (EntityManager em = JpaUtil.getEntityManager()) {
                Session session = em.unwrap(Session.class);
                session.doWork(connection -> {
                    try (Statement st = connection.createStatement()) {
                        st.execute("SCRIPT TO '" + caminhoSql + "'");
                    }
                });
            }
        } catch (Exception e) {
            throw new RegraNegocioException("Falha ao gerar backup do banco de dados: " + e.getMessage(), e);
        }
    }

    public void restaurarBackup(Path arquivoOrigem) {
        if (arquivoOrigem == null || !Files.exists(arquivoOrigem) || !Files.isRegularFile(arquivoOrigem)) {
            throw new ValidacaoException("Arquivo de backup não encontrado.");
        }
        String caminhoSql = normalizarCaminhoH2(arquivoOrigem);
        try (EntityManager em = JpaUtil.getEntityManager()) {
            Session session = em.unwrap(Session.class);
            session.doWork(connection -> {
                boolean autoCommitOriginal = connection.getAutoCommit();
                try (Statement st = connection.createStatement()) {
                    connection.setAutoCommit(true);
                    st.execute("DROP ALL OBJECTS");
                    st.execute("RUNSCRIPT FROM '" + caminhoSql + "'");
                } finally {
                    connection.setAutoCommit(autoCommitOriginal);
                }
            });
            JpaUtil.clearCache();
        } catch (Exception e) {
            throw new RegraNegocioException("Falha ao restaurar backup: " + e.getMessage(), e);
        }
    }

    private String normalizarCaminhoH2(Path path) {
        return path.toAbsolutePath().toString().replace("\\", "/").replace("'", "''");
    }
}
