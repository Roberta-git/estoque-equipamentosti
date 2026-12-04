package br.edu.unifan.estoqueti.controller;

import br.edu.unifan.estoqueti.exception.RegraNegocioException;
import br.edu.unifan.estoqueti.model.EquipamentoTI;
import br.edu.unifan.estoqueti.model.ItemEstoque;
import br.edu.unifan.estoqueti.model.Movimentacao;
import br.edu.unifan.estoqueti.model.Responsavel;
import br.edu.unifan.estoqueti.model.dto.ResultadoImportacao;
import br.edu.unifan.estoqueti.model.enums.TipoMovimentacao;
import br.edu.unifan.estoqueti.service.CadastroAuxiliarService;
import br.edu.unifan.estoqueti.service.EstoqueService;
import br.edu.unifan.estoqueti.service.ImportadorArquivoService;
import br.edu.unifan.estoqueti.service.MovimentacaoService;
import br.edu.unifan.estoqueti.util.AlertUtil;
import br.edu.unifan.estoqueti.util.CatalogoInicialUtil;
import br.edu.unifan.estoqueti.util.GeradorTermoResponsabilidade;
import br.edu.unifan.estoqueti.util.TemaJavaUtil;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.stage.FileChooser;

import java.io.File;
import java.time.format.DateTimeFormatter;

/**
 * Controla registro, edição, cópia, exclusão, importação e histórico de movimentações.
 */
public class MovimentacaoController {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    @FXML private ComboBox<ItemEstoque> cbItem;
    @FXML private ComboBox<TipoMovimentacao> cbTipo;
    @FXML private TextField txtQuantidade;
    @FXML private ComboBox<Responsavel> cbResponsavel;
    @FXML private TextField txtObservacao;
    @FXML private Button btnSalvarMov;
    @FXML private Button btnCancelarEdicao;

    @FXML private TextField txtBusca;
    @FXML private ComboBox<TipoMovimentacao> cbFiltroTipo;

    @FXML private TableView<Movimentacao> tblMovimentacoes;
    @FXML private TableColumn<Movimentacao, String> colData;
    @FXML private TableColumn<Movimentacao, String> colTipo;
    @FXML private TableColumn<Movimentacao, String> colItem;
    @FXML private TableColumn<Movimentacao, Number> colQtd;
    @FXML private TableColumn<Movimentacao, String> colResponsavel;
    @FXML private TableColumn<Movimentacao, String> colObs;

    private final EstoqueService estoqueService = new EstoqueService();
    private final CadastroAuxiliarService cadastroService = new CadastroAuxiliarService();
    private final MovimentacaoService movimentacaoService = new MovimentacaoService();
    private final ImportadorArquivoService importadorService = new ImportadorArquivoService();

    private final ObservableList<Movimentacao> historico = FXCollections.observableArrayList();
    private FilteredList<Movimentacao> historicoFiltrado;
    private Movimentacao movEmEdicao;

