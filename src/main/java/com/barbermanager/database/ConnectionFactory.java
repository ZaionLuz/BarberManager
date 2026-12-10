package com.barbermanager.database;

import com.barbermanager.config.Configuracao;
import com.barbermanager.exception.ConexaoException;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.logging.Level;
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
            Connection conexao = DriverManager.getConnection(CONFIG.url(), CONFIG.usuario(), CONFIG.senha());
            atualizarEstruturaUmaVez(conexao);
            return conexao;
        } catch (SQLException e) {
            throw new ConexaoException(
                    "Não foi possível conectar ao banco de dados. Verifique se o MySQL está ligado, "
                            + "se o banco 'barbermanager' foi criado (database/barbermanager.sql) "
                            + "e se o usuário e a senha estão corretos.", e);
        }
    }

    private static volatile boolean estruturaVerificada = false;

    /**
     * Na primeira conexão, adiciona ao banco o que versões novas do programa precisam
     * (hoje, a coluna agendamento.valor), sem apagar nada. Assim um banco criado antes
     * dessas mudanças continua funcionando sem rodar o script de novo.
     */
    private static synchronized void atualizarEstruturaUmaVez(Connection conexao) {
        if (estruturaVerificada) return;
        try {
            boolean temValor;
            try (ResultSet rs = conexao.getMetaData().getColumns(conexao.getCatalog(), null, "agendamento", "valor")) {
                temValor = rs.next();
            }
            if (!temValor) {
                try (Statement stmt = conexao.createStatement()) {
                    stmt.executeUpdate("ALTER TABLE agendamento ADD COLUMN valor DECIMAL(10,2) NULL AFTER observacao");
                    stmt.executeUpdate("UPDATE agendamento a JOIN servico s ON s.id = a.servico_id "
                            + "SET a.valor = s.preco WHERE a.valor IS NULL");
                }
                LOGGER.info("Banco atualizado: coluna agendamento.valor criada e preenchida.");
            }
            estruturaVerificada = true;
        } catch (SQLException e) {
            LOGGER.log(Level.WARNING, "Não foi possível atualizar a estrutura do banco. "
                    + "Rode database/barbermanager.sql no MySQL.", e);
        }
    }
}
