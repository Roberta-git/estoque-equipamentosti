package br.edu.unifan.estoqueti.util;

import br.edu.unifan.estoqueti.exception.ValidacaoException;
import br.edu.unifan.estoqueti.model.EquipamentoTI;
import br.edu.unifan.estoqueti.model.ItemEstoque;
import br.edu.unifan.estoqueti.model.Movimentacao;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;

/**
 * Gera Termo de Responsabilidade em texto formatado para movimentações vinculadas a colaborador/setor.
 */
public final class GeradorTermoResponsabilidade {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private GeradorTermoResponsabilidade() {
    }

    public static void gerarTermo(Movimentacao mov, Path destino) throws IOException {
        if (mov == null) {
            throw new ValidacaoException("Selecione uma movimentação para gerar o termo.");
        }
        if (mov.getResponsavel() == null) {
            throw new ValidacaoException("A movimentação selecionada não possui responsável/setor vinculado.");
        }
        if (destino.getParent() != null) {
            Files.createDirectories(destino.getParent());
        }

        ItemEstoque item = mov.getItem();
        try (BufferedWriter writer = Files.newBufferedWriter(destino, StandardCharsets.UTF_8)) {
            writer.write("================================================================================");
            writer.newLine();
            writer.write("         VB ALIMENTOS - TERMO DE RESPONSABILIDADE DE ATIVO DE TI");
            writer.newLine();
            writer.write("================================================================================");
            writer.newLine();
            writer.write("Registro Nº: #" + mov.getId() + "   |   Operação: " + mov.getTipo().getDescricao());
            writer.newLine();
            writer.write("Data / Hora: " + mov.getDataHora().format(FMT));
            writer.newLine();
            writer.newLine();

            writer.write("1. DADOS DO RESPONSÁVEL / SETOR");
            writer.newLine();
            writer.write("   Nome:    " + mov.getResponsavel().getNome());
            writer.newLine();
            writer.write("   Setor:   " + mov.getResponsavel().getSetor());
            writer.newLine();
            writer.write("   Contato: " + (mov.getResponsavel().getContato() != null ? mov.getResponsavel().getContato() : "-"));
            writer.newLine();
            writer.newLine();

            writer.write("2. DADOS DO ITEM DE TI");
            writer.newLine();
            writer.write("   Item:       " + item.getNome() + " (" + item.getTipoLabel() + ")");
            writer.newLine();
            writer.write("   Código:     " + item.obterCodigoRastreio());
            writer.newLine();
            if (item instanceof EquipamentoTI eq) {
                writer.write("   Nº Série:   " + eq.getNumeroSerie());
                writer.newLine();
            }
            writer.write("   Quantidade: " + mov.getQuantidade());
            writer.newLine();
            writer.write("   Observação: " + (mov.getObservacao() != null ? mov.getObservacao() : "-"));
            writer.newLine();
            writer.newLine();

            writer.write("3. DECLARAÇÃO");
            writer.newLine();
            writer.write("Declaro ter recebido/entregue o ativo de TI acima descrito nas condições");
            writer.newLine();
            writer.write("informadas, comprometendo-me pelo uso corporativo adequado e devolução à TI.");
            writer.newLine();
            writer.newLine();
            writer.newLine();
            writer.write("_________________________________________      _________________________________________");
            writer.newLine();
            writer.write("       Assinatura do Responsável                      Setor de TI - VB Alimentos");
            writer.newLine();
        }
    }
}
