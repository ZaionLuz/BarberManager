package com.barbermanager;

import com.barbermanager.config.LogConfig;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Stage;

import java.util.logging.Level;
import java.util.logging.Logger;

public class MainApp extends Application {

    private static final Logger LOGGER = Logger.getLogger(MainApp.class.getName());

    @Override
    public void start(Stage stage) {
        LogConfig.iniciar();
        // Qualquer erro não tratado vai para o log e o usuário recebe um aviso, em vez de falhar em silêncio.
        Thread.setDefaultUncaughtExceptionHandler((thread, erro) -> {
            LOGGER.log(Level.SEVERE, "Erro não tratado na thread " + thread.getName(), erro);
            if (Platform.isFxApplicationThread()) {
                mostrarErro("Ocorreu um erro inesperado",
                        "O erro foi registrado no arquivo de log (pasta logs). Tente repetir a operação; "
                                + "se continuar, reinicie o sistema.");
            }
        });

        try {
            FXMLLoader loader = new FXMLLoader(MainApp.class.getResource("/view/main-view.fxml"));
            Scene scene = new Scene(loader.load(), 900, 550);
            stage.setTitle("BarberManager");
            stage.setScene(scene);
            stage.show();
            LOGGER.info("BarberManager iniciado.");
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Falha ao iniciar o BarberManager", e);
            mostrarErro("Não foi possível iniciar o BarberManager",
                    "Falha ao carregar a tela inicial. Reinstale ou atualize o programa e, se o problema "
                            + "continuar, consulte o arquivo de log na pasta logs.\n\nDetalhe: " + e.getMessage());
            Platform.exit();
        }
    }

    private static void mostrarErro(String titulo, String mensagem) {
        Alert alerta = new Alert(Alert.AlertType.ERROR);
        alerta.setTitle("BarberManager");
        alerta.setHeaderText(titulo);
        alerta.setContentText(mensagem);
        alerta.showAndWait();
    }

    public static void main(String[] args) {
        LogConfig.iniciar();
        launch(args);
    }
}
