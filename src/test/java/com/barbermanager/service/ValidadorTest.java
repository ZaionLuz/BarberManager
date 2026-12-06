package com.barbermanager.service;

import com.barbermanager.exception.RegraNegocioException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ValidadorTest {

    @Test
    void nomeObrigatorioComTamanhoEntre3e100() throws Exception {
        assertEquals("Ana Maria", Validador.nome("  Ana   Maria ", "Nome"));
        assertThrows(RegraNegocioException.class, () -> Validador.nome("  ", "Nome"));
        assertThrows(RegraNegocioException.class, () -> Validador.nome("Al", "Nome"));
        assertThrows(RegraNegocioException.class, () -> Validador.nome("A".repeat(101), "Nome"));
    }

    @Test
    void telefoneAceitaMascaraEGuardaSoDigitos() throws Exception {
        assertEquals("88999998888", Validador.telefone("(88) 99999-8888"));
        assertEquals("8832221111", Validador.telefone("88 3222 1111"));
        assertThrows(RegraNegocioException.class, () -> Validador.telefone("12345"));
        assertThrows(RegraNegocioException.class, () -> Validador.telefone("889999988889"));
        assertThrows(RegraNegocioException.class, () -> Validador.telefone(null));
    }

    @Test
    void emailEOpcionalMasPrecisaSerValidoECabeNoBanco() throws Exception {
        assertNull(Validador.emailOpcional(null));
        assertNull(Validador.emailOpcional("   "));
        assertEquals("joao@email.com", Validador.emailOpcional(" Joao@Email.com "));
        assertThrows(RegraNegocioException.class, () -> Validador.emailOpcional("sem-arroba"));
        assertThrows(RegraNegocioException.class, () -> Validador.emailOpcional("a".repeat(115) + "@x.com"));
    }

    @Test
    void textoOpcionalRespeitaLimiteDaColuna() throws Exception {
        assertNull(Validador.textoOpcional("  ", 80, "Especialidade"));
        assertEquals("Barba", Validador.textoOpcional(" Barba ", 80, "Especialidade"));
        assertEquals(80, Validador.textoOpcional("x".repeat(80), 80, "Especialidade").length());
        assertThrows(RegraNegocioException.class, () -> Validador.textoOpcional("x".repeat(81), 80, "Especialidade"));
    }

    @Test
    void obrigatorioComLimite() throws Exception {
        assertEquals("Corte", Validador.obrigatorio(" Corte ", 80, "Nome do serviço"));
        assertThrows(RegraNegocioException.class, () -> Validador.obrigatorio("", 80, "Nome do serviço"));
        assertThrows(RegraNegocioException.class, () -> Validador.obrigatorio("x".repeat(81), 80, "Nome do serviço"));
    }
}
