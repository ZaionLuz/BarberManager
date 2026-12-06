package com.barbermanager.database;

import com.barbermanager.exception.ConexaoException;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Fábrica de conexões JDBC com o MySQL.
 * Configuração por variáveis de ambiente (com valores padrão para desenvolvimento local):
 *   DB_URL      (padrão: jdbc:mysql://localhost:3306/barbermanager)
 *   DB_USER     (padrão: root)
 *   DB_PASSWORD (padrão: vazio)
 */
public final class ConnectionFactory {

    private static final String URL = env("DB_URL",
            "jdbc:mysql://localhost:3306/barbermanager?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=America/Sao_Paulo&connectTimeout=5000");
    private static final String USUARIO = env("DB_USER", "root");
    private static final String SENHA = env("DB_PASSWORD", "");

    private ConnectionFactory() {
    }

    public static Connection getConnection() throws ConexaoException {
        try {
            DriverManager.setLoginTimeout(5);
            return DriverManager.getConnection(URL, USUARIO, SENHA);
        } catch (SQLException e) {
            throw new ConexaoException(
                    "Não foi possível conectar ao banco de dados. Verifique se o MySQL está ligado "
                            + "e se o banco 'barbermanager' foi criado (script database/barbermanager.sql).", e);
        }
    }

    private static String env(String chave, String padrao) {
        String valor = System.getenv(chave);
        return valor == null || valor.isBlank() ? padrao : valor;
    }
}
