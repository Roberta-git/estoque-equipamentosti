package br.edu.unifan.estoqueti.model.dto;

import java.math.BigDecimal;

/**
 * Projeção JPQL agregada com totais e valor de estoque por categoria.
 */
public record ResumoCategoriaDTO(
        String categoria,
        long totalItens,
        long totalDisponiveis,
        BigDecimal valorTotal
) {
}
