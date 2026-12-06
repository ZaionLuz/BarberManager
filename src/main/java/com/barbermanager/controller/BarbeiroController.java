package com.barbermanager.controller;

import com.barbermanager.model.Barbeiro;
import com.barbermanager.service.BarbeiroService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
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
    @FXML private Button btnSalvar;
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
        final Barbeiro emEdicao = barbeiroEmEdicao;
        final String nome = txtNome.getText();
        final String telefone = txtTelefone.getText();
        final String especialidade = txtEspecialidade.getText();
        final boolean ativo = chkAtivo.isSelected();
        Tarefas.executar(() -> {
            if (emEdicao != null) {
                barbeiroService.atualizarBarbeiro(emEdicao.getId(), nome, telefone, especialidade, ativo);
                return "Barbeiro atualizado com sucesso!";
            }
            // Cadastra já com o status escolhido, numa única gravação.
            barbeiroService.cadastrarBarbeiro(nome, telefone, especialidade, ativo);
            return "Barbeiro cadastrado com sucesso!";
        }, mensagem -> {
            mostrarAlerta(Alert.AlertType.INFORMATION, "Sucesso", mensagem);
            limparCampos();
            carregarBarbeiros();
        }, erro -> mostrarAlerta(Alert.AlertType.ERROR, "Erro ao Salvar", erro), btnSalvar);
    }

    @FXML
    private void carregarBarbeiros() {
        Tarefas.executar(barbeiroService::listarBarbeiros, barbeiros -> {
            listaMaster.setAll(barbeiros);
            long ativos = barbeiros.stream().filter(Barbeiro::isAtivo).count();
            lblTotalBarbeiros.setText(ativos + " ativos / " + barbeiros.size() + " total");
        }, erro -> mostrarAlerta(Alert.AlertType.ERROR, "Erro de Consulta", erro), tabelaBarbeiros);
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
        final int id = selecionado.getId();
        final boolean novoStatus = !selecionado.isAtivo();
        Tarefas.executar(() -> {
            barbeiroService.alterarAtivo(id, novoStatus);
            return null;
        }, ok -> carregarBarbeiros(),
                erro -> mostrarAlerta(Alert.AlertType.ERROR, "Erro ao Alterar Status", erro), tabelaBarbeiros);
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
        final int id = selecionado.getId();
        Tarefas.executar(() -> {
            barbeiroService.excluirBarbeiro(id);
            return null;
        }, ok -> {
            limparCampos();
            carregarBarbeiros();
        }, erro -> mostrarAlerta(Alert.AlertType.ERROR, "Erro ao Excluir", erro), tabelaBarbeiros);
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