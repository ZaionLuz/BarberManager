package com.barbermanager.dao.jdbc;

import com.barbermanager.dao.BarbeiroDAO;
import com.barbermanager.exception.PersistenciaException;
import com.barbermanager.model.Barbeiro;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

public class BarbeiroDAOJdbc extends AbstractJdbcDAO<Barbeiro> implements BarbeiroDAO {

    @Override protected String nomeEntidade() { return "barbeiro"; }
    @Override protected String sqlInsert() { return "INSERT INTO barbeiro (nome, telefone, especialidade, ativo) VALUES (?, ?, ?, ?)"; }
    @Override protected String sqlUpdate() { return "UPDATE barbeiro SET nome = ?, telefone = ?, especialidade = ?, ativo = ? WHERE id = ?"; }
    @Override protected String sqlDelete() { return "DELETE FROM barbeiro WHERE id = ?"; }
    @Override protected String sqlSelectTodos() { return "SELECT b.id, b.nome, b.telefone, b.especialidade, b.ativo FROM barbeiro b"; }
    @Override protected String colunaId() { return "b.id"; }
    @Override protected String ordenacao() { return "b.nome"; }

    @Override
    protected Barbeiro mapear(ResultSet rs) throws SQLException {
        Barbeiro b = new Barbeiro(rs.getString("nome"), rs.getString("telefone"), rs.getString("especialidade"));
        b.setId(rs.getInt("id"));
        b.setAtivo(rs.getBoolean("ativo"));
        return b;
    }

    @Override
    protected int preencher(PreparedStatement stmt, Barbeiro b) throws SQLException {
        stmt.setString(1, b.getNome());
        stmt.setString(2, b.getTelefone());
        stmt.setString(3, b.getEspecialidade());
        stmt.setBoolean(4, b.isAtivo());
        return 5;
    }

    @Override
    public List<Barbeiro> listarAtivos() throws PersistenciaException {
        return consultar(sqlSelectTodos() + " WHERE b.ativo = TRUE ORDER BY b.nome");
    }
}
