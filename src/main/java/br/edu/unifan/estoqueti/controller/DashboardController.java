package br.edu.unifan.estoqueti.controller;

import br.edu.unifan.estoqueti.model.ItemEstoque;
import br.edu.unifan.estoqueti.model.Movimentacao;
import br.edu.unifan.estoqueti.model.PerifericoConsumivel;
import br.edu.unifan.estoqueti.model.enums.StatusItem;
import br.edu.unifan.estoqueti.service.EstoqueService;
import br.edu.unifan.estoqueti.service.MovimentacaoService;
import br.edu.unifan.estoqueti.service.RelatorioService;
import br.edu.unifan.estoqueti.util.DashboardChartUtil;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.StackPane;

import java.time.format.DateTimeFormatter;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Exibe indicadores (KPIs), gráficos 2D de status/categoria, alertas críticos e últimas movimentações.
 */
public class DashboardController {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    @FXML private Label lblTotalItens;
    @FXML private Label lblDisponiveis;
    @FXML private Label lblEmUso;
    @FXML private Label lblCriticos;

    @FXML private StackPane paneStatus2D;
    @FXML private StackPane paneCategorias2D;

    @FXML private TableView<PerifericoConsumivel> tblCriticos;
    @FXML private TableColumn<PerifericoConsumivel, String> colSku;
    @FXML private TableColumn<PerifericoConsumivel, String> colNome;
    @FXML private TableColumn<PerifericoConsumivel, String> colCategoria;
    @FXML private TableColumn<PerifericoConsumivel, Number> colAtual;
    @FXML private TableColumn<PerifericoConsumivel, Number> colMinimo;
    @FXML private TableColumn<PerifericoConsumivel, String> colUnidade;

    @FXML private TableView<Movimentacao> tblUltimasMovs;
    @FXML private TableColumn<Movimentacao, String> colMovData;
    @FXML private TableColumn<Movimentacao, String> colMovTipo;
    @FXML private TableColumn<Movimentacao, String> colMovItem;
    @FXML private TableColumn<Movimentacao, Number> colMovQtd;
    @FXML private TableColumn<Movimentacao, String> colMovResp;

    private final EstoqueService estoqueService = new EstoqueService();
    private final RelatorioService relatorioService = new RelatorioService();
    private final MovimentacaoService movimentacaoService = new MovimentacaoService();

    @FXML
    public void initialize() {
        colSku.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getCodigoSku()));
        colNome.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getNome()));
        colCategoria.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getCategoria() != null ? d.getValue().getCategoria().getNome() : ""));
        colAtual.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getQuantidadeAtual()));
        colMinimo.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getEstoqueMinimo()));
        colUnidade.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getUnidadeMedida()));

        colMovData.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getDataHora() != null ? d.getValue().getDataHora().format(FMT) : ""));
        colMovTipo.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getTipo().getDescricao()));
        colMovItem.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getItem().toString()));
        colMovQtd.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getQuantidade()));
        colMovResp.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getResponsavel() != null ? d.getValue().getResponsavel().toString() : "-"));

        atualizarDados();
    }

    @FXML
    public void atualizarDados() {
        List<ItemEstoque> itens = estoqueService.listarTodos();
        EstoqueService.DashboardKPIs kpis = estoqueService.calcularKPIs();
        lblTotalItens.setText(String.valueOf(kpis.totalItens()));
        lblDisponiveis.setText(String.valueOf(kpis.disponiveis()));
        lblEmUso.setText(String.valueOf(kpis.emUso()));
        lblCriticos.setText(String.valueOf(kpis.alertasCriticos()));

        Map<StatusItem, Long> contagemStatus = new EnumMap<>(StatusItem.class);
        for (StatusItem s : StatusItem.values()) {
            contagemStatus.put(s, 0L);
        }
        for (ItemEstoque item : itens) {
            contagemStatus.merge(item.getStatus(), 1L, Long::sum);
        }

        paneStatus2D.getChildren().setAll(DashboardChartUtil.criarGraficoStatus2D(contagemStatus));
        paneCategorias2D.getChildren().setAll(DashboardChartUtil.criarGraficoCategorias2D(
                relatorioService.gerarResumoPorCategoria()));

        tblCriticos.setItems(FXCollections.observableArrayList(relatorioService.gerarRelatorioEstoqueCritico()));
        tblUltimasMovs.setItems(FXCollections.observableArrayList(
                movimentacaoService.listarRecentes().stream().limit(5).toList()));
    }
}
