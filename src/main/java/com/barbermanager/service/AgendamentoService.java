package com.barbermanager.service;

import com.barbermanager.dao.AgendamentoDAO;
import com.barbermanager.dao.DAOFactory;
import com.barbermanager.exception.PersistenciaException;
import com.barbermanager.exception.RegraNegocioException;
import com.barbermanager.model.Agendamento;
import com.barbermanager.model.Barbeiro;
import com.barbermanager.model.Cliente;
import com.barbermanager.model.Servico;
import com.barbermanager.model.StatusAgendamento;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

/**
 * Regras de negócio de Agendamento:
 *  - cliente, barbeiro, serviço e data/hora obrigatórios;
 *  - barbeiro precisa estar ativo;
 *  - não pode agendar no passado;
 *  - a barbearia funciona de segunda a sábado, das 08:00 às 20:00,
 *    e o serviço inteiro precisa caber nesse horário;
 *  - o barbeiro não pode ter dois agendamentos ativos no mesmo horário
 *    (considerando a duração de cada serviço);
 *  - só agendamentos com status AGENDADO podem ser editados, cancelados ou concluídos;
 *  - não pode concluir um atendimento que ainda não começou;
 *  - atendimento concluído não pode ser excluído (preserva o faturamento);
 *  - o preço do serviço fica registrado no agendamento.
 */
public class AgendamentoService {

    public static final LocalTime ABERTURA = LocalTime.of(8, 0);
    public static final LocalTime FECHAMENTO = LocalTime.of(20, 0);

    private final AgendamentoDAO agendamentoDAO;

    public AgendamentoService() {
        this(DAOFactory.criarAgendamentoDAO());
    }

    /** Permite injetar o DAO (usado nos testes automatizados). */
    public AgendamentoService(AgendamentoDAO agendamentoDAO) {
        this.agendamentoDAO = agendamentoDAO;
    }

    public Agendamento agendar(Cliente cliente, Barbeiro barbeiro, Servico servico,
                               LocalDateTime dataHora, String observacao)
            throws RegraNegocioException, PersistenciaException {
        Agendamento agendamento = new Agendamento(cliente, barbeiro, servico, dataHora);
        agendamento.setObservacao(Validador.textoOpcional(observacao, 255, "Observação"));
        validar(agendamento);
        agendamento.setValor(servico.getPreco());
        // A checagem de conflito acima dá a resposta rápida; esta gravação atômica garante que,
        // mesmo com duas pessoas agendando ao mesmo tempo, o horário não seja reservado duas vezes.
        if (!agendamentoDAO.inserirSeHorarioLivre(agendamento)) {
            throw conflito(agendamento);
        }
        return agendamento;
    }

    /** Atalho para telas com DatePicker + campo/ComboBox de horário. */
    public Agendamento agendar(Cliente cliente, Barbeiro barbeiro, Servico servico,
                               LocalDate data, LocalTime hora, String observacao)
            throws RegraNegocioException, PersistenciaException {
        if (data == null || hora == null) {
            throw new RegraNegocioException("Informe a data e o horário do agendamento.");
        }
        return agendar(cliente, barbeiro, servico, LocalDateTime.of(data, hora), observacao);
    }

    public void reagendar(int id, Cliente cliente, Barbeiro barbeiro, Servico servico,
                          LocalDateTime dataHora, String observacao)
            throws RegraNegocioException, PersistenciaException {
        Agendamento agendamento = buscarPorId(id);
        exigirStatusAgendado(agendamento, "editar");
        agendamento.setCliente(cliente);
        agendamento.setBarbeiro(barbeiro);
        agendamento.setServico(servico);
        agendamento.setDataHora(dataHora);
        agendamento.setObservacao(Validador.textoOpcional(observacao, 255, "Observação"));
        validar(agendamento);
        agendamento.setValor(servico.getPreco());
        if (!agendamentoDAO.atualizarSeHorarioLivre(agendamento)) {
            throw conflito(agendamento);
        }
    }

    public void cancelar(int id) throws RegraNegocioException, PersistenciaException {
        Agendamento agendamento = buscarPorId(id);
        exigirStatusAgendado(agendamento, "cancelar");
        agendamentoDAO.atualizarStatus(id, StatusAgendamento.CANCELADO);
    }

    public void concluir(int id) throws RegraNegocioException, PersistenciaException {
        Agendamento agendamento = buscarPorId(id);
        exigirStatusAgendado(agendamento, "concluir");
        if (agendamento.getDataHora().isAfter(LocalDateTime.now())) {
            throw new RegraNegocioException("Não é possível concluir um atendimento que ainda não começou.");
        }
        agendamentoDAO.atualizarStatus(id, StatusAgendamento.CONCLUIDO);
    }

