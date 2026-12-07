package com.barbermanager.dao;

import com.barbermanager.exception.PersistenciaException;
import com.barbermanager.model.Agendamento;
import com.barbermanager.model.StatusAgendamento;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public interface AgendamentoDAO extends GenericDAO<Agendamento> {

    List<Agendamento> listarPorData(LocalDate data) throws PersistenciaException;

    List<Agendamento> listarPorBarbeiro(int barbeiroId) throws PersistenciaException;

    /**
     * Verifica se o barbeiro já tem algum agendamento ATIVO que se sobrepõe ao intervalo [inicio, fim).
     * @param ignorarId id do próprio agendamento (na edição) ou 0
     */
    boolean existeConflito(int barbeiroId, LocalDateTime inicio, LocalDateTime fim, int ignorarId)
            throws PersistenciaException;

    /**
     * Grava o agendamento SOMENTE se o horário continuar livre, de forma atômica: a checagem de conflito
     * e o INSERT acontecem na mesma transação, com o barbeiro travado, então duas pessoas (ou duas máquinas)
     * não conseguem reservar o mesmo horário ao mesmo tempo.
     *
     * @return true se gravou; false se o horário foi ocupado por outro agendamento
     */
    boolean inserirSeHorarioLivre(Agendamento agendamento) throws PersistenciaException;

    /** Igual a {@link #inserirSeHorarioLivre}, mas para edição de um agendamento existente. */
    boolean atualizarSeHorarioLivre(Agendamento agendamento) throws PersistenciaException;

    /** Agendamentos de todos os dias entre as duas datas (inclusive). */
    List<Agendamento> listarPorPeriodo(LocalDate inicio, LocalDate fim) throws PersistenciaException;

    /** Histórico do cliente, do mais recente para o mais antigo. */
    List<Agendamento> listarPorCliente(int clienteId) throws PersistenciaException;

    void atualizarStatus(int id, StatusAgendamento status) throws PersistenciaException;

    boolean existePorCliente(int clienteId) throws PersistenciaException;

    boolean existePorBarbeiro(int barbeiroId) throws PersistenciaException;

    boolean existePorServico(int servicoId) throws PersistenciaException;
}
