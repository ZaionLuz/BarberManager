package com.barbermanager.model;

/**
 * Abstração dos dados comuns a Cliente e Barbeiro.
 */
public abstract class Pessoa extends Entidade {

    private String nome;
    private String telefone;

    protected Pessoa() {
    }

    protected Pessoa(String nome, String telefone) {
        this.nome = nome;
        this.telefone = telefone;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getTelefone() {
        return telefone;
    }

    public void setTelefone(String telefone) {
        this.telefone = telefone;
    }

    /** "Cliente" ou "Barbeiro" — implementado por cada subclasse. */
    public abstract String getTipo();

    @Override
    public String getDescricao() {
        return nome;
    }
}
