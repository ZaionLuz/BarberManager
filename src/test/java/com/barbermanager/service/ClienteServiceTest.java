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
import static org.junit.jupiter.api.Assertions.assertThrows;

class ClienteServiceTest {

    private DaosEmMemoria.Clientes clientes;
    private DaosEmMemoria.Agendamentos agendamentos;
    private ClienteService service;

    @BeforeEach
    void preparar() {
        clientes = new DaosEmMemoria.Clientes();
        agendamentos = new DaosEmMemoria.Agendamentos();
        service = new ClienteService(clientes, agendamentos);
    }

    @Test
    void cadastraSalvandoTelefoneSoComNumeros() throws Exception {
        Cliente c = service.cadastrarCliente("João Silva", "(88) 99999-1111", "Joao@Email.com");
        assertEquals("88999991111", c.getTelefone());
        assertEquals("joao@email.com", c.getEmail());
    }

    @Test
    void naoPermiteTelefoneRepetido() throws Exception {
        service.cadastrarCliente("João Silva", "88999991111");
        assertThrows(RegraNegocioException.class, () -> service.cadastrarCliente("Outro Nome", "(88) 99999-1111"));
    }

    @Test
    void atualizarSemInformarEmailPreservaOEmailCadastrado() throws Exception {
        Cliente c = service.cadastrarCliente("João Silva", "88999991111", "joao@email.com");
        service.atualizarCliente(c.getId(), "João da Silva", "88999991111"); // versão usada antes pela tela
        assertEquals("joao@email.com", service.buscarPorId(c.getId()).getEmail());
        assertEquals("João da Silva", service.buscarPorId(c.getId()).getNome());
    }

    @Test
    void atualizarComEmailVazioRemoveOEmail() throws Exception {
        Cliente c = service.cadastrarCliente("João Silva", "88999991111", "joao@email.com");
        service.atualizarCliente(c.getId(), "João Silva", "88999991111", "");
        assertEquals(null, service.buscarPorId(c.getId()).getEmail());
    }

    @Test
    void mantemOProprioTelefoneAoEditar() throws Exception {
        Cliente c = service.cadastrarCliente("João Silva", "88999991111");
        service.atualizarCliente(c.getId(), "João S.", "88999991111"); // não deve acusar duplicidade consigo mesmo
        assertEquals("João S.", service.buscarPorId(c.getId()).getNome());
    }

    @Test
    void naoExcluiClienteComAgendamento() throws Exception {
        Cliente c = service.cadastrarCliente("João Silva", "88999991111");
        Barbeiro b = new Barbeiro("Carlos Mendes", "88991112233", null);
        b.setId(1);
        Servico s = new Servico("Corte", new BigDecimal("35.00"), 30);
        s.setId(1);
        agendamentos.inserir(new Agendamento(c, b, s, LocalDateTime.now().plusDays(1)));
        assertThrows(RegraNegocioException.class, () -> service.excluirCliente(c.getId()));
    }

    @Test
    void excluiClienteSemAgendamento() throws Exception {
        Cliente c = service.cadastrarCliente("João Silva", "88999991111");
        service.excluirCliente(c.getId());
        assertThrows(RegraNegocioException.class, () -> service.buscarPorId(c.getId()));
    }
}
