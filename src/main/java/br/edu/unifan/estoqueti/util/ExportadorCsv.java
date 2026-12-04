package br.edu.unifan.estoqueti.util;

import br.edu.unifan.estoqueti.model.contract.ExportadorRelatorio;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Exporta relatórios em CSV (UTF-8 com BOM e separador ';') compatível com Excel.
 */
public class ExportadorCsv implements ExportadorRelatorio {

    @Override
    public String getExtensao() {
        return "*.csv";
    }

    @Override
    public String getDescricaoFormato() {
        return "Planilha CSV (*.csv)";
    }

    @Override
    public void exportar(Path destino, String titulo, List<String> cabecalhos, List<List<String>> linhas) throws IOException {
        if (destino.getParent() != null) {
            Files.createDirectories(destino.getParent());
        }
        try (BufferedWriter writer = Files.newBufferedWriter(destino, StandardCharsets.UTF_8)) {
            writer.write('\uFEFF');
            writer.write(escaparLinha(cabecalhos));
            writer.newLine();
            for (List<String> linha : linhas) {
                writer.write(escaparLinha(linha));
                writer.newLine();
            }
        }
    }

    private String escaparLinha(List<String> colunas) {
        return colunas.stream()
                .map(this::escaparCelula)
                .collect(Collectors.joining(";"));
    }

    private String escaparCelula(String valor) {
        String limpo = valor == null ? "" : valor.replace("\r", " ").replace("\n", " ");
        if (limpo.contains(";") || limpo.contains("\"")) {
            return "\"" + limpo.replace("\"", "\"\"") + "\"";
        }
        return limpo;
    }
}
