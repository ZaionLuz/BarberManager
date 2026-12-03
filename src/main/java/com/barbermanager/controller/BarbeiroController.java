package com.barbermanager.controller;

import com.barbermanager.model.Barbeiro;
import com.barbermanager.service.BarbeiroService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;

import java.util.List;

public class BarbeiroController {

    @FXML private TextField txtNome;
    @FXML private TextField txtTelefone;
    @FXML private TextField txtEspecialidade;
    @FXML private CheckBox chkAtivo;
    @FXML private TextField txtBusca;
    @FXML private Label lblTotalBarbeiros;

    @FXML private TableView<Barbeiro> tabelaBarbeiros;
    @FXML private TableColumn<Barbeiro, Integer> colId;
    @FXML private TableColumn<Barbeiro, String> colNome;
    @FXML private TableColumn<Barbeiro, String> colTelefone;
    @FXML private TableColumn<Barbeiro, String> colEspecialidade;
    @FXML private TableColumn<Barbeiro, String> colStatus;

    private final BarbeiroService barbeiroService = new BarbeiroService();
    private final ObservableList<Barbeiro> listaMaster = FXCollections.observableArrayList();
    private Barbeiro barbeiroEmEdicao = null;

    @FXML
    public void initialize() {
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colNome.setCellValueFactory(new PropertyValueFactory<>("nome"));
        colTelefone.setCellValueFactory(new PropertyValueFactory<>("telefone"));
        colEspecialidade.setCellValueFactory(cell -> {
            String esp = cell.getValue().getEspecialidade();
            return new SimpleStringProperty(esp == null || esp.isBlank() ? "—" : esp);
        });
        colStatus.setCellValueFactory(cell ->
                new SimpleStringProperty(cell.getValue().isAtivo() ? "Ativo" : "Inativo"));

        FilteredList<Barbeiro> listaFiltrada = new FilteredList<>(listaMaster, p -> true);
        txtBusca.textProperty().addListener((obs, antigo, novo) -> {
            String termo = novo == null ? "" : novo.toLowerCase().trim();
            listaFiltrada.setPredicate(b -> {
                if (termo.isEmpty()) return true;
                String esp = b.getEspecialidade() == null ? "" : b.getEspecialidade().toLowerCase();
                return b.getNome().toLowerCase().contains(termo)
                        || b.getTelefone().toLowerCase().contains(termo)
                        || esp.contains(termo);
            });
        });

        tabelaBarbeiros.setItems(listaFiltrada);
        carregarBarbeiros();
    }

    @FXML
    private void salvarBarbeiro() {
        try {
            if (barbeiroEmEdicao != null) {
                barbeiroService.atualizarBarbeiro(
                        barbeiroEmEdicao.getId(),
                        txtNome.getText(),
                        txtTelefone.getText(),
                        txtEspecialidade.getText(),
                        chkAtivo.isSelected()
                );
                mostrarAlerta(Alert.AlertType.INFORMATION, "Sucesso", "Barbeiro atualizado com sucesso!");
            } else {
                Barbeiro novo = barbeiroService.cadastrarBarbeiro(
                        txtNome.getText(),
                        txtTelefone.getText(),
                        txtEspecialidade.getText()
                );
                if (!chkAtivo.isSelected()) {
                    barbeiroService.alterarAtivo(novo.getId(), false);
                }
                mostrarAlerta(Alert.AlertType.INFORMATION, "Sucesso", "Barbeiro cadastrado com sucesso!");
            }
            limparCampos();
            carregarBarbeiros();
        } catch (Exception e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Erro ao Salvar", e.getMessage());
        }
    }

    @FXML
    private void carregarBarbeiros() {
        try {
            List<Barbeiro> barbeiros = barbeiroService.listarBarbeiros();
            listaMaster.setAll(barbeiros);
            long ativos = barbeiros.stream().filter(Barbeiro::isAtivo).count();
            lblTotalBarbeiros.setText(ativos + " ativos / " + barbeiros.size() + " total");
        } catch (Exception e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Erro de Consulta", e.getMessage());
        }
    }

    @FXML
    private void prepararEdicao() {
        Barbeiro selecionado = tabelaBarbeiros.getSelectionModel().getSelectedItem();
        if (selecionado == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Atenção", "Selecione um barbeiro na tabela para editar.");
            return;
        }
        barbeiroEmEdicao = selecionado;
        txtNome.setText(selecionado.getNome());
        txtTelefone.setText(selecionado.getTelefone());
        txtEspecialidade.setText(selecionado.getEspecialidade() == null ? "" : selecionado.getEspecialidade());
        chkAtivo.setSelected(selecionado.isAtivo());
    }

    @FXML
    private void alternarStatus() {
        Barbeiro selecionado = tabelaBarbeiros.getSelectionModel().getSelectedItem();
        if (selecionado == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Atenção", "Selecione um barbeiro na tabela para alterar o status.");
            return;
        }
        try {
            barbeiroService.alterarAtivo(selecionado.getId(), !selecionado.isAtivo());
            carregarBarbeiros();
        } catch (Exception e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Erro ao Alterar Status", e.getMessage());
        }
    }

    @FXML
    private void excluirSelecionado() {
        Barbeiro selecionado = tabelaBarbeiros.getSelectionModel().getSelectedItem();
        if (selecionado == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Atenção", "Selecione um barbeiro na tabela para excluir.");
            return;
        }
        Alert confirmacao = new Alert(Alert.AlertType.CONFIRMATION);
        confirmacao.setTitle("Confirmar exclusão");
        confirmacao.setHeaderText(null);
        confirmacao.setContentText("Deseja realmente excluir o barbeiro " + selecionado.getNome() + "?");
        if (confirmacao.showAndWait().filter(r -> r == ButtonType.OK).isEmpty()) {
            return;
        }
        try {
            barbeiroService.excluirBarbeiro(selecionado.getId());
            limparCampos();
            carregarBarbeiros();
        } catch (Exception e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Erro ao Excluir", e.getMessage());
        }
    }

    @FXML
    private void limparCampos() {
        barbeiroEmEdicao = null;
        txtNome.clear();
        txtTelefone.clear();
        txtEspecialidade.clear();
        chkAtivo.setSelected(true);
        tabelaBarbeiros.getSelectionModel().clearSelection();
    }

    private void mostrarAlerta(Alert.AlertType tipo, String titulo, String mensagem) {
        Alert alert = new Alert(tipo);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensagem);
        alert.showAndWait();
    }
}