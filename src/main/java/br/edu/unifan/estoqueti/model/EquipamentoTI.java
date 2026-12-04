package br.edu.unifan.estoqueti.model;

import br.edu.unifan.estoqueti.exception.RegraNegocioException;
import br.edu.unifan.estoqueti.model.enums.StatusItem;
import br.edu.unifan.estoqueti.model.enums.TipoMovimentacao;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;

import java.time.LocalDate;

/**
 * Representa ativo de hardware individual rastreado por patrimônio e número de série.
 */
@Entity
@Table(name = "equipamento_ti", indexes = {
        @Index(name = "idx_equip_garantia", columnList = "fim_garantia")
})
@PrimaryKeyJoinColumn(name = "item_id")
public class EquipamentoTI extends ItemEstoque {

    @Column(nullable = false, unique = true, length = 40)
    private String patrimonio;

    @Column(name = "numero_serie", nullable = false, length = 80)
    private String numeroSerie;

    @Column(length = 60)
    private String marca;

    @Column(length = 80)
    private String modelo;

    @Column(name = "fim_garantia")
    private LocalDate fimGarantia;

    @Override
    public String getTipoLabel() {
        return "Equipamento TI";
    }

    @Override
    public int getQuantidadeDisponivel() {
        return getStatus() == StatusItem.DISPONIVEL ? 1 : 0;
    }

    @Override
    public boolean isEstoqueCritico() {
        return false;
    }

    @Override
    public void aplicarMovimentacao(TipoMovimentacao tipo, int quantidade) {
        if (quantidade != 1) {
            throw new RegraNegocioException("Equipamentos patrimoniados devem ser movimentados exatamente com quantidade 1.");
        }
        StatusItem atual = getStatus();
        switch (tipo) {
            case EMPRESTIMO -> {
                if (atual != StatusItem.DISPONIVEL) {
                    throw new RegraNegocioException("Equipamento precisa estar Disponível para empréstimo/alocação.");
                }
                setStatus(StatusItem.EM_USO);
            }
            case DEVOLUCAO -> {
                if (atual != StatusItem.EM_USO) {
                    throw new RegraNegocioException("Equipamento não está Em Uso para registrar devolução.");
                }
                setStatus(StatusItem.DISPONIVEL);
            }
            case ENVIO_MANUTENCAO -> {
                if (atual == StatusItem.BAIXADO || atual == StatusItem.MANUTENCAO) {
                    throw new RegraNegocioException("Equipamento já está em manutenção ou baixado.");
                }
                setStatus(StatusItem.MANUTENCAO);
            }
            case RETORNO_MANUTENCAO -> {
                if (atual != StatusItem.MANUTENCAO) {
                    throw new RegraNegocioException("Equipamento não está Em Manutenção para registrar retorno.");
                }
                setStatus(StatusItem.DISPONIVEL);
            }
            case SAIDA -> {
                if (atual == StatusItem.BAIXADO) {
                    throw new RegraNegocioException("Equipamento já possui baixa definitiva.");
                }
                setStatus(StatusItem.BAIXADO);
            }
            case ENTRADA -> setStatus(StatusItem.DISPONIVEL);
        }
    }

    @Override
    public String obterCodigoRastreio() {
        return patrimonio != null ? patrimonio : "S/PAT";
    }

    @Override
    public String obterResumoAuditoria() {
        return String.format("%s | Pat: %s | Série: %s | Status: %s",
                getNome(), patrimonio, numeroSerie, getStatus().getDescricao());
    }

    public String getPatrimonio() {
        return patrimonio;
    }

    public void setPatrimonio(String patrimonio) {
        this.patrimonio = patrimonio;
    }

    public String getNumeroSerie() {
        return numeroSerie;
    }

    public void setNumeroSerie(String numeroSerie) {
        this.numeroSerie = numeroSerie;
    }

    public String getMarca() {
        return marca;
    }

    public void setMarca(String marca) {
        this.marca = marca;
    }

    public String getModelo() {
        return modelo;
    }

    public void setModelo(String modelo) {
        this.modelo = modelo;
    }

    public LocalDate getFimGarantia() {
        return fimGarantia;
    }

    public void setFimGarantia(LocalDate fimGarantia) {
        this.fimGarantia = fimGarantia;
    }
}
