package br.edu.unifan.estoqueti.dao;

import br.edu.unifan.estoqueti.util.JpaUtil;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * DAO genérico com operações CRUD e gerenciamento seguro de transações JPA.
 */
public abstract class GenericDAO<T, ID> {

    private final Class<T> entityClass;

    protected GenericDAO(Class<T> entityClass) {
        this.entityClass = entityClass;
    }

    public T salvar(T entity) {
        return executarEmTransacao(em -> {
            em.persist(entity);
            return entity;
        });
    }

    public T atualizar(T entity) {
        return executarEmTransacao(em -> em.merge(entity));
    }

    public void excluir(ID id) {
        executarEmTransacaoVoid(em -> {
            T entity = em.find(entityClass, id);
            if (entity != null) {
                em.remove(entity);
            }
        });
    }

    public Optional<T> buscarPorId(ID id) {
        try (EntityManager em = JpaUtil.getEntityManager()) {
            return Optional.ofNullable(em.find(entityClass, id));
        }
    }

    public List<T> listarTodos() {
        try (EntityManager em = JpaUtil.getEntityManager()) {
            String jpql = "SELECT e FROM " + entityClass.getSimpleName() + " e";
            return em.createQuery(jpql, entityClass).getResultList();
        }
    }

    protected <R> R executarEmTransacao(Function<EntityManager, R> work) {
        try (EntityManager em = JpaUtil.getEntityManager()) {
            EntityTransaction tx = em.getTransaction();
            try {
                tx.begin();
                R result = work.apply(em);
                tx.commit();
                return result;
            } catch (RuntimeException ex) {
                if (tx.isActive()) {
                    tx.rollback();
                }
                throw ex;
            }
        }
    }

    protected void executarEmTransacaoVoid(Consumer<EntityManager> work) {
        executarEmTransacao(em -> {
            work.accept(em);
            return null;
        });
    }
}
