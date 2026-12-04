package br.edu.unifan.estoqueti.util;

import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;

import java.util.Optional;

/**
 * Centraliza alertas, confirmações e diálogos de ação rápida na interface JavaFX.
 */
public final class AlertUtil {

    public enum AcaoLinha {
        EDITAR,
        COPIAR,
        APAGAR,
        CANCELAR
    }

    private AlertUtil() {
    }

    public static void info(String titulo, String mensagem) {
        mostrar(Alert.AlertType.INFORMATION, titulo, mensagem);
    }

    public static void aviso(String titulo, String mensagem) {
        mostrar(Alert.AlertType.WARNING, titulo, mensagem);
    }

    public static void erro(String titulo, String mensagem) {
        mostrar(Alert.AlertType.ERROR, titulo, mensagem);
    }

    public static boolean confirmar(String titulo, String mensagem) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensagem);
        Optional<ButtonType> result = alert.showAndWait();
        return result.isPresent() && result.get() == ButtonType.OK;
    }

    public static AcaoLinha escolherAcaoLinha(String titulo, String descricao) {
        Alert alert = new Alert(Alert.AlertType.NONE);
        alert.setTitle(titulo);
        alert.setHeaderText(descricao);
        alert.setContentText("Escolha o que deseja fazer com o registro selecionado:");

        ButtonType btnEditar = new ButtonType("Editar");
        ButtonType btnCopiar = new ButtonType("Copiar p/ próxima linha");
        ButtonType btnApagar = new ButtonType("Apagar");
        ButtonType btnCancelar = new ButtonType("Cancelar", ButtonBar.ButtonData.CANCEL_CLOSE);

        alert.getButtonTypes().setAll(btnEditar, btnCopiar, btnApagar, btnCancelar);
        Optional<ButtonType> escolha = alert.showAndWait();
        if (escolha.isEmpty()) return AcaoLinha.CANCELAR;
        if (escolha.get() == btnEditar) return AcaoLinha.EDITAR;
        if (escolha.get() == btnCopiar) return AcaoLinha.COPIAR;
        if (escolha.get() == btnApagar) return AcaoLinha.APAGAR;
        return AcaoLinha.CANCELAR;
    }

    private static void mostrar(Alert.AlertType tipo, String titulo, String mensagem) {
        Alert alert = new Alert(tipo);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensagem);
        alert.showAndWait();
    }
}
