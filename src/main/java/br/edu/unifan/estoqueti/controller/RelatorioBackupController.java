package br.edu.unifan.estoqueti.controller;

import br.edu.unifan.estoqueti.exception.RegraNegocioException;
import br.edu.unifan.estoqueti.model.EquipamentoTI;
import br.edu.unifan.estoqueti.model.Movimentacao;
import br.edu.unifan.estoqueti.model.PerifericoConsumivel;
import br.edu.unifan.estoqueti.model.contract.ExportadorRelatorio;
import br.edu.unifan.estoqueti.model.dto.ResumoCategoriaDTO;
import br.edu.unifan.estoqueti.model.enums.TipoMovimentacao;
import br.edu.unifan.estoqueti.service.BackupService;
import br.edu.unifan.estoqueti.service.RelatorioService;
import br.edu.unifan.estoqueti.util.AlertUtil;
import br.edu.unifan.estoqueti.util.ExportadorCsv;
import br.edu.unifan.estoqueti.util.ExportadorTxt;
import br.edu.unifan.estoqueti.util.H2ConsoleUtil;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.stage.FileChooser;

import java.io.File;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Controla a geração dos 4 relatórios JPQL, exportação polimórfica e backup/restauração do H2.
 */
public class RelatorioBackupController {

    private static final String REL_CRITICO = "1. Periféricos com Estoque Crítico";
    private static final String REL_EM_USO = "2. Equipamentos Em Uso por Setor/Responsável";
    private static final String REL_HISTORICO = "3. Histórico de Movimentações por Período";
    private static final String REL_CATEGORIAS = "4. Resumo Consolidado por Categoria";
    private static final String REL_GARANTIAS = "5. Equipamentos com Garantia Vencendo (30 dias)";
    private static final DateTimeFormatter FMT_DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter FMT_DIA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @FXML private ComboBox<String> cbTipoRelatorio;
    @FXML private HBox boxFiltrosPeriodo;
    @FXML private DatePicker dpInicio;
    @FXML private DatePicker dpFim;
    @FXML private ComboBox<TipoMovimentacao> cbTipoMov;
    @FXML private TableView<List<String>> tblRelatorio;

    private final RelatorioService relatorioService = new RelatorioService();
    private final BackupService backupService = new BackupService();

    private List<String> cabecalhosAtuais = List.of();
    private List<List<String>> linhasAtuais = List.of();

    @FXML
    public void initialize() {
        cbTipoRelatorio.setItems(FXCollections.observableArrayList(
                REL_CRITICO, REL_EM_USO, REL_HISTORICO, REL_CATEGORIAS, REL_GARANTIAS));
        cbTipoRelatorio.setValue(REL_CRITICO);

        dpInicio.setValue(LocalDate.now().minusDays(30));
        dpFim.setValue(LocalDate.now());
        cbTipoMov.setItems(FXCollections.observableArrayList(TipoMovimentacao.values()));

        cbTipoRelatorio.valueProperty().addListener((obs, o, novo) -> {
            boolean ehHistorico = REL_HISTORICO.equals(novo);
            boxFiltrosPeriodo.setVisible(ehHistorico);
            boxFiltrosPeriodo.setManaged(ehHistorico);
            gerarRelatorio();
        });

        gerarRelatorio();
    }

    @FXML
    public void gerarRelatorio() {
        String selecionado = cbTipoRelatorio.getValue();
        if (selecionado == null) return;

        switch (selecionado) {
            case REL_CRITICO -> montarEstoqueCritico();
            case REL_EM_USO -> montarEquipamentosEmUso();
            case REL_HISTORICO -> montarHistorico();
            case REL_CATEGORIAS -> montarResumoCategorias();
            case REL_GARANTIAS -> montarGarantiasVencendo();
        }
        renderizarTabela(cabecalhosAtuais, linhasAtuais);
    }

    private void montarEstoqueCritico() {
        cabecalhosAtuais = List.of("SKU", "Item", "Categoria", "Qtd. Atual", "Est. Mínimo", "Unidade");
        List<PerifericoConsumivel> dados = relatorioService.gerarRelatorioEstoqueCritico();
        linhasAtuais = dados.stream().map(p -> List.of(
                p.getCodigoSku(),
                p.getNome(),
                p.getCategoria().getNome(),
                String.valueOf(p.getQuantidadeAtual()),
                String.valueOf(p.getEstoqueMinimo()),
                p.getUnidadeMedida()
        )).toList();
    }

    private void montarEquipamentosEmUso() {
        cabecalhosAtuais = List.of("Patrimônio", "Equipamento", "Setor", "Responsável", "Data Alocação");
        List<Movimentacao> dados = relatorioService.gerarRelatorioEquipamentosEmUso();
        linhasAtuais = dados.stream().map(m -> List.of(
                m.getItem().obterCodigoRastreio(),
                m.getItem().getNome(),
                m.getResponsavel() != null ? m.getResponsavel().getSetor() : "-",
                m.getResponsavel() != null ? m.getResponsavel().getNome() : "-",
                m.getDataHora().format(FMT_DATA)
        )).toList();
    }

