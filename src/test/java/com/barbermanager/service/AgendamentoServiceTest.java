package com.barbermanager.service;

import com.barbermanager.exception.RegraNegocioException;
import com.barbermanager.model.Agendamento;
import com.barbermanager.model.Barbeiro;
import com.barbermanager.model.Cliente;
import com.barbermanager.model.Servico;
import com.barbermanager.model.StatusAgendamento;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AgendamentoServiceTest {

    private DaosEmMemoria.Agendamentos dao;
    private AgendamentoService service;
    private Cliente cliente;
    private Barbeiro carlos;
    private Barbeiro andre;
    private Servico corte;      // 30 min
    private Servico corteBarba; // 50 min

    @BeforeEach
    void preparar() {
        dao = new DaosEmMemoria.Agendamentos();
        service = new AgendamentoService(dao);
        cliente = comId(new Cliente("João Silva", "88999991111"), 1);
        carlos = comId(new Barbeiro("Carlos Mendes", "88991112233", null), 1);
        andre = comId(new Barbeiro("André Souza", "88992223344", null), 2);
        carlos.setAtivo(true);
        andre.setAtivo(true);
        corte = comId(new Servico("Corte", new BigDecimal("35.00"), 30), 1);
        corteBarba = comId(new Servico("Corte + Barba", new BigDecimal("55.00"), 50), 2);
    }

    private static <T extends com.barbermanager.model.Entidade> T comId(T e, int id) {
        e.setId(id);
        return e;
    }

    /** Próxima ocorrência futura do dia da semana, no horário pedido (nunca no passado). */
    private static LocalDateTime proximo(DayOfWeek dia, int hora, int minuto) {
        LocalDate data = LocalDate.now().plusDays(1).with(TemporalAdjusters.nextOrSame(dia));
        return LocalDateTime.of(data, LocalTime.of(hora, minuto));
    }

    @Test
    void agendaDentroDoHorarioDeFuncionamento() throws Exception {
        Agendamento a = service.agendar(cliente, carlos, corte, proximo(DayOfWeek.TUESDAY, 9, 0), "  primeira vez ");
        assertEquals(StatusAgendamento.AGENDADO, a.getStatus());
        assertEquals("primeira vez", a.getObservacao());
    }

    @Test
    void recusaDomingo() {
        assertThrows(RegraNegocioException.class,
                () -> service.agendar(cliente, carlos, corte, proximo(DayOfWeek.SUNDAY, 10, 0), null));
    }

    @Test
    void recusaPassadoEForaDoExpediente() {
        assertThrows(RegraNegocioException.class,
                () -> service.agendar(cliente, carlos, corte, LocalDateTime.now().minusHours(1), null));
        assertThrows(RegraNegocioException.class,
                () -> service.agendar(cliente, carlos, corte, proximo(DayOfWeek.TUESDAY, 7, 30), null));
        // 19:40 + 50 min ultrapassa as 20:00
        assertThrows(RegraNegocioException.class,
                () -> service.agendar(cliente, carlos, corteBarba, proximo(DayOfWeek.TUESDAY, 19, 40), null));
    }

    @Test
    void aceitaUltimoHorarioQueAindaCabe() throws Exception {
        service.agendar(cliente, carlos, corte, proximo(DayOfWeek.TUESDAY, 19, 30), null); // termina 20:00
    }

    @Test
    void recusaBarbeiroInativoECamposObrigatorios() {
        carlos.setAtivo(false);
        assertThrows(RegraNegocioException.class,
                () -> service.agendar(cliente, carlos, corte, proximo(DayOfWeek.TUESDAY, 9, 0), null));
        assertThrows(RegraNegocioException.class,
                () -> service.agendar(null, andre, corte, proximo(DayOfWeek.TUESDAY, 9, 0), null));
        assertThrows(RegraNegocioException.class,
                () -> service.agendar(cliente, andre, null, proximo(DayOfWeek.TUESDAY, 9, 0), null));
        assertThrows(RegraNegocioException.class,
                () -> service.agendar(cliente, andre, corte, null, null));
    }

    @Test
    void detectaConflitoConsiderandoADuracaoDoServico() throws Exception {
        LocalDateTime nove = proximo(DayOfWeek.WEDNESDAY, 9, 0);
        service.agendar(cliente, carlos, corteBarba, nove, null); // 09:00–09:50
        assertThrows(RegraNegocioException.class,
                () -> service.agendar(cliente, carlos, corte, nove.plusMinutes(20), null)); // sobrepõe
        service.agendar(cliente, carlos, corte, nove.plusMinutes(50), null);                // encosta: pode
        service.agendar(cliente, andre, corte, nove, null);                                  // outro barbeiro: pode
    }

    @Test
    void agendamentoCanceladoLiberaOHorario() throws Exception {
        LocalDateTime nove = proximo(DayOfWeek.THURSDAY, 9, 0);
        Agendamento a = service.agendar(cliente, carlos, corte, nove, null);
        service.cancelar(a.getId());
        service.agendar(cliente, carlos, corte, nove, null);
    }

    @Test
    void remarcarNaoConflitaComSiMesmoMasConflitaComOutros() throws Exception {
        LocalDateTime nove = proximo(DayOfWeek.FRIDAY, 9, 0);
        Agendamento a = service.agendar(cliente, carlos, corte, nove, null);
        Agendamento b = service.agendar(cliente, carlos, corte, nove.plusHours(2), null);
        service.reagendar(a.getId(), cliente, carlos, corte, nove.plusMinutes(10), "ajuste"); // sobrepõe só a si
        assertThrows(RegraNegocioException.class,
                () -> service.reagendar(b.getId(), cliente, carlos, corte, nove.plusMinutes(20), null));
    }

    @Test
    void naoConcluiAtendimentoQueAindaNaoComecou() throws Exception {
        Agendamento a = service.agendar(cliente, carlos, corte, proximo(DayOfWeek.TUESDAY, 9, 0), null);
        assertThrows(RegraNegocioException.class, () -> service.concluir(a.getId()));
    }

    @Test
    void soAgendadoPodeSerCanceladoOuConcluido() throws Exception {
        Agendamento a = service.agendar(cliente, carlos, corte, proximo(DayOfWeek.TUESDAY, 9, 0), null);
        service.cancelar(a.getId());
        assertThrows(RegraNegocioException.class, () -> service.cancelar(a.getId()));
        assertThrows(RegraNegocioException.class, () -> service.concluir(a.getId()));
        assertThrows(RegraNegocioException.class,
                () -> service.reagendar(a.getId(), cliente, carlos, corte, proximo(DayOfWeek.TUESDAY, 10, 0), null));
    }

    @Test
    void precoFicaCongeladoNoAgendamento() throws Exception {
        Agendamento a = service.agendar(cliente, carlos, corte, proximo(DayOfWeek.TUESDAY, 9, 0), null);
        corte.setPreco(new BigDecimal("40.00"));
        assertEquals(new BigDecimal("35.00"), a.getValor());
    }

    @Test
    void atendimentoConcluidoNaoPodeSerExcluido() throws Exception {
        Agendamento a = service.agendar(cliente, carlos, corte, proximo(DayOfWeek.TUESDAY, 9, 0), null);
        a.setStatus(StatusAgendamento.CONCLUIDO);
        assertThrows(RegraNegocioException.class, () -> service.excluir(a.getId()));

        Agendamento b = service.agendar(cliente, carlos, corte, proximo(DayOfWeek.TUESDAY, 11, 0), null);
        service.cancelar(b.getId());
        service.excluir(b.getId());
        assertThrows(RegraNegocioException.class, () -> service.buscarPorId(b.getId()));
    }

    @Test
    void observacaoLongaDemaisEhRecusadaAntesDoBanco() {
        assertThrows(RegraNegocioException.class, () -> service.agendar(
                cliente, carlos, corte, proximo(DayOfWeek.TUESDAY, 9, 0), "x".repeat(256)));
    }

    @Test
    void agendamentoInexistenteGeraMensagemDeRegraDeNegocio() {
        assertThrows(RegraNegocioException.class, () -> service.cancelar(999));
    }

    @Test
    void gravacaoAtomicaRecusaHorarioQueFoiOcupadoNoMeioDoCaminho() throws Exception {
        // Simula a corrida entre duas máquinas: a checagem prévia passa, mas outro agendamento
        // entra antes da gravação. A gravação atômica precisa recusar.
        LocalDateTime nove = proximo(DayOfWeek.TUESDAY, 9, 0);
        boolean[] primeiraConsulta = {true};
        DaosEmMemoria.Agendamentos corrida = new DaosEmMemoria.Agendamentos() {
            @Override
            public boolean existeConflito(int barbeiroId, LocalDateTime inicio, LocalDateTime fim, int ignorarId) {
                if (primeiraConsulta[0]) { // só a checagem prévia do service "não vê" o outro agendamento
                    primeiraConsulta[0] = false;
                    return false;
                }
                return super.existeConflito(barbeiroId, inicio, fim, ignorarId);
            }
        };
        Agendamento outro = new Agendamento(cliente, carlos, corte, nove);
        corrida.dados.put(99, comId(outro, 99));
        AgendamentoService servico = new AgendamentoService(corrida);

        RegraNegocioException erro = assertThrows(RegraNegocioException.class,
                () -> servico.agendar(cliente, carlos, corte, nove, null));
        assertEquals(true, erro.getMessage().contains("já possui um agendamento nesse horário"));
        assertEquals(1, corrida.dados.size()); // nada foi gravado
    }
}
