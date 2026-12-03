package com.barbermanager.controller;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.layout.StackPane;

import java.io.IOException;
import java.util.List;

public class DashboardController {

    private static final String ESTILO_ATIVO = """
            -fx-background-color: #252118;
            -fx-text-fill: #D4A54C;
            -fx-font-weight: bold;
            -fx-border-color: #D4A54C;
            -fx-border-width: 0 0 0 3;
            -fx-alignment: CENTER_LEFT;
            -fx-padding: 11 14;
            -fx-background-radius: 6;
            -fx-cursor: hand;
            -fx-font-size: 14px;""";

    private static final String ESTILO_INATIVO = """
            -fx-background-color: transparent;
            -fx-text-fill: #9E9E9E;
            -fx-alignment: CENTER_LEFT;
            -fx-padding: 11 14;
            -fx-background-radius: 6;
            -fx-cursor: hand;
            -fx-font-size: 14px;""";

    @FXML private StackPane conteudoCentral;
    @FXML private Button btnClientes;
    @FXML private Button btnBarbeiros;
    @FXML private Button btnServicos;
    @FXML private Button btnAgendamentos;

    @FXML
    public void initialize() {
        abrirClientes();
    }

    @FXML
    private void abrirClientes() {
        destacarBotao(btnClientes);
        carregarTela("/view/cliente-view.fxml");
    }

    @FXML
    private void abrirBarbeiros() {
        destacarBotao(btnBarbeiros);
        carregarTela("/view/barbeiro-view.fxml");
    }

    @FXML
    private void abrirServicos() {
        destacarBotao(btnServicos);
        carregarTela("/view/servico-view.fxml");
    }

    @FXML
    private void abrirAgendamentos() {
        destacarBotao(btnAgendamentos);
        carregarTela("/view/agendamento-view.fxml");
    }

    private void destacarBotao(Button ativo) {
        for (Button btn : List.of(btnClientes, btnBarbeiros, btnServicos, btnAgendamentos)) {
            btn.setStyle(btn == ativo ? ESTILO_ATIVO : ESTILO_INATIVO);
        }
    }

    private void carregarTela(String caminhoFxml) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(caminhoFxml));
            Node tela = loader.load();
            conteudoCentral.getChildren().setAll(tela);
        } catch (IOException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Erro ao carregar tela");
            alert.setHeaderText("Falha ao abrir " + caminhoFxml);
            alert.setContentText(e.getMessage());
            alert.showAndWait();
        }
    }
}