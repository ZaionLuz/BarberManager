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

    private static final DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("H:mm");

    @FXML private ComboBox<Cliente> cbCliente;
    @FXML private ComboBox<Barbeiro> cbBarbeiro;
    @FXML private ComboBox<Servico> cbServico;
    @FXML private DatePicker dpData;
    @FXML private TextField txtHora;
    @FXML private TextField txtObservacao;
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
        try {
            cbCliente.setItems(FXCollections.observableArrayList(clienteService.listarClientes()));
            cbBarbeiro.setItems(FXCollections.observableArrayList(barbeiroService.listarAtivos()));
            cbServico.setItems(FXCollections.observableArrayList(servicoService.listarServicos()));

            List<Agendamento> agendamentos = agendamentoService.listarAgendamentos();
            listaMaster.setAll(agendamentos);

            long ativos = agendamentos.stream()
                    .filter(a -> a.getStatus() == StatusAgendamento.AGENDADO)
                    .count();
            lblTotalAgendamentos.setText(ativos + (ativos == 1 ? " agendado" : " agendados"));
        } catch (Exception e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Erro ao Carregar", e.getMessage());
        }
    }

    @FXML
    private void salvarAgendamento() {
        try {
            LocalDate data = dpData.getValue();
            LocalTime hora = parseHora(txtHora.getText());
            if (data == null || hora == null) {
                mostrarAlerta(Alert.AlertType.WARNING, "Atenção", "Informe a data e um horário válido (ex: 14:30).");
                return;
            }
            LocalDateTime dataHora = LocalDateTime.of(data, hora);

            if (agendamentoEmEdicao != null) {
                agendamentoService.reagendar(
                        agendamentoEmEdicao.getId(),
                        cbCliente.getValue(),
                        cbBarbeiro.getValue(),
                        cbServico.getValue(),
                        dataHora,
                        txtObservacao.getText()
                );
                mostrarAlerta(Alert.AlertType.INFORMATION, "Sucesso", "Agendamento atualizado com sucesso!");
            } else {
                agendamentoService.agendar(
                        cbCliente.getValue(),
                        cbBarbeiro.getValue(),
                        cbServico.getValue(),
                        dataHora,
                        txtObservacao.getText()
                );
                mostrarAlerta(Alert.AlertType.INFORMATION, "Sucesso", "Agendamento realizado com sucesso!");
            }
            limparCampos();
            carregarTudo();
        } catch (Exception e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Erro no Agendamento", e.getMessage());
        }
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
        try {
            agendamentoService.concluir(selecionado.getId());
            carregarTudo();
            mostrarAlerta(Alert.AlertType.INFORMATION, "Concluído", "Atendimento marcado como concluído!");
        } catch (Exception e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Não foi possível concluir", e.getMessage());
        }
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
        try {
            agendamentoService.cancelar(selecionado.getId());
            carregarTudo();
        } catch (Exception e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Erro ao Cancelar", e.getMessage());
        }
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
        try {
            agendamentoService.excluir(selecionado.getId());
            limparCampos();
            carregarTudo();
        } catch (Exception e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Erro ao Excluir", e.getMessage());
        }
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