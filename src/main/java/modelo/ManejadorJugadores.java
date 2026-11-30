package modelo;

import enums.EstadoJugador;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public class ManejadorJugadores {
    private final List<Jugador> jugadores;

    public ManejadorJugadores() {
        this.jugadores = new ArrayList<>();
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
    }
}