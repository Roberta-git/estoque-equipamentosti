package br.edu.unifan.estoqueti.service;

import br.edu.unifan.estoqueti.dao.CategoriaDAO;
import br.edu.unifan.estoqueti.dao.FornecedorDAO;
import br.edu.unifan.estoqueti.dao.ResponsavelDAO;
import br.edu.unifan.estoqueti.dao.TagDAO;
import br.edu.unifan.estoqueti.exception.RegraNegocioException;
import br.edu.unifan.estoqueti.exception.ValidacaoException;
import br.edu.unifan.estoqueti.model.Categoria;
import br.edu.unifan.estoqueti.model.Fornecedor;
import br.edu.unifan.estoqueti.model.Responsavel;
import br.edu.unifan.estoqueti.model.Tag;

import java.util.List;
import java.util.Optional;

/**
 * Regras de validação e CRUD para cadastros auxiliares (Categoria, Fornecedor, Responsável e Tag).
 */
public class CadastroAuxiliarService {

    private final CategoriaDAO categoriaDAO = new CategoriaDAO();
    private final FornecedorDAO fornecedorDAO = new FornecedorDAO();
    private final ResponsavelDAO responsavelDAO = new ResponsavelDAO();
    private final TagDAO tagDAO = new TagDAO();

    // --- Categorias ---

    public List<Categoria> listarCategorias() {
        return categoriaDAO.listarTodos();
    }

    public Categoria salvarCategoria(Categoria categoria) {
        if (categoria == null || isBlank(categoria.getNome())) {
            throw new ValidacaoException("O nome da categoria é obrigatório.");
        }
        String nomeLimpo = categoria.getNome().trim();
        Optional<Categoria> existente = categoriaDAO.buscarPorNome(nomeLimpo);
        if (existente.isPresent() && !existente.get().getId().equals(categoria.getId())) {
            throw new RegraNegocioException("Já existe uma categoria com o nome '" + nomeLimpo + "'.");
        }
        categoria.setNome(nomeLimpo);
        categoria.setDescricao(trimOrNull(categoria.getDescricao()));
        return categoria.getId() == null ? categoriaDAO.salvar(categoria) : categoriaDAO.atualizar(categoria);
    }

    public void excluirCategoria(Long id) {
        if (categoriaDAO.possuiItensVinculados(id)) {
            throw new RegraNegocioException("Não é possível excluir a categoria porque há itens vinculados a ela.");
        }
        categoriaDAO.excluir(id);
    }

    // --- Fornecedores ---

    public List<Fornecedor> listarFornecedores() {
        return fornecedorDAO.listarTodos();
    }

    public Fornecedor salvarFornecedor(Fornecedor fornecedor) {
        if (fornecedor == null || isBlank(fornecedor.getNome())) {
            throw new ValidacaoException("O nome do fornecedor é obrigatório.");
        }
        fornecedor.setNome(fornecedor.getNome().trim());
        fornecedor.setCnpj(trimOrNull(fornecedor.getCnpj()));
        fornecedor.setContato(trimOrNull(fornecedor.getContato()));
        return fornecedor.getId() == null ? fornecedorDAO.salvar(fornecedor) : fornecedorDAO.atualizar(fornecedor);
    }

    public void excluirFornecedor(Long id) {
        if (fornecedorDAO.possuiItensVinculados(id)) {
            throw new RegraNegocioException("Não é possível excluir o fornecedor porque há itens vinculados a ele.");
        }
        fornecedorDAO.excluir(id);
    }

    // --- Responsáveis / Setores ---

    public List<Responsavel> listarResponsaveis() {
        return responsavelDAO.listarTodos();
    }

    public Responsavel salvarResponsavel(Responsavel responsavel) {
        if (responsavel == null || isBlank(responsavel.getNome())) {
            throw new ValidacaoException("O nome do responsável é obrigatório.");
        }
        if (isBlank(responsavel.getSetor())) {
            throw new ValidacaoException("O setor do responsável é obrigatório.");
        }
        responsavel.setNome(responsavel.getNome().trim());
        responsavel.setSetor(responsavel.getSetor().trim());
        responsavel.setContato(trimOrNull(responsavel.getContato()));
        return responsavel.getId() == null ? responsavelDAO.salvar(responsavel) : responsavelDAO.atualizar(responsavel);
    }

    public void excluirResponsavel(Long id) {
        if (responsavelDAO.possuiMovimentacoesVinculadas(id)) {
            throw new RegraNegocioException("Não é possível excluir o responsável pois existem movimentações registradas.");
        }
        responsavelDAO.excluir(id);
    }

    // --- Tags (N:N) ---

    public List<Tag> listarTags() {
        return tagDAO.listarTodos();
    }

    public Tag salvarTag(Tag tag) {
        if (tag == null || isBlank(tag.getNome())) {
            throw new ValidacaoException("O nome da tag é obrigatório.");
        }
        String nomeLimpo = tag.getNome().trim();
        Optional<Tag> existente = tagDAO.buscarPorNome(nomeLimpo);
        if (existente.isPresent() && !existente.get().getId().equals(tag.getId())) {
            throw new RegraNegocioException("Já existe uma tag com o nome '" + nomeLimpo + "'.");
        }
        tag.setNome(nomeLimpo);
        return tag.getId() == null ? tagDAO.salvar(tag) : tagDAO.atualizar(tag);
    }

    public void excluirTag(Long id) {
        tagDAO.excluirDesvinculando(id);
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private String trimOrNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
