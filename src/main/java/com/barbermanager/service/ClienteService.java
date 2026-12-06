package com.barbermanager.service;

import com.barbermanager.dao.AgendamentoDAO;
import com.barbermanager.dao.ClienteDAO;
import com.barbermanager.dao.DAOFactory;
import com.barbermanager.exception.PersistenciaException;
import com.barbermanager.exception.RegraNegocioException;
import com.barbermanager.model.Cliente;

import java.util.List;

/**
 * Regras de negócio de Cliente:
 *  - nome obrigatório (3 a 100 caracteres);
 *  - telefone obrigatório, com DDD (10 ou 11 dígitos), salvo só com números e sem repetir;
 *  - e-mail opcional, mas com formato válido;
 *  - não pode excluir cliente que tenha agendamentos.
 */
public class ClienteService {

    private final ClienteDAO clienteDAO;
    private final AgendamentoDAO agendamentoDAO;

    public ClienteService() {
        this(DAOFactory.criarClienteDAO(), DAOFactory.criarAgendamentoDAO());
    }

    /** Permite injetar DAOs (usado nos testes automatizados). */
    public ClienteService(ClienteDAO clienteDAO, AgendamentoDAO agendamentoDAO) {
        this.clienteDAO = clienteDAO;
        this.agendamentoDAO = agendamentoDAO;
    }

    public Cliente cadastrarCliente(String nome, String telefone) throws RegraNegocioException, PersistenciaException {
        return cadastrarCliente(nome, telefone, null);
    }

    public Cliente cadastrarCliente(String nome, String telefone, String email)
            throws RegraNegocioException, PersistenciaException {
        Cliente cliente = new Cliente();
        preencherValidando(cliente, nome, telefone, email);
        clienteDAO.inserir(cliente);
        return cliente;
    }

    /** Atualiza nome e telefone e preserva o e-mail já cadastrado. */
    public void atualizarCliente(int id, String nome, String telefone)
            throws RegraNegocioException, PersistenciaException {
        atualizarCliente(id, nome, telefone, buscarPorId(id).getEmail());
    }

    public void atualizarCliente(int id, String nome, String telefone, String email)
            throws RegraNegocioException, PersistenciaException {
        Cliente cliente = buscarPorId(id);
        preencherValidando(cliente, nome, telefone, email);
        clienteDAO.atualizar(cliente);
    }

    public void excluirCliente(int id) throws RegraNegocioException, PersistenciaException {
        if (agendamentoDAO.existePorCliente(id)) {
            throw new RegraNegocioException(
                    "Este cliente possui agendamentos registrados e não pode ser excluído.");
        }
        clienteDAO.excluir(id);
    }

    public Cliente buscarPorId(int id) throws RegraNegocioException, PersistenciaException {
        return clienteDAO.buscarPorId(id)
                .orElseThrow(() -> new RegraNegocioException("Cliente não encontrado (id " + id + ")."));
    }

    public List<Cliente> listarClientes() throws PersistenciaException {
        return clienteDAO.listarTodos();
    }

    public List<Cliente> buscarPorNome(String trecho) throws PersistenciaException {
        if (trecho == null || trecho.isBlank()) return listarClientes();
        return clienteDAO.buscarPorNome(trecho.trim());
    }

    private void preencherValidando(Cliente cliente, String nome, String telefone, String email)
            throws RegraNegocioException, PersistenciaException {
        String nomeOk = Validador.nome(nome, "Nome");
        String telefoneOk = Validador.telefone(telefone);
        String emailOk = Validador.emailOpcional(email);

        if (clienteDAO.existeTelefone(telefoneOk, cliente.getId())) {
            throw new RegraNegocioException("Já existe um cliente cadastrado com este telefone.");
        }

        cliente.setNome(nomeOk);
        cliente.setTelefone(telefoneOk);
        cliente.setEmail(emailOk);
    }
}
