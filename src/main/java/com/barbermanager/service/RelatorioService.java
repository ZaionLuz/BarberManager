package com.barbermanager.service;

import com.barbermanager.dao.AgendamentoDAO;
import com.barbermanager.dao.DAOFactory;
import com.barbermanager.exception.PersistenciaException;
import com.barbermanager.exception.RegraNegocioException;
import com.barbermanager.model.Agendamento;
import com.barbermanager.model.StatusAgendamento;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Relatório de atendimentos e faturamento de um período.
 *
 * Regra: o faturamento considera apenas atendimentos CONCLUÍDOS (pelo preço atual do serviço).
 * Agendamentos futuros e cancelados aparecem nas contagens, mas não entram no faturamento.
 */
public class RelatorioService {

    /** Período máximo de consulta, para a tela continuar rápida. */
    public static final int MAXIMO_DIAS = 366;

    private final AgendamentoDAO agendamentoDAO;

    public RelatorioService() {
        this(DAOFactory.criarAgendamentoDAO());
    }

    /** Permite injetar o DAO (usado nos testes automatizados). */
    public RelatorioService(AgendamentoDAO agendamentoDAO) {
        this.agendamentoDAO = agendamentoDAO;
    }

    public Relatorio gerar(LocalDate inicio, LocalDate fim) throws RegraNegocioException, PersistenciaException {
        if (inicio == null || fim == null) {
            throw new RegraNegocioException("Informe a data inicial e a data final do período.");
        }
        if (fim.isBefore(inicio)) {
            throw new RegraNegocioException("A data final não pode ser anterior à data inicial.");
        }
        if (ChronoUnit.DAYS.between(inicio, fim) + 1 > MAXIMO_DIAS) {
            throw new RegraNegocioException("Escolha um período de no máximo " + MAXIMO_DIAS + " dias.");
        }

        List<Agendamento> lista = agendamentoDAO.listarPorPeriodo(inicio, fim);
        int agendados = 0;
        int concluidos = 0;
        int cancelados = 0;
        BigDecimal faturamento = BigDecimal.ZERO;
        Map<String, Acumulador> porBarbeiro = new LinkedHashMap<>();
        Map<String, Acumulador> porServico = new LinkedHashMap<>();

        for (Agendamento a : lista) {
            StatusAgendamento status = a.getStatus();
            if (status == StatusAgendamento.AGENDADO) {
                agendados++;
            } else if (status == StatusAgendamento.CANCELADO) {
                cancelados++;
            } else if (status == StatusAgendamento.CONCLUIDO) {
                concluidos++;
                BigDecimal valor = a.getServico().getPreco();
                faturamento = faturamento.add(valor);
                porBarbeiro.computeIfAbsent(a.getBarbeiro().getNome(), k -> new Acumulador()).somar(valor);
                porServico.computeIfAbsent(a.getServico().getNome(), k -> new Acumulador()).somar(valor);
            }
        }
        BigDecimal ticketMedio = concluidos == 0
                ? BigDecimal.ZERO
                : faturamento.divide(BigDecimal.valueOf(concluidos), 2, RoundingMode.HALF_UP);
        return new Relatorio(inicio, fim, lista.size(), agendados, concluidos, cancelados, faturamento,
                ticketMedio, linhas(porBarbeiro), linhas(porServico));
    }

    private static List<Linha> linhas(Map<String, Acumulador> mapa) {
        List<Linha> linhas = new ArrayList<>();
        mapa.forEach((nome, acc) -> linhas.add(new Linha(nome, acc.quantidade, acc.total)));
        linhas.sort(Comparator.comparing(Linha::faturamento).reversed().thenComparing(Linha::nome));
        return linhas;
    }

    private static final class Acumulador {
        private int quantidade;
        private BigDecimal total = BigDecimal.ZERO;

        void somar(BigDecimal valor) {
            quantidade++;
            total = total.add(valor);
        }
    }

    /** Linha de um quadro "por barbeiro" ou "por serviço". */
    public record Linha(String nome, int atendimentos, BigDecimal faturamento) {
    }

    /** Resultado do relatório de um período. */
    public record Relatorio(LocalDate inicio, LocalDate fim, int totalAgendamentos, int agendados, int concluidos,
                            int cancelados, BigDecimal faturamento, BigDecimal ticketMedio,
                            List<Linha> porBarbeiro, List<Linha> porServico) {
    }
}
