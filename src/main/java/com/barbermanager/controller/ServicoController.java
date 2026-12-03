package com.barbermanager.controller;

import com.barbermanager.model.Servico;
import com.barbermanager.service.ServicoService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;

import java.util.List;

public class ServicoController {

    @FXML private TextField txtNome;
    @FXML private TextField txtPreco;
    @FXML private TextField txtDuracao;
    @FXML private TextField txtBusca;
    @FXML private Label lblTotalServicos;

    @FXML private TableView<Servico> tabelaServicos;
    @FXML private TableColumn<Servico, Integer> colId;
    @FXML private TableColumn<Servico, String> colNome;
    @FXML private TableColumn<Servico, String> colPreco;
    @FXML private TableColumn<Servico, String> colDuracao;

    private final ServicoService servicoService = new ServicoService();
    private final ObservableList<Servico> listaMaster = FXCollections.observableArrayList();
    private Servico servicoEmEdicao = null;

    @FXML
    public void initialize() {
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colNome.setCellValueFactory(new PropertyValueFactory<>("nome"));
        colPreco.setCellValueFactory(new PropertyValueFactory<>("precoFormatado"));
        colDuracao.setCellValueFactory(cell ->
                new SimpleStringProperty(cell.getValue().getDuracaoMinutos() + " min"));

        FilteredList<Servico> listaFiltrada = new FilteredList<>(listaMaster, p -> true);
        txtBusca.textProperty().addListener((obs, antigo, novo) -> {
            String termo = novo == null ? "" : novo.toLowerCase().trim();
            listaFiltrada.setPredicate(s -> {
                if (termo.isEmpty()) return true;
                return s.getNome().toLowerCase().contains(termo);
            });
        });

        tabelaServicos.setItems(listaFiltrada);
        carregarServicos();
    }

    @FXML
    private void salvarServico() {
        try {
            if (servicoEmEdicao != null) {
                servicoService.atualizarServico(
                        servicoEmEdicao.getId(),
                        txtNome.getText(),
                        txtPreco.getText(),
                        txtDuracao.getText()
                );
                mostrarAlerta(Alert.AlertType.INFORMATION, "Sucesso", "Serviço atualizado com sucesso!");
            } else {
                servicoService.cadastrarServico(
                        txtNome.getText(),
                        txtPreco.getText(),
                        txtDuracao.getText()
                );
                mostrarAlerta(Alert.AlertType.INFORMATION, "Sucesso", "Serviço cadastrado com sucesso!");
            }
            limparCampos();
            carregarServicos();
        } catch (Exception e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Erro ao Salvar", e.getMessage());
        }
    }

    @FXML
    private void carregarServicos() {
        try {
            List<Servico> servicos = servicoService.listarServicos();
            listaMaster.setAll(servicos);
            int total = servicos.size();
            lblTotalServicos.setText(total + (total == 1 ? " serviço" : " serviços"));
        } catch (Exception e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Erro de Consulta", e.getMessage());
        }
    }

    @FXML
    private void prepararEdicao() {
        Servico selecionado = tabelaServicos.getSelectionModel().getSelectedItem();
        if (selecionado == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Atenção", "Selecione um serviço na tabela para editar.");
            return;
        }
        servicoEmEdicao = selecionado;
        txtNome.setText(selecionado.getNome());
        txtPreco.setText(selecionado.getPreco().toPlainString().replace(".", ","));
        txtDuracao.setText(String.valueOf(selecionado.getDuracaoMinutos()));
    }

    @FXML
    private void excluirSelecionado() {
        Servico selecionado = tabelaServicos.getSelectionModel().getSelectedItem();
        if (selecionado == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Atenção", "Selecione um serviço na tabela para excluir.");
            return;
        }
        Alert confirmacao = new Alert(Alert.AlertType.CONFIRMATION);
        confirmacao.setTitle("Confirmar exclusão");
        confirmacao.setHeaderText(null);
        confirmacao.setContentText("Deseja realmente excluir o serviço " + selecionado.getNome() + "?");
        if (confirmacao.showAndWait().filter(r -> r == ButtonType.OK).isEmpty()) {
            return;
        }
        try {
            servicoService.excluirServico(selecionado.getId());
            limparCampos();
            carregarServicos();
        } catch (Exception e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Erro ao Excluir", e.getMessage());
        }
    }

    @FXML
    private void limparCampos() {
        servicoEmEdicao = null;
        txtNome.clear();
        txtPreco.clear();
        txtDuracao.clear();
        tabelaServicos.getSelectionModel().clearSelection();
    }

    private void mostrarAlerta(Alert.AlertType tipo, String titulo, String mensagem) {
        Alert alert = new Alert(tipo);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensagem);
        alert.showAndWait();
    }
}