    @FXML
    public void initialize() {
        colData.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getDataHora() != null ? d.getValue().getDataHora().format(FMT) : ""));
        colTipo.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getTipo().getDescricao()));
        colItem.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getItem().toString()));
        colQtd.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getQuantidade()));
        colResponsavel.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getResponsavel() != null ? d.getValue().getResponsavel().toString() : "-"));
        colObs.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getObservacao() != null ? d.getValue().getObservacao() : ""));

        tblMovimentacoes.setRowFactory(tv -> {
            TableRow<Movimentacao> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && !row.isEmpty()) {
                    tratarDuploCliqueMovimentacao(row.getItem());
                }
            });
            return row;
        });

        cbTipo.setItems(FXCollections.observableArrayList(TipoMovimentacao.values()));
        cbFiltroTipo.setItems(FXCollections.observableArrayList(TipoMovimentacao.values()));

        cbItem.valueProperty().addListener((obs, o, item) -> {
            if (item instanceof EquipamentoTI) {
                txtQuantidade.setText("1");
            }
        });

        historicoFiltrado = new FilteredList<>(historico, m -> true);
        tblMovimentacoes.setItems(historicoFiltrado);

        txtBusca.textProperty().addListener((obs, o, n) -> aplicarFiltro());
        cbFiltroTipo.valueProperty().addListener((obs, o, n) -> aplicarFiltro());

        carregarDados();
    }

    @FXML
    public void carregarDados() {
        cbItem.setItems(FXCollections.observableArrayList(estoqueService.listarTodos()));
        cbResponsavel.setItems(FXCollections.observableArrayList(cadastroService.listarResponsaveis()));
        historico.setAll(movimentacaoService.listarRecentes());
    }

    @FXML
    public void registrarMovimentacao() {
        try {
            int qtd = Integer.parseInt(txtQuantidade.getText().trim());
            if (movEmEdicao != null) {
                movimentacaoService.atualizar(
                        movEmEdicao.getId(),
                        cbTipo.getValue(),
                        qtd,
                        cbResponsavel.getValue(),
                        txtObservacao.getText()
                );
                cancelarEdicao();
                carregarDados();
                AlertUtil.info("Atualizado", "Movimentação atualizada com sucesso.");
                return;
            }

            ItemEstoque item = cbItem.getValue();
            if (item == null) {
                AlertUtil.aviso("Validação", "Selecione um item do estoque.");
                return;
            }
            movimentacaoService.registrar(
                    item.getId(),
                    cbTipo.getValue(),
                    qtd,
                    cbResponsavel.getValue(),
                    txtObservacao.getText()
            );

            txtObservacao.clear();
            txtQuantidade.setText("1");
            cbTipo.setValue(null);
            carregarDados();
            AlertUtil.info("Sucesso", "Movimentação registrada e estoque atualizado.");
        } catch (NumberFormatException e) {
            AlertUtil.aviso("Validação", "Informe uma quantidade numérica inteira válida.");
        } catch (RegraNegocioException ex) {
            AlertUtil.aviso("Regra de Negócio", ex.getMessage());
        } catch (Exception ex) {
            AlertUtil.erro("Erro", "Falha ao registrar movimentação: " + ex.getMessage());
        }
    }

    @FXML
    public void cancelarEdicao() {
        movEmEdicao = null;
        cbItem.setDisable(false);
        cbItem.setValue(null);
        cbTipo.setValue(null);
        txtQuantidade.setText("1");
        cbResponsavel.setValue(null);
        txtObservacao.clear();
        btnSalvarMov.setText("Registrar Movimentação");
        btnCancelarEdicao.setVisible(false);
        btnCancelarEdicao.setManaged(false);
    }

    @FXML
    public void importarArquivo() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Importar Excel ou Texto para Movimentações e Estoque");
        chooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Planilhas e Textos (*.xlsx, *.xls, *.xlsm, *.csv, *.txt)",
                        "*.xlsx", "*.xls", "*.xlsm", "*.csv", "*.txt"),
                new FileChooser.ExtensionFilter("Todos os Arquivos (*.*)", "*.*")
        );
        File arquivo = chooser.showOpenDialog(tblMovimentacoes.getScene().getWindow());
        if (arquivo == null) return;

        try {
            ResultadoImportacao res = importadorService.importar(arquivo.toPath(), true);
            carregarDados();
            AlertUtil.info("Importação Concluída",
                    String.format("Itens cadastrados: %d%nItens atualizados: %d%nMovimentações geradas: %d%nAvisos: %d",
                            res.itensCadastrados(), res.itensAtualizados(), res.movimentacoesCriadas(), res.avisos().size()));
        } catch (RegraNegocioException ex) {
            AlertUtil.aviso("Validação na Importação", ex.getMessage());
        } catch (Exception ex) {
            AlertUtil.erro("Erro ao Importar", ex.getMessage());
        }
    }

    private void tratarDuploCliqueMovimentacao(Movimentacao mov) {
        AlertUtil.AcaoLinha acao = AlertUtil.escolherAcaoLinha(
                "Ação na Movimentação #" + mov.getId(),
                mov.getTipo().getDescricao() + " — " + mov.getItem().getNome());
        switch (acao) {
            case EDITAR -> {
                movEmEdicao = mov;
                cbItem.setValue(mov.getItem());
                cbItem.setDisable(true);
                cbTipo.setValue(mov.getTipo());
                txtQuantidade.setText(String.valueOf(mov.getQuantidade()));
                cbResponsavel.setValue(mov.getResponsavel());
                txtObservacao.setText(mov.getObservacao() != null ? mov.getObservacao() : "");
                btnSalvarMov.setText("Salvar Alteração");
                btnCancelarEdicao.setVisible(true);
                btnCancelarEdicao.setManaged(true);
            }
            case COPIAR -> {
                try {
                    movimentacaoService.duplicar(mov.getId());
                    carregarDados();
                    AlertUtil.info("Copiado", "Movimentação copiada para uma nova linha no histórico.");
                } catch (RegraNegocioException ex) {
                    AlertUtil.aviso("Operação bloqueada", ex.getMessage());
                }
            }
            case APAGAR -> {
                if (AlertUtil.confirmar("Confirmar Exclusão",
                        "Deseja apagar o registro de movimentação #" + mov.getId() + "?")) {
                    movimentacaoService.excluir(mov.getId());
                    if (movEmEdicao != null && mov.getId().equals(movEmEdicao.getId())) {
                        cancelarEdicao();
                    }
                    carregarDados();
                    AlertUtil.info("Excluído", "Movimentação apagada do histórico.");
                }
            }
            case CANCELAR -> {
            }
        }
    }

    @FXML
    public void gerarTermoResponsabilidade() {
        Movimentacao selecionada = tblMovimentacoes.getSelectionModel().getSelectedItem();
        if (selecionada == null) {
            AlertUtil.aviso("Seleção necessária", "Selecione uma movimentação na tabela para gerar o termo.");
            return;
        }
        if (selecionada.getResponsavel() == null) {
            AlertUtil.aviso("Sem Responsável", "Apenas movimentações com responsável/setor vinculado geram termo.");
            return;
        }

        FileChooser chooser = new FileChooser();
        chooser.setTitle("Salvar Termo de Responsabilidade");
        chooser.setInitialFileName("termo_ti_" + selecionada.getId() + ".txt");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Documento Texto (*.txt)", "*.txt"));
        File destino = chooser.showSaveDialog(tblMovimentacoes.getScene().getWindow());
        if (destino == null) return;

        try {
            GeradorTermoResponsabilidade.gerarTermo(selecionada, destino.toPath());
            AlertUtil.info("Termo Gerado", "Termo salvo com sucesso em:\n" + destino.getAbsolutePath());
        } catch (Exception ex) {
            AlertUtil.erro("Erro ao Gerar Termo", ex.getMessage());
        }
    }

    @FXML
    public void cadastrarResponsavelRapido() {
        Dialog<Responsavel> dialog = new Dialog<>();
        dialog.setTitle("Novo Responsável / Setor");
        dialog.setHeaderText("Cadastro rápido para movimentações (LGPD: apenas dados corporativos)");

        ButtonType btnSalvar = new ButtonType("Salvar", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(btnSalvar, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(14));

        TextField tfNome = new TextField();
        tfNome.setPromptText("Ex: João Pedro");

        ComboBox<String> cbSetor = new ComboBox<>(FXCollections.observableArrayList(CatalogoInicialUtil.SETORES_PADRAO));
        cbSetor.setEditable(true);
        cbSetor.setPrefWidth(260);
        cbSetor.setPromptText("Selecione ou digite o setor");

        TextField tfContato = new TextField();
        tfContato.setPromptText("Ramal ou e-mail corporativo");

        grid.add(new Label("Nome *:"), 0, 0);
        grid.add(tfNome, 1, 0);
        grid.add(new Label("Setor *:"), 0, 1);
        grid.add(cbSetor, 1, 1);
        grid.add(new Label("Contato:"), 0, 2);
        grid.add(tfContato, 1, 2);

        TemaJavaUtil.aplicar(grid);
        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(btn -> {
            if (btn != btnSalvar) return null;
            String setor = cbSetor.getEditor().getText();
            if ((setor == null || setor.isBlank()) && cbSetor.getValue() != null) {
                setor = cbSetor.getValue();
            }
            return new Responsavel(tfNome.getText(), setor, tfContato.getText());
        });

        dialog.showAndWait().ifPresent(novo -> {
            try {
                Responsavel salvo = cadastroService.salvarResponsavel(novo);
                carregarDados();
                cbResponsavel.setValue(salvo);
            } catch (RegraNegocioException ex) {
                AlertUtil.aviso("Validação", ex.getMessage());
            }
        });
    }

    private void aplicarFiltro() {
        String busca = txtBusca.getText() == null ? "" : txtBusca.getText().trim().toLowerCase();
        TipoMovimentacao tipoFiltro = cbFiltroTipo.getValue();

        historicoFiltrado.setPredicate(m -> {
            if (tipoFiltro != null && m.getTipo() != tipoFiltro) {
                return false;
            }
            if (busca.isEmpty()) {
                return true;
            }
            String itemStr = m.getItem().toString().toLowerCase();
            String respStr = m.getResponsavel() != null ? m.getResponsavel().toString().toLowerCase() : "";
            String obsStr = m.getObservacao() != null ? m.getObservacao().toLowerCase() : "";
            return itemStr.contains(busca) || respStr.contains(busca) || obsStr.contains(busca);
        });
    }
}
