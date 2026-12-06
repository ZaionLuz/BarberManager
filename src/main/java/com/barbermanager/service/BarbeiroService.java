package com.barbermanager.service;

import com.barbermanager.dao.AgendamentoDAO;
import com.barbermanager.dao.BarbeiroDAO;
import com.barbermanager.dao.DAOFactory;
import com.barbermanager.exception.PersistenciaException;
import com.barbermanager.exception.RegraNegocioException;
import com.barbermanager.model.Barbeiro;

import java.util.List;

/**
 * Regras de negócio de Barbeiro:
 *  - nome e telefone obrigatórios e válidos;
 *  - barbeiro com histórico de agendamentos não é excluído: deve ser inativado
 *    (preserva o histórico e some das opções de novos agendamentos).
 */
public class BarbeiroService {

    private final BarbeiroDAO barbeiroDAO;
    private final AgendamentoDAO agendamentoDAO;

    public BarbeiroService() {
        this(DAOFactory.criarBarbeiroDAO(), DAOFactory.criarAgendamentoDAO());
    }

    /** Permite injetar DAOs (usado nos testes automatizados). */
    public BarbeiroService(BarbeiroDAO barbeiroDAO, AgendamentoDAO agendamentoDAO) {
        this.barbeiroDAO = barbeiroDAO;
        this.agendamentoDAO = agendamentoDAO;
    }

    public Barbeiro cadastrarBarbeiro(String nome, String telefone, String especialidade)
            throws RegraNegocioException, PersistenciaException {
        return cadastrarBarbeiro(nome, telefone, especialidade, true);
    }

    /** Cadastra já com o status desejado, em uma única gravação. */
    public Barbeiro cadastrarBarbeiro(String nome, String telefone, String especialidade, boolean ativo)
            throws RegraNegocioException, PersistenciaException {
        Barbeiro barbeiro = new Barbeiro();
        barbeiro.setAtivo(ativo);
        preencherValidando(barbeiro, nome, telefone, especialidade);
        barbeiroDAO.inserir(barbeiro);
        return barbeiro;
    }

    public void atualizarBarbeiro(int id, String nome, String telefone, String especialidade, boolean ativo)
            throws RegraNegocioException, PersistenciaException {
        Barbeiro barbeiro = buscarPorId(id);
        preencherValidando(barbeiro, nome, telefone, especialidade);
        barbeiro.setAtivo(ativo);
        barbeiroDAO.atualizar(barbeiro);
    }

    public void alterarAtivo(int id, boolean ativo) throws RegraNegocioException, PersistenciaException {
        Barbeiro barbeiro = buscarPorId(id);
        barbeiro.setAtivo(ativo);
        barbeiroDAO.atualizar(barbeiro);
    }

    public void excluirBarbeiro(int id) throws RegraNegocioException, PersistenciaException {
        if (agendamentoDAO.existePorBarbeiro(id)) {
            throw new RegraNegocioException("Este barbeiro possui agendamentos registrados e não pode ser excluído. "
                    + "Inative-o para que ele não apareça em novos agendamentos.");
        }
        barbeiroDAO.excluir(id);
    }

    public Barbeiro buscarPorId(int id) throws RegraNegocioException, PersistenciaException {
        return barbeiroDAO.buscarPorId(id)
                .orElseThrow(() -> new RegraNegocioException("Barbeiro não encontrado (id " + id + ")."));
    }

    public List<Barbeiro> listarBarbeiros() throws PersistenciaException {
        return barbeiroDAO.listarTodos();
    }

    /** Para preencher o ComboBox da tela de agendamento. */
    public List<Barbeiro> listarAtivos() throws PersistenciaException {
        return barbeiroDAO.listarAtivos();
    }

    private void preencherValidando(Barbeiro barbeiro, String nome, String telefone, String especialidade)
            throws RegraNegocioException {
        barbeiro.setNome(Validador.nome(nome, "Nome"));
        barbeiro.setTelefone(Validador.telefone(telefone));
        barbeiro.setEspecialidade(Validador.textoOpcional(especialidade, 80, "Especialidade"));
    }
}
