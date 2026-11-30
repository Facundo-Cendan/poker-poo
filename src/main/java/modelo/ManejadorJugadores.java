package modelo;

import enums.EstadoJugador;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public class ManejadorJugadores {
    private final List<Jugador> jugadores;
    private int indiceTurno;
    private int indiceMano;

    public ManejadorJugadores() {
        this.jugadores = new ArrayList<>();
        this.indiceTurno = 0;
        this.indiceMano = -1;
    }

    public Jugador agregarJugador(String nombre, int fichas) {
        boolean nombreRepetido = jugadores.stream()
                .anyMatch(j -> j.getNombre().equalsIgnoreCase(nombre.trim()));
        if (nombreRepetido) {
            throw new IllegalArgumentException("Ya existe un jugador con el nombre: " + nombre);
        }
        Jugador nuevo = new Jugador(nombre, fichas);
        jugadores.add(nuevo);
        return nuevo;
    }

    public Jugador buscarPorId(UUID id) {
        return jugadores.stream()
                .filter(j -> j.getId().equals(id))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Jugador no encontrado."));
    }

    public Jugador getJugadorActual() {
        if (jugadores.isEmpty()) {
            return null;
        }
        return jugadores.get(indiceTurno);
    }

    public Jugador siguienteJugadorActivo() {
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

    public Jugador siguienteJugadorEnPie() {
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

    public void rotarJugadorMano() {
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

    public void posicionarTurnoEn(Jugador jugador) {
        int idx = jugadores.indexOf(jugador);
        if (idx >= 0) {
            this.indiceTurno = idx;
        }
    }

    public int contarJugadoresEnPie() {
        return (int) jugadores.stream()
                .filter(j -> j.getEstado() == EstadoJugador.ACTIVO || j.getEstado() == EstadoJugador.ALL_IN)
                .count();
    }

    public int contarJugadoresQuePuedenApostar() {
        return (int) jugadores.stream()
                .filter(j -> j.getEstado() == EstadoJugador.ACTIVO)
                .count();
    }

    public int contarJugadoresConFichas() {
        return (int) jugadores.stream()
                .filter(j -> j.getFichas() > 0)
                .count();
    }

    public List<Jugador> getJugadores() {
        return Collections.unmodifiableList(jugadores);
    }

    public boolean removerJugador(UUID id) {
        return jugadores.removeIf(j -> j.getId().equals(id));
    }

    public void limpiarJugadores() {
        jugadores.clear();
        indiceTurno = 0;
        indiceMano = 0;
    }
}