package br.edu.unifan.estoqueti.model.enums;

/**
 * Define os tipos de movimentação registrados no estoque de TI.
 */
public enum TipoMovimentacao {
    ENTRADA("Entrada"),
    SAIDA("Saída / Baixa"),
    EMPRESTIMO("Empréstimo / Alocação"),
    DEVOLUCAO("Devolução"),
    ENVIO_MANUTENCAO("Envio para Manutenção"),
    RETORNO_MANUTENCAO("Retorno de Manutenção");

    private final String descricao;

    TipoMovimentacao(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }

    @Override
    public String toString() {
        return descricao;
    }
}
