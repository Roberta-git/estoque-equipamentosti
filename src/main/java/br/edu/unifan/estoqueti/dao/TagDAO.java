package br.edu.unifan.estoqueti.dao;

import br.edu.unifan.estoqueti.model.ItemEstoque;
import br.edu.unifan.estoqueti.model.Tag;
import br.edu.unifan.estoqueti.util.JpaUtil;
import jakarta.persistence.EntityManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * DAO para gerenciamento de etiquetas (Tags N:N).
 */
public class TagDAO extends GenericDAO<Tag, Long> {

    public TagDAO() {
        super(Tag.class);
    }

    @Override
    public List<Tag> listarTodos() {
        try (EntityManager em = JpaUtil.getEntityManager()) {
            return em.createQuery("SELECT t FROM Tag t ORDER BY t.nome", Tag.class)
                    .getResultList();
        }
    }

    public Optional<Tag> buscarPorNome(String nome) {
        try (EntityManager em = JpaUtil.getEntityManager()) {
            return em.createQuery("SELECT t FROM Tag t WHERE LOWER(t.nome) = LOWER(:nome)", Tag.class)
                    .setParameter("nome", nome.trim())
                    .getResultStream()
                    .findFirst();
        }
    }

    public void excluirDesvinculando(Long tagId) {
        executarEmTransacaoVoid(em -> {
            Tag tag = em.createQuery(
                            "SELECT t FROM Tag t LEFT JOIN FETCH t.itens WHERE t.id = :id", Tag.class)
                    .setParameter("id", tagId)
                    .getResultStream()
                    .findFirst()
                    .orElse(null);
            if (tag != null) {
                for (ItemEstoque item : new ArrayList<>(tag.getItens())) {
                    item.getTags().remove(tag);
                }
                tag.getItens().clear();
                em.remove(tag);
            }
        });
    }
}
