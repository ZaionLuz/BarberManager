package com.barbermanager.model;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;

public class Servico extends Entidade {

    private String nome;
    private BigDecimal preco;
    private int duracaoMinutos;

    public Servico() {
    }

    public Servico(String nome, BigDecimal preco, int duracaoMinutos) {
        this.nome = nome;
        this.preco = preco;
        this.duracaoMinutos = duracaoMinutos;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public BigDecimal getPreco() {
        return preco;
    }

    public void setPreco(BigDecimal preco) {
        this.preco = preco;
    }

    public int getDuracaoMinutos() {
        return duracaoMinutos;
    }

    public void setDuracaoMinutos(int duracaoMinutos) {
        this.duracaoMinutos = duracaoMinutos;
    }

    /** Preço formatado em reais, útil para tabelas (PropertyValueFactory("precoFormatado")). */
    public String getPrecoFormatado() {
        if (preco == null) return "";
        return NumberFormat.getCurrencyInstance(Locale.of("pt", "BR")).format(preco);
    }

    @Override
    public String getDescricao() {
        return nome + " - " + getPrecoFormatado() + " (" + duracaoMinutos + " min)";
    }
}
