package br.edu.unifan.estoqueti.dao;

import br.edu.unifan.estoqueti.model.ItemEstoque;
import br.edu.unifan.estoqueti.model.Movimentacao;
import br.edu.unifan.estoqueti.model.enums.StatusItem;
import br.edu.unifan.estoqueti.model.enums.TipoMovimentacao;
import br.edu.unifan.estoqueti.util.JpaUtil;
import jakarta.persistence.EntityManager;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * DAO para movimentações e consultas JPQL de rastreabilidade e histórico.
 */
public class MovimentacaoDAO extends GenericDAO<Movimentacao, Long> {

    public MovimentacaoDAO() {
        super(Movimentacao.class);
    }

    /**
     * Persiste a movimentação e atualiza o item atomicamente na mesma transação JPA.
     */
    public Movimentacao registrarAtomico(Movimentacao movimentacao, ItemEstoque itemAtualizado) {
        return executarEmTransacao(em -> {
            em.merge(itemAtualizado);
            em.persist(movimentacao);
            return movimentacao;
        });
    }

    public Movimentacao atualizarAtomico(Movimentacao movimentacao, ItemEstoque itemAtualizado) {
        return executarEmTransacao(em -> {
            em.merge(itemAtualizado);
            return em.merge(movimentacao);
        });
    }

    public Optional<Movimentacao> buscarPorIdComRelacionamentos(Long id) {
        try (EntityManager em = JpaUtil.getEntityManager()) {
            return em.createQuery(
                            "SELECT m FROM Movimentacao m " +
                                    "JOIN FETCH m.item i " +
                                    "LEFT JOIN FETCH m.responsavel r " +
                                    "WHERE m.id = :id",
                            Movimentacao.class)
                    .setParameter("id", id)
                    .getResultStream()
                    .findFirst();
        }
    }

    public void excluirPorItem(Long itemId) {
        executarEmTransacaoVoid(em ->
                em.createQuery("DELETE FROM Movimentacao m WHERE m.item.id = :id")
                        .setParameter("id", itemId)
                        .executeUpdate());
    }

    public List<Movimentacao> listarRecentes() {
        try (EntityManager em = JpaUtil.getEntityManager()) {
            return em.createQuery(
                            "SELECT m FROM Movimentacao m " +
                                    "JOIN FETCH m.item i " +
                                    "LEFT JOIN FETCH m.responsavel r " +
                                    "ORDER BY m.dataHora DESC, m.id DESC",
                            Movimentacao.class)
                    .getResultList();
        }
    }

    /**
     * Consulta JPQL 3: Lista equipamentos atualmente em uso com seu último empréstimo registrado.
     */
    public List<Movimentacao> listarEquipamentosEmUsoPorResponsavel() {
        try (EntityManager em = JpaUtil.getEntityManager()) {
            return em.createQuery(
                            "SELECT m FROM Movimentacao m " +
                                    "JOIN FETCH m.item i " +
                                    "LEFT JOIN FETCH m.responsavel r " +
                                    "WHERE TYPE(i) = EquipamentoTI " +
                                    "AND i.status = :emUso " +
                                    "AND m.tipo = :emprestimo " +
                                    "AND m.id = (" +
                                    "   SELECT MAX(m2.id) FROM Movimentacao m2 " +
                                    "   WHERE m2.item = i AND m2.tipo = :emprestimo" +
                                    ") " +
                                    "ORDER BY r.setor ASC, r.nome ASC, i.nome ASC",
                            Movimentacao.class)
                    .setParameter("emUso", StatusItem.EM_USO)
                    .setParameter("emprestimo", TipoMovimentacao.EMPRESTIMO)
                    .getResultList();
        }
    }

    /**
     * Consulta JPQL 4: Histórico de movimentações filtrado por período e tipo opcional.
     */
    public List<Movimentacao> listarPorPeriodoETipo(LocalDateTime inicio, LocalDateTime fim, TipoMovimentacao tipo) {
        try (EntityManager em = JpaUtil.getEntityManager()) {
            return em.createQuery(
                            "SELECT m FROM Movimentacao m " +
                                    "JOIN FETCH m.item i " +
                                    "LEFT JOIN FETCH m.responsavel r " +
                                    "WHERE m.dataHora BETWEEN :inicio AND :fim " +
                                    "AND (:tipo IS NULL OR m.tipo = :tipo) " +
                                    "ORDER BY m.dataHora DESC, m.id DESC",
                            Movimentacao.class)
                    .setParameter("inicio", inicio)
                    .setParameter("fim", fim)
                    .setParameter("tipo", tipo)
                    .getResultList();
        }
    }
}
