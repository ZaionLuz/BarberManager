package com.barbermanager.controller;

import com.barbermanager.model.Agendamento;
import com.barbermanager.model.Barbeiro;
import com.barbermanager.model.Cliente;
import com.barbermanager.model.Servico;
import com.barbermanager.model.StatusAgendamento;
import com.barbermanager.service.AgendamentoService;
import com.barbermanager.service.BarbeiroService;
import com.barbermanager.service.ClienteService;
import com.barbermanager.service.ServicoService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

public class AgendamentoController {

    /** Tudo que a tela precisa do banco, carregado de uma vez em segundo plano. */
    private record Dados(List<Cliente> clientes, List<Barbeiro> barbeiros,
                         List<Servico> servicos, List<Agendamento> agendamentos) {
    }

    private static final DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("H:mm");

    @FXML private ComboBox<Cliente> cbCliente;
    @FXML private ComboBox<Barbeiro> cbBarbeiro;
    @FXML private ComboBox<Servico> cbServico;
    @FXML private DatePicker dpData;
    @FXML private TextField txtHora;
    @FXML private TextField txtObservacao;
    @FXML private Button btnSalvar;
    @FXML private TextField txtBusca;
    @FXML private Label lblTotalAgendamentos;

    @FXML private TableView<Agendamento> tabelaAgendamentos;
    @FXML private TableColumn<Agendamento, String> colDataHora;
    @FXML private TableColumn<Agendamento, String> colCliente;
    @FXML private TableColumn<Agendamento, String> colBarbeiro;
    @FXML private TableColumn<Agendamento, String> colServico;
    @FXML private TableColumn<Agendamento, String> colStatus;
    @FXML private TableColumn<Agendamento, String> colObservacao;

    private final AgendamentoService agendamentoService = new AgendamentoService();
    private final ClienteService clienteService = new ClienteService();
    private final BarbeiroService barbeiroService = new BarbeiroService();
    private final ServicoService servicoService = new ServicoService();

    private final ObservableList<Agendamento> listaMaster = FXCollections.observableArrayList();
    private Agendamento agendamentoEmEdicao = null;

    @FXML
    public void initialize() {
        colDataHora.setCellValueFactory(new PropertyValueFactory<>("dataHoraFormatada"));
        colCliente.setCellValueFactory(new PropertyValueFactory<>("nomeCliente"));
        colBarbeiro.setCellValueFactory(new PropertyValueFactory<>("nomeBarbeiro"));
        colServico.setCellValueFactory(new PropertyValueFactory<>("nomeServico"));
        colStatus.setCellValueFactory(cell ->
                new SimpleStringProperty(cell.getValue().getStatus().getRotulo()));
        colObservacao.setCellValueFactory(cell -> {
            String obs = cell.getValue().getObservacao();
            return new SimpleStringProperty(obs == null || obs.isBlank() ? "—" : obs);
        });

        FilteredList<Agendamento> listaFiltrada = new FilteredList<>(listaMaster, p -> true);
        txtBusca.textProperty().addListener((obs, antigo, novo) -> {
            String termo = novo == null ? "" : novo.toLowerCase().trim();
            listaFiltrada.setPredicate(a -> {
                if (termo.isEmpty()) return true;
                return a.getNomeCliente().toLowerCase().contains(termo)
                        || a.getNomeBarbeiro().toLowerCase().contains(termo)
                        || a.getNomeServico().toLowerCase().contains(termo)
                        || a.getStatus().getRotulo().toLowerCase().contains(termo)
                        || a.getDataHoraFormatada().contains(termo);
            });
        });

        tabelaAgendamentos.setItems(listaFiltrada);
        carregarTudo();
    }

    @FXML
    private void carregarTudo() {
        Tarefas.executar(() -> new Dados(
                clienteService.listarClientes(),
                barbeiroService.listarAtivos(),
                servicoService.listarServicos(),
                agendamentoService.listarAgendamentos()), dados -> {
            cbCliente.setItems(FXCollections.observableArrayList(dados.clientes()));
            cbBarbeiro.setItems(FXCollections.observableArrayList(dados.barbeiros()));
            cbServico.setItems(FXCollections.observableArrayList(dados.servicos()));
            listaMaster.setAll(dados.agendamentos());
            long ativos = dados.agendamentos().stream()
                    .filter(a -> a.getStatus() == StatusAgendamento.AGENDADO)
                    .count();
            lblTotalAgendamentos.setText(ativos + (ativos == 1 ? " agendado" : " agendados"));
        }, erro -> mostrarAlerta(Alert.AlertType.ERROR, "Erro ao Carregar", erro), tabelaAgendamentos);
    }

