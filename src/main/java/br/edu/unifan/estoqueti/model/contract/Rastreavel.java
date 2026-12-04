package br.edu.unifan.estoqueti.model.contract;

/**
 * Contrato polimórfico para itens auditáveis e identificáveis no inventário.
 */
public interface Rastreavel {

    /**
     * Retorna o identificador único de rastreio (patrimônio ou SKU).
     */
    String obterCodigoRastreio();

    /**
     * Retorna um resumo técnico padronizado para auditoria e relatórios.
     */
    String obterResumoAuditoria();
}
