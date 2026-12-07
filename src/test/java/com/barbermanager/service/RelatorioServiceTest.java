package com.barbermanager.service;

import com.barbermanager.exception.RegraNegocioException;
import com.barbermanager.model.Agendamento;
import com.barbermanager.model.Barbeiro;
import com.barbermanager.model.Cliente;
import com.barbermanager.model.Entidade;
import com.barbermanager.model.Servico;
import com.barbermanager.model.StatusAgendamento;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RelatorioServiceTest {

    private DaosEmMemoria.Agendamentos dao;
    private RelatorioService relatorio;
    private AgendamentoService agenda;
    private Cliente joao;
    private Cliente pedro;
    private Barbeiro carlos;
    private Barbeiro andre;
    private Servico corte;  // 35,00
    private Servico barba;  // 25,00

    private static <T extends Entidade> T comId(T e, int id) {
        e.setId(id);
        return e;
    }

    @BeforeEach
    void preparar() {
        dao = new DaosEmMemoria.Agendamentos();
        relatorio = new RelatorioService(dao);
        agenda = new AgendamentoService(dao);
        joao = comId(new Cliente("João Silva", "88999991111"), 1);
        pedro = comId(new Cliente("Pedro Henrique", "88999992222"), 2);
        carlos = comId(new Barbeiro("Carlos Mendes", "88991112233", null), 1);
        andre = comId(new Barbeiro("André Souza", "88992223344", null), 2);
        corte = comId(new Servico("Corte", new BigDecimal("35.00"), 30), 1);
        barba = comId(new Servico("Barba", new BigDecimal("25.00"), 20), 2);
    }

    private void registrar(Cliente c, Barbeiro b, Servico s, LocalDateTime quando, StatusAgendamento status) {
        Agendamento a = new Agendamento(c, b, s, quando);
        a.setStatus(status);
        dao.inserir(a);
    }

    @Test
    void faturamentoSoContaAtendimentosConcluidos() throws Exception {
        LocalDate dia = LocalDate.of(2026, 11, 10);
        registrar(joao, carlos, corte, dia.atTime(9, 0), StatusAgendamento.CONCLUIDO);
        registrar(pedro, carlos, barba, dia.atTime(10, 0), StatusAgendamento.CONCLUIDO);
        registrar(joao, andre, corte, dia.atTime(11, 0), StatusAgendamento.CANCELADO);
        registrar(pedro, andre, corte, dia.atTime(14, 0), StatusAgendamento.AGENDADO);

        RelatorioService.Relatorio r = relatorio.gerar(dia, dia);

        assertEquals(4, r.totalAgendamentos());
        assertEquals(2, r.concluidos());
        assertEquals(1, r.cancelados());
        assertEquals(1, r.agendados());
        assertEquals(new BigDecimal("60.00"), r.faturamento());
        assertEquals(new BigDecimal("30.00"), r.ticketMedio());
    }

    @Test
    void agrupaPorBarbeiroEPorServicoOrdenandoPeloFaturamento() throws Exception {
        LocalDate dia = LocalDate.of(2026, 11, 10);
        registrar(joao, carlos, corte, dia.atTime(9, 0), StatusAgendamento.CONCLUIDO);
        registrar(pedro, carlos, corte, dia.atTime(10, 0), StatusAgendamento.CONCLUIDO);
        registrar(joao, andre, barba, dia.atTime(11, 0), StatusAgendamento.CONCLUIDO);

        RelatorioService.Relatorio r = relatorio.gerar(dia, dia);

        assertEquals("Carlos Mendes", r.porBarbeiro().get(0).nome());
        assertEquals(2, r.porBarbeiro().get(0).atendimentos());
        assertEquals(new BigDecimal("70.00"), r.porBarbeiro().get(0).faturamento());
        assertEquals("André Souza", r.porBarbeiro().get(1).nome());
        assertEquals("Corte", r.porServico().get(0).nome());
        assertEquals(new BigDecimal("70.00"), r.porServico().get(0).faturamento());
    }

    @Test
    void periodoVazioDevolveZerosSemErro() throws Exception {
        RelatorioService.Relatorio r = relatorio.gerar(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31));
        assertEquals(0, r.totalAgendamentos());
        assertEquals(BigDecimal.ZERO, r.faturamento());
        assertEquals(BigDecimal.ZERO, r.ticketMedio());
        assertEquals(0, r.porBarbeiro().size());
    }

    @Test
    void usaApenasOsDiasDoPeriodoIncluindoOsExtremos() throws Exception {
        registrar(joao, carlos, corte, LocalDate.of(2026, 11, 9).atTime(18, 0), StatusAgendamento.CONCLUIDO);
        registrar(joao, carlos, corte, LocalDate.of(2026, 11, 10).atTime(8, 0), StatusAgendamento.CONCLUIDO);
        registrar(joao, carlos, corte, LocalDate.of(2026, 11, 12).atTime(19, 30), StatusAgendamento.CONCLUIDO);
        registrar(joao, carlos, corte, LocalDate.of(2026, 11, 13).atTime(9, 0), StatusAgendamento.CONCLUIDO);
        RelatorioService.Relatorio r = relatorio.gerar(LocalDate.of(2026, 11, 10), LocalDate.of(2026, 11, 12));
        assertEquals(2, r.concluidos());
    }

    @Test
    void recusaPeriodoInvalido() {
        LocalDate hoje = LocalDate.of(2026, 11, 10);
        assertThrows(RegraNegocioException.class, () -> relatorio.gerar(null, hoje));
        assertThrows(RegraNegocioException.class, () -> relatorio.gerar(hoje, null));
        assertThrows(RegraNegocioException.class, () -> relatorio.gerar(hoje, hoje.minusDays(1)));
        assertThrows(RegraNegocioException.class, () -> relatorio.gerar(hoje, hoje.plusDays(366)));
    }

    @Test
    void historicoDoClienteResumeAtendimentosEGasto() throws Exception {
        registrar(joao, carlos, corte, LocalDate.of(2026, 10, 1).atTime(9, 0), StatusAgendamento.CONCLUIDO);
        registrar(joao, andre, barba, LocalDate.of(2026, 10, 20).atTime(15, 0), StatusAgendamento.CONCLUIDO);
        registrar(joao, carlos, corte, LocalDate.of(2026, 10, 25).atTime(10, 0), StatusAgendamento.CANCELADO);
        registrar(joao, carlos, corte, LocalDate.now().plusDays(3).atTime(10, 0), StatusAgendamento.AGENDADO);
        registrar(pedro, carlos, corte, LocalDate.of(2026, 10, 2).atTime(10, 0), StatusAgendamento.CONCLUIDO);

        AgendamentoService.HistoricoCliente h = agenda.historicoDoCliente(joao.getId());

        assertEquals(4, h.agendamentos().size());
        assertEquals(2, h.concluidos());
        assertEquals(1, h.cancelados());
        assertEquals(1, h.agendados());
        assertEquals(new BigDecimal("60.00"), h.totalGasto());
        assertEquals(LocalDate.of(2026, 10, 20).atTime(15, 0), h.ultimoAtendimento());
        // do mais recente para o mais antigo
        assertEquals(StatusAgendamento.AGENDADO, h.agendamentos().get(0).getStatus());
    }

    @Test
    void clienteSemAtendimentosTemHistoricoVazio() throws Exception {
        AgendamentoService.HistoricoCliente h = agenda.historicoDoCliente(99);
        assertEquals(0, h.agendamentos().size());
        assertEquals(BigDecimal.ZERO, h.totalGasto());
        assertNull(h.ultimoAtendimento());
    }
}