    @FXML
    private void salvarAgendamento() {
        LocalDate data = dpData.getValue();
        LocalTime hora = parseHora(txtHora.getText());
        if (data == null || hora == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Atenção", "Informe a data e um horário válido (ex: 14:30).");
            return;
        }
        final LocalDateTime dataHora = LocalDateTime.of(data, hora);
        final Agendamento emEdicao = agendamentoEmEdicao;
        final Cliente cliente = cbCliente.getValue();
        final Barbeiro barbeiro = cbBarbeiro.getValue();
        final Servico servico = cbServico.getValue();
        final String observacao = txtObservacao.getText();
        Tarefas.executar(() -> {
            if (emEdicao != null) {
                agendamentoService.reagendar(emEdicao.getId(), cliente, barbeiro, servico, dataHora, observacao);
                return "Agendamento atualizado com sucesso!";
            }
            agendamentoService.agendar(cliente, barbeiro, servico, dataHora, observacao);
            return "Agendamento realizado com sucesso!";
        }, mensagem -> {
            mostrarAlerta(Alert.AlertType.INFORMATION, "Sucesso", mensagem);
            limparCampos();
            carregarTudo();
        }, erro -> mostrarAlerta(Alert.AlertType.ERROR, "Erro no Agendamento", erro), btnSalvar);
    }

    @FXML
    private void prepararEdicao() {
        Agendamento selecionado = tabelaAgendamentos.getSelectionModel().getSelectedItem();
        if (selecionado == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Atenção", "Selecione um agendamento na tabela para reagendar.");
            return;
        }
        agendamentoEmEdicao = selecionado;
        cbCliente.setValue(selecionado.getCliente());
        cbBarbeiro.setValue(selecionado.getBarbeiro());
        cbServico.setValue(selecionado.getServico());
        dpData.setValue(selecionado.getDataHora().toLocalDate());
        txtHora.setText(selecionado.getDataHora().toLocalTime().format(DateTimeFormatter.ofPattern("HH:mm")));
        txtObservacao.setText(selecionado.getObservacao() == null ? "" : selecionado.getObservacao());
    }

    @FXML
    private void concluirSelecionado() {
        Agendamento selecionado = tabelaAgendamentos.getSelectionModel().getSelectedItem();
        if (selecionado == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Atenção", "Selecione um agendamento na tabela para concluir.");
            return;
        }
        final int id = selecionado.getId();
        Tarefas.executar(() -> {
            agendamentoService.concluir(id);
            return null;
        }, ok -> {
            carregarTudo();
            mostrarAlerta(Alert.AlertType.INFORMATION, "Concluído", "Atendimento marcado como concluído!");
        }, erro -> mostrarAlerta(Alert.AlertType.ERROR, "Não foi possível concluir", erro), tabelaAgendamentos);
    }

    @FXML
    private void cancelarSelecionado() {
        Agendamento selecionado = tabelaAgendamentos.getSelectionModel().getSelectedItem();
        if (selecionado == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Atenção", "Selecione um agendamento na tabela para cancelar.");
            return;
        }
        Alert confirmacao = new Alert(Alert.AlertType.CONFIRMATION);
        confirmacao.setTitle("Cancelar agendamento");
        confirmacao.setHeaderText(null);
        confirmacao.setContentText("Deseja cancelar o agendamento de " + selecionado.getNomeCliente() + "?");
        if (confirmacao.showAndWait().filter(r -> r == ButtonType.OK).isEmpty()) {
            return;
        }
        final int id = selecionado.getId();
        Tarefas.executar(() -> {
            agendamentoService.cancelar(id);
            return null;
        }, ok -> carregarTudo(),
                erro -> mostrarAlerta(Alert.AlertType.ERROR, "Erro ao Cancelar", erro), tabelaAgendamentos);
    }

    @FXML
    private void excluirSelecionado() {
        Agendamento selecionado = tabelaAgendamentos.getSelectionModel().getSelectedItem();
        if (selecionado == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Atenção", "Selecione um agendamento na tabela para excluir.");
            return;
        }
        Alert confirmacao = new Alert(Alert.AlertType.CONFIRMATION);
        confirmacao.setTitle("Confirmar exclusão");
        confirmacao.setHeaderText(null);
        confirmacao.setContentText("Deseja excluir definitivamente este registro da agenda?");
        if (confirmacao.showAndWait().filter(r -> r == ButtonType.OK).isEmpty()) {
            return;
        }
        final int id = selecionado.getId();
        Tarefas.executar(() -> {
            agendamentoService.excluir(id);
            return null;
        }, ok -> {
            limparCampos();
            carregarTudo();
        }, erro -> mostrarAlerta(Alert.AlertType.ERROR, "Erro ao Excluir", erro), tabelaAgendamentos);
    }

    @FXML
    private void limparCampos() {
        agendamentoEmEdicao = null;
        cbCliente.getSelectionModel().clearSelection();
        cbBarbeiro.getSelectionModel().clearSelection();
        cbServico.getSelectionModel().clearSelection();
        dpData.setValue(null);
        txtHora.clear();
        txtObservacao.clear();
        tabelaAgendamentos.getSelectionModel().clearSelection();
    }

    private LocalTime parseHora(String texto) {
        if (texto == null || texto.isBlank()) return null;
        try {
            return LocalTime.parse(texto.trim(), FORMATO_HORA);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private void mostrarAlerta(Alert.AlertType tipo, String titulo, String mensagem) {
        Alert alert = new Alert(tipo);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensagem);
        alert.showAndWait();
    }
}