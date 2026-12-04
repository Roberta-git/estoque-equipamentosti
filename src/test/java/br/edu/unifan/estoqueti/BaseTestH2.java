package br.edu.unifan.estoqueti;

import br.edu.unifan.estoqueti.model.ItemEstoque;
import br.edu.unifan.estoqueti.util.JpaUtil;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;

import java.util.List;

/**
 * Utilitário base de testes para inicializar o H2 em memória e limpar tabelas via JPA/JPQL puro.
 */
public abstract class BaseTestH2 {

    protected static void inicializarBancoTeste() {
        JpaUtil.init("EstoqueTITestPU");
    }

    protected static void limparBancoTeste() {
        try (EntityManager em = JpaUtil.getEntityManager()) {
            EntityTransaction tx = em.getTransaction();
            tx.begin();
            em.createQuery("DELETE FROM Movimentacao").executeUpdate();
            List<ItemEstoque> itens = em.createQuery(
                            "SELECT DISTINCT i FROM ItemEstoque i LEFT JOIN FETCH i.tags", ItemEstoque.class)
                    .getResultList();
            for (ItemEstoque item : itens) {
                item.getTags().clear();
                em.remove(item);
            }
            em.createQuery("DELETE FROM Tag").executeUpdate();
            em.createQuery("DELETE FROM Responsavel").executeUpdate();
            em.createQuery("DELETE FROM Fornecedor").executeUpdate();
            em.createQuery("DELETE FROM Categoria").executeUpdate();
            tx.commit();
        }
    }
}
