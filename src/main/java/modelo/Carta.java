package modelo;

import enums.Palo;
import enums.Valor;
import java.util.Objects;

public class Carta implements ICarta {
    private static final long serialVersionUID = 1L;
    private final Palo palo;
    private final Valor valor;

    public Carta(Palo palo, Valor valor) {
        this.palo = palo;
        this.valor = valor;
    }

    @Override
    public Palo getPalo() {
        return palo;
    }

    @Override
    public Valor getValor() {
        return valor;
    }

    @Override
    public int getValorNumerico() {
        return valor.getNumero();
    }

    @Override
    public String toString() {
        return valor.name() + " de " + palo.name();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Carta carta)) return false;
        return palo == carta.palo && valor == carta.valor;
    }

    @Override
    public int hashCode() {
        return Objects.hash(palo, valor);
    }
}
