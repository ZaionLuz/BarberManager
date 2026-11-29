package com.barbermanager.dao.jdbc;

import com.barbermanager.dao.ServicoDAO;
import com.barbermanager.exception.PersistenciaException;
import com.barbermanager.model.Servico;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class ServicoDAOJdbc extends AbstractJdbcDAO<Servico> implements ServicoDAO {

    @Override protected String nomeEntidade() { return "serviço"; }
    @Override protected String sqlInsert() { return "INSERT INTO servico (nome, preco, duracao_minutos) VALUES (?, ?, ?)"; }
    @Override protected String sqlUpdate() { return "UPDATE servico SET nome = ?, preco = ?, duracao_minutos = ? WHERE id = ?"; }
    @Override protected String sqlDelete() { return "DELETE FROM servico WHERE id = ?"; }
    @Override protected String sqlSelectTodos() { return "SELECT s.id, s.nome, s.preco, s.duracao_minutos FROM servico s"; }
    @Override protected String colunaId() { return "s.id"; }
    @Override protected String ordenacao() { return "s.nome"; }

    @Override
    protected Servico mapear(ResultSet rs) throws SQLException {
        Servico s = new Servico(rs.getString("nome"), rs.getBigDecimal("preco"), rs.getInt("duracao_minutos"));
        s.setId(rs.getInt("id"));
        return s;
    }

    @Override
    protected int preencher(PreparedStatement stmt, Servico s) throws SQLException {
        stmt.setString(1, s.getNome());
        stmt.setBigDecimal(2, s.getPreco());
        stmt.setInt(3, s.getDuracaoMinutos());
        return 4;
    }

    @Override
    public boolean existeNome(String nome, int ignorarId) throws PersistenciaException {
        return existe("SELECT 1 FROM servico WHERE LOWER(nome) = LOWER(?) AND id <> ? LIMIT 1", nome, ignorarId);
    }
}
