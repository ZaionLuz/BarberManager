package com.barbermanager.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.logging.FileHandler;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

/**
 * Configura o log da aplicação: mensagens no terminal e também em arquivo
 * ({@code logs/barbermanager-0.log}, com rotação de 1 MB e até 5 arquivos), em UTF-8.
 * Se a pasta {@code logs} não puder ser usada, tenta a pasta temporária; se nada funcionar,
 * o programa continua só com o log no terminal.
 */
public final class LogConfig {

    private static boolean iniciado = false;

    private LogConfig() {
    }

    public static synchronized void iniciar() {
        if (iniciado) return;
        iniciado = true;
        System.setProperty("java.util.logging.SimpleFormatter.format", "%1$tF %1$tT %4$-7s %3$s - %5$s%6$s%n");
        Logger raiz = Logger.getLogger("");
        raiz.setLevel(Level.INFO);
        for (Path pasta : new Path[]{Paths.get("logs"), Paths.get(System.getProperty("java.io.tmpdir"), "barbermanager-logs")}) {
            try {
                Files.createDirectories(pasta);
                Handler arquivo = new FileHandler(pasta.resolve("barbermanager-%g.log").toString(), 1_000_000, 5, true);
                arquivo.setEncoding("UTF-8");
                arquivo.setFormatter(new SimpleFormatter());
                arquivo.setLevel(Level.INFO);
                raiz.addHandler(arquivo);
                Logger.getLogger(LogConfig.class.getName()).info("Log em arquivo: " + pasta.toAbsolutePath());
                return;
            } catch (IOException | SecurityException e) {
                Logger.getLogger(LogConfig.class.getName())
                        .log(Level.WARNING, "Não foi possível gravar o log em " + pasta + "; tentando outro local.", e);
            }
        }
    }
}