    public void excluir(int id) throws RegraNegocioException, PersistenciaException {
        Agendamento agendamento = buscarPorId(id);
        if (agendamento.getStatus() == StatusAgendamento.CONCLUIDO) {
            throw new RegraNegocioException("Atendimento concluído não pode ser excluído: ele faz parte do faturamento.");
        }
        agendamentoDAO.excluir(id);
    }

    public Agendamento buscarPorId(int id) throws RegraNegocioException, PersistenciaException {
        return agendamentoDAO.buscarPorId(id)
                .orElseThrow(() -> new RegraNegocioException("Agendamento não encontrado (id " + id + ")."));
    }

    public List<Agendamento> listarAgendamentos() throws PersistenciaException {
        return agendamentoDAO.listarTodos();
    }

    public List<Agendamento> listarPorData(LocalDate data) throws PersistenciaException {
        return agendamentoDAO.listarPorData(data == null ? LocalDate.now() : data);
    }

    public List<Agendamento> listarPorBarbeiro(int barbeiroId) throws PersistenciaException {
        return agendamentoDAO.listarPorBarbeiro(barbeiroId);
    }

    /** Resumo e lista de atendimentos de um cliente, do mais recente para o mais antigo. */
    public HistoricoCliente historicoDoCliente(int clienteId) throws PersistenciaException {
        List<Agendamento> lista = agendamentoDAO.listarPorCliente(clienteId);
        int concluidos = 0;
        int cancelados = 0;
        int agendados = 0;
        BigDecimal totalGasto = BigDecimal.ZERO;
        LocalDateTime ultimo = null;
        for (Agendamento a : lista) {
            switch (a.getStatus()) {
                case CONCLUIDO -> {
                    concluidos++;
                    totalGasto = totalGasto.add(a.getValor());
                    if (ultimo == null || a.getDataHora().isAfter(ultimo)) {
                        ultimo = a.getDataHora();
                    }
                }
                case CANCELADO -> cancelados++;
                case AGENDADO -> agendados++;
            }
        }
        return new HistoricoCliente(lista, concluidos, cancelados, agendados, totalGasto, ultimo);
    }

    /** Dados do histórico de um cliente. */
    public record HistoricoCliente(List<Agendamento> agendamentos, int concluidos, int cancelados, int agendados,
                                   BigDecimal totalGasto, LocalDateTime ultimoAtendimento) {
    }

    // ---------------------------------------------------------------------

    private void validar(Agendamento a) throws RegraNegocioException, PersistenciaException {
        if (a.getCliente() == null || a.getCliente().isNovo()) {
            throw new RegraNegocioException("Selecione o cliente.");
        }
        if (a.getBarbeiro() == null || a.getBarbeiro().isNovo()) {
            throw new RegraNegocioException("Selecione o barbeiro.");
        }
        if (a.getServico() == null || a.getServico().isNovo()) {
            throw new RegraNegocioException("Selecione o serviço.");
        }
        if (a.getDataHora() == null) {
            throw new RegraNegocioException("Informe a data e o horário do agendamento.");
        }
        if (!a.getBarbeiro().isAtivo()) {
            throw new RegraNegocioException("O barbeiro " + a.getBarbeiro().getNome() + " está inativo.");
        }

        LocalDateTime inicio = a.getDataHora().withSecond(0).withNano(0);
        a.setDataHora(inicio);
        LocalDateTime fim = a.getDataHoraFim();

        if (inicio.isBefore(LocalDateTime.now())) {
            throw new RegraNegocioException("Não é possível agendar em uma data/horário que já passou.");
        }
        if (inicio.getDayOfWeek() == DayOfWeek.SUNDAY) {
            throw new RegraNegocioException("A barbearia não abre aos domingos.");
        }
        if (inicio.toLocalTime().isBefore(ABERTURA)
                || !fim.toLocalDate().equals(inicio.toLocalDate())
                || fim.toLocalTime().isAfter(FECHAMENTO)) {
            throw new RegraNegocioException("O atendimento precisa acontecer entre " + ABERTURA + " e "
                    + FECHAMENTO + ". Este serviço dura " + a.getServico().getDuracaoMinutos() + " minutos.");
        }
        if (agendamentoDAO.existeConflito(a.getBarbeiro().getId(), inicio, fim, a.getId())) {
            throw conflito(a);
        }
    }

    private static RegraNegocioException conflito(Agendamento a) {
        return new RegraNegocioException("O barbeiro " + a.getBarbeiro().getNome()
                + " já possui um agendamento nesse horário.");
    }

    private void exigirStatusAgendado(Agendamento a, String acao) throws RegraNegocioException {
        if (a.getStatus() != StatusAgendamento.AGENDADO) {
            throw new RegraNegocioException("Não é possível " + acao + " um agendamento com status \""
                    + a.getStatus().getRotulo() + "\".");
        }
    }

}
