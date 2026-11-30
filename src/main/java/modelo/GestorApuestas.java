package modelo;

import enums.EstadoJugador;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class GestorApuestas {
    private final List<Pozo> pozos;
    private int apuestaMaximaRonda;
    private Jugador ultimoApostador;
    private int pozoArrastradoManoDesierta;

    public GestorApuestas() {
        this.pozos = new ArrayList<>();
        this.apuestaMaximaRonda = 0;
        this.ultimoApostador = null;
        this.pozoArrastradoManoDesierta = 0;
    }

    public void reiniciarParaNuevaMano(boolean arrastrarPozoAnterior) {
        if (arrastrarPozoAnterior) {
            this.pozoArrastradoManoDesierta += getBoteTotal();
        } else {
            this.pozoArrastradoManoDesierta = 0;
        }
        this.pozos.clear();
        this.apuestaMaximaRonda = 0;
        this.ultimoApostador = null;
    }

    public void reiniciarParaNuevaRonda() {
        this.apuestaMaximaRonda = 0;
        this.ultimoApostador = null;
    }

    public void registrarApuesta(Jugador jugador, int montoADescontar, boolean esSubidaOApertura) {
        jugador.descontarFichas(montoADescontar);
        if (jugador.getApuestaEnRonda() > this.apuestaMaximaRonda) {
            this.apuestaMaximaRonda = jugador.getApuestaEnRonda();
        }
        if (esSubidaOApertura) {
            this.ultimoApostador = jugador;
        }
    }

    public void calcularPozos(List<Jugador> jugadores) {
        pozos.clear();
        List<Integer> niveles = jugadores.stream()
                .map(Jugador::getApuestaTotalMano)
                .filter(aporte -> aporte > 0)
                .distinct()
                .sorted()
                .toList();

        int nivelAnterior = 0;
        for (int nivel : niveles) {
            int fichasNivel = 0;
            List<Jugador> elegibles = new ArrayList<>();

            for (Jugador j : jugadores) {
                int aporteJugador = j.getApuestaTotalMano();
                if (aporteJugador > nivelAnterior) {
                    int contribucion = Math.min(aporteJugador, nivel) - nivelAnterior;
                    fichasNivel += contribucion;
                }
                boolean enPie = j.getEstado() == EstadoJugador.ACTIVO || j.getEstado() == EstadoJugador.ALL_IN;
                if (enPie && aporteJugador >= nivel) {
                    elegibles.add(j);
                }
            }

            if (fichasNivel > 0) {
                if (!elegibles.isEmpty()) {
                    if (!pozos.isEmpty() && pozos.get(pozos.size() - 1).getJugadoresElegibles().equals(elegibles)) {
                        pozos.get(pozos.size() - 1).agregarFichas(fichasNivel);
                    } else {
                        pozos.add(new Pozo(fichasNivel, elegibles));
                    }
                } else if (!pozos.isEmpty()) {
                    pozos.get(pozos.size() - 1).agregarFichas(fichasNivel);
                }
            }
            nivelAnterior = nivel;
        }

        if (pozoArrastradoManoDesierta > 0) {
            if (!pozos.isEmpty()) {
                pozos.get(0).agregarFichas(pozoArrastradoManoDesierta);
            } else {
                List<Jugador> enPie = jugadores.stream()
                        .filter(j -> j.getEstado() == EstadoJugador.ACTIVO || j.getEstado() == EstadoJugador.ALL_IN)
                        .toList();
                pozos.add(new Pozo(pozoArrastradoManoDesierta, enPie));
            }
        }
    }

    public List<Pozo> getPozos() {
        return Collections.unmodifiableList(pozos);
    }

    public int getBoteTotal() {
        return pozos.stream().mapToInt(Pozo::getFichasAcumuladas).sum();
    }

    public int getApuestaMaximaRonda() {
        return apuestaMaximaRonda;
    }

    public Jugador getUltimoApostador() {
        return ultimoApostador;
    }

    public void setUltimoApostador(Jugador jugador) {
        this.ultimoApostador = jugador;
    }
}