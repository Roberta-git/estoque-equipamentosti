package br.edu.unifan.estoqueti.util;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBoxBase;
import javafx.scene.control.Control;
import javafx.scene.control.Labeled;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextInputControl;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.Border;
import javafx.scene.layout.BorderStroke;
import javafx.scene.layout.BorderStrokeStyle;
import javafx.scene.layout.BorderWidths;
import javafx.scene.layout.CornerRadii;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.util.List;

/**
 * Aplica o tema visual corporativo 100% em Java usando a API nativa de estilos do JavaFX.
 */
public final class TemaJavaUtil {

    public static final Background BACKGROUND_CRITICO = fundo("#FEE2E2", 0);

    private static final String FAMILIA_FONTE = "Segoe UI";
    private static final Background FUNDO_APP = fundo("#F1F5F9", 0);
    private static final Background FUNDO_SIDEBAR = fundo("#0F172A", 0);
    private static final Background FUNDO_CARD = fundo("#FFFFFF", 10);
    private static final Border BORDA_CARD = borda("#E2E8F0", 10);
    private static final DropShadow SOMBRA_CARD_3D = new DropShadow(14, 0, 4, Color.rgb(15, 23, 42, 0.08));
    private static final Background FUNDO_CAMPO = fundo("#FFFFFF", 4);
    private static final Border BORDA_CAMPO = borda("#CBD5E1", 4);

    private static final Background FUNDO_NAV_PADRAO = Background.EMPTY;
    private static final Background FUNDO_NAV_HOVER = fundo("#1E293B", 6);
    private static final Background FUNDO_NAV_ATIVO = fundo("#2563EB", 6);

    private TemaJavaUtil() {
    }

    public static void aplicar(Parent root) {
        if (root == null) return;
        if (root instanceof Region reg && reg.getStyleClass().contains("root")) {
            reg.setBackground(FUNDO_APP);
        }
        percorrerAplicando(root);
    }

    public static void aplicarBotaoNavegacao(Button btn, boolean ativo) {
        btn.setCursor(Cursor.HAND);
        btn.setAlignment(Pos.CENTER_LEFT);
        btn.setPadding(new Insets(10, 14, 10, 14));
        btn.setFont(Font.font(FAMILIA_FONTE, ativo ? FontWeight.BOLD : FontWeight.NORMAL, 13.5));

        if (ativo) {
            btn.setTextFill(Color.WHITE);
            btn.setBackground(FUNDO_NAV_ATIVO);
        } else {
            btn.setTextFill(Color.web("#CBD5E1"));
            btn.setBackground(FUNDO_NAV_PADRAO);
        }

        btn.setOnMouseEntered(e -> {
            if (!btn.getStyleClass().contains("nav-button-active")) {
                btn.setBackground(FUNDO_NAV_HOVER);
                btn.setTextFill(Color.WHITE);
            }
        });
        btn.setOnMouseExited(e -> {
            if (!btn.getStyleClass().contains("nav-button-active")) {
                btn.setBackground(FUNDO_NAV_PADRAO);
                btn.setTextFill(Color.web("#CBD5E1"));
            }
        });
    }

    private static void percorrerAplicando(Node node) {
        aplicarNoEspecifico(node);

        if (node instanceof ScrollPane scroll && scroll.getContent() != null) {
            percorrerAplicando(scroll.getContent());
        }
        if (node instanceof TabPane tabPane) {
            for (Tab tab : tabPane.getTabs()) {
                if (tab.getContent() != null) {
                    percorrerAplicando(tab.getContent());
                }
            }
        }
        if (node instanceof Parent parent) {
            for (Node filho : parent.getChildrenUnmodifiable()) {
                percorrerAplicando(filho);
            }
        }
    }

