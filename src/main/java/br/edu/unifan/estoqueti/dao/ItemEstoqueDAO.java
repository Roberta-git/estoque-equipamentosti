package br.edu.unifan.estoqueti.dao;

import br.edu.unifan.estoqueti.model.EquipamentoTI;
import br.edu.unifan.estoqueti.model.ItemEstoque;
import br.edu.unifan.estoqueti.model.LicencaSoftware;
import br.edu.unifan.estoqueti.model.PerifericoConsumivel;
import br.edu.unifan.estoqueti.model.dto.ResumoCategoriaDTO;
import br.edu.unifan.estoqueti.model.enums.StatusItem;
import br.edu.unifan.estoqueti.util.JpaUtil;
import jakarta.persistence.EntityManager;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * DAO para itens do estoque de TI, incluindo consultas JPQL de alerta e consolidação.
 */
public class ItemEstoqueDAO extends GenericDAO<ItemEstoque, Long> {

    public ItemEstoqueDAO() {
        super(ItemEstoque.class);
    }

    public List<ItemEstoque> listarTodosComRelacionamentos() {
        try (EntityManager em = JpaUtil.getEntityManager()) {
            return em.createQuery(
                            "SELECT DISTINCT i FROM ItemEstoque i " +
                                    "LEFT JOIN FETCH i.categoria " +
                                    "LEFT JOIN FETCH i.fornecedor " +
                                    "LEFT JOIN FETCH i.tags " +
                                    "ORDER BY i.nome", ItemEstoque.class)
                    .getResultList();
        }
    }

    public Optional<ItemEstoque> buscarPorIdComRelacionamentos(Long id) {
        try (EntityManager em = JpaUtil.getEntityManager()) {
            return em.createQuery(
                            "SELECT i FROM ItemEstoque i " +
                                    "LEFT JOIN FETCH i.categoria " +
                                    "LEFT JOIN FETCH i.fornecedor " +
                                    "LEFT JOIN FETCH i.tags " +
                                    "WHERE i.id = :id", ItemEstoque.class)
                    .setParameter("id", id)
                    .getResultStream()
                    .findFirst();
        }
    }

    public Optional<EquipamentoTI> buscarPorPatrimonio(String patrimonio) {
        try (EntityManager em = JpaUtil.getEntityManager()) {
            return em.createQuery(
                            "SELECT e FROM EquipamentoTI e WHERE LOWER(e.patrimonio) = LOWER(:pat)",
                            EquipamentoTI.class)
                    .setParameter("pat", patrimonio.trim())
                    .getResultStream()
                    .findFirst();
        }
    }

    public Optional<PerifericoConsumivel> buscarPorSku(String sku) {
        try (EntityManager em = JpaUtil.getEntityManager()) {
            return em.createQuery(
                            "SELECT p FROM PerifericoConsumivel p WHERE LOWER(p.codigoSku) = LOWER(:sku)",
                            PerifericoConsumivel.class)
                    .setParameter("sku", sku.trim())
                    .getResultStream()
                    .findFirst();
        }
    }

    public Optional<LicencaSoftware> buscarPorChaveLicenca(String chave) {
        try (EntityManager em = JpaUtil.getEntityManager()) {
            return em.createQuery(
                            "SELECT l FROM LicencaSoftware l WHERE LOWER(l.chaveLicenca) = LOWER(:chave)",
                            LicencaSoftware.class)
                    .setParameter("chave", chave.trim())
                    .getResultStream()
                    .findFirst();
        }
    }

    public boolean possuiMovimentacoes(Long itemId) {
        try (EntityManager em = JpaUtil.getEntityManager()) {
            Long count = em.createQuery(
                            "SELECT COUNT(m) FROM Movimentacao m WHERE m.item.id = :id", Long.class)
                    .setParameter("id", itemId)
                    .getSingleResult();
            return count > 0;
        }
    }

    /**
     * Consulta JPQL 1: Lista periféricos/consumíveis com saldo menor ou igual ao mínimo.
     */
    public List<PerifericoConsumivel> listarEstoqueCritico() {
        try (EntityManager em = JpaUtil.getEntityManager()) {
            return em.createQuery(
                            "SELECT p FROM PerifericoConsumivel p " +
                                    "JOIN FETCH p.categoria " +
                                    "LEFT JOIN FETCH p.fornecedor " +
                                    "WHERE p.quantidadeAtual <= p.estoqueMinimo " +
                                    "AND p.status <> :baixado " +
                                    "ORDER BY (p.quantidadeAtual - p.estoqueMinimo) ASC, p.nome ASC",
                            PerifericoConsumivel.class)
                    .setParameter("baixado", StatusItem.BAIXADO)
                    .getResultList();
        }
    }

    /**
     * Consulta JPQL 2: Resumo consolidado do inventário agrupado por categoria.
     */
    public List<ResumoCategoriaDTO> consultarResumoPorCategoria() {
        try (EntityManager em = JpaUtil.getEntityManager()) {
            return em.createQuery(
                            "SELECT new br.edu.unifan.estoqueti.model.dto.ResumoCategoriaDTO(" +
                                    "c.nome, " +
                                    "COUNT(i), " +
                                    "SUM(CASE WHEN i.status = :disponivel THEN 1L ELSE 0L END), " +
                                    "COALESCE(SUM(i.valorUnitario), 0)) " +
                                    "FROM ItemEstoque i " +
                                    "JOIN i.categoria c " +
                                    "GROUP BY c.nome " +
                                    "ORDER BY c.nome ASC",
                            ResumoCategoriaDTO.class)
                    .setParameter("disponivel", StatusItem.DISPONIVEL)
                    .getResultList();
        }
    }

    /**
     * Consulta JPQL 5: Lista equipamentos ativos com garantia vencida ou vencendo até a data limite.
     */
    public List<EquipamentoTI> listarGarantiasVencendo(LocalDate limite) {
        try (EntityManager em = JpaUtil.getEntityManager()) {
            return em.createQuery(
                            "SELECT e FROM EquipamentoTI e " +
                                    "JOIN FETCH e.categoria " +
                                    "LEFT JOIN FETCH e.fornecedor " +
                                    "WHERE e.fimGarantia IS NOT NULL " +
                                    "AND e.fimGarantia <= :limite " +
                                    "AND e.status <> :baixado " +
                                    "ORDER BY e.fimGarantia ASC, e.nome ASC",
                            EquipamentoTI.class)
                    .setParameter("limite", limite)
                    .setParameter("baixado", StatusItem.BAIXADO)
                    .getResultList();
        }
    }
}
