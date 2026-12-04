package br.edu.unifan.estoqueti.dao;

import br.edu.unifan.estoqueti.model.Categoria;
import br.edu.unifan.estoqueti.util.JpaUtil;
import jakarta.persistence.EntityManager;

import java.util.List;
import java.util.Optional;

/**
 * DAO para gerenciamento de categorias do estoque de TI.
 */
public class CategoriaDAO extends GenericDAO<Categoria, Long> {

    public CategoriaDAO() {
        super(Categoria.class);
    }

    @Override
    public List<Categoria> listarTodos() {
        try (EntityManager em = JpaUtil.getEntityManager()) {
            return em.createQuery("SELECT c FROM Categoria c ORDER BY c.nome", Categoria.class)
                    .getResultList();
        }
    }

    public Optional<Categoria> buscarPorNome(String nome) {
        try (EntityManager em = JpaUtil.getEntityManager()) {
            return em.createQuery("SELECT c FROM Categoria c WHERE LOWER(c.nome) = LOWER(:nome)", Categoria.class)
                    .setParameter("nome", nome.trim())
                    .getResultStream()
                    .findFirst();
        }
    }

    public boolean possuiItensVinculados(Long categoriaId) {
        try (EntityManager em = JpaUtil.getEntityManager()) {
            Long total = em.createQuery(
                            "SELECT COUNT(i) FROM ItemEstoque i WHERE i.categoria.id = :id", Long.class)
                    .setParameter("id", categoriaId)
                    .getSingleResult();
            return total > 0;
        }
    }
}
