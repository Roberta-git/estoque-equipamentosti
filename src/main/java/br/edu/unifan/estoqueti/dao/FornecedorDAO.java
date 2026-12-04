package br.edu.unifan.estoqueti.dao;

import br.edu.unifan.estoqueti.model.Fornecedor;
import br.edu.unifan.estoqueti.util.JpaUtil;
import jakarta.persistence.EntityManager;

import java.util.List;
import java.util.Optional;

/**
 * DAO para gerenciamento de fornecedores.
 */
public class FornecedorDAO extends GenericDAO<Fornecedor, Long> {

    public FornecedorDAO() {
        super(Fornecedor.class);
    }

    @Override
    public List<Fornecedor> listarTodos() {
        try (EntityManager em = JpaUtil.getEntityManager()) {
            return em.createQuery("SELECT f FROM Fornecedor f ORDER BY f.nome", Fornecedor.class)
                    .getResultList();
        }
    }

    public Optional<Fornecedor> buscarPorNome(String nome) {
        try (EntityManager em = JpaUtil.getEntityManager()) {
            return em.createQuery("SELECT f FROM Fornecedor f WHERE LOWER(f.nome) = LOWER(:nome)", Fornecedor.class)
                    .setParameter("nome", nome.trim())
                    .getResultStream()
                    .findFirst();
        }
    }

    public boolean possuiItensVinculados(Long fornecedorId) {
        try (EntityManager em = JpaUtil.getEntityManager()) {
            Long total = em.createQuery(
                            "SELECT COUNT(i) FROM ItemEstoque i WHERE i.fornecedor.id = :id", Long.class)
                    .setParameter("id", fornecedorId)
                    .getSingleResult();
            return total > 0;
        }
    }
}
