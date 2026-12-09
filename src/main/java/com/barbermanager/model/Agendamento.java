package com.barbermanager.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Agendamento extends Entidade {

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private Cliente cliente;
    private Barbeiro barbeiro;
    private Servico servico;
    private LocalDateTime dataHora;
    private StatusAgendamento status = StatusAgendamento.AGENDADO;
    private String observacao;
    /** Preço cobrado, congelado no momento do agendamento (não muda se o serviço for reajustado). */
    private BigDecimal valor;

    public Agendamento() {
    }

    public Agendamento(Cliente cliente, Barbeiro barbeiro, Servico servico, LocalDateTime dataHora) {
        this.cliente = cliente;
        this.barbeiro = barbeiro;
        this.servico = servico;
        this.dataHora = dataHora;
    }

    /** Horário de término calculado a partir da duração do serviço. */
    public LocalDateTime getDataHoraFim() {
        if (dataHora == null || servico == null) return dataHora;
        return dataHora.plusMinutes(servico.getDuracaoMinutos());
    }

    public Cliente getCliente() { return cliente; }
    public void setCliente(Cliente cliente) { this.cliente = cliente; }

    public Barbeiro getBarbeiro() { return barbeiro; }
    public void setBarbeiro(Barbeiro barbeiro) { this.barbeiro = barbeiro; }

    public Servico getServico() { return servico; }
    public void setServico(Servico servico) { this.servico = servico; }

    public LocalDateTime getDataHora() { return dataHora; }
    public void setDataHora(LocalDateTime dataHora) { this.dataHora = dataHora; }

    public StatusAgendamento getStatus() { return status; }
    public void setStatus(StatusAgendamento status) { this.status = status; }

    public String getObservacao() { return observacao; }
    public void setObservacao(String observacao) { this.observacao = observacao; }

    /** Valor cobrado; se ainda não foi registrado, usa o preço atual do serviço. */
    public BigDecimal getValor() {
        if (valor != null) return valor;
        return servico == null ? null : servico.getPreco();
    }
    public void setValor(BigDecimal valor) { this.valor = valor; }

    // Getters "achatados" para facilitar o uso em TableView com PropertyValueFactory
    public String getNomeCliente() { return cliente == null ? "" : cliente.getNome(); }
    public String getNomeBarbeiro() { return barbeiro == null ? "" : barbeiro.getNome(); }
    public String getNomeServico() { return servico == null ? "" : servico.getNome(); }
    public String getDataHoraFormatada() { return dataHora == null ? "" : dataHora.format(FORMATO); }

    @Override
    public String getDescricao() {
        return getDataHoraFormatada() + " - " + getNomeCliente() + " com " + getNomeBarbeiro()
                + " (" + getNomeServico() + ")";
    }
}
