package com.barbermanager.service;

import com.barbermanager.exception.RegraNegocioException;

import java.util.regex.Pattern;

/** Validações reutilizadas pelos services. */
final class Validador {

    private static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");

    private Validador() {
    }

    static String obrigatorio(String valor, String campo) throws RegraNegocioException {
        if (valor == null || valor.trim().isEmpty()) {
            throw new RegraNegocioException("O campo \"" + campo + "\" é obrigatório.");
        }
        return valor.trim();
    }

    static String nome(String valor, String campo) throws RegraNegocioException {
        String nome = obrigatorio(valor, campo).replaceAll("\\s+", " ");
        if (nome.length() < 3) {
            throw new RegraNegocioException("O campo \"" + campo + "\" deve ter pelo menos 3 caracteres.");
        }
        if (nome.length() > 100) {
            throw new RegraNegocioException("O campo \"" + campo + "\" deve ter no máximo 100 caracteres.");
        }
        return nome;
    }

    /** Aceita "(88) 99999-9999", "88 99999 9999" etc. e devolve só os dígitos (DDD + número). */
    static String telefone(String valor) throws RegraNegocioException {
        String digitos = obrigatorio(valor, "Telefone").replaceAll("\\D", "");
        if (digitos.length() < 10 || digitos.length() > 11) {
            throw new RegraNegocioException("Telefone inválido. Informe DDD + número (10 ou 11 dígitos).");
        }
        return digitos;
    }

    /** E-mail é opcional; se vier preenchido, precisa ter formato válido (até 120 caracteres). */
    static String emailOpcional(String valor) throws RegraNegocioException {
        if (valor == null || valor.isBlank()) return null;
        String email = valor.trim().toLowerCase();
        if (!EMAIL.matcher(email).matches()) {
            throw new RegraNegocioException("E-mail inválido.");
        }
        if (email.length() > 120) {
            throw new RegraNegocioException("O campo \"E-mail\" deve ter no máximo 120 caracteres.");
        }
        return email;
    }

    /** Texto opcional: devolve null se vier vazio e recusa textos maiores que o limite da coluna no banco. */
    static String textoOpcional(String valor, int maximo, String campo) throws RegraNegocioException {
        if (valor == null || valor.isBlank()) return null;
        String texto = valor.trim();
        if (texto.length() > maximo) {
            throw new RegraNegocioException("O campo \"" + campo + "\" deve ter no máximo " + maximo
                    + " caracteres (atual: " + texto.length() + ").");
        }
        return texto;
    }

    /** Texto obrigatório com limite máximo de caracteres. */
    static String obrigatorio(String valor, int maximo, String campo) throws RegraNegocioException {
        String texto = obrigatorio(valor, campo);
        if (texto.length() > maximo) {
            throw new RegraNegocioException("O campo \"" + campo + "\" deve ter no máximo " + maximo
                    + " caracteres (atual: " + texto.length() + ").");
        }
        return texto;
    }
}
