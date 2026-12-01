package com.barbermanager.dao;

import com.barbermanager.exception.PersistenciaException;
import com.barbermanager.model.Servico;

public interface ServicoDAO extends GenericDAO<Servico> {

    boolean existeNome(String nome, int ignorarId) throws PersistenciaException;
}