    private void montarHistorico() {
        cabecalhosAtuais = List.of("Data/Hora", "Tipo", "Código", "Item", "Qtd.", "Responsável");
        List<Movimentacao> dados = relatorioService.gerarHistoricoMovimentacoes(
                dpInicio.getValue(), dpFim.getValue(), cbTipoMov.getValue());
        linhasAtuais = dados.stream().map(m -> List.of(
                m.getDataHora().format(FMT_DATA),
                m.getTipo().getDescricao(),
                m.getItem().obterCodigoRastreio(),
                m.getItem().getNome(),
                String.valueOf(m.getQuantidade()),
                m.getResponsavel() != null ? m.getResponsavel().toString() : "-"
        )).toList();
    }

    private void montarResumoCategorias() {
        cabecalhosAtuais = List.of("Categoria", "Total de Itens", "Disponíveis", "Valor Total Estimado (R$)");
        List<ResumoCategoriaDTO> dados = relatorioService.gerarResumoPorCategoria();
        linhasAtuais = dados.stream().map(dto -> List.of(
                dto.categoria(),
                String.valueOf(dto.totalItens()),
                String.valueOf(dto.totalDisponiveis()),
                dto.valorTotal() != null ? dto.valorTotal().toPlainString() : "0.00"
        )).toList();
    }

    private void montarGarantiasVencendo() {
        cabecalhosAtuais = List.of("Patrimônio", "Equipamento", "Marca/Modelo", "Categoria", "Status", "Fim Garantia");
        List<EquipamentoTI> dados = relatorioService.gerarRelatorioGarantiasVencendo(30);
        linhasAtuais = dados.stream().map(eq -> List.of(
                eq.getPatrimonio(),
                eq.getNome(),
                (eq.getMarca() != null ? eq.getMarca() : "") + " " + (eq.getModelo() != null ? eq.getModelo() : ""),
                eq.getCategoria().getNome(),
                eq.getStatus().getDescricao(),
                eq.getFimGarantia().format(FMT_DIA)
        )).toList();
    }

    private void renderizarTabela(List<String> cabecalhos, List<List<String>> linhas) {
        tblRelatorio.getColumns().clear();
        List<TableColumn<List<String>, String>> colunas = new ArrayList<>();
        for (int i = 0; i < cabecalhos.size(); i++) {
            final int colIndex = i;
            TableColumn<List<String>, String> col = new TableColumn<>(cabecalhos.get(i));
            col.setPrefWidth(180);
            col.setCellValueFactory(d -> {
                List<String> row = d.getValue();
                return new SimpleStringProperty(colIndex < row.size() ? row.get(colIndex) : "");
            });
            colunas.add(col);
        }
        tblRelatorio.getColumns().addAll(colunas);
        tblRelatorio.setItems(FXCollections.observableArrayList(linhas));
    }

    @FXML
    public void exportarCsv() {
        exportarCom(new ExportadorCsv(), "relatorio_estoqueti.csv");
    }

    @FXML
    public void exportarTxt() {
        exportarCom(new ExportadorTxt(), "relatorio_estoqueti.txt");
    }

    private void exportarCom(ExportadorRelatorio exportador, String nomeSugerido) {
        if (cabecalhosAtuais.isEmpty()) {
            AlertUtil.aviso("Aviso", "Gere um relatório antes de exportar.");
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Salvar Relatório");
        chooser.setInitialFileName(nomeSugerido);
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter(exportador.getDescricaoFormato(), exportador.getExtensao()));

        File destino = chooser.showSaveDialog(tblRelatorio.getScene().getWindow());
        if (destino == null) return;

        try {
            relatorioService.exportar(exportador, destino.toPath(), cbTipoRelatorio.getValue(),
                    cabecalhosAtuais, linhasAtuais);
            AlertUtil.info("Exportação Concluída", "Relatório salvo em:\n" + destino.getAbsolutePath());
        } catch (Exception e) {
            AlertUtil.erro("Erro ao Exportar", e.getMessage());
        }
    }

    @FXML
    public void fazerBackup() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Salvar Backup do Banco H2");
        chooser.setInitialFileName("backup_estoqueti_" + LocalDate.now() + ".sql");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Script SQL H2 (*.sql)", "*.sql"));

        File destino = chooser.showSaveDialog(tblRelatorio.getScene().getWindow());
        if (destino == null) return;

        try {
            backupService.realizarBackup(destino.toPath());
            AlertUtil.info("Backup Realizado", "Cópia de segurança salva com sucesso em:\n" + destino.getAbsolutePath());
        } catch (RegraNegocioException ex) {
            AlertUtil.erro("Erro no Backup", ex.getMessage());
        }
    }

    @FXML
    public void restaurarBackup() {
        if (!AlertUtil.confirmar("Atenção — Restaurar Backup",
                "A restauração substituirá os dados atuais pelos dados do arquivo escolhido. Deseja continuar?")) {
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Selecionar Arquivo de Backup");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Script SQL H2 (*.sql)", "*.sql"));

        File origem = chooser.showOpenDialog(tblRelatorio.getScene().getWindow());
        if (origem == null) return;

        try {
            backupService.restaurarBackup(origem.toPath());
            gerarRelatorio();
            AlertUtil.info("Restauração Concluída", "Banco de dados restaurado com sucesso.");
        } catch (RegraNegocioException ex) {
            AlertUtil.erro("Erro na Restauração", ex.getMessage());
        }
    }

    @FXML
    public void abrirConsoleH2() {
        try {
            H2ConsoleUtil.abrirConectadoNoNavegador();
        } catch (RegraNegocioException ex) {
            AlertUtil.erro("Erro no Console H2", ex.getMessage());
        }
    }
}
