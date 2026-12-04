package br.edu.unifan.estoqueti.util;

import br.edu.unifan.estoqueti.model.contract.ExportadorRelatorio;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Exporta relatórios em texto tabular legível para impressão ou auditoria rápida.
 */
public class ExportadorTxt implements ExportadorRelatorio {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    @Override
    public String getExtensao() {
        return "*.txt";
    }

    @Override
    public String getDescricaoFormato() {
        return "Texto Formatado (*.txt)";
    }

    @Override
    public void exportar(Path destino, String titulo, List<String> cabecalhos, List<List<String>> linhas) throws IOException {
        if (destino.getParent() != null) {
            Files.createDirectories(destino.getParent());
        }
        int[] larguras = calcularLarguras(cabecalhos, linhas);

        try (BufferedWriter writer = Files.newBufferedWriter(destino, StandardCharsets.UTF_8)) {
            writer.write("ESTOQUETI — VB ALIMENTOS");
            writer.newLine();
            writer.write("Relatório: " + titulo);
            writer.newLine();
            writer.write("Gerado em: " + LocalDateTime.now().format(FMT));
            writer.newLine();
            writer.write("-".repeat(80));
            writer.newLine();
            writer.write(formatarLinha(cabecalhos, larguras));
            writer.newLine();
            writer.write("-".repeat(80));
            writer.newLine();
            for (List<String> linha : linhas) {
                writer.write(formatarLinha(linha, larguras));
                writer.newLine();
            }
        }
    }

    private int[] calcularLarguras(List<String> cabecalhos, List<List<String>> linhas) {
        int[] larguras = new int[cabecalhos.size()];
        for (int i = 0; i < cabecalhos.size(); i++) {
            larguras[i] = cabecalhos.get(i).length();
        }
        for (List<String> linha : linhas) {
            for (int i = 0; i < Math.min(linha.size(), larguras.length); i++) {
                String val = linha.get(i) != null ? linha.get(i) : "";
                larguras[i] = Math.max(larguras[i], val.length());
            }
        }
        return larguras;
    }

    private String formatarLinha(List<String> colunas, int[] larguras) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < larguras.length; i++) {
            String val = i < colunas.size() && colunas.get(i) != null ? colunas.get(i) : "";
            sb.append(String.format("%-" + (larguras[i] + 2) + "s", val));
        }
        return sb.toString().stripTrailing();
    }
}
