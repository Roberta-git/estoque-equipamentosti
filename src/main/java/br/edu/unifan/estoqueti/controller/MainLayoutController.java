package br.edu.unifan.estoqueti.controller;

import br.edu.unifan.estoqueti.util.AlertUtil;
import br.edu.unifan.estoqueti.util.TemaJavaUtil;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.layout.StackPane;

import java.io.IOException;
import java.util.List;
import java.util.Objects;

/**
 * Controla a navegação lateral entre as telas do sistema.
 */
public class MainLayoutController {

    @FXML private StackPane conteudoPrincipal;
    @FXML private Button btnDashboard;
    @FXML private Button btnEstoque;
    @FXML private Button btnMovimentacoes;
    @FXML private Button btnCadastros;
    @FXML private Button btnRelatorios;

    private List<Button> botoesNavegacao;

    @FXML
    public void initialize() {
        botoesNavegacao = List.of(btnDashboard, btnEstoque, btnMovimentacoes, btnCadastros, btnRelatorios);
        if (conteudoPrincipal.getParent() instanceof Parent root) {
            TemaJavaUtil.aplicar(root);
        }
        abrirDashboard();
    }

    @FXML
    public void abrirDashboard() {
        carregarTela("/fxml/DashboardView.fxml", btnDashboard);
    }

    @FXML
    public void abrirEstoque() {
        carregarTela("/fxml/ItemEstoqueView.fxml", btnEstoque);
    }

    @FXML
    public void abrirMovimentacoes() {
        carregarTela("/fxml/MovimentacaoView.fxml", btnMovimentacoes);
    }

    @FXML
    public void abrirCadastros() {
        carregarTela("/fxml/CadastrosAuxiliaresView.fxml", btnCadastros);
    }

    @FXML
    public void abrirRelatorios() {
        carregarTela("/fxml/RelatorioBackupView.fxml", btnRelatorios);
    }

    private void carregarTela(String fxmlPath, Button botaoAtivo) {
        try {
            Node view = FXMLLoader.load(Objects.requireNonNull(getClass().getResource(fxmlPath)));
            if (view instanceof Parent parent) {
                TemaJavaUtil.aplicar(parent);
            }
            conteudoPrincipal.getChildren().setAll(view);
            atualizarEstiloBotao(botaoAtivo);
        } catch (IOException e) {
            AlertUtil.erro("Erro de Navegação", "Não foi possível carregar a tela: " + e.getMessage());
        }
    }

    private void atualizarEstiloBotao(Button ativo) {
        for (Button btn : botoesNavegacao) {
            btn.getStyleClass().remove("nav-button-active");
            boolean ehAtivo = btn == ativo;
            if (ehAtivo) {
                btn.getStyleClass().add("nav-button-active");
            }
            TemaJavaUtil.aplicarBotaoNavegacao(btn, ehAtivo);
        }
    }
}
