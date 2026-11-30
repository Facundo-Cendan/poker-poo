package modelo;

import enums.EstadoJugador;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class GestorTurnos {
    private int indiceTurno;
    private int indiceMano;
    private final Set<UUID> pendientesEnRonda;

    public GestorTurnos() {
        this.indiceTurno = 0;
        this.indiceMano = -1;
        this.pendientesEnRonda = new HashSet<>();
    }

    public void reiniciar() {
        this.indiceTurno = 0;
        this.indiceMano = -1;
        this.pendientesEnRonda.clear();
    }

    public Jugador getJugadorActual(List<Jugador> jugadores) {
        if (jugadores.isEmpty() || indiceTurno < 0 || indiceTurno >= jugadores.size()) {
            return null;
        }
        return jugadores.get(indiceTurno);
    }

    public void rotarJugadorMano(List<Jugador> jugadores) {
        int total = jugadores.size();
        for (int i = 1; i <= total; i++) {
            int candidato = (indiceMano + i) % total;
            if (jugadores.get(candidato).getEstado() != EstadoJugador.ELIMINADO) {
                indiceMano = candidato;
                indiceTurno = candidato;
                return;
            }
        }
    }

    public void posicionarTurnoEn(List<Jugador> jugadores, Jugador jugador) {
        int idx = jugadores.indexOf(jugador);
        if (idx >= 0) {
            this.indiceTurno = idx;
        }
    }

    public void iniciarRondaApuestas(List<Jugador> jugadores, Jugador primerJugador) {
        pendientesEnRonda.clear();
        for (Jugador j : jugadores) {
            j.resetearParaRonda();
            if (j.getEstado() == EstadoJugador.ACTIVO) {
                pendientesEnRonda.add(j.getId());
            }
        }

        if (primerJugador != null && primerJugador.getEstado() == EstadoJugador.ACTIVO) {
            posicionarTurnoEn(jugadores, primerJugador);
        } else {
            siguienteJugadorActivo(jugadores);
        }
    }

    public void iniciarRondaDescarte(List<Jugador> jugadores, Jugador jugadorQueAbrio) {
        pendientesEnRonda.clear();
        for (Jugador j : jugadores) {
            if (j.getEstado() == EstadoJugador.ACTIVO || j.getEstado() == EstadoJugador.ALL_IN) {
                pendientesEnRonda.add(j.getId());
            }
        }

        Jugador primero = (jugadorQueAbrio != null && pendientesEnRonda.contains(jugadorQueAbrio.getId()))
                ? jugadorQueAbrio
                : siguienteJugadorEnPie(jugadores);
        posicionarTurnoEn(jugadores, primero);
    }

    public void registrarAccionJugador(UUID idJugador) {
        pendientesEnRonda.remove(idJugador);
    }

    public void reabrirRondaExcepto(List<Jugador> jugadores, UUID idApostador) {
        pendientesEnRonda.clear();
        for (Jugador j : jugadores) {
            if (j.getEstado() == EstadoJugador.ACTIVO && !j.getId().equals(idApostador)) {
                pendientesEnRonda.add(j.getId());
            }
        }
    }

    public boolean avanzarTurnoApuestas(List<Jugador> jugadores, int jugadoresQuePuedenApostar) {
        if (pendientesEnRonda.isEmpty() || jugadoresQuePuedenApostar == 0) {
            return false;
        }

        Jugador siguiente = siguienteJugadorActivo(jugadores);
        while (siguiente != null && !pendientesEnRonda.contains(siguiente.getId())) {
            siguiente = siguienteJugadorActivo(jugadores);
        }
        return true;
    }

    public boolean avanzarTurnoDescarte(List<Jugador> jugadores) {
        if (pendientesEnRonda.isEmpty()) {
            return false;
        }

        Jugador siguiente = siguienteJugadorEnPie(jugadores);
        while (siguiente != null && !pendientesEnRonda.contains(siguiente.getId())) {
            siguiente = siguienteJugadorEnPie(jugadores);
        }
        return true;
    }

    public Jugador siguienteJugadorActivo(List<Jugador> jugadores) {
        int total = jugadores.size();
        for (int i = 1; i <= total; i++) {
            int candidato = (indiceTurno + i) % total;
            EstadoJugador est = jugadores.get(candidato).getEstado();
            if (est == EstadoJugador.ACTIVO) {
                indiceTurno = candidato;
                return jugadores.get(indiceTurno);
            }
        }
        return null;
    }

    public Jugador siguienteJugadorEnPie(List<Jugador> jugadores) {
        int total = jugadores.size();
        for (int i = 1; i <= total; i++) {
            int candidato = (indiceTurno + i) % total;
            EstadoJugador est = jugadores.get(candidato).getEstado();
            if (est == EstadoJugador.ACTIVO || est == EstadoJugador.ALL_IN) {
                indiceTurno = candidato;
                return jugadores.get(indiceTurno);
            }
        }
        return null;
    }
}