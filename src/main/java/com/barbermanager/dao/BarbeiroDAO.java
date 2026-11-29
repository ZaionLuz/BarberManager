package com.barbermanager.dao;

import com.barbermanager.exception.PersistenciaException;
import com.barbermanager.model.Barbeiro;

import java.util.List;

public interface BarbeiroDAO extends GenericDAO<Barbeiro> {

    List<Barbeiro> listarAtivos() throws PersistenciaException;
}
