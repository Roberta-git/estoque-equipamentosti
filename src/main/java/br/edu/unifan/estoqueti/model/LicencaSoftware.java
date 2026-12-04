package br.edu.unifan.estoqueti.model;

import br.edu.unifan.estoqueti.exception.EstoqueInsuficienteException;
import br.edu.unifan.estoqueti.exception.RegraNegocioException;
import br.edu.unifan.estoqueti.model.enums.StatusItem;
import br.edu.unifan.estoqueti.model.enums.TipoMovimentacao;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;

import java.time.LocalDate;

/**
 * Representa licenças de software corporativas controladas por assentos e data de expiração.
 */
@Entity
@Table(name = "licenca_software")
@PrimaryKeyJoinColumn(name = "item_id")
public class LicencaSoftware extends ItemEstoque {

    @Column(name = "chave_licenca", nullable = false, unique = true, length = 100)
    private String chaveLicenca;

    @Column(length = 80)
    private String fabricante;

    @Column(name = "total_assentos", nullable = false)
    private int totalAssentos = 1;

    @Column(name = "assentos_em_uso", nullable = false)
    private int assentosEmUso = 0;

    @Column(name = "data_expiracao")
    private LocalDate dataExpiracao;

    @Override
    public String getTipoLabel() {
        return "Licença de Software";
    }

    @Override
    public int getQuantidadeDisponivel() {
        return Math.max(0, totalAssentos - assentosEmUso);
    }

    @Override
    public boolean isEstoqueCritico() {
        if (getStatus() == StatusItem.BAIXADO) {
            return false;
        }
        boolean semAssentos = getQuantidadeDisponivel() == 0;
        boolean expirandoEm30Dias = dataExpiracao != null && !dataExpiracao.isAfter(LocalDate.now().plusDays(30));
        return semAssentos || expirandoEm30Dias;
    }

    @Override
    public void aplicarMovimentacao(TipoMovimentacao tipo, int quantidade) {
        if (quantidade <= 0) {
            throw new RegraNegocioException("A quantidade de assentos deve ser maior que zero.");
        }
        if (tipo == TipoMovimentacao.ENVIO_MANUTENCAO || tipo == TipoMovimentacao.RETORNO_MANUTENCAO) {
            throw new RegraNegocioException("Licenças de software não possuem fluxo de manutenção física.");
        }
        if (getStatus() == StatusItem.BAIXADO && tipo != TipoMovimentacao.ENTRADA) {
            throw new RegraNegocioException("Licença baixada só aceita movimentação de Entrada para reativação.");
        }

        switch (tipo) {
            case EMPRESTIMO, SAIDA -> {
                int disponiveis = getQuantidadeDisponivel();
                if (quantidade > disponiveis) {
                    throw new EstoqueInsuficienteException(
                            String.format("Assentos insuficientes para '%s'. Disponíveis: %d, solicitados: %d.",
                                    getNome(), disponiveis, quantidade));
                }
                assentosEmUso += quantidade;
                setStatus(getQuantidadeDisponivel() == 0 ? StatusItem.EM_USO : StatusItem.DISPONIVEL);
            }
            case DEVOLUCAO -> {
                if (quantidade > assentosEmUso) {
                    throw new RegraNegocioException(
                            "Quantidade de devolução (" + quantidade + ") excede assentos em uso (" + assentosEmUso + ").");
                }
                assentosEmUso -= quantidade;
                setStatus(StatusItem.DISPONIVEL);
            }
            case ENTRADA -> {
                totalAssentos += quantidade;
                setStatus(StatusItem.DISPONIVEL);
            }
        }
    }

    @Override
    public String obterCodigoRastreio() {
        return chaveLicenca != null ? chaveLicenca : "S/CHAVE";
    }

    @Override
    public String obterResumoAuditoria() {
        return String.format("%s | Chave: %s | Disponíveis: %d/%d",
                getNome(), chaveLicenca, getQuantidadeDisponivel(), totalAssentos);
    }

    public String getChaveLicenca() {
        return chaveLicenca;
    }

    public void setChaveLicenca(String chaveLicenca) {
        this.chaveLicenca = chaveLicenca;
    }

    public String getFabricante() {
        return fabricante;
    }

    public void setFabricante(String fabricante) {
        this.fabricante = fabricante;
    }

    public int getTotalAssentos() {
        return totalAssentos;
    }

    public void setTotalAssentos(int totalAssentos) {
        this.totalAssentos = totalAssentos;
    }

    public int getAssentosEmUso() {
        return assentosEmUso;
    }

    public void setAssentosEmUso(int assentosEmUso) {
        this.assentosEmUso = assentosEmUso;
    }

    public LocalDate getDataExpiracao() {
        return dataExpiracao;
    }

    public void setDataExpiracao(LocalDate dataExpiracao) {
        this.dataExpiracao = dataExpiracao;
    }
}
