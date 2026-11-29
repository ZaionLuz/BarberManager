package com.barbermanager.dao;

import com.barbermanager.exception.PersistenciaException;
import com.barbermanager.model.Entidade;

import java.util.List;
import java.util.Optional;

/**
 * Contrato CRUD comum a todos os DAOs.
 * @param <T> tipo da entidade
 */
public interface GenericDAO<T extends Entidade> {

    /** Insere e preenche o id gerado no próprio objeto. */
    void inserir(T entidade) throws PersistenciaException;

    void atualizar(T entidade) throws PersistenciaException;

    void excluir(int id) throws PersistenciaException;

    Optional<T> buscarPorId(int id) throws PersistenciaException;

    List<T> listarTodos() throws PersistenciaException;
}
