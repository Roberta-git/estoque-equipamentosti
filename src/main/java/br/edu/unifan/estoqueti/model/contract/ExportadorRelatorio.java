package br.edu.unifan.estoqueti.model.contract;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/**
 * Contrato polimórfico para exportação de relatórios em diferentes formatos de arquivo.
 */
public interface ExportadorRelatorio {

    String getExtensao();

    String getDescricaoFormato();

    void exportar(Path destino, String titulo, List<String> cabecalhos, List<List<String>> linhas) throws IOException;
}
