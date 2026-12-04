package br.edu.unifan.estoqueti.util;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;

/**
 * Gerencia o ciclo de vida singleton do EntityManagerFactory JPA.
 */
public final class JpaUtil {

    private static final String DEFAULT_PU = "EstoqueTIPU";
    private static volatile EntityManagerFactory emf;
    private static volatile String activeUnitName = DEFAULT_PU;

    private JpaUtil() {
    }

    /**
     * Inicializa a fábrica de conexões para a unidade de persistência informada.
     */
    public static synchronized void init(String persistenceUnitName) {
        if (emf != null && emf.isOpen()) {
            if (activeUnitName.equals(persistenceUnitName)) {
                return;
            }
            emf.close();
        }
        activeUnitName = (persistenceUnitName == null || persistenceUnitName.isBlank())
                ? DEFAULT_PU
                : persistenceUnitName;
        emf = Persistence.createEntityManagerFactory(activeUnitName);
    }

    /**
     * Retorna um novo EntityManager conectado à unidade ativa.
     */
    public static EntityManager getEntityManager() {
        if (emf == null || !emf.isOpen()) {
            init(activeUnitName);
        }
        return emf.createEntityManager();
    }

    /**
     * Limpa o cache de segundo nível após operações de restauração de backup.
     */
    public static void clearCache() {
        if (emf != null && emf.isOpen()) {
            emf.getCache().evictAll();
        }
    }

    /**
     * Encerra a fábrica de conexões ao finalizar a aplicação.
     */
    public static synchronized void close() {
        if (emf != null && emf.isOpen()) {
            emf.close();
        }
        emf = null;
    }
}
