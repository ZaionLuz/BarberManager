package com.barbermanager.exception;

/**
 * Violação de regra de negócio (campo obrigatório, horário ocupado, etc.).
 * A mensagem já é amigável e pode ser exibida direto num Alert.
 */
public class RegraNegocioException extends Exception {

    private static final long serialVersionUID = 1L;

    public RegraNegocioException(String mensagem) {
        super(mensagem);
    }
}
