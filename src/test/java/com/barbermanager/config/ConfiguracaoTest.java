package com.barbermanager.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfiguracaoTest {

    @Test
    void semNadaUsaOsValoresPadraoDeDesenvolvimento(@TempDir Path pasta) {
        Configuracao c = Configuracao.carregar(Map.of(), pasta.resolve("nao-existe.properties"));
        assertEquals(Configuracao.URL_PADRAO, c.url());
        assertEquals("root", c.usuario());
        assertEquals("", c.senha());
        assertTrue(c.usaCredenciaisPadrao());
        assertEquals("valores padrão", c.origem());
    }

    @Test
    void leOArquivoDePropriedades(@TempDir Path pasta) throws Exception {
        Path arquivo = pasta.resolve("barbermanager.properties");
        Files.writeString(arquivo, "db.url=jdbc:mysql://servidor:3306/barber\ndb.user=app\ndb.password=segredo\n");
        Configuracao c = Configuracao.carregar(Map.of(), arquivo);
        assertEquals("jdbc:mysql://servidor:3306/barber", c.url());
        assertEquals("app", c.usuario());
        assertEquals("segredo", c.senha());
        assertFalse(c.usaCredenciaisPadrao());
    }

    @Test
    void variavelDeAmbienteVenceOArquivo(@TempDir Path pasta) throws Exception {
        Path arquivo = pasta.resolve("barbermanager.properties");
        Files.writeString(arquivo, "db.user=app\ndb.password=do-arquivo\n");
        Configuracao c = Configuracao.carregar(Map.of("DB_PASSWORD", "do-ambiente"), arquivo);
        assertEquals("do-ambiente", c.senha());
        assertEquals("app", c.usuario());
        assertEquals("variáveis de ambiente", c.origem());
    }

    @Test
    void usaOPrimeiroArquivoQueExistir(@TempDir Path pasta) throws Exception {
        Path primeiro = pasta.resolve("a.properties");
        Path segundo = pasta.resolve("b.properties");
        Files.writeString(segundo, "db.user=do-segundo\n");
        assertEquals("do-segundo", Configuracao.carregar(Map.of(), primeiro, segundo).usuario());
        Files.writeString(primeiro, "db.user=do-primeiro\n");
        assertEquals("do-primeiro", Configuracao.carregar(Map.of(), primeiro, segundo).usuario());
    }

    @Test
    void textoParaLogNuncaMostraASenha(@TempDir Path pasta) throws Exception {
        Path arquivo = pasta.resolve("barbermanager.properties");
        Files.writeString(arquivo, "db.password=super-secreta\n");
        String texto = Configuracao.carregar(Map.of(), arquivo).toString();
        assertFalse(texto.contains("super-secreta"));
        assertTrue(texto.contains("(definida)"));
    }
}
