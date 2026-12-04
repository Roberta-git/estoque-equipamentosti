package br.edu.unifan.estoqueti.service;

import br.edu.unifan.estoqueti.dao.ItemEstoqueDAO;
import br.edu.unifan.estoqueti.dao.MovimentacaoDAO;
import br.edu.unifan.estoqueti.exception.EntidadeNaoEncontradaException;
import br.edu.unifan.estoqueti.exception.ValidacaoException;
import br.edu.unifan.estoqueti.model.EquipamentoTI;
import br.edu.unifan.estoqueti.model.ItemEstoque;
import br.edu.unifan.estoqueti.model.Movimentacao;
import br.edu.unifan.estoqueti.model.PerifericoConsumivel;
import br.edu.unifan.estoqueti.model.Responsavel;
import br.edu.unifan.estoqueti.model.enums.StatusItem;
import br.edu.unifan.estoqueti.model.enums.TipoMovimentacao;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Orquestra entradas, saídas, empréstimos, devoluções, manutenções, edição e cópia de movimentações.
 */
public class MovimentacaoService {

    private final MovimentacaoDAO movimentacaoDAO = new MovimentacaoDAO();
    private final ItemEstoqueDAO itemDAO = new ItemEstoqueDAO();

    public List<Movimentacao> listarRecentes() {
        return movimentacaoDAO.listarRecentes();
    }

    public Movimentacao registrar(Long itemId, TipoMovimentacao tipo, int quantidade,
                                  Responsavel responsavel, String observacao) {
        validarCamposBasicos(itemId, tipo, quantidade, responsavel);

        ItemEstoque item = itemDAO.buscarPorIdComRelacionamentos(itemId)
                .orElseThrow(() -> new EntidadeNaoEncontradaException("Item não encontrado (ID " + itemId + ")."));

        item.aplicarMovimentacao(tipo, quantidade);

        Movimentacao mov = new Movimentacao();
        mov.setItem(item);
        mov.setTipo(tipo);
        mov.setQuantidade(quantidade);
        mov.setResponsavel(responsavel);
        mov.setDataHora(LocalDateTime.now());
        mov.setObservacao(limparObs(observacao));

        return movimentacaoDAO.registrarAtomico(mov, item);
    }

    public Movimentacao atualizar(Long id, TipoMovimentacao tipo, int quantidade,
                                  Responsavel responsavel, String observacao) {
        if (id == null) {
            throw new ValidacaoException("Movimentação inválida para edição.");
        }
        Movimentacao mov = movimentacaoDAO.buscarPorIdComRelacionamentos(id)
                .orElseThrow(() -> new EntidadeNaoEncontradaException("Movimentação não encontrada (ID " + id + ")."));

        validarCamposBasicos(mov.getItem().getId(), tipo, quantidade, responsavel);

        ItemEstoque item = itemDAO.buscarPorIdComRelacionamentos(mov.getItem().getId())
                .orElseThrow(() -> new EntidadeNaoEncontradaException("Item vinculado não encontrado."));

        sincronizarStatusItemNaEdicao(item, tipo);

        mov.setTipo(tipo);
        mov.setQuantidade(quantidade);
        mov.setResponsavel(responsavel);
        mov.setObservacao(limparObs(observacao));

        return movimentacaoDAO.atualizarAtomico(mov, item);
    }

    public Movimentacao duplicar(Long id) {
        Movimentacao origem = movimentacaoDAO.buscarPorIdComRelacionamentos(id)
                .orElseThrow(() -> new EntidadeNaoEncontradaException("Movimentação não encontrada (ID " + id + ")."));

        ItemEstoque item = itemDAO.buscarPorIdComRelacionamentos(origem.getItem().getId())
                .orElseThrow(() -> new EntidadeNaoEncontradaException("Item vinculado não encontrado."));

        String obsBase = origem.getObservacao() != null ? origem.getObservacao() : "";
        String obsCopia = obsBase.startsWith("Cópia:") ? obsBase : ("Cópia: " + obsBase).trim();

        if (item instanceof PerifericoConsumivel) {
            item.aplicarMovimentacao(origem.getTipo(), origem.getQuantidade());
        }

        Movimentacao copia = new Movimentacao();
        copia.setItem(item);
        copia.setTipo(origem.getTipo());
        copia.setQuantidade(origem.getQuantidade());
        copia.setResponsavel(origem.getResponsavel());
        copia.setDataHora(LocalDateTime.now());
        copia.setObservacao(obsCopia);

        return movimentacaoDAO.registrarAtomico(copia, item);
    }

    public void excluir(Long id) {
        if (id == null) return;
        movimentacaoDAO.excluir(id);
    }

    private void sincronizarStatusItemNaEdicao(ItemEstoque item, TipoMovimentacao novoTipo) {
        if (item instanceof EquipamentoTI) {
            switch (novoTipo) {
                case ENVIO_MANUTENCAO -> item.setStatus(StatusItem.MANUTENCAO);
                case EMPRESTIMO -> item.setStatus(StatusItem.EM_USO);
                case DEVOLUCAO, RETORNO_MANUTENCAO, ENTRADA -> item.setStatus(StatusItem.DISPONIVEL);
                case SAIDA -> item.setStatus(StatusItem.BAIXADO);
            }
        }
    }

    private void validarCamposBasicos(Long itemId, TipoMovimentacao tipo, int quantidade, Responsavel responsavel) {
        if (itemId == null) {
            throw new ValidacaoException("Selecione um item do estoque.");
        }
        if (tipo == null) {
            throw new ValidacaoException("Selecione o tipo de movimentação.");
        }
        if (quantidade <= 0) {
            throw new ValidacaoException("A quantidade deve ser maior que zero.");
        }
        if ((tipo == TipoMovimentacao.EMPRESTIMO || tipo == TipoMovimentacao.DEVOLUCAO) && responsavel == null) {
            throw new ValidacaoException("Informe o responsável/setor para empréstimos e devoluções.");
        }
    }

    private String limparObs(String observacao) {
        return observacao != null && !observacao.isBlank() ? observacao.trim() : null;
    }
}
