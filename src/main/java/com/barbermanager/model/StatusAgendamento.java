package com.barbermanager.model;

public enum StatusAgendamento {
    AGENDADO("Agendado"),
    CONCLUIDO("Concluído"),
    CANCELADO("Cancelado");

    private final String rotulo;

    StatusAgendamento(String rotulo) {
        this.rotulo = rotulo;
    }

    public String getRotulo() {
        return rotulo;
    }

    /** Apenas agendamentos ativos ocupam horário na agenda do barbeiro. */
    public boolean ocupaHorario() {
        return this == AGENDADO;
    }

    @Override
    public String toString() {
        return rotulo;
    }
}
