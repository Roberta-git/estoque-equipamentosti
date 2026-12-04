package br.edu.unifan.estoqueti.model;

import br.edu.unifan.estoqueti.exception.EstoqueInsuficienteException;
import br.edu.unifan.estoqueti.exception.RegraNegocioException;
import br.edu.unifan.estoqueti.model.enums.StatusItem;
import br.edu.unifan.estoqueti.model.enums.TipoMovimentacao;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;

/**
 * Representa periféricos e consumíveis controlados por saldo e estoque mínimo.
 */
@Entity
@Table(name = "periferico_consumivel")
@PrimaryKeyJoinColumn(name = "item_id")
public class PerifericoConsumivel extends ItemEstoque {

    @Column(name = "codigo_sku", nullable = false, unique = true, length = 40)
    private String codigoSku;

    @Column(name = "quantidade_atual", nullable = false)
    private int quantidadeAtual;

    @Column(name = "estoque_minimo", nullable = false)
    private int estoqueMinimo;

    @Column(name = "unidade_medida", nullable = false, length = 15)
    private String unidadeMedida = "UN";

    @Override
    public String getTipoLabel() {
        return "Periférico / Consumível";
    }

    @Override
    public int getQuantidadeDisponivel() {
        return quantidadeAtual;
    }

    @Override
    public boolean isEstoqueCritico() {
        return getStatus() != StatusItem.BAIXADO && quantidadeAtual <= estoqueMinimo;
    }

    @Override
    public void aplicarMovimentacao(TipoMovimentacao tipo, int quantidade) {
        if (quantidade <= 0) {
            throw new RegraNegocioException("A quantidade movimentada deve ser maior que zero.");
        }
        if (getStatus() == StatusItem.BAIXADO && tipo != TipoMovimentacao.ENTRADA) {
            throw new RegraNegocioException("Item baixado só aceita movimentação de Entrada para reativação.");
        }

        switch (tipo) {
            case ENTRADA, DEVOLUCAO, RETORNO_MANUTENCAO -> {
                quantidadeAtual += quantidade;
                setStatus(StatusItem.DISPONIVEL);
            }
            case SAIDA, EMPRESTIMO, ENVIO_MANUTENCAO -> {
                if (quantidade > quantidadeAtual) {
                    throw new EstoqueInsuficienteException(
                            String.format("Saldo insuficiente para '%s'. Disponível: %d %s, solicitado: %d %s.",
                                    getNome(), quantidadeAtual, unidadeMedida, quantidade, unidadeMedida));
                }
                quantidadeAtual -= quantidade;
                setStatus(quantidadeAtual > 0 ? StatusItem.DISPONIVEL : StatusItem.EM_USO);
            }
        }
    }

    @Override
    public String obterCodigoRastreio() {
        return codigoSku != null ? codigoSku : "S/SKU";
    }

    @Override
    public String obterResumoAuditoria() {
        return String.format("%s | SKU: %s | Saldo: %d %s (Mín: %d)",
                getNome(), codigoSku, quantidadeAtual, unidadeMedida, estoqueMinimo);
    }

    public String getCodigoSku() {
        return codigoSku;
    }

    public void setCodigoSku(String codigoSku) {
        this.codigoSku = codigoSku;
    }

    public int getQuantidadeAtual() {
        return quantidadeAtual;
    }

    public void setQuantidadeAtual(int quantidadeAtual) {
        this.quantidadeAtual = quantidadeAtual;
    }

    public int getEstoqueMinimo() {
        return estoqueMinimo;
    }

    public void setEstoqueMinimo(int estoqueMinimo) {
        this.estoqueMinimo = estoqueMinimo;
    }

    public String getUnidadeMedida() {
        return unidadeMedida;
    }

    public void setUnidadeMedida(String unidadeMedida) {
        this.unidadeMedida = unidadeMedida;
    }
}
