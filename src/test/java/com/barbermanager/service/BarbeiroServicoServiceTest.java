package com.barbermanager.service;

import com.barbermanager.exception.RegraNegocioException;
import com.barbermanager.model.Agendamento;
import com.barbermanager.model.Barbeiro;
import com.barbermanager.model.Cliente;
import com.barbermanager.model.Servico;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BarbeiroServicoServiceTest {

    private DaosEmMemoria.Barbeiros barbeiros;
    private DaosEmMemoria.Servicos servicos;
    private DaosEmMemoria.Agendamentos agendamentos;
    private BarbeiroService barbeiroService;
    private ServicoService servicoService;

    @BeforeEach
    void preparar() {
        barbeiros = new DaosEmMemoria.Barbeiros();
        servicos = new DaosEmMemoria.Servicos();
        agendamentos = new DaosEmMemoria.Agendamentos();
        barbeiroService = new BarbeiroService(barbeiros, agendamentos);
        servicoService = new ServicoService(servicos, agendamentos);
    }

    private void criarAgendamentoUsando(Barbeiro b, Servico s) {
        Cliente c = new Cliente("João Silva", "88999991111");
        c.setId(1);
        agendamentos.inserir(new Agendamento(c, b, s, LocalDateTime.now().plusDays(1)));
    }

    // ---------------- Barbeiro
    @Test
    void cadastraBarbeiroJaInativoEmUmaSoGravacao() throws Exception {
        Barbeiro b = barbeiroService.cadastrarBarbeiro("Bruno Lima", "(88) 99444-5566", "Coloração", false);
        assertFalse(barbeiroService.buscarPorId(b.getId()).isAtivo());
        assertTrue(barbeiroService.listarAtivos().isEmpty());
    }

    @Test
    void especialidadeVaziaViraNulaEMuitoLongaEhRecusada() throws Exception {
        Barbeiro b = barbeiroService.cadastrarBarbeiro("Carlos Mendes", "88991112233", "  ");
        assertEquals(null, b.getEspecialidade());
        assertThrows(RegraNegocioException.class,
                () -> barbeiroService.cadastrarBarbeiro("André Souza", "88992223344", "x".repeat(81)));
    }

    @Test
    void barbeiroComHistoricoNaoPodeSerExcluido() throws Exception {
        Barbeiro b = barbeiroService.cadastrarBarbeiro("Carlos Mendes", "88991112233", null);
        Servico s = servicoService.cadastrarServico("Corte", new BigDecimal("35"), 30);
        criarAgendamentoUsando(b, s);
        assertThrows(RegraNegocioException.class, () -> barbeiroService.excluirBarbeiro(b.getId()));
    }

    @Test
    void alternarAtivoPersiste() throws Exception {
        Barbeiro b = barbeiroService.cadastrarBarbeiro("Carlos Mendes", "88991112233", null);
        barbeiroService.alterarAtivo(b.getId(), false);
        assertFalse(barbeiroService.buscarPorId(b.getId()).isAtivo());
    }

    // ---------------- Serviço
    @Test
    void precoAceitaVirgulaPontoEMoeda() throws Exception {
        assertEquals(new BigDecimal("35.50"), servicoService.cadastrarServico("Corte", "35,50", "30").getPreco());
        assertEquals(new BigDecimal("1234.56"), servicoService.cadastrarServico("Luxo", "R$ 1.234,56", "60").getPreco());
        assertEquals(new BigDecimal("40.00"), servicoService.cadastrarServico("Barba", "40", "20").getPreco());
    }

    @Test
    void recusaPrecoInvalidoZeroEDuracaoForaDoLimite() {
        assertThrows(RegraNegocioException.class, () -> servicoService.cadastrarServico("Corte", "abc", "30"));
        assertThrows(RegraNegocioException.class, () -> servicoService.cadastrarServico("Corte", "0", "30"));
        assertThrows(RegraNegocioException.class, () -> servicoService.cadastrarServico("Corte", "-5", "30"));
        assertThrows(RegraNegocioException.class, () -> servicoService.cadastrarServico("Corte", "35", "4"));
        assertThrows(RegraNegocioException.class, () -> servicoService.cadastrarServico("Corte", "35", "241"));
        assertThrows(RegraNegocioException.class, () -> servicoService.cadastrarServico("Corte", "35", "meia hora"));
    }

    @Test
    void nomeDoServicoEUnicoSemDiferenciarMaiusculasECabeNoBanco() throws Exception {
        servicoService.cadastrarServico("Corte masculino", "35", "30");
        assertThrows(RegraNegocioException.class, () -> servicoService.cadastrarServico("CORTE MASCULINO", "40", "30"));
        assertThrows(RegraNegocioException.class, () -> servicoService.cadastrarServico("x".repeat(81), "40", "30"));
    }

    @Test
    void servicoUsadoEmAgendamentoNaoPodeSerExcluido() throws Exception {
        Barbeiro b = barbeiroService.cadastrarBarbeiro("Carlos Mendes", "88991112233", null);
        Servico s = servicoService.cadastrarServico("Corte", "35", "30");
        criarAgendamentoUsando(b, s);
        assertThrows(RegraNegocioException.class, () -> servicoService.excluirServico(s.getId()));
    }
}
