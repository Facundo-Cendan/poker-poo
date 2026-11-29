package modelo;

import enums.TipoJugada;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ResultadoShowdown implements Serializable {
    private static final long serialVersionUID = 1L;
    private final String nombreJugador;
    private final TipoJugada jugadaFormada;
    private final int fichasGanadas;
    private final List<ICarta> cartasMostradas;

    public ResultadoShowdown(String nombreJugador, TipoJugada jugadaFormada, int fichasGanadas, List<ICarta> cartasMostradas) {
        this.nombreJugador = nombreJugador;
        this.jugadaFormada = jugadaFormada;
        this.fichasGanadas = fichasGanadas;
        this.cartasMostradas = Collections.unmodifiableList(new ArrayList<>(cartasMostradas));
    }

    public String getNombreJugador() {
        return nombreJugador;
    }

    public TipoJugada getJugadaFormada() {
        return jugadaFormada;
    }

    public int getFichasGanadas() {
        return fichasGanadas;
    }

    public List<ICarta> getCartasMostradas() {
        return cartasMostradas;
    }
}