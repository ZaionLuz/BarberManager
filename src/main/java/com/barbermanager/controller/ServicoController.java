package com.barbermanager.controller;

import com.barbermanager.model.Servico;
import com.barbermanager.service.ServicoService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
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
    @FXML private Button btnSalvar;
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
        final Servico emEdicao = servicoEmEdicao;
        final String nome = txtNome.getText();
        final String preco = txtPreco.getText();
        final String duracao = txtDuracao.getText();
        Tarefas.executar(() -> {
            if (emEdicao != null) {
                servicoService.atualizarServico(emEdicao.getId(), nome, preco, duracao);
                return "Serviço atualizado com sucesso!";
            }
            servicoService.cadastrarServico(nome, preco, duracao);
            return "Serviço cadastrado com sucesso!";
        }, mensagem -> {
            mostrarAlerta(Alert.AlertType.INFORMATION, "Sucesso", mensagem);
            limparCampos();
            carregarServicos();
        }, erro -> mostrarAlerta(Alert.AlertType.ERROR, "Erro ao Salvar", erro), btnSalvar);
    }

    @FXML
    private void carregarServicos() {
        Tarefas.executar(servicoService::listarServicos, servicos -> {
            listaMaster.setAll(servicos);
            int total = servicos.size();
            lblTotalServicos.setText(total + (total == 1 ? " serviço" : " serviços"));
        }, erro -> mostrarAlerta(Alert.AlertType.ERROR, "Erro de Consulta", erro), tabelaServicos);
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
        final int id = selecionado.getId();
        Tarefas.executar(() -> {
            servicoService.excluirServico(id);
            return null;
        }, ok -> {
            limparCampos();
            carregarServicos();
        }, erro -> mostrarAlerta(Alert.AlertType.ERROR, "Erro ao Excluir", erro), tabelaServicos);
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