    private static void aplicarNoEspecifico(Node node) {
        List<String> classes = node.getStyleClass();

        if (node instanceof Region reg) {
            if (classes.contains("sidebar")) {
                reg.setBackground(FUNDO_SIDEBAR);
                reg.setPadding(new Insets(18, 12, 18, 12));
            } else if (classes.contains("content-area")) {
                reg.setBackground(FUNDO_APP);
                reg.setPadding(new Insets(20));
            } else if (classes.contains("card")) {
                reg.setBackground(FUNDO_CARD);
                reg.setBorder(BORDA_CARD);
                reg.setPadding(new Insets(18));
                reg.setEffect(SOMBRA_CARD_3D);
                aplicarDestaqueKpiSePresente(reg, classes);
            }
        }

        if (node instanceof Labeled lbl) {
            if (classes.contains("brand-title")) {
                lbl.setTextFill(Color.WHITE);
                lbl.setFont(Font.font(FAMILIA_FONTE, FontWeight.BOLD, 20));
            } else if (classes.contains("brand-subtitle")) {
                lbl.setTextFill(Color.web("#94A3B8"));
                lbl.setFont(Font.font(FAMILIA_FONTE, FontWeight.NORMAL, 12));
            } else if (classes.contains("page-title")) {
                lbl.setTextFill(Color.web("#0F172A"));
                lbl.setFont(Font.font(FAMILIA_FONTE, FontWeight.BOLD, 22));
            } else if (classes.contains("section-title")) {
                lbl.setTextFill(Color.web("#1E293B"));
                lbl.setFont(Font.font(FAMILIA_FONTE, FontWeight.BOLD, 15));
            } else if (classes.contains("kpi-label")) {
                lbl.setTextFill(Color.web("#64748B"));
                lbl.setFont(Font.font(FAMILIA_FONTE, FontWeight.BOLD, 12));
            } else if (classes.contains("kpi-value")) {
                lbl.setTextFill(Color.web("#0F172A"));
                lbl.setFont(Font.font(FAMILIA_FONTE, FontWeight.BOLD, 28));
            } else if (classes.contains("kpi-value-alert")) {
                lbl.setTextFill(Color.web("#DC2626"));
                lbl.setFont(Font.font(FAMILIA_FONTE, FontWeight.BOLD, 28));
            }
        }

        if (node instanceof Button btn) {
            if (classes.contains("nav-button")) {
                aplicarBotaoNavegacao(btn, classes.contains("nav-button-active"));
            } else if (classes.contains("btn-primary")) {
                estilizarBotao(btn, "#2563EB", "#1D4ED8", "#FFFFFF");
            } else if (classes.contains("btn-success")) {
                estilizarBotao(btn, "#16A34A", "#15803D", "#FFFFFF");
            } else if (classes.contains("btn-danger")) {
                estilizarBotao(btn, "#DC2626", "#B91C1C", "#FFFFFF");
            } else if (classes.contains("btn-secondary")) {
                estilizarBotao(btn, "#E2E8F0", "#CBD5E1", "#1E293B");
            }
        } else if (node instanceof TextInputControl || node instanceof ComboBoxBase<?> || node instanceof ListView<?>) {
            Region campo = (Region) node;
            campo.setBackground(FUNDO_CAMPO);
            campo.setBorder(BORDA_CAMPO);
        } else if (node instanceof Control ctrl && !(node instanceof Labeled)) {
            ctrl.setBackground(ctrl.getBackground());
        }
    }

    private static void estilizarBotao(Button btn, String corBase, String corHover, String corTexto) {
        Background base = fundo(corBase, 6);
        Background hover = fundo(corHover, 6);
        btn.setBackground(base);
        btn.setTextFill(Color.web(corTexto));
        btn.setFont(Font.font(FAMILIA_FONTE, FontWeight.BOLD, 13));
        btn.setPadding(new Insets(7, 14, 7, 14));
        btn.setCursor(Cursor.HAND);
        btn.setOnMouseEntered(e -> btn.setBackground(hover));
        btn.setOnMouseExited(e -> btn.setBackground(base));
    }

    private static void aplicarDestaqueKpiSePresente(Region reg, List<String> classes) {
        String corTopo = null;
        if (classes.contains("kpi-card-blue")) corTopo = "#2563EB";
        else if (classes.contains("kpi-card-green")) corTopo = "#16A34A";
        else if (classes.contains("kpi-card-amber")) corTopo = "#F59E0B";
        else if (classes.contains("kpi-card-red")) corTopo = "#DC2626";

        if (corTopo != null) {
            reg.setBorder(new Border(new BorderStroke(
                    Color.web(corTopo), Color.web("#E2E8F0"), Color.web("#E2E8F0"), Color.web("#E2E8F0"),
                    BorderStrokeStyle.SOLID, BorderStrokeStyle.SOLID, BorderStrokeStyle.SOLID, BorderStrokeStyle.SOLID,
                    new CornerRadii(10), new BorderWidths(4, 1, 1, 1), Insets.EMPTY
            )));
        }
    }

    private static Background fundo(String hex, double raio) {
        return new Background(new BackgroundFill(Color.web(hex), new CornerRadii(raio), Insets.EMPTY));
    }

    private static Border borda(String hex, double raio) {
        return new Border(new BorderStroke(
                Color.web(hex), BorderStrokeStyle.SOLID, new CornerRadii(raio), new BorderWidths(1)));
    }
}
