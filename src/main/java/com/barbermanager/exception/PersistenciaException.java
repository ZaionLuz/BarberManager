package com.barbermanager.exception;

/**
 * Exceção de infraestrutura: encapsula SQLException e outros erros de acesso a dados,
 * para que as camadas de cima não dependam de java.sql.
 */
public class PersistenciaException extends Exception {

    private static final long serialVersionUID = 1L;

    public PersistenciaException(String mensagem) {
        super(mensagem);
    }

    public PersistenciaException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
