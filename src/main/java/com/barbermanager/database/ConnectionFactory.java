package com.barbermanager.database;

import com.barbermanager.config.Configuracao;
import com.barbermanager.exception.ConexaoException;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.logging.Logger;

/**
 * Fábrica de conexões JDBC com o MySQL. A configuração (URL, usuário e senha) vem de
 * {@link Configuracao}: variáveis de ambiente, arquivo barbermanager.properties ou valores padrão.
 */
public final class ConnectionFactory {

    private static final Logger LOGGER = Logger.getLogger(ConnectionFactory.class.getName());
    private static final Configuracao CONFIG = Configuracao.carregar();

    static {
        LOGGER.info("Banco de dados: " + CONFIG);
        if (CONFIG.usaCredenciaisPadrao()) {
            LOGGER.warning("Usando o usuário 'root' sem senha (padrão de desenvolvimento). "
                    + "Para uso real, defina uma senha em barbermanager.properties ou em DB_PASSWORD.");
        }
    }

    private ConnectionFactory() {
    }

    public static Connection getConnection() throws ConexaoException {
        try {
            DriverManager.setLoginTimeout(5);
            return DriverManager.getConnection(CONFIG.url(), CONFIG.usuario(), CONFIG.senha());
        } catch (SQLException e) {
            throw new ConexaoException(
                    "Não foi possível conectar ao banco de dados. Verifique se o MySQL está ligado, "
                            + "se o banco 'barbermanager' foi criado (database/barbermanager.sql) "
                            + "e se o usuário e a senha estão corretos.", e);
        }
    }
}
