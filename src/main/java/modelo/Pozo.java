package modelo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Pozo {
    private int fichasAcumuladas;
    private final List<Jugador> jugadoresElegibles;

    public Pozo(int fichas, List<Jugador> elegibles) {
        this.fichasAcumuladas = fichas;
        this.jugadoresElegibles = new ArrayList<>(elegibles);
    }

    public void agregarFichas(int cantidad) {
        if (cantidad > 0) {
            this.fichasAcumuladas += cantidad;
        }
    }

    public int getFichasAcumuladas() {
        return fichasAcumuladas;
    }

    public List<Jugador> getJugadoresElegibles() {
        return Collections.unmodifiableList(jugadoresElegibles);
    }
}