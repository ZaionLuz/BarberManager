package com.barbermanager.dao;

import com.barbermanager.exception.PersistenciaException;
import com.barbermanager.model.Cliente;

import java.util.List;

public interface ClienteDAO extends GenericDAO<Cliente> {

    List<Cliente> buscarPorNome(String trecho) throws PersistenciaException;

    boolean existeTelefone(String telefone, int ignorarId) throws PersistenciaException;
}
