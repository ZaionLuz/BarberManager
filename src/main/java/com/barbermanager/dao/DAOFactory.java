package com.barbermanager.dao;

import com.barbermanager.dao.jdbc.AgendamentoDAOJdbc;
import com.barbermanager.dao.jdbc.BarbeiroDAOJdbc;
import com.barbermanager.dao.jdbc.ClienteDAOJdbc;
import com.barbermanager.dao.jdbc.ServicoDAOJdbc;

/**
 * Padrão Factory: único ponto do sistema que conhece as implementações concretas (JDBC).
 * Services e controllers dependem só das interfaces. Trocar de JDBC para outra tecnologia
 * exigiria mudar apenas esta classe.
 *
 * Os DAOs não guardam estado, então cada um é criado uma vez só (Singleton preguiçoso).
 */
public final class DAOFactory {

    private static ClienteDAO clienteDAO;
    private static BarbeiroDAO barbeiroDAO;
    private static ServicoDAO servicoDAO;
    private static AgendamentoDAO agendamentoDAO;

    private DAOFactory() {
    }

    public static synchronized ClienteDAO criarClienteDAO() {
        if (clienteDAO == null) clienteDAO = new ClienteDAOJdbc();
        return clienteDAO;
    }

    public static synchronized BarbeiroDAO criarBarbeiroDAO() {
        if (barbeiroDAO == null) barbeiroDAO = new BarbeiroDAOJdbc();
        return barbeiroDAO;
    }

    public static synchronized ServicoDAO criarServicoDAO() {
        if (servicoDAO == null) servicoDAO = new ServicoDAOJdbc();
        return servicoDAO;
    }

    public static synchronized AgendamentoDAO criarAgendamentoDAO() {
        if (agendamentoDAO == null) agendamentoDAO = new AgendamentoDAOJdbc();
        return agendamentoDAO;
    }
}
