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

    void atualizarStatus(int id, StatusAgendamento status) throws PersistenciaException;

    boolean existePorCliente(int clienteId) throws PersistenciaException;

    boolean existePorBarbeiro(int barbeiroId) throws PersistenciaException;

    boolean existePorServico(int servicoId) throws PersistenciaException;
}
