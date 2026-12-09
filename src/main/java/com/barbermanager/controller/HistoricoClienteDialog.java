package com.barbermanager.controller;

import com.barbermanager.model.Agendamento;
import com.barbermanager.model.Cliente;
import com.barbermanager.service.AgendamentoService.HistoricoCliente;
import javafx.beans.property.SimpleStringProperty;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.function.Function;

/** Janela com o histórico de atendimentos de um cliente e um resumo do que ele já consumiu. */
final class HistoricoClienteDialog {

    private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private HistoricoClienteDialog() {
    }

    static void abrir(Cliente cliente, HistoricoCliente historico) {
        Dialog<Void> dialogo = new Dialog<>();
        dialogo.setTitle("Histórico do cliente");
        dialogo.setHeaderText(cliente.getNome());
        dialogo.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialogo.getDialogPane().getStylesheets().add(
                HistoricoClienteDialog.class.getResource("/css/tema.css").toExternalForm());

        HBox resumo = new HBox(12,
                indicador("ATENDIDOS", String.valueOf(historico.concluidos())),
                indicador("TOTAL GASTO", dinheiro(historico.totalGasto())),
                indicador("ÚLTIMO ATENDIMENTO", historico.ultimoAtendimento() == null
                        ? "—" : historico.ultimoAtendimento().format(DATA_HORA)),
                indicador("AGENDADOS", String.valueOf(historico.agendados())),
                indicador("CANCELADOS", String.valueOf(historico.cancelados())));

        TableView<Agendamento> tabela = new TableView<>();
        tabela.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tabela.getColumns().add(coluna("Data e hora", 150, a -> a.getDataHora().format(DATA_HORA)));
        tabela.getColumns().add(coluna("Serviço", 170, a -> a.getServico().getNome()));
        tabela.getColumns().add(coluna("Barbeiro", 150, a -> a.getBarbeiro().getNome()));
        tabela.getColumns().add(coluna("Valor", 90, a -> a.getValor() == null ? "" : java.text.NumberFormat.getCurrencyInstance(java.util.Locale.of("pt", "BR")).format(a.getValor())));
        tabela.getColumns().add(coluna("Status", 100, a -> a.getStatus().getRotulo()));
        tabela.getItems().setAll(historico.agendamentos());
        tabela.setPlaceholder(new Label("Este cliente ainda não tem atendimentos."));
        tabela.setPrefHeight(320);
        VBox.setVgrow(tabela, Priority.ALWAYS);

        Label aviso = new Label("O total gasto soma apenas atendimentos concluídos.");
        aviso.setStyle("-fx-font-size: 11px; -fx-text-fill: #8A8A8A;");

        VBox conteudo = new VBox(14, resumo, tabela, aviso);
        conteudo.setPrefWidth(720);
        dialogo.getDialogPane().setContent(conteudo);
        dialogo.showAndWait();
    }

    private static VBox indicador(String titulo, String valor) {
        Label t = new Label(titulo);
        t.setStyle("-fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: #8A8A8A;");
        Label v = new Label(valor);
        v.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #D4A54C;");
        VBox caixa = new VBox(2, t, v);
        caixa.setStyle("-fx-background-color: #181818; -fx-border-color: #2B2B2B; -fx-border-radius: 8;"
                + " -fx-background-radius: 8; -fx-padding: 8 12;");
        HBox.setHgrow(caixa, Priority.ALWAYS);
        return caixa;
    }

    private static TableColumn<Agendamento, String> coluna(String titulo, double largura,
                                                           Function<Agendamento, String> texto) {
        TableColumn<Agendamento, String> coluna = new TableColumn<>(titulo);
        coluna.setPrefWidth(largura);
        coluna.setCellValueFactory(celula -> new SimpleStringProperty(texto.apply(celula.getValue())));
        return coluna;
    }

    private static String dinheiro(BigDecimal valor) {
        return NumberFormat.getCurrencyInstance(Locale.of("pt", "BR")).format(valor);
    }
}
