package br.edu.unifan.estoqueti.controller;

import br.edu.unifan.estoqueti.exception.RegraNegocioException;
import br.edu.unifan.estoqueti.model.Categoria;
import br.edu.unifan.estoqueti.model.EquipamentoTI;
import br.edu.unifan.estoqueti.model.Fornecedor;
import br.edu.unifan.estoqueti.model.ItemEstoque;
import br.edu.unifan.estoqueti.model.LicencaSoftware;
import br.edu.unifan.estoqueti.model.PerifericoConsumivel;
import br.edu.unifan.estoqueti.model.Tag;
import br.edu.unifan.estoqueti.model.dto.ResultadoImportacao;
import br.edu.unifan.estoqueti.model.enums.StatusItem;
import br.edu.unifan.estoqueti.service.CadastroAuxiliarService;
import br.edu.unifan.estoqueti.service.EstoqueService;
import br.edu.unifan.estoqueti.service.ImportadorArquivoService;
import br.edu.unifan.estoqueti.util.AlertUtil;
import br.edu.unifan.estoqueti.util.TemaJavaUtil;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.Background;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.stage.FileChooser;

import java.io.File;
import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;

/**
 * Controla a tela principal de inventário (Equipamentos e Periféricos) com busca, filtros e CRUD.
 */
public class ItemEstoqueController {

    private static final String TIPO_EQUIPAMENTO = "Equipamento TI";
    private static final String TIPO_PERIFERICO = "Periférico / Consumível";
    private static final String TIPO_LICENCA = "Licença de Software";

    @FXML private TextField txtBusca;
    @FXML private ComboBox<String> cbFiltroTipo;
    @FXML private ComboBox<Categoria> cbFiltroCategoria;
    @FXML private ComboBox<StatusItem> cbFiltroStatus;

    @FXML private TableView<ItemEstoque> tblItens;
    @FXML private TableColumn<ItemEstoque, String> colCodigo;
    @FXML private TableColumn<ItemEstoque, String> colNome;
    @FXML private TableColumn<ItemEstoque, String> colTipo;
    @FXML private TableColumn<ItemEstoque, String> colCategoria;
    @FXML private TableColumn<ItemEstoque, String> colStatus;
    @FXML private TableColumn<ItemEstoque, Number> colQuantidade;

    @FXML private ComboBox<String> cbTipoItem;
    @FXML private TextField txtNome;
    @FXML private ComboBox<Categoria> cbCategoria;
    @FXML private ComboBox<Fornecedor> cbFornecedor;
    @FXML private ComboBox<StatusItem> cbStatus;
    @FXML private TextField txtValor;
    @FXML private ComboBox<String> cbLocalizacao;
    @FXML private TextField txtDescricao;

    @FXML private VBox boxEquipamento;
    @FXML private TextField txtPatrimonio;
    @FXML private TextField txtNumeroSerie;
    @FXML private ComboBox<String> cbMarca;
    @FXML private TextField txtModelo;
    @FXML private DatePicker dpGarantia;

    @FXML private VBox boxPeriferico;
    @FXML private TextField txtSku;
    @FXML private ComboBox<String> cbUnidade;
    @FXML private TextField txtQtdAtual;
    @FXML private TextField txtEstMinimo;

    @FXML private VBox boxLicenca;
    @FXML private TextField txtChaveLicenca;
    @FXML private ComboBox<String> cbFabricante;
    @FXML private TextField txtTotalAssentos;
    @FXML private TextField txtAssentosUso;
    @FXML private DatePicker dpExpiracao;

    @FXML private ListView<Tag> lvTags;

    private final EstoqueService estoqueService = new EstoqueService();
    private final CadastroAuxiliarService cadastroService = new CadastroAuxiliarService();
    private final ImportadorArquivoService importadorService = new ImportadorArquivoService();

    private final ObservableList<ItemEstoque> listaBase = FXCollections.observableArrayList();
    private FilteredList<ItemEstoque> listaFiltrada;
    private final Set<Tag> tagsMarcadas = new HashSet<>();
    private ItemEstoque itemEmEdicao;

    @FXML
    public void initialize() {
        configurarTabela();
        configurarCombosEFiltros();
        carregarDados();
        novoItem();
    }

