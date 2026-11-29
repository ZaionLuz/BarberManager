package com.barbermanager.model;

import java.util.Objects;

/**
 * Classe base abstrata de todas as entidades persistidas.
 * Concentra o identificador e a igualdade por id (Abstração + Herança).
 */
public abstract class Entidade {

    private int id;

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    /** Indica se o objeto ainda não foi gravado no banco. */
    public boolean isNovo() {
        return id <= 0;
    }

    /** Texto curto usado em ComboBox, alertas e logs. Cada subclasse define o seu (Polimorfismo). */
    public abstract String getDescricao();

    @Override
    public String toString() {
        return getDescricao();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Entidade outra = (Entidade) o;
        return !isNovo() && id == outra.id;
    }

    @Override
    public int hashCode() {
        return isNovo() ? System.identityHashCode(this) : Objects.hash(getClass(), id);
    }
}
