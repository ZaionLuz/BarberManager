package com.barbermanager.service;

import com.barbermanager.dao.AgendamentoDAO;
import com.barbermanager.dao.DAOFactory;
import com.barbermanager.dao.ServicoDAO;
import com.barbermanager.exception.PersistenciaException;
import com.barbermanager.exception.RegraNegocioException;
import com.barbermanager.model.Servico;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Regras de negócio de Serviço:
 *  - nome obrigatório e único (sem diferenciar maiúsculas);
 *  - preço maior que zero (aceita "35", "35,50" ou "35.50");
 *  - duração entre 5 e 240 minutos;
 *  - serviço já usado em agendamentos não pode ser excluído.
 */
public class ServicoService {

    public static final int DURACAO_MINIMA = 5;
    public static final int DURACAO_MAXIMA = 240;

    private final ServicoDAO servicoDAO;
    private final AgendamentoDAO agendamentoDAO;

    public ServicoService() {
        this(DAOFactory.criarServicoDAO(), DAOFactory.criarAgendamentoDAO());
    }

    /** Permite injetar DAOs (usado nos testes automatizados). */
    public ServicoService(ServicoDAO servicoDAO, AgendamentoDAO agendamentoDAO) {
        this.servicoDAO = servicoDAO;
        this.agendamentoDAO = agendamentoDAO;
    }

    /** Versão que recebe os textos crus dos TextFields. */
    public Servico cadastrarServico(String nome, String preco, String duracaoMinutos)
            throws RegraNegocioException, PersistenciaException {
        return cadastrarServico(nome, converterPreco(preco), converterDuracao(duracaoMinutos));
    }

    public Servico cadastrarServico(String nome, BigDecimal preco, int duracaoMinutos)
            throws RegraNegocioException, PersistenciaException {
        Servico servico = new Servico();
        preencherValidando(servico, nome, preco, duracaoMinutos);
        servicoDAO.inserir(servico);
        return servico;
    }

    public void atualizarServico(int id, String nome, String preco, String duracaoMinutos)
            throws RegraNegocioException, PersistenciaException {
        atualizarServico(id, nome, converterPreco(preco), converterDuracao(duracaoMinutos));
    }

    public void atualizarServico(int id, String nome, BigDecimal preco, int duracaoMinutos)
            throws RegraNegocioException, PersistenciaException {
        Servico servico = buscarPorId(id);
        preencherValidando(servico, nome, preco, duracaoMinutos);
        servicoDAO.atualizar(servico);
    }

    public void excluirServico(int id) throws RegraNegocioException, PersistenciaException {
        if (agendamentoDAO.existePorServico(id)) {
            throw new RegraNegocioException("Este serviço já foi usado em agendamentos e não pode ser excluído.");
        }
        servicoDAO.excluir(id);
    }

    public Servico buscarPorId(int id) throws RegraNegocioException, PersistenciaException {
        return servicoDAO.buscarPorId(id)
                .orElseThrow(() -> new RegraNegocioException("Serviço não encontrado (id " + id + ")."));
    }

    public List<Servico> listarServicos() throws PersistenciaException {
        return servicoDAO.listarTodos();
    }

    private void preencherValidando(Servico servico, String nome, BigDecimal preco, int duracao)
            throws RegraNegocioException, PersistenciaException {
        String nomeOk = Validador.obrigatorio(nome, 80, "Nome do serviço");
        if (preco == null || preco.compareTo(BigDecimal.ZERO) <= 0) {
            throw new RegraNegocioException("O preço deve ser maior que zero.");
        }
        if (duracao < DURACAO_MINIMA || duracao > DURACAO_MAXIMA) {
            throw new RegraNegocioException("A duração deve ficar entre " + DURACAO_MINIMA + " e "
                    + DURACAO_MAXIMA + " minutos.");
        }
        if (servicoDAO.existeNome(nomeOk, servico.getId())) {
            throw new RegraNegocioException("Já existe um serviço com o nome \"" + nomeOk + "\".");
        }
        servico.setNome(nomeOk);
        servico.setPreco(preco.setScale(2, RoundingMode.HALF_UP));
        servico.setDuracaoMinutos(duracao);
    }

    private static BigDecimal converterPreco(String texto) throws RegraNegocioException {
        String limpo = Validador.obrigatorio(texto, "Preço").replace("R$", "").trim();
        // "1.234,56" -> "1234.56"  |  "35,50" -> "35.50"  |  "35.50" continua igual
        if (limpo.contains(",")) {
            limpo = limpo.replace(".", "").replace(",", ".");
        }
        try {
            return new BigDecimal(limpo);
        } catch (NumberFormatException e) {
            throw new RegraNegocioException("Preço inválido. Use um valor como 35,00.");
        }
    }

    private static int converterDuracao(String texto) throws RegraNegocioException {
        try {
            return Integer.parseInt(Validador.obrigatorio(texto, "Duração").trim());
        } catch (NumberFormatException e) {
            throw new RegraNegocioException("A duração deve ser um número inteiro de minutos.");
        }
    }
}
