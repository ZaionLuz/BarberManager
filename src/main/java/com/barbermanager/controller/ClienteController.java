package com.barbermanager.controller;

import com.barbermanager.model.Cliente;
import com.barbermanager.service.AgendamentoService;
import com.barbermanager.service.ClienteService;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.beans.property.SimpleStringProperty;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.control.Label;

import java.util.List;

public class ClienteController {

    @FXML private TextField txtNome;
    @FXML private TextField txtTelefone;
    @FXML private TextField txtEmail;
    @FXML private Button btnSalvar;
    @FXML private TextField txtBusca;

    @FXML private TableView<Cliente> tabelaClientes;
    @FXML private TableColumn<Cliente, Integer> colId;
    @FXML private TableColumn<Cliente, String> colNome;
    @FXML private TableColumn<Cliente, String> colTelefone;
    @FXML private TableColumn<Cliente, String> colEmail;

    private final ClienteService clienteService = new ClienteService();
    private final AgendamentoService agendamentoService = new AgendamentoService();
    private final ObservableList<Cliente> listaMaster = FXCollections.observableArrayList();
    private Cliente clienteEmEdicao = null;

    @FXML
    public void initialize() {
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colNome.setCellValueFactory(new PropertyValueFactory<>("nome"));
        colTelefone.setCellValueFactory(new PropertyValueFactory<>("telefone"));
        colEmail.setCellValueFactory(cell -> {
            String email = cell.getValue().getEmail();
            return new SimpleStringProperty(email == null || email.isBlank() ? "—" : email);
        });

        FilteredList<Cliente> listaFiltrada = new FilteredList<>(listaMaster, p -> true);
        txtBusca.textProperty().addListener((obs, antigo, novo) -> {
            String termo = novo == null ? "" : novo.toLowerCase().trim();
            listaFiltrada.setPredicate(cliente -> {
                if (termo.isEmpty()) return true;
                String email = cliente.getEmail() == null ? "" : cliente.getEmail().toLowerCase();
                return cliente.getNome().toLowerCase().contains(termo)
                        || cliente.getTelefone().toLowerCase().contains(termo)
                        || email.contains(termo);
            });
        });

        tabelaClientes.setItems(listaFiltrada);
        carregarClientes();
    }

    @FXML
    private void salvarCliente() {
        // Lê os campos aqui (thread da tela); o acesso ao banco roda em segundo plano.
        final Cliente emEdicao = clienteEmEdicao;
        final String nome = txtNome.getText();
        final String telefone = txtTelefone.getText();
        final String email = txtEmail.getText();
        Tarefas.executar(() -> {
            if (emEdicao != null) {
                clienteService.atualizarCliente(emEdicao.getId(), nome, telefone, email);
                return "Cliente atualizado com sucesso!";
            }
            clienteService.cadastrarCliente(nome, telefone, email);
            return "Cliente cadastrado com sucesso!";
        }, mensagem -> {
            mostrarAlerta(Alert.AlertType.INFORMATION, "Sucesso", mensagem);
            limparCampos();
            carregarClientes();
        }, erro -> mostrarAlerta(Alert.AlertType.ERROR, "Erro ao Salvar", erro), btnSalvar);
    }

    @FXML
    private void carregarClientes() {
        Tarefas.executar(clienteService::listarClientes, clientes -> {
            listaMaster.setAll(clientes);
            int total = clientes.size();
            lblTotalClientes.setText(total + (total == 1 ? " cliente" : " clientes"));
        }, erro -> mostrarAlerta(Alert.AlertType.ERROR, "Erro de Consulta", erro), tabelaClientes);
    }

    @FXML
    private void prepararEdicao() {
        Cliente selecionado = tabelaClientes.getSelectionModel().getSelectedItem();
        if (selecionado == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Atenção", "Selecione um cliente na tabela para editar.");
            return;
        }
        clienteEmEdicao = selecionado;
        txtNome.setText(selecionado.getNome());
        txtTelefone.setText(selecionado.getTelefone());
        txtEmail.setText(selecionado.getEmail() == null ? "" : selecionado.getEmail());
    }

    @FXML
    private void verHistorico() {
        Cliente selecionado = tabelaClientes.getSelectionModel().getSelectedItem();
        if (selecionado == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Atenção", "Selecione um cliente na tabela para ver o histórico.");
            return;
        }
        final int id = selecionado.getId();
        Tarefas.executar(() -> agendamentoService.historicoDoCliente(id),
                historico -> HistoricoClienteDialog.abrir(selecionado, historico),
                erro -> mostrarAlerta(Alert.AlertType.ERROR, "Erro de Consulta", erro), tabelaClientes);
    }

    @FXML
    private void excluirSelecionado() {
        Cliente selecionado = tabelaClientes.getSelectionModel().getSelectedItem();
        if (selecionado == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Atenção", "Selecione um cliente na tabela para excluir.");
            return;
        }
        Alert confirmacao = new Alert(Alert.AlertType.CONFIRMATION);
        confirmacao.setTitle("Confirmar exclusão");
        confirmacao.setHeaderText(null);
        confirmacao.setContentText("Deseja realmente excluir o cliente " + selecionado.getNome() + "?");
        if (confirmacao.showAndWait().filter(r -> r == ButtonType.OK).isEmpty()) {
            return;
        }
        final int id = selecionado.getId();
        Tarefas.executar(() -> {
            clienteService.excluirCliente(id);
            return null;
        }, ok -> {
            limparCampos();
            carregarClientes();
        }, erro -> mostrarAlerta(Alert.AlertType.ERROR, "Erro ao Excluir", erro), tabelaClientes);
    }

    @FXML
    private void limparCampos() {
        clienteEmEdicao = null;
        txtNome.clear();
        txtTelefone.clear();
        txtEmail.clear();
        tabelaClientes.getSelectionModel().clearSelection();
    }

    @FXML
    private Label lblTotalClientes;

    private void mostrarAlerta(Alert.AlertType tipo, String titulo, String mensagem) {
        Alert alert = new Alert(tipo);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensagem);
        alert.showAndWait();
    }
}