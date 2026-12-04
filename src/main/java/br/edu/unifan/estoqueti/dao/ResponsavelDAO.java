package br.edu.unifan.estoqueti.dao;

import br.edu.unifan.estoqueti.model.Responsavel;
import br.edu.unifan.estoqueti.util.JpaUtil;
import jakarta.persistence.EntityManager;

import java.util.List;
import java.util.Optional;

/**
 * DAO para gerenciamento de responsáveis e setores.
 */
public class ResponsavelDAO extends GenericDAO<Responsavel, Long> {

    public ResponsavelDAO() {
        super(Responsavel.class);
    }

    @Override
    public List<Responsavel> listarTodos() {
        try (EntityManager em = JpaUtil.getEntityManager()) {
            return em.createQuery("SELECT r FROM Responsavel r ORDER BY r.setor, r.nome", Responsavel.class)
                    .getResultList();
        }
    }

    public Optional<Responsavel> buscarPorNomeESetor(String nome, String setor) {
        try (EntityManager em = JpaUtil.getEntityManager()) {
            return em.createQuery(
                            "SELECT r FROM Responsavel r WHERE LOWER(r.nome) = LOWER(:nome) AND LOWER(r.setor) = LOWER(:setor)",
                            Responsavel.class)
                    .setParameter("nome", nome.trim())
                    .setParameter("setor", setor.trim())
                    .getResultStream()
                    .findFirst();
        }
    }

    public boolean possuiMovimentacoesVinculadas(Long responsavelId) {
        try (EntityManager em = JpaUtil.getEntityManager()) {
            Long total = em.createQuery(
                            "SELECT COUNT(m) FROM Movimentacao m WHERE m.responsavel.id = :id", Long.class)
                    .setParameter("id", responsavelId)
                    .getSingleResult();
            return total > 0;
        }
    }
}
