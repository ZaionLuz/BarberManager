package com.barbermanager.dao.jdbc;

import com.barbermanager.dao.GenericDAO;
import com.barbermanager.database.ConnectionFactory;
import com.barbermanager.exception.PersistenciaException;
import com.barbermanager.model.Entidade;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Implementação base do CRUD em JDBC (padrão Template Method).
 * Cada DAO concreto informa só o que é específico: SQLs, como ler uma linha
 * e como preencher os parâmetros. Toda SQLException é tratada aqui e convertida em
 * PersistenciaException com mensagem amigável.
 */
public abstract class AbstractJdbcDAO<T extends Entidade> implements GenericDAO<T> {

    private static final Logger LOGGER = Logger.getLogger(AbstractJdbcDAO.class.getName());

    // ---- O que cada DAO concreto precisa fornecer ----
    protected abstract String nomeEntidade();          // ex.: "cliente" (usado nas mensagens)
    protected abstract String sqlInsert();
    protected abstract String sqlUpdate();              // o id deve ser o ÚLTIMO parâmetro
    protected abstract String sqlDelete();
    protected abstract String sqlSelectTodos();         // sem WHERE / ORDER BY
    protected abstract String colunaId();               // ex.: "c.id"
    protected abstract String ordenacao();              // ex.: "c.nome"
    protected abstract T mapear(ResultSet rs) throws SQLException;
    /** Preenche os parâmetros de INSERT/UPDATE e devolve o próximo índice livre. */
    protected abstract int preencher(PreparedStatement stmt, T entidade) throws SQLException;

    // ---- CRUD ----

    /** Usa try-catch-finally explícito para fechar os recursos manualmente. */
    @Override
    public void inserir(T entidade) throws PersistenciaException {
        Connection conexao = null;
        PreparedStatement stmt = null;
        ResultSet chaves = null;
        try {
            conexao = ConnectionFactory.getConnection();
            stmt = conexao.prepareStatement(sqlInsert(), Statement.RETURN_GENERATED_KEYS);
            preencher(stmt, entidade);
            stmt.executeUpdate();

            chaves = stmt.getGeneratedKeys();
            if (chaves.next()) {
                entidade.setId(chaves.getInt(1));
            }
        } catch (SQLException e) {
            throw traduzir(e, "inserir");
        } finally {
            fecharSilenciosamente(chaves);
            fecharSilenciosamente(stmt);
            fecharSilenciosamente(conexao);
        }
    }

    @Override
    public void atualizar(T entidade) throws PersistenciaException {
        try (Connection conexao = ConnectionFactory.getConnection();
             PreparedStatement stmt = conexao.prepareStatement(sqlUpdate())) {
            int proximo = preencher(stmt, entidade);
            stmt.setInt(proximo, entidade.getId());
            if (stmt.executeUpdate() == 0) {
                throw new PersistenciaException("Registro de " + nomeEntidade() + " não encontrado (id "
                        + entidade.getId() + "). Ele pode ter sido excluído.");
            }
        } catch (SQLException e) {
            throw traduzir(e, "atualizar");
        }
    }

    @Override
    public void excluir(int id) throws PersistenciaException {
        try (Connection conexao = ConnectionFactory.getConnection();
             PreparedStatement stmt = conexao.prepareStatement(sqlDelete())) {
            stmt.setInt(1, id);
            if (stmt.executeUpdate() == 0) {
                throw new PersistenciaException("Registro de " + nomeEntidade() + " não encontrado (id " + id
                        + "). Ele pode já ter sido excluído.");
            }
        } catch (SQLException e) {
            throw traduzir(e, "excluir");
        }
    }

    @Override
    public Optional<T> buscarPorId(int id) throws PersistenciaException {
        List<T> lista = consultar(sqlSelectTodos() + " WHERE " + colunaId() + " = ?", id);
        return lista.isEmpty() ? Optional.empty() : Optional.of(lista.get(0));
    }

    @Override
    public List<T> listarTodos() throws PersistenciaException {
        return consultar(sqlSelectTodos() + " ORDER BY " + ordenacao());
    }

    // ---- Utilitários para as subclasses ----

    /** Executa um SELECT com parâmetros e mapeia todas as linhas. */
    protected List<T> consultar(String sql, Object... parametros) throws PersistenciaException {
        try (Connection conexao = ConnectionFactory.getConnection();
             PreparedStatement stmt = conexao.prepareStatement(sql)) {
            definirParametros(stmt, parametros);
            try (ResultSet rs = stmt.executeQuery()) {
                List<T> resultado = new ArrayList<>();
                while (rs.next()) {
                    resultado.add(mapear(rs));
                }
                return resultado;
            }
        } catch (SQLException e) {
            throw traduzir(e, "consultar");
        }
    }

    /** Executa um SELECT que devolve "existe ou não" (ex.: SELECT 1 ... LIMIT 1). */
    protected boolean existe(String sql, Object... parametros) throws PersistenciaException {
        try (Connection conexao = ConnectionFactory.getConnection();
             PreparedStatement stmt = conexao.prepareStatement(sql)) {
            definirParametros(stmt, parametros);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw traduzir(e, "consultar");
        }
    }

    protected void definirParametros(PreparedStatement stmt, Object... parametros) throws SQLException {
        for (int i = 0; i < parametros.length; i++) {
            stmt.setObject(i + 1, parametros[i]);
        }
    }

    /** Converte SQLException em PersistenciaException com mensagem legível para o usuário. */
    protected PersistenciaException traduzir(SQLException e, String operacao) {
        String mensagem;
        if (e instanceof SQLIntegrityConstraintViolationException || "23000".equals(e.getSQLState())) {
            if (e.getErrorCode() == 1451) {
                mensagem = "Não é possível excluir este " + nomeEntidade()
                        + " porque ele está vinculado a outros registros (ex.: agendamentos).";
            } else if (e.getErrorCode() == 1062) {
                mensagem = "Já existe um " + nomeEntidade() + " cadastrado com esses dados.";
            } else {
                mensagem = "Os dados de " + nomeEntidade() + " violam uma restrição do banco.";
            }
        } else {
            mensagem = "Erro ao " + operacao + " " + nomeEntidade() + " no banco de dados.";
        }
        // O detalhe técnico vai para o log; o usuário vê só a mensagem amigável.
        LOGGER.log(Level.WARNING, "Falha ao " + operacao + " " + nomeEntidade()
                + " [SQLState=" + e.getSQLState() + ", código=" + e.getErrorCode() + "]", e);
        return new PersistenciaException(mensagem, e);
    }

    protected static void fecharSilenciosamente(AutoCloseable recurso) {
        if (recurso == null) return;
        try {
            recurso.close();
        } catch (Exception e) {
            LOGGER.log(Level.FINE, "Falha ao fechar recurso JDBC", e);
        }
    }
}
