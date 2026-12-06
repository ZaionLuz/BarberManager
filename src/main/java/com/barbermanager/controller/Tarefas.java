package com.barbermanager.controller;

import com.barbermanager.exception.PersistenciaException;
import com.barbermanager.exception.RegraNegocioException;
import javafx.concurrent.Task;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.Scene;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Executa o trabalho que fala com o banco fora da thread da interface (JavaFX Application Thread),
 * para a janela não congelar quando o MySQL está lento ou desligado.
 *
 * Os callbacks de sucesso e de falha sempre rodam na thread da interface, então podem
 * mexer nos controles à vontade. Os controles informados em {@code bloquear} ficam desabilitados
 * enquanto a operação roda (evita clique duplo em "Salvar") e o cursor vira "ocupado".
 */
final class Tarefas {

    private static final Logger LOGGER = Logger.getLogger(Tarefas.class.getName());

    private static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(2, runnable -> {
        Thread thread = new Thread(runnable, "barbermanager-banco");
        thread.setDaemon(true); // não impede o programa de fechar
        return thread;
    });

    /** Trabalho que pode lançar qualquer exceção (regra de negócio, persistência...). */
    @FunctionalInterface
    interface Trabalho<T> {
        T executar() throws Exception;
    }

    private Tarefas() {
    }

    static <T> void executar(Trabalho<T> trabalho, Consumer<T> aoConcluir, Consumer<String> aoFalhar,
                             Node... bloquear) {
        Scene cena = bloquear.length > 0 ? bloquear[0].getScene() : null;
        for (Node no : bloquear) {
            no.setDisable(true);
        }
        if (cena != null) {
            cena.setCursor(Cursor.WAIT);
        }

        Task<T> tarefa = new Task<>() {
            @Override
            protected T call() throws Exception {
                return trabalho.executar();
            }
        };
        Runnable liberar = () -> {
            for (Node no : bloquear) {
                no.setDisable(false);
            }
            if (cena != null) {
                cena.setCursor(Cursor.DEFAULT);
            }
        };
        tarefa.setOnSucceeded(evento -> {
            liberar.run();
            aoConcluir.accept(tarefa.getValue());
        });
        tarefa.setOnFailed(evento -> {
            liberar.run();
            aoFalhar.accept(mensagem(tarefa.getException()));
        });
        EXECUTOR.execute(tarefa);
    }

    /** Mensagem para o usuário: erros esperados mostram o texto amigável; o resto vai para o log. */
    static String mensagem(Throwable erro) {
        if (erro instanceof RegraNegocioException || erro instanceof PersistenciaException) {
            return erro.getMessage();
        }
        LOGGER.log(Level.SEVERE, "Erro inesperado", erro);
        return "Ocorreu um erro inesperado. Tente novamente; se o problema continuar, reinicie o sistema.";
    }
}
