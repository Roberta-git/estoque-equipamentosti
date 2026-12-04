package br.edu.unifan.estoqueti.model.enums;

/**
 * Representa o ciclo de vida operacional de um item no estoque de TI.
 */
public enum StatusItem {
    DISPONIVEL("Disponível"),
    EM_USO("Em Uso"),
    MANUTENCAO("Em Manutenção"),
    BAIXADO("Baixado");

    private final String descricao;

    StatusItem(String descricao) {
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
