package br.edu.unifan.estoqueti.util;

import br.edu.unifan.estoqueti.model.dto.ResumoCategoriaDTO;
import br.edu.unifan.estoqueti.model.enums.StatusItem;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Label;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.CornerRadii;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.Circle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Constrói gráficos 2D limpos e responsivos para o Dashboard sem cortes ou sobreposição de textos.
 */
public final class DashboardChartUtil {

    private static final List<Color> PALETA_CATEGORIAS = List.of(
            Color.web("#2563EB"), Color.web("#16A34A"), Color.web("#F59E0B"),
            Color.web("#8B5CF6"), Color.web("#06B6D4"), Color.web("#EC4899")
    );

    private DashboardChartUtil() {
    }

    public static Node criarGraficoStatus2D(Map<StatusItem, Long> contagem) {
        long total = contagem.values().stream().mapToLong(Long::longValue).sum();
        if (total == 0) {
            return criarEstadoVazio("Nenhum item cadastrado no estoque ainda.");
        }

        List<StatusItem> ativos = new ArrayList<>();
        for (StatusItem s : StatusItem.values()) {
            if (contagem.getOrDefault(s, 0L) > 0) {
                ativos.add(s);
            }
        }

        Canvas canvas = new Canvas(176, 176);
        GraphicsContext gc = canvas.getGraphicsContext2D();
        double pad = 12;
        double diam = 152;

        double angulo = 90;
        for (StatusItem s : ativos) {
            long qtd = contagem.get(s);
            double extensao = -(qtd * 360.0) / total;
            gc.setFill(corStatus(s));
            gc.fillArc(pad, pad, diam, diam, angulo, extensao, ArcType.ROUND);
            gc.setStroke(Color.WHITE);
            gc.setLineWidth(2);
            gc.strokeArc(pad, pad, diam, diam, angulo, extensao, ArcType.ROUND);
            angulo += extensao;
        }

        // Centro branco formando gráfico Donut 2D com total ao centro
        double furo = 84;
        double offset = (176 - furo) / 2.0;
        gc.setFill(Color.WHITE);
        gc.fillOval(offset, offset, furo, furo);

        gc.setFill(Color.web("#0F172A"));
        gc.setFont(Font.font("Segoe UI", FontWeight.BOLD, 22));
        String totalStr = String.valueOf(total);
        gc.fillText(totalStr, 88 - (totalStr.length() * 6.5), 92);

        gc.setFill(Color.web("#64748B"));
        gc.setFont(Font.font("Segoe UI", FontWeight.NORMAL, 11));
        gc.fillText("itens", 75, 108);

        VBox legenda = new VBox(10);
        legenda.setAlignment(Pos.CENTER_LEFT);
        for (StatusItem s : ativos) {
            long qtd = contagem.get(s);
            long pct = Math.round((qtd * 100.0) / total);
            legenda.getChildren().add(criarItemLegenda(
                    corStatus(s),
                    String.format("%s: %d (%d%%)", s.getDescricao(), qtd, pct)
            ));
        }

        HBox container = new HBox(24, canvas, legenda);
        container.setAlignment(Pos.CENTER);
        container.setPadding(new Insets(6, 12, 6, 12));
        return container;
    }

    public static Node criarGraficoCategorias2D(List<ResumoCategoriaDTO> categorias) {
        List<ResumoCategoriaDTO> ordenadas = categorias.stream()
                .filter(c -> c.totalItens() > 0)
                .sorted(Comparator.comparingLong(ResumoCategoriaDTO::totalItens).reversed())
                .limit(6)
                .toList();

        if (ordenadas.isEmpty()) {
            return criarEstadoVazio("Cadastre itens para visualizar a distribuição por categoria.");
        }

        long maxQtd = ordenadas.stream().mapToLong(ResumoCategoriaDTO::totalItens).max().orElse(1);

        VBox lista = new VBox(11);
        lista.setAlignment(Pos.CENTER_LEFT);
        lista.setPadding(new Insets(6, 8, 6, 8));

        for (int i = 0; i < ordenadas.size(); i++) {
            ResumoCategoriaDTO dto = ordenadas.get(i);
            Color cor = PALETA_CATEGORIAS.get(i % PALETA_CATEGORIAS.size());

            Label lblNome = new Label(dto.categoria());
            lblNome.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12.5));
            lblNome.setTextFill(Color.web("#1E293B"));

            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);

            String sufixo = dto.totalItens() == 1 ? " item" : " itens";
            Label lblQtd = new Label(dto.totalItens() + sufixo);
            lblQtd.setFont(Font.font("Segoe UI", FontWeight.NORMAL, 12));
            lblQtd.setTextFill(Color.web("#475569"));

            HBox cabecalho = new HBox(8, lblNome, spacer, lblQtd);
            cabecalho.setAlignment(Pos.CENTER_LEFT);

            StackPane trilha = new StackPane();
            trilha.setAlignment(Pos.CENTER_LEFT);
            trilha.setPrefHeight(10);
            trilha.setMinHeight(10);
            trilha.setMaxHeight(10);
            trilha.setBackground(new Background(new BackgroundFill(Color.web("#E2E8F0"), new CornerRadii(5), Insets.EMPTY)));

            Region preenchimento = new Region();
            preenchimento.setPrefHeight(10);
            preenchimento.setMinHeight(10);
            preenchimento.setMaxHeight(10);
            preenchimento.setBackground(new Background(new BackgroundFill(cor, new CornerRadii(5), Insets.EMPTY)));

            double proporcao = (double) dto.totalItens() / maxQtd;
            preenchimento.maxWidthProperty().bind(trilha.widthProperty().multiply(proporcao));
            preenchimento.prefWidthProperty().bind(trilha.widthProperty().multiply(proporcao));

            trilha.getChildren().add(preenchimento);
            VBox linha = new VBox(4, cabecalho, trilha);
            lista.getChildren().add(linha);
        }

        return lista;
    }

    private static HBox criarItemLegenda(Color cor, String texto) {
        Circle dot = new Circle(5.5, cor);
        Label lbl = new Label(texto);
        lbl.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
        lbl.setTextFill(Color.web("#334155"));
        HBox box = new HBox(8, dot, lbl);
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }

    private static Node criarEstadoVazio(String mensagem) {
        Label lbl = new Label(mensagem);
        lbl.setFont(Font.font("Segoe UI", FontWeight.NORMAL, 13));
        lbl.setTextFill(Color.web("#64748B"));
        VBox box = new VBox(lbl);
        box.setAlignment(Pos.CENTER);
        box.setMinHeight(180);
        return box;
    }

    private static Color corStatus(StatusItem status) {
        return switch (status) {
            case DISPONIVEL -> Color.web("#16A34A");
            case EM_USO -> Color.web("#F59E0B");
            case MANUTENCAO -> Color.web("#EF4444");
            case BAIXADO -> Color.web("#64748B");
        };
    }
}
