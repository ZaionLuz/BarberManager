package com.barbermanager.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Configuração da conexão com o banco. Ordem de prioridade (a primeira que existir vence):
 * <ol>
 *   <li>variáveis de ambiente {@code DB_URL}, {@code DB_USER} e {@code DB_PASSWORD};</li>
 *   <li>arquivo {@code barbermanager.properties} na pasta onde o programa é executado;</li>
 *   <li>arquivo {@code ~/.barbermanager/barbermanager.properties} (pasta do usuário);</li>
 *   <li>valores padrão de desenvolvimento (MySQL local, usuário root, sem senha).</li>
 * </ol>
 * A senha nunca vai para o código nem para o Git: use o arquivo de propriedades (ignorado pelo Git)
 * ou a variável de ambiente. Veja {@code barbermanager.properties.example}.
 */
public final class Configuracao {

    private static final Logger LOGGER = Logger.getLogger(Configuracao.class.getName());

    public static final String ARQUIVO = "barbermanager.properties";
    static final String URL_PADRAO = "jdbc:mysql://localhost:3306/barbermanager"
            + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=America/Sao_Paulo&connectTimeout=5000";

    private final String url;
    private final String usuario;
    private final String senha;
    private final String origem;

    private Configuracao(String url, String usuario, String senha, String origem) {
        this.url = url;
        this.usuario = usuario;
        this.senha = senha;
        this.origem = origem;
    }

    /** Carrega a configuração real (ambiente + arquivos nos locais padrão). */
    public static Configuracao carregar() {
        Path local = Paths.get(ARQUIVO);
        Path usuario = Paths.get(System.getProperty("user.home", "."), ".barbermanager", ARQUIVO);
        return carregar(System.getenv(), local, usuario);
    }

    /** Versão testável: recebe o "ambiente" e os arquivos candidatos, do mais para o menos prioritário. */
    static Configuracao carregar(Map<String, String> ambiente, Path... arquivos) {
        Properties props = new Properties();
        String origemArquivo = null;
        for (Path arquivo : arquivos) {
            if (Files.isRegularFile(arquivo)) {
                try (InputStream in = Files.newInputStream(arquivo);
                     InputStreamReader leitor = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                    props.load(leitor);
                    origemArquivo = arquivo.toString();
                    break;
                } catch (IOException e) {
                    LOGGER.log(Level.WARNING, "Não foi possível ler " + arquivo + "; ignorando o arquivo.", e);
                }
            }
        }
        String url = escolher(ambiente.get("DB_URL"), props.getProperty("db.url"), URL_PADRAO);
        String usuario = escolher(ambiente.get("DB_USER"), props.getProperty("db.user"), "root");
        String senha = escolherSenha(ambiente.get("DB_PASSWORD"), props.getProperty("db.password"));
        boolean doAmbiente = (ambiente.get("DB_URL") != null && !ambiente.get("DB_URL").isBlank())
                || (ambiente.get("DB_USER") != null && !ambiente.get("DB_USER").isBlank())
                || (ambiente.get("DB_PASSWORD") != null && !ambiente.get("DB_PASSWORD").isEmpty());
        String origem = doAmbiente ? "variáveis de ambiente" : origemArquivo != null ? origemArquivo : "valores padrão";
        return new Configuracao(url, usuario, senha, origem);
    }

    private static String escolher(String ambiente, String arquivo, String padrao) {
        if (ambiente != null && !ambiente.isBlank()) return ambiente.trim();
        if (arquivo != null && !arquivo.isBlank()) return arquivo.trim();
        return padrao;
    }

    /** Senha pode ser vazia de propósito; só a variável de ambiente/arquivo preenchidos têm prioridade. */
    private static String escolherSenha(String ambiente, String arquivo) {
        if (ambiente != null && !ambiente.isEmpty()) return ambiente;
        if (arquivo != null && !arquivo.isEmpty()) return arquivo;
        return "";
    }

    public String url() {
        return url;
    }

    public String usuario() {
        return usuario;
    }

    public String senha() {
        return senha;
    }

    public String origem() {
        return origem;
    }

    /** True quando está usando o usuário padrão sem senha (aceitável só para desenvolvimento local). */
    public boolean usaCredenciaisPadrao() {
        return senha.isEmpty() && "root".equals(usuario);
    }

    /** Descrição segura para log: nunca inclui a senha. */
    @Override
    public String toString() {
        return "Configuracao[url=" + url + ", usuario=" + usuario + ", senha="
                + (senha.isEmpty() ? "(vazia)" : "(definida)") + ", origem=" + origem + "]";
    }
}
