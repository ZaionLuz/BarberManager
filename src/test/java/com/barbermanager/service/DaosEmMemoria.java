package com.barbermanager.service;

import com.barbermanager.dao.AgendamentoDAO;
import com.barbermanager.dao.BarbeiroDAO;
import com.barbermanager.dao.ClienteDAO;
import com.barbermanager.dao.GenericDAO;
import com.barbermanager.dao.ServicoDAO;
import com.barbermanager.model.Agendamento;
import com.barbermanager.model.Barbeiro;
import com.barbermanager.model.Cliente;
import com.barbermanager.model.Entidade;
import com.barbermanager.model.Servico;
import com.barbermanager.model.StatusAgendamento;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** DAOs em memória para testar as regras de negócio sem MySQL. */
final class DaosEmMemoria {

    private DaosEmMemoria() {
    }

    static class Base<T extends Entidade> implements GenericDAO<T> {
        final Map<Integer, T> dados = new LinkedHashMap<>();
        private int proximoId = 1;

        @Override
        public void inserir(T e) {
            e.setId(proximoId++);
            dados.put(e.getId(), e);
        }

        @Override
        public void atualizar(T e) {
            dados.put(e.getId(), e);
        }

        @Override
        public void excluir(int id) {
            dados.remove(id);
        }

        @Override
        public Optional<T> buscarPorId(int id) {
            return Optional.ofNullable(dados.get(id));
        }

        @Override
        public List<T> listarTodos() {
            return new ArrayList<>(dados.values());
        }
    }

    static class Clientes extends Base<Cliente> implements ClienteDAO {
        @Override
        public List<Cliente> buscarPorNome(String trecho) {
            return dados.values().stream()
                    .filter(c -> c.getNome().toLowerCase().contains(trecho.toLowerCase())).toList();
        }

        @Override
        public boolean existeTelefone(String telefone, int ignorarId) {
            return dados.values().stream().anyMatch(c -> c.getTelefone().equals(telefone) && c.getId() != ignorarId);
        }
    }

    static class Barbeiros extends Base<Barbeiro> implements BarbeiroDAO {
        @Override
        public List<Barbeiro> listarAtivos() {
            return dados.values().stream().filter(Barbeiro::isAtivo).toList();
        }
    }

    static class Servicos extends Base<Servico> implements ServicoDAO {
        @Override
        public boolean existeNome(String nome, int ignorarId) {
            return dados.values().stream()
                    .anyMatch(s -> s.getNome().equalsIgnoreCase(nome) && s.getId() != ignorarId);
        }
    }

    static class Agendamentos extends Base<Agendamento> implements AgendamentoDAO {
        @Override
        public List<Agendamento> listarPorData(LocalDate data) {
            return dados.values().stream().filter(a -> a.getDataHora().toLocalDate().equals(data)).toList();
        }

        @Override
        public List<Agendamento> listarPorBarbeiro(int barbeiroId) {
            return dados.values().stream().filter(a -> a.getBarbeiro().getId() == barbeiroId).toList();
        }

        /** Mesma regra do SQL real: sobreposição de intervalos para o mesmo barbeiro, só AGENDADO. */
        @Override
        public boolean existeConflito(int barbeiroId, LocalDateTime inicio, LocalDateTime fim, int ignorarId) {
            return dados.values().stream().anyMatch(a -> a.getBarbeiro().getId() == barbeiroId
                    && a.getStatus() == StatusAgendamento.AGENDADO
                    && a.getId() != ignorarId
                    && a.getDataHora().isBefore(fim)
                    && a.getDataHoraFim().isAfter(inicio));
        }

        @Override
        public boolean inserirSeHorarioLivre(Agendamento a) {
            if (a.getStatus() == StatusAgendamento.AGENDADO
                    && existeConflito(a.getBarbeiro().getId(), a.getDataHora(), a.getDataHoraFim(), a.getId())) {
                return false;
            }
            inserir(a);
            return true;
        }

        @Override
        public boolean atualizarSeHorarioLivre(Agendamento a) {
            if (a.getStatus() == StatusAgendamento.AGENDADO
                    && existeConflito(a.getBarbeiro().getId(), a.getDataHora(), a.getDataHoraFim(), a.getId())) {
                return false;
            }
            atualizar(a);
            return true;
        }

        @Override
        public List<Agendamento> listarPorPeriodo(LocalDate inicio, LocalDate fim) {
            return dados.values().stream()
                    .filter(a -> !a.getDataHora().toLocalDate().isBefore(inicio)
                            && !a.getDataHora().toLocalDate().isAfter(fim))
                    .sorted(java.util.Comparator.comparing(Agendamento::getDataHora)).toList();
        }

        @Override
        public List<Agendamento> listarPorCliente(int clienteId) {
            return dados.values().stream().filter(a -> a.getCliente().getId() == clienteId)
                    .sorted(java.util.Comparator.comparing(Agendamento::getDataHora).reversed()).toList();
        }

        @Override
        public void atualizarStatus(int id, StatusAgendamento status) {
            dados.get(id).setStatus(status);
        }

        @Override
        public boolean existePorCliente(int clienteId) {
            return dados.values().stream().anyMatch(a -> a.getCliente().getId() == clienteId);
        }

        @Override
        public boolean existePorBarbeiro(int barbeiroId) {
            return dados.values().stream().anyMatch(a -> a.getBarbeiro().getId() == barbeiroId);
        }

        @Override
        public boolean existePorServico(int servicoId) {
            return dados.values().stream().anyMatch(a -> a.getServico().getId() == servicoId);
        }
    }
}
