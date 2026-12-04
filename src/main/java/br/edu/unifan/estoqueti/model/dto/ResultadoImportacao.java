package br.edu.unifan.estoqueti.model.dto;

import java.util.List;

/**
 * Resumo da importação em lote de arquivos Excel (.xlsx/.xls/.xlsm), CSV ou TXT.
 */
public record ResultadoImportacao(
        int itensCadastrados,
        int itensAtualizados,
        int movimentacoesCriadas,
        List<String> avisos
) {
}
