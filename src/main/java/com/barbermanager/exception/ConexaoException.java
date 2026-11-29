package com.barbermanager.exception;

/** Falha ao abrir conexão com o MySQL (servidor desligado, senha errada, banco inexistente...). */
public class ConexaoException extends PersistenciaException {

    private static final long serialVersionUID = 1L;

    public ConexaoException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