    private void configurarTabela() {
        colCodigo.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().obterCodigoRastreio()));
        colNome.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getNome()));
        colTipo.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getTipoLabel()));
        colCategoria.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getCategoria() != null ? d.getValue().getCategoria().getNome() : ""));
        colStatus.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getStatus().getDescricao()));
        colQuantidade.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getQuantidadeDisponivel()));

        tblItens.setRowFactory(tv -> {
            TableRow<ItemEstoque> row = new TableRow<>() {
                @Override
                protected void updateItem(ItemEstoque item, boolean empty) {
                    super.updateItem(item, empty);
                    boolean critico = !empty && item != null && item.isEstoqueCritico();
                    setBackground(critico ? TemaJavaUtil.BACKGROUND_CRITICO : Background.EMPTY);
                }
            };
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && !row.isEmpty()) {
                    tratarDuploCliqueItem(row.getItem());
                }
            });
            return row;
        });

        tblItens.getSelectionModel().selectedItemProperty().addListener((obs, oldV, selecionado) -> {
            if (selecionado != null) {
                preencherFormulario(selecionado);
            }
        });

        listaFiltrada = new FilteredList<>(listaBase, item -> true);
        tblItens.setItems(listaFiltrada);
    }

    private void configurarCombosEFiltros() {
        cbTipoItem.setItems(FXCollections.observableArrayList(TIPO_EQUIPAMENTO, TIPO_PERIFERICO, TIPO_LICENCA));
        cbTipoItem.getSelectionModel().selectedItemProperty().addListener((obs, o, novo) -> alternarCamposPorTipo(novo));

        cbStatus.setItems(FXCollections.observableArrayList(StatusItem.values()));
        cbFiltroTipo.setItems(FXCollections.observableArrayList(TIPO_EQUIPAMENTO, TIPO_PERIFERICO, TIPO_LICENCA));
        cbFiltroStatus.setItems(FXCollections.observableArrayList(StatusItem.values()));
        configurarListaTagsComCheckBox();

        cbFabricante.setItems(FXCollections.observableArrayList(
                "Microsoft", "Adobe", "Autodesk", "Oracle", "SAP", "TOTVS", "Senior Sistemas", "Sankhya",
                "VMware", "Red Hat", "Fortinet", "Cisco", "Kaspersky", "Bitdefender", "ESET", "Sophos",
                "Trend Micro", "Google Workspace", "Atlassian", "JetBrains", "Zoom", "TeamViewer",
                "AnyDesk", "Veeam", "Corel"
        ));
        cbMarca.setItems(FXCollections.observableArrayList(
                "Dell", "Lenovo", "HP", "Acer", "Asus", "Apple", "Samsung", "LG", "AOC", "Philips",
                "Intelbras", "Cisco", "Ubiquiti", "MikroTik", "TP-Link", "Fortinet", "Zebra", "Elgin",
                "Bematech", "Honeywell", "Epson", "Brother", "Xerox", "Ricoh", "APC", "SMS", "NHS",
                "Kingston", "Logitech", "Seagate", "Western Digital"
        ));
        cbUnidade.setItems(FXCollections.observableArrayList("UN", "CX", "PCT", "KIT", "PAR", "RL", "M", "JG"));
        cbLocalizacao.setItems(FXCollections.observableArrayList(
                "Matriz - Sala de TI", "Matriz - Datacenter / Rack", "Matriz - Almoxarifado TI",
                "Matriz - Administrativo", "Matriz - Financeiro / Faturamento", "Matriz - RH",
                "Matriz - Comercial", "Matriz - Logística / Expedição", "Matriz - Produção / Indústria",
                "Matriz - Portaria", "Filial / Externo", "Assistência Técnica Externa"
        ));

        txtBusca.textProperty().addListener((obs, o, n) -> aplicarFiltros());
        cbFiltroTipo.valueProperty().addListener((obs, o, n) -> aplicarFiltros());
        cbFiltroCategoria.valueProperty().addListener((obs, o, n) -> aplicarFiltros());
        cbFiltroStatus.valueProperty().addListener((obs, o, n) -> aplicarFiltros());
    }

    private void carregarDados() {
        listaBase.setAll(estoqueService.listarTodos());
        var categorias = cadastroService.listarCategorias();
        cbCategoria.setItems(FXCollections.observableArrayList(categorias));
        cbFiltroCategoria.setItems(FXCollections.observableArrayList(categorias));
        cbFornecedor.setItems(FXCollections.observableArrayList(cadastroService.listarFornecedores()));
        lvTags.setItems(FXCollections.observableArrayList(cadastroService.listarTags()));
    }

    private void alternarCamposPorTipo(String tipo) {
        boolean ehEquipamento = TIPO_EQUIPAMENTO.equals(tipo);
        boolean ehPeriferico = TIPO_PERIFERICO.equals(tipo);
        boolean ehLicenca = TIPO_LICENCA.equals(tipo);

        boxEquipamento.setVisible(ehEquipamento);
        boxEquipamento.setManaged(ehEquipamento);
        boxPeriferico.setVisible(ehPeriferico);
        boxPeriferico.setManaged(ehPeriferico);
        boxLicenca.setVisible(ehLicenca);
        boxLicenca.setManaged(ehLicenca);
    }

    private void aplicarFiltros() {
        String busca = txtBusca.getText() == null ? "" : txtBusca.getText().trim().toLowerCase();
        String tipoFiltro = cbFiltroTipo.getValue();
        Categoria catFiltro = cbFiltroCategoria.getValue();
        StatusItem statusFiltro = cbFiltroStatus.getValue();

        listaFiltrada.setPredicate(item -> {
            if (!busca.isEmpty()) {
                boolean matchNome = item.getNome() != null && item.getNome().toLowerCase().contains(busca);
                boolean matchCod = item.obterCodigoRastreio().toLowerCase().contains(busca);
                boolean matchSerie = item instanceof EquipamentoTI eq
                        && eq.getNumeroSerie() != null && eq.getNumeroSerie().toLowerCase().contains(busca);
                if (!matchNome && !matchCod && !matchSerie) {
                    return false;
                }
            }
            if (tipoFiltro != null && !tipoFiltro.equals(item.getTipoLabel())) {
                return false;
            }
            if (catFiltro != null && (item.getCategoria() == null || !catFiltro.getId().equals(item.getCategoria().getId()))) {
                return false;
            }
            return statusFiltro == null || item.getStatus() == statusFiltro;
        });
    }

    @FXML
    public void limparFiltros() {
        txtBusca.clear();
        cbFiltroTipo.setValue(null);
        cbFiltroCategoria.setValue(null);
        cbFiltroStatus.setValue(null);
    }

    @FXML
    public void novoItem() {
        itemEmEdicao = null;
        tblItens.getSelectionModel().clearSelection();
        cbTipoItem.setDisable(false);
        cbTipoItem.setValue(TIPO_EQUIPAMENTO);

        txtNome.clear();
        cbCategoria.setValue(null);
        cbFornecedor.setValue(null);
        cbStatus.setValue(StatusItem.DISPONIVEL);
        txtValor.setText("0.00");
        definirTextoCombo(cbLocalizacao, "");
        txtDescricao.clear();

        txtPatrimonio.clear();
        txtNumeroSerie.clear();
        definirTextoCombo(cbMarca, "");
        txtModelo.clear();
        dpGarantia.setValue(null);

        txtSku.clear();
        definirTextoCombo(cbUnidade, "UN");
        txtQtdAtual.setText("0");
        txtEstMinimo.setText("5");

        txtChaveLicenca.clear();
        definirTextoCombo(cbFabricante, "");
        txtTotalAssentos.setText("1");
        txtAssentosUso.setText("0");
        dpExpiracao.setValue(null);
        tagsMarcadas.clear();
        lvTags.refresh();
    }

    private void preencherFormulario(ItemEstoque item) {
        itemEmEdicao = item;
        cbTipoItem.setDisable(true);
        cbTipoItem.setValue(item.getTipoLabel());

        txtNome.setText(item.getNome());
        cbCategoria.setValue(item.getCategoria());
        cbFornecedor.setValue(item.getFornecedor());
        cbStatus.setValue(item.getStatus());
        txtValor.setText(item.getValorUnitario() != null ? item.getValorUnitario().toPlainString() : "0.00");
        definirTextoCombo(cbLocalizacao, item.getLocalizacao());
        txtDescricao.setText(item.getDescricao());

        if (item instanceof EquipamentoTI eq) {
            txtPatrimonio.setText(eq.getPatrimonio());
            txtNumeroSerie.setText(eq.getNumeroSerie());
            definirTextoCombo(cbMarca, eq.getMarca());
            txtModelo.setText(eq.getModelo());
            dpGarantia.setValue(eq.getFimGarantia());
        } else if (item instanceof PerifericoConsumivel perf) {
            txtSku.setText(perf.getCodigoSku());
            definirTextoCombo(cbUnidade, perf.getUnidadeMedida());
            txtQtdAtual.setText(String.valueOf(perf.getQuantidadeAtual()));
            txtEstMinimo.setText(String.valueOf(perf.getEstoqueMinimo()));
        } else if (item instanceof LicencaSoftware lic) {
            txtChaveLicenca.setText(lic.getChaveLicenca());
            definirTextoCombo(cbFabricante, lic.getFabricante());
            txtTotalAssentos.setText(String.valueOf(lic.getTotalAssentos()));
            txtAssentosUso.setText(String.valueOf(lic.getAssentosEmUso()));
            dpExpiracao.setValue(lic.getDataExpiracao());
        }

        tagsMarcadas.clear();
        tagsMarcadas.addAll(item.getTags());
        lvTags.refresh();
    }

    @FXML
    public void salvarItem() {
        try {
            ItemEstoque alvo = construirItemDoFormulario();
            estoqueService.salvar(alvo);
            carregarDados();
            novoItem();
            AlertUtil.info("Sucesso", "Item salvo com sucesso.");
        } catch (RegraNegocioException ex) {
            AlertUtil.aviso("Validação / Regra de Negócio", ex.getMessage());
        } catch (Exception ex) {
            AlertUtil.erro("Erro ao Salvar", "Não foi possível salvar o item: " + ex.getMessage());
        }
    }

    private ItemEstoque construirItemDoFormulario() {
        BigDecimal valor = parseDecimal(txtValor.getText(), "Valor unitário inválido. Use formato numérico (ex: 1250.00).");
        String tipoSelecionado = cbTipoItem.getValue();

        ItemEstoque alvo;
        if (itemEmEdicao != null) {
            alvo = itemEmEdicao;
        } else if (TIPO_EQUIPAMENTO.equals(tipoSelecionado)) {
            alvo = new EquipamentoTI();
        } else if (TIPO_PERIFERICO.equals(tipoSelecionado)) {
            alvo = new PerifericoConsumivel();
        } else {
            alvo = new LicencaSoftware();
        }

        alvo.setNome(txtNome.getText());
        alvo.setCategoria(cbCategoria.getValue());
        alvo.setFornecedor(cbFornecedor.getValue());
        alvo.setStatus(cbStatus.getValue() != null ? cbStatus.getValue() : StatusItem.DISPONIVEL);
        alvo.setValorUnitario(valor);
        alvo.setLocalizacao(obterTextoCombo(cbLocalizacao));
        alvo.setDescricao(txtDescricao.getText());

        alvo.setTags(new HashSet<>(tagsMarcadas));

        if (alvo instanceof EquipamentoTI eq) {
            eq.setPatrimonio(txtPatrimonio.getText());
            eq.setNumeroSerie(txtNumeroSerie.getText());
            eq.setMarca(obterTextoCombo(cbMarca));
            eq.setModelo(txtModelo.getText());
            eq.setFimGarantia(dpGarantia.getValue());
        } else if (alvo instanceof PerifericoConsumivel perf) {
            perf.setCodigoSku(txtSku.getText());
            perf.setUnidadeMedida(obterTextoCombo(cbUnidade));
            perf.setQuantidadeAtual(parseInteiro(txtQtdAtual.getText(), "Quantidade atual deve ser um número inteiro."));
            perf.setEstoqueMinimo(parseInteiro(txtEstMinimo.getText(), "Estoque mínimo deve ser um número inteiro."));
        } else if (alvo instanceof LicencaSoftware lic) {
            lic.setChaveLicenca(txtChaveLicenca.getText());
            lic.setFabricante(obterTextoCombo(cbFabricante));
            lic.setTotalAssentos(parseInteiro(txtTotalAssentos.getText(), "Total de assentos deve ser um número inteiro."));
            lic.setAssentosEmUso(parseInteiro(txtAssentosUso.getText(), "Assentos em uso deve ser um número inteiro."));
            lic.setDataExpiracao(dpExpiracao.getValue());
        }
        return alvo;
    }

    @FXML
    public void excluirItem() {
        if (itemEmEdicao == null || itemEmEdicao.getId() == null) {
            AlertUtil.aviso("Seleção necessária", "Selecione um item na tabela para excluir.");
            return;
        }
        excluirItemConfirmando(itemEmEdicao);
    }

    @FXML
    public void importarArquivo() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Importar Planilha Excel ou Texto para Estoque TI");
        chooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Planilhas e Textos (*.xlsx, *.xls, *.xlsm, *.csv, *.txt)",
                        "*.xlsx", "*.xls", "*.xlsm", "*.csv", "*.txt"),
                new FileChooser.ExtensionFilter("Todos os Arquivos (*.*)", "*.*")
        );
        File arquivo = chooser.showOpenDialog(tblItens.getScene().getWindow());
        if (arquivo == null) return;

        try {
            ResultadoImportacao res = importadorService.importar(arquivo.toPath(), false);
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

    private void tratarDuploCliqueItem(ItemEstoque item) {
        AlertUtil.AcaoLinha acao = AlertUtil.escolherAcaoLinha(
                "Ação no Item de Estoque", item.obterCodigoRastreio() + " — " + item.getNome());
        switch (acao) {
            case EDITAR -> {
                preencherFormulario(item);
                txtNome.requestFocus();
            }
            case COPIAR -> {
                try {
                    ItemEstoque copia = estoqueService.duplicar(item.getId());
                    carregarDados();
                    tblItens.getSelectionModel().select(copia);
                    AlertUtil.info("Item Copiado", "Novo registro criado: " + copia.obterCodigoRastreio());
                } catch (RegraNegocioException ex) {
                    AlertUtil.aviso("Erro ao Copiar", ex.getMessage());
                }
            }
            case APAGAR -> excluirItemConfirmando(item);
            case CANCELAR -> {
            }
        }
    }

    private void excluirItemConfirmando(ItemEstoque item) {
        if (!AlertUtil.confirmar("Confirmar Exclusão", "Deseja excluir o item '" + item.getNome() + "'?")) {
            return;
        }
        try {
            estoqueService.excluir(item.getId());
            carregarDados();
            novoItem();
            AlertUtil.info("Excluído", "Item removido do estoque.");
        } catch (RegraNegocioException ex) {
            boolean apagarTudo = AlertUtil.confirmar("Item com Histórico de Movimentações",
                    ex.getMessage() + "\n\nDeseja apagar o item JUNTO com todo o histórico de movimentações dele?");
            if (apagarTudo) {
                estoqueService.excluirComHistorico(item.getId());
                carregarDados();
                novoItem();
                AlertUtil.info("Excluído", "Item e movimentações vinculadas foram removidos.");
            }
        }
    }

    private void configurarListaTagsComCheckBox() {
        lvTags.setCellFactory(list -> new ListCell<>() {
            private final CheckBox checkBox = new CheckBox();

            {
                checkBox.setFont(Font.font("Segoe UI", 13));
                checkBox.setPadding(new Insets(5, 8, 5, 8));
                checkBox.setOnAction(e -> {
                    Tag tag = getItem();
                    if (tag != null) {
                        if (checkBox.isSelected()) {
                            tagsMarcadas.add(tag);
                        } else {
                            tagsMarcadas.remove(tag);
                        }
                    }
                });
            }

            @Override
            protected void updateItem(Tag item, boolean empty) {
                super.updateItem(item, empty);
                setText(null);
                if (empty || item == null) {
                    setGraphic(null);
                } else {
                    checkBox.setText(item.getNome());
                    checkBox.setSelected(tagsMarcadas.contains(item));
                    setGraphic(checkBox);
                }
            }
        });
    }

    private String obterTextoCombo(ComboBox<String> combo) {
        String textoEditor = combo.getEditor().getText();
        if (textoEditor != null && !textoEditor.isBlank()) {
            return textoEditor.trim();
        }
        return combo.getValue() != null ? combo.getValue().trim() : null;
    }

    private void definirTextoCombo(ComboBox<String> combo, String valor) {
        String texto = valor != null ? valor : "";
        combo.setValue(texto.isEmpty() ? null : texto);
        combo.getEditor().setText(texto);
    }

    private BigDecimal parseDecimal(String texto, String msgErro) {
        try {
            if (texto == null || texto.isBlank()) return BigDecimal.ZERO;
            return new BigDecimal(texto.trim().replace(",", "."));
        } catch (NumberFormatException e) {
            throw new RegraNegocioException(msgErro);
        }
    }

    private int parseInteiro(String texto, String msgErro) {
        try {
            return Integer.parseInt(texto.trim());
        } catch (Exception e) {
            throw new RegraNegocioException(msgErro);
        }
    }
}
