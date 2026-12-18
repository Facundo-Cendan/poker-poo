package controlador;

import ar.edu.unlu.rmimvc.cliente.IControladorRemoto;
import ar.edu.unlu.rmimvc.observer.IObservableRemoto;
import enums.EventoPoker;
import enums.FaseMano;
import java.rmi.RemoteException;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import modelo.IJugador;
import modelo.IPartida;
import vista.IVista;

public class Controlador implements IControladorRemoto {
    private IPartida partida;
    private IVista vista;
    private UUID idMiJugador;

    public void setVista(IVista vista) {
        this.vista = vista;
    }

    @Override
    public void setModeloRemoto(IObservableRemoto modeloRemoto) {
        this.partida = (IPartida) modeloRemoto;
    }

    @Override
    public void actualizar(IObservableRemoto modelo, Object evento) {
        if (vista == null || !(evento instanceof EventoPoker ev)) {
            return;
        }
        try {
            FaseMano fase = partida.getFaseActual();
            IJugador miJugador = (idMiJugador != null && fase != FaseMano.ESPERANDO_JUGADORES)
                    ? partida.getJugadorPorId(idMiJugador)
                    : null;

            switch (ev) {
                case JUGADOR_UNIDO -> {
                    List<IJugador> jugadores = partida.getJugadores();
                    if (idMiJugador != null && jugadores.stream().noneMatch(j -> j.getId().equals(idMiJugador))) {
                        idMiJugador = null;
                    }
                    vista.mostrarSalaEspera(jugadores);
                }
                case LEY_APERTURA_NO_CUMPLIDA ->
                        vista.mostrarMensaje("Ley de apertura: se necesita al menos Par de Jotas para abrir.");
                case MANO_DESIERTA_SIN_APERTURA ->
                        vista.mostrarMensaje("Nadie abrió la apuesta. Se acumula el pozo y se reparte una nueva mano.");
                case JUGADOR_ELIMINADO ->
                        vista.mostrarMensaje("Un jugador se quedó sin fichas y fue eliminado de la mesa.");
                case SHOWDOWN_COMPLETADO, FIN_MANO -> {
                    vista.mostrarMesa(partida, miJugador);
                    vista.mostrarShowdown(partida.getResultadosShowdown());
                }
                case FIN_PARTIDA -> {
                    vista.mostrarMesa(partida, miJugador);
                    vista.mostrarShowdown(partida.getResultadosShowdown());
                    IJugador ganador = partida.getJugadores().stream()
                            .filter(j -> j.getFichas() > 0)
                            .findFirst()
                            .orElse(miJugador);
                    vista.mostrarFinPartida(ganador);
                }
                case INICIO_MANO, CAMBIO_TURNO, APUESTA_REALIZADA, CAMBIO_FASE, DESCARTE_REALIZADO -> {
                    if (fase == FaseMano.ESPERANDO_JUGADORES) {
                        vista.mostrarSalaEspera(partida.getJugadores());
                    } else {
                        vista.mostrarMesa(partida, miJugador);
                    }
                }
            }
        } catch (RemoteException e) {
            vista.mostrarMensaje("Error de comunicación con el servidor: " + e.getMessage());
        }
    }

    public void unirse(String nombre, int fichas) {
        try {
            IJugador registrado = partida.agregarJugador(nombre, fichas);
            this.idMiJugador = registrado.getId();
            vista.mostrarSalaEspera(partida.getJugadores());
        } catch (Exception e) {
            vista.mostrarMensaje("No se pudo unir a la partida: " + extraerMensajeError(e));
        }
    }

    public void salirSala() {
        if (idMiJugador == null) return;
        UUID idSaliente = this.idMiJugador;
        this.idMiJugador = null;
        try {
            partida.salirDeSala(idSaliente);
        } catch (Exception e) {
            this.idMiJugador = idSaliente;
            vista.mostrarMensaje(extraerMensajeError(e));
        }
    }

    public void volverALobbyFinPartida() {
        this.idMiJugador = null;
        try {
            if (partida.getFaseActual() == FaseMano.FIN_PARTIDA) {
                partida.reiniciarSala();
            } else {
                vista.mostrarSalaEspera(partida.getJugadores());
            }
        } catch (Exception e) {
            try {
                vista.mostrarSalaEspera(partida.getJugadores());
            } catch (RemoteException ignored) {
            }
        }
    }

    public boolean configurarPartida(boolean conLeyApertura, int apuestaBase) {
        try {
            partida.configurarPartida(conLeyApertura, apuestaBase);
            vista.mostrarMensaje("Configuración actualizada (Ley de apertura: "
                    + (conLeyApertura ? "SÍ" : "NO") + ", Ante: $" + apuestaBase + ").");
            return true;
        } catch (Exception e) {
            vista.mostrarMensaje("Error al configurar: " + extraerMensajeError(e));
            return false;
        }
    }

    public void iniciarPartida() {
        try {
            partida.iniciarPartida();
        } catch (Exception e) {
            vista.mostrarMensaje("No se pudo iniciar: " + extraerMensajeError(e));
        }
    }

    public void pasar() {
        if (idMiJugador == null) return;
        try {
            partida.pasar(idMiJugador);
        } catch (Exception e) {
            vista.mostrarMensaje(extraerMensajeError(e));
        }
    }

    public void igualar() {
        if (idMiJugador == null) return;
        try {
            partida.igualar(idMiJugador);
        } catch (Exception e) {
            vista.mostrarMensaje(extraerMensajeError(e));
        }
    }

    public void apostarOSubir(int monto) {
        if (idMiJugador == null) return;
        try {
            partida.apostarOSubir(idMiJugador, monto);
        } catch (Exception e) {
            vista.mostrarMensaje(extraerMensajeError(e));
        }
    }

    public void irAllIn() {
        if (idMiJugador == null) return;
        try {
            partida.irAllIn(idMiJugador);
        } catch (Exception e) {
            vista.mostrarMensaje(extraerMensajeError(e));
        }
    }

    public void retirarse() {
        if (idMiJugador == null) return;
        try {
            partida.retirarse(idMiJugador);
        } catch (Exception e) {
            vista.mostrarMensaje(extraerMensajeError(e));
        }
    }

    public void descartar(List<Integer> indices) {
        if (idMiJugador == null) return;
        try {
            partida.descartarCartas(idMiJugador, indices);
        } catch (Exception e) {
            vista.mostrarMensaje(extraerMensajeError(e));
        }
    }

    public void continuarSiguienteMano() {
        try {
            partida.continuarSiguienteMano();
        } catch (Exception e) {
            vista.mostrarMensaje(extraerMensajeError(e));
        }
    }

    public List<String> obtenerTop5() {
        try {
            return partida.obtenerTop5();
        } catch (RemoteException e) {
            vista.mostrarMensaje("Error al obtener ranking: " + e.getMessage());
            return Collections.emptyList();
        }
    }

    public boolean esMiTurno() {
        if (idMiJugador == null || partida == null) return false;
        try {
            IJugador turno = partida.getJugadorTurno();
            return turno != null && turno.getId().equals(idMiJugador);
        } catch (RemoteException e) {
            return false;
        }
    }

    public UUID getIdMiJugador() {
        return idMiJugador;
    }

    private String extraerMensajeError(Exception e) {
        Throwable causa = e;
        while (causa.getCause() != null) {
            causa = causa.getCause();
        }
        if (causa.getMessage() != null && !causa.getMessage().isBlank()) {
            return causa.getMessage();
        }
        return causa.getClass().getSimpleName();
    }
}