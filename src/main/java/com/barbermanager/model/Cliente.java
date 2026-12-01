package com.barbermanager.model;

public class Cliente extends Pessoa {

    private String email;

    public Cliente() {
    }

    public Cliente(String nome, String telefone) {
        super(nome, telefone);
    }

    public Cliente(String nome, String telefone, String email) {
        super(nome, telefone);
        this.email = email;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    @Override
    public String getTipo() {
        return "Cliente";
    }
}
