package br.edu.unifan.estoqueti;

import br.edu.unifan.estoqueti.util.CatalogoInicialUtil;
import br.edu.unifan.estoqueti.util.H2ConsoleUtil;
import br.edu.unifan.estoqueti.util.JpaUtil;
import br.edu.unifan.estoqueti.util.TemaJavaUtil;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.Objects;

/**
 * Classe principal da interface gráfica JavaFX do sistema EstoqueTI.
 */
public class EstoqueTiApp extends Application {

    private static final String MAIN_FXML = "/fxml/MainLayout.fxml";

    public static void launchApp(String[] args) {
        launch(args);
    }

    @Override
    public void init() {
        JpaUtil.init("EstoqueTIPU");
        CatalogoInicialUtil.garantirCatalogoPadrao();
    }

    @Override
    public void start(Stage primaryStage) throws IOException {
        Parent root = FXMLLoader.load(Objects.requireNonNull(getClass().getResource(MAIN_FXML)));
        TemaJavaUtil.aplicar(root);
        Scene scene = new Scene(root, 1220, 760);

        primaryStage.setTitle("EstoqueTI — Gestão de Estoque de TI (VB Alimentos)");
        primaryStage.setMinWidth(1040);
        primaryStage.setMinHeight(660);
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    @Override
    public void stop() {
        H2ConsoleUtil.parar();
        JpaUtil.close();
    }
}
