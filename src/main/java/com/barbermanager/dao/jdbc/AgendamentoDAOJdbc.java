package com.barbermanager.dao.jdbc;

import com.barbermanager.dao.AgendamentoDAO;
import com.barbermanager.database.ConnectionFactory;
import com.barbermanager.exception.PersistenciaException;
import com.barbermanager.model.Agendamento;
import com.barbermanager.model.Barbeiro;
import com.barbermanager.model.Cliente;
import com.barbermanager.model.Servico;
import com.barbermanager.model.StatusAgendamento;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * DAO de agendamento. Faz JOIN com cliente, barbeiro e serviço para devolver
 * o objeto completo (com as associações preenchidas).
 */
public class AgendamentoDAOJdbc extends AbstractJdbcDAO<Agendamento> implements AgendamentoDAO {

    private static final String SELECT_COMPLETO = """
            SELECT a.id, a.data_hora, a.status, a.observacao,
                   c.id AS cliente_id, c.nome AS cliente_nome, c.telefone AS cliente_telefone, c.email AS cliente_email,
                   b.id AS barbeiro_id, b.nome AS barbeiro_nome, b.telefone AS barbeiro_telefone,
                   b.especialidade AS barbeiro_especialidade, b.ativo AS barbeiro_ativo,
                   s.id AS servico_id, s.nome AS servico_nome, s.preco AS servico_preco,
                   s.duracao_minutos AS servico_duracao
              FROM agendamento a
              JOIN cliente  c ON c.id = a.cliente_id
              JOIN barbeiro b ON b.id = a.barbeiro_id
              JOIN servico  s ON s.id = a.servico_id""";

    @Override protected String nomeEntidade() { return "agendamento"; }
    @Override protected String sqlInsert() {
        return "INSERT INTO agendamento (cliente_id, barbeiro_id, servico_id, data_hora, status, observacao) VALUES (?, ?, ?, ?, ?, ?)";
    }
    @Override protected String sqlUpdate() {
        return "UPDATE agendamento SET cliente_id = ?, barbeiro_id = ?, servico_id = ?, data_hora = ?, status = ?, observacao = ? WHERE id = ?";
    }
    @Override protected String sqlDelete() { return "DELETE FROM agendamento WHERE id = ?"; }
    @Override protected String sqlSelectTodos() { return SELECT_COMPLETO; }
    @Override protected String colunaId() { return "a.id"; }
    @Override protected String ordenacao() { return "a.data_hora"; }

    @Override
    protected Agendamento mapear(ResultSet rs) throws SQLException {
        Cliente cliente = new Cliente(rs.getString("cliente_nome"), rs.getString("cliente_telefone"),
                rs.getString("cliente_email"));
        cliente.setId(rs.getInt("cliente_id"));

        Barbeiro barbeiro = new Barbeiro(rs.getString("barbeiro_nome"), rs.getString("barbeiro_telefone"),
                rs.getString("barbeiro_especialidade"));
        barbeiro.setId(rs.getInt("barbeiro_id"));
        barbeiro.setAtivo(rs.getBoolean("barbeiro_ativo"));

        Servico servico = new Servico(rs.getString("servico_nome"), rs.getBigDecimal("servico_preco"),
                rs.getInt("servico_duracao"));
        servico.setId(rs.getInt("servico_id"));

        Agendamento a = new Agendamento(cliente, barbeiro, servico, rs.getTimestamp("data_hora").toLocalDateTime());
        a.setId(rs.getInt("id"));
        a.setStatus(StatusAgendamento.valueOf(rs.getString("status")));
        a.setObservacao(rs.getString("observacao"));
        return a;
    }

    @Override
    protected int preencher(PreparedStatement stmt, Agendamento a) throws SQLException {
        stmt.setInt(1, a.getCliente().getId());
        stmt.setInt(2, a.getBarbeiro().getId());
        stmt.setInt(3, a.getServico().getId());
        stmt.setTimestamp(4, Timestamp.valueOf(a.getDataHora()));
        stmt.setString(5, a.getStatus().name());
        stmt.setString(6, a.getObservacao());
        return 7;
    }

    @Override
    public List<Agendamento> listarPorData(LocalDate data) throws PersistenciaException {
        return consultar(SELECT_COMPLETO + " WHERE a.data_hora >= ? AND a.data_hora < ? ORDER BY a.data_hora",
                Timestamp.valueOf(data.atStartOfDay()), Timestamp.valueOf(data.plusDays(1).atStartOfDay()));
    }

    @Override
    public List<Agendamento> listarPorBarbeiro(int barbeiroId) throws PersistenciaException {
        return consultar(SELECT_COMPLETO + " WHERE b.id = ? ORDER BY a.data_hora", barbeiroId);
    }

    /**
     * Dois intervalos [i1, f1) e [i2, f2) se sobrepõem quando i1 < f2 E i2 < f1.
     * O fim de cada agendamento gravado é calculado no SQL a partir da duração do serviço.
     */
    @Override
    public boolean existeConflito(int barbeiroId, LocalDateTime inicio, LocalDateTime fim, int ignorarId)
            throws PersistenciaException {
        String sql = """
                SELECT 1
                  FROM agendamento a
                  JOIN servico s ON s.id = a.servico_id
                 WHERE a.barbeiro_id = ?
                   AND a.status = 'AGENDADO'
                   AND a.id <> ?
                   AND a.data_hora < ?
                   AND DATE_ADD(a.data_hora, INTERVAL s.duracao_minutos MINUTE) > ?
                 LIMIT 1""";
        return existe(sql, barbeiroId, ignorarId, Timestamp.valueOf(fim), Timestamp.valueOf(inicio));
    }

    @Override
    public void atualizarStatus(int id, StatusAgendamento status) throws PersistenciaException {
        try (Connection conexao = ConnectionFactory.getConnection();
             PreparedStatement stmt = conexao.prepareStatement("UPDATE agendamento SET status = ? WHERE id = ?")) {
            stmt.setString(1, status.name());
            stmt.setInt(2, id);
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw traduzir(e, "atualizar o status do");
        }
    }

    @Override
    public boolean existePorCliente(int clienteId) throws PersistenciaException {
        return existe("SELECT 1 FROM agendamento WHERE cliente_id = ? LIMIT 1", clienteId);
    }

    @Override
    public boolean existePorBarbeiro(int barbeiroId) throws PersistenciaException {
        return existe("SELECT 1 FROM agendamento WHERE barbeiro_id = ? LIMIT 1", barbeiroId);
    }

    @Override
    public boolean existePorServico(int servicoId) throws PersistenciaException {
        return existe("SELECT 1 FROM agendamento WHERE servico_id = ? LIMIT 1", servicoId);
    }
}
