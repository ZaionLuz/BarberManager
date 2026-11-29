package com.barbermanager.model;

public class Barbeiro extends Pessoa {

    private String especialidade;
    private boolean ativo = true;

    public Barbeiro() {
    }

    public Barbeiro(String nome, String telefone, String especialidade) {
        super(nome, telefone);
        this.especialidade = especialidade;
    }

    public String getEspecialidade() {
        return especialidade;
    }

    public void setEspecialidade(String especialidade) {
        this.especialidade = especialidade;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public void setAtivo(boolean ativo) {
        this.ativo = ativo;
    }

    @Override
    public String getTipo() {
        return "Barbeiro";
    }

    @Override
    public String getDescricao() {
        return especialidade == null || especialidade.isBlank()
                ? getNome()
                : getNome() + " (" + especialidade + ")";
    }
}
