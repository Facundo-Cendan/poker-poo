package modelo;

import enums.EstadoJugador;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public class Jugador implements IJugador {
    private static final long serialVersionUID = 1L;
    private final UUID id;
    private final String nombre;
    private int fichas;
    private int apuestaEnRonda;
    private int apuestaTotalMano;
    private EstadoJugador estado;
    private final List<ICarta> mano;
    private int cartasDescartadas;
    private String ultimaAccion;

    public Jugador(String nombre, int fichasIniciales) {
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre del jugador no puede estar vacío.");
        }
        if (fichasIniciales <= 0) {
            throw new IllegalArgumentException("Las fichas iniciales deben ser mayores a cero.");
        }
        this.id = UUID.randomUUID();
        this.nombre = nombre.trim();
        this.fichas = fichasIniciales;
        this.apuestaEnRonda = 0;
        this.apuestaTotalMano = 0;
        this.estado = EstadoJugador.ACTIVO;
        this.mano = new ArrayList<>();
        this.cartasDescartadas = 0;
        this.ultimaAccion = "";
    }

    public int descontarFichas(int monto) {
        if (monto < 0) {
            throw new IllegalArgumentException("El monto a descontar no puede ser negativo.");
        }
        int montoReal = Math.min(monto, this.fichas);
        this.fichas -= montoReal;
        this.apuestaEnRonda += montoReal;
        this.apuestaTotalMano += montoReal;
        if (this.fichas == 0 && this.estado == EstadoJugador.ACTIVO) {
            this.estado = EstadoJugador.ALL_IN;
        }
        return montoReal;
    }

    public void sumarFichas(int monto) {
        if (monto > 0) {
            this.fichas += monto;
        }
    }

    public void recibirCartas(List<ICarta> nuevas) {
        this.mano.clear();
        this.mano.addAll(nuevas);
        ordenarMano();
    }

    public List<ICarta> reemplazarCartas(List<Integer> indices, List<ICarta> nuevas) {
        if (indices.size() != nuevas.size()) {
            throw new IllegalArgumentException("La cantidad de índices debe coincidir con las cartas nuevas.");
        }
        List<ICarta> descartadas = new ArrayList<>();
        for (int i = 0; i < indices.size(); i++) {
            int idx = indices.get(i);
            if (idx < 0 || idx >= this.mano.size()) {
                throw new IndexOutOfBoundsException("Índice de carta inválido: " + idx);
            }
            descartadas.add(this.mano.get(idx));
            this.mano.set(idx, nuevas.get(i));
        }
        this.cartasDescartadas = indices.size();
        ordenarMano();
        return descartadas;
    }

    private void ordenarMano() {
        this.mano.sort(Comparator.comparingInt(ICarta::getValorNumerico)
                .thenComparing(c -> c.getPalo().ordinal()));
    }

    public void resetearParaMano() {
        this.apuestaEnRonda = 0;
        this.apuestaTotalMano = 0;
        this.cartasDescartadas = 0;
        this.ultimaAccion = "";
        this.mano.clear();
        if (this.fichas > 0) {
            this.estado = EstadoJugador.ACTIVO;
        } else {
            this.estado = EstadoJugador.ELIMINADO;
        }
    }

    public void resetearParaRonda() {
        this.apuestaEnRonda = 0;
    }

    public void setEstado(EstadoJugador estado) {
        this.estado = estado;
    }

    public void setUltimaAccion(String ultimaAccion) {
        this.ultimaAccion = ultimaAccion;
    }

    @Override
    public UUID getId() {
        return id;
    }

    @Override
    public String getNombre() {
        return nombre;
    }

    @Override
    public int getFichas() {
        return fichas;
    }

    @Override
    public int getApuestaEnRonda() {
        return apuestaEnRonda;
    }

    @Override
    public int getApuestaTotalMano() {
        return apuestaTotalMano;
    }

    @Override
    public EstadoJugador getEstado() {
        return estado;
    }

    @Override
    public List<ICarta> getMano() {
        return Collections.unmodifiableList(mano);
    }

    @Override
    public int getCantidadCartasDescartadas() {
        return cartasDescartadas;
    }

    @Override
    public String getUltimaAccion() {
        return ultimaAccion;
    }
}