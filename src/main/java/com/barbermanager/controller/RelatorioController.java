package com.barbermanager.controller;

import com.barbermanager.service.RelatorioService;
import com.barbermanager.service.RelatorioService.Linha;
import com.barbermanager.service.RelatorioService.Relatorio;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Tela de relatórios: faturamento e atendimentos de um período, por barbeiro e por serviço. */
public class RelatorioController {

    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final RelatorioService relatorioService = new RelatorioService();

    @FXML private DatePicker dpInicio;
    @FXML private DatePicker dpFim;
    @FXML private Button btnGerar;
    @FXML private Label lblPeriodo;
    @FXML private Label lblFaturamento;
    @FXML private Label lblConcluidos;
    @FXML private Label lblTicketMedio;
    @FXML private Label lblAgendados;
    @FXML private Label lblCancelados;
    @FXML private TableView<Linha> tabelaBarbeiros;
    @FXML private TableColumn<Linha, String> colBarbeiro;
    @FXML private TableColumn<Linha, String> colBarbeiroAtend;
    @FXML private TableColumn<Linha, String> colBarbeiroValor;
    @FXML private TableView<Linha> tabelaServicos;
    @FXML private TableColumn<Linha, String> colServico;
    @FXML private TableColumn<Linha, String> colServicoAtend;
    @FXML private TableColumn<Linha, String> colServicoValor;

    @FXML
    public void initialize() {
        configurarColunas(colBarbeiro, colBarbeiroAtend, colBarbeiroValor);
        configurarColunas(colServico, colServicoAtend, colServicoValor);
        tabelaBarbeiros.setPlaceholder(new Label("Nenhum atendimento concluído no período."));
        tabelaServicos.setPlaceholder(new Label("Nenhum atendimento concluído no período."));
        periodoEsteMes();
    }

    private static void configurarColunas(TableColumn<Linha, String> nome, TableColumn<Linha, String> atendimentos,
                                          TableColumn<Linha, String> valor) {
        nome.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().nome()));
        atendimentos.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().atendimentos())));
        valor.setCellValueFactory(c -> new SimpleStringProperty(dinheiro(c.getValue().faturamento())));
    }

    @FXML
    private void periodoHoje() {
        definirPeriodo(LocalDate.now(), LocalDate.now());
    }

    @FXML
    private void periodo7Dias() {
        definirPeriodo(LocalDate.now().minusDays(6), LocalDate.now());
    }

    @FXML
    private void periodoEsteMes() {
        LocalDate hoje = LocalDate.now();
        definirPeriodo(hoje.withDayOfMonth(1), hoje.withDayOfMonth(hoje.lengthOfMonth()));
    }

    private void definirPeriodo(LocalDate inicio, LocalDate fim) {
        dpInicio.setValue(inicio);
        dpFim.setValue(fim);
        gerar();
    }

    @FXML
    private void gerar() {
        final LocalDate inicio = dpInicio.getValue();
        final LocalDate fim = dpFim.getValue();
        Tarefas.executar(() -> relatorioService.gerar(inicio, fim), this::exibir,
                erro -> new Alert(Alert.AlertType.WARNING, erro).showAndWait(), btnGerar);
    }

    private void exibir(Relatorio r) {
        lblPeriodo.setText("Período: " + r.inicio().format(DATA) + " a " + r.fim().format(DATA)
                + "  ·  " + r.totalAgendamentos() + (r.totalAgendamentos() == 1 ? " agendamento" : " agendamentos"));
        lblFaturamento.setText(dinheiro(r.faturamento()));
        lblConcluidos.setText(String.valueOf(r.concluidos()));
        lblTicketMedio.setText(dinheiro(r.ticketMedio()));
        lblAgendados.setText(String.valueOf(r.agendados()));
        lblCancelados.setText(String.valueOf(r.cancelados()));
        tabelaBarbeiros.getItems().setAll(r.porBarbeiro());
        tabelaServicos.getItems().setAll(r.porServico());
    }

    private static String dinheiro(BigDecimal valor) {
        return NumberFormat.getCurrencyInstance(Locale.of("pt", "BR")).format(valor);
    }
}
