package com.barbermanager.dao.jdbc;

import com.barbermanager.dao.ClienteDAO;
import com.barbermanager.exception.PersistenciaException;
import com.barbermanager.model.Cliente;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

public class ClienteDAOJdbc extends AbstractJdbcDAO<Cliente> implements ClienteDAO {

    @Override protected String nomeEntidade() { return "cliente"; }
    @Override protected String sqlInsert() { return "INSERT INTO cliente (nome, telefone, email) VALUES (?, ?, ?)"; }
    @Override protected String sqlUpdate() { return "UPDATE cliente SET nome = ?, telefone = ?, email = ? WHERE id = ?"; }
    @Override protected String sqlDelete() { return "DELETE FROM cliente WHERE id = ?"; }
    @Override protected String sqlSelectTodos() { return "SELECT c.id, c.nome, c.telefone, c.email FROM cliente c"; }
    @Override protected String colunaId() { return "c.id"; }
    @Override protected String ordenacao() { return "c.nome"; }

    @Override
    protected Cliente mapear(ResultSet rs) throws SQLException {
        Cliente c = new Cliente(rs.getString("nome"), rs.getString("telefone"), rs.getString("email"));
        c.setId(rs.getInt("id"));
        return c;
    }

    @Override
    protected int preencher(PreparedStatement stmt, Cliente c) throws SQLException {
        stmt.setString(1, c.getNome());
        stmt.setString(2, c.getTelefone());
        stmt.setString(3, c.getEmail());
        return 4;
    }

    @Override
    public List<Cliente> buscarPorNome(String trecho) throws PersistenciaException {
        return consultar(sqlSelectTodos() + " WHERE c.nome LIKE ? ORDER BY c.nome", "%" + trecho + "%");
    }

    @Override
    public boolean existeTelefone(String telefone, int ignorarId) throws PersistenciaException {
        return existe("SELECT 1 FROM cliente WHERE telefone = ? AND id <> ? LIMIT 1", telefone, ignorarId);
    }
}
