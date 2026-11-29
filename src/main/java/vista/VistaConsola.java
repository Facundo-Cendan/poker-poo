package vista;

import controlador.Controlador;
import enums.FaseMano;
import enums.Palo;
import enums.TipoJugada;
import enums.Valor;
import java.rmi.RemoteException;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import modelo.ICarta;
import modelo.IJugador;
import modelo.IPartida;
import modelo.ResultadoShowdown;

public class VistaConsola implements IVista {
    private Controlador controlador;
    private EstadoConsola estadoActual;
    private final Scanner scanner;
    private IPartida ultimaPartida;
    private IJugador ultimoMiJugador;

    public VistaConsola() {
        this.estadoActual = EstadoConsola.EN_MENU;
        this.scanner = new Scanner(System.in);
    }

    @Override
    public void setControlador(Controlador controlador) {
        this.controlador = controlador;
    }

    @Override
    public void iniciar() {
        mostrarMenuPrincipal();
        Thread hiloLectura = new Thread(() -> {
            while (scanner.hasNextLine()) {
                String linea = scanner.nextLine().trim();
                if (!linea.isEmpty()) {
                    procesarEntrada(linea);
                }
            }
        });
        hiloLectura.setDaemon(true);
        hiloLectura.start();
    }

    public void procesarEntrada(String entrada) {
        try {
            switch (estadoActual) {
                case EN_MENU -> {
                    if (entrada.equalsIgnoreCase("R")) {
                        mostrarRanking(controlador.obtenerTop5());
                    } else {
                        controlador.unirse(entrada, 1000);
                    }
                }
                case EN_SALA_ESPERA -> {
                    if (entrada.equalsIgnoreCase("I")) {
                        controlador.iniciarPartida();
                    } else if (entrada.toUpperCase().startsWith("C ")) {
                        String[] partes = entrada.split("\\s+");
                        boolean ley = partes[1].equalsIgnoreCase("S");
                        int ante = (partes.length > 2) ? Integer.parseInt(partes[2]) : 10;
                        controlador.configurarPartida(ley, ante);
                        mostrarOpcionesDisponibles();
                    } else if (entrada.equalsIgnoreCase("R")) {
                        mostrarRanking(controlador.obtenerTop5());
                    } else {
                        System.out.println(">> Opción no reconocida.");
                        mostrarOpcionesDisponibles();
                    }
                }
                case EN_APUESTAS -> {
                    if (!controlador.esMiTurno()) {
                        System.out.println(">> Aguarda tu turno para actuar.");
                        return;
                    }
                    String[] partes = entrada.split("\\s+");
                    switch (partes[0].toUpperCase()) {
                        case "P" -> controlador.pasar();
                        case "I" -> controlador.igualar();
                        case "A" -> {
                            int monto = (partes.length > 1) ? Integer.parseInt(partes[1]) : 10;
                            controlador.apostarOSubir(monto);
                        }
                        case "ALL" -> controlador.irAllIn();
                        case "F" -> controlador.retirarse();
                        case "R" -> mostrarRanking(controlador.obtenerTop5());
                        default -> {
                            System.out.println(">> Comando inválido.");
                            mostrarOpcionesDisponibles();
                        }
                    }
                }
                case EN_DESCARTE -> {
                    if (!controlador.esMiTurno()) {
                        System.out.println(">> Aguarda tu turno para descartar.");
                        return;
                    }
                    if (entrada.equalsIgnoreCase("R")) {
                        mostrarRanking(controlador.obtenerTop5());
                    } else if (entrada.equals("0")) {
                        controlador.descartar(new ArrayList<>());
                    } else {
                        String[] tokens = entrada.split("[,\\s]+");
                        List<Integer> indices = new ArrayList<>();
                        for (String t : tokens) {
                            indices.add(Integer.parseInt(t) - 1);
                        }
                        controlador.descartar(indices);
                    }
                }
                case FIN_MANO -> {
                    if (entrada.equalsIgnoreCase("S")) {
                        controlador.continuarSiguienteMano();
                    } else if (entrada.equalsIgnoreCase("R")) {
                        mostrarRanking(controlador.obtenerTop5());
                    } else {
                        System.out.println(">> Opción no reconocida.");
                        mostrarOpcionesDisponibles();
                    }
                }
                case FIN_PARTIDA -> {
                    if (entrada.equalsIgnoreCase("R")) {
                        mostrarRanking(controlador.obtenerTop5());
                    } else {
                        mostrarOpcionesDisponibles();
                    }
                }
            }
        } catch (NumberFormatException e) {
            System.out.println(">> Formato numérico inválido.");
            mostrarOpcionesDisponibles();
        }
    }

    private void mostrarMenuPrincipal() {
        System.out.println("\n==================================================");
        System.out.println("          PÓKER CERRADO (FOURNIER) - CONSOLA      ");
        System.out.println("==================================================");
        mostrarOpcionesDisponibles();
    }

    @Override
    public void mostrarSalaEspera(List<IJugador> jugadores) {
        if (controlador.getIdMiJugador() != null) {
            this.estadoActual = EstadoConsola.EN_SALA_ESPERA;
        }
        System.out.println("\n--- SALA DE ESPERA (" + jugadores.size() + "/7 jugadores) ---");
        for (IJugador j : jugadores) {
            System.out.println(" • " + j.getNombre() + " ($" + j.getFichas() + ")");
        }
        mostrarOpcionesDisponibles();
    }

    @Override
    public void mostrarMesa(IPartida partida, IJugador miJugador) {
        this.ultimaPartida = partida;
        this.ultimoMiJugador = miJugador;

        try {
            FaseMano fase = partida.getFaseActual();
            if (fase == FaseMano.APUESTAS_PRE_DESCARTE || fase == FaseMano.APUESTAS_POST_DESCARTE) {
                estadoActual = EstadoConsola.EN_APUESTAS;
            } else if (fase == FaseMano.DESCARTE) {
                estadoActual = EstadoConsola.EN_DESCARTE;
            } else if (fase == FaseMano.FIN_MANO) {
                estadoActual = EstadoConsola.FIN_MANO;
            }

            System.out.println("\n==================================================");
            System.out.println("FASE: " + formatearFase(fase)
                    + " | BOTE: $" + partida.getBoteTotal()
                    + " | APUESTA RONDA: $" + partida.getApuestaActual()
                    + (partida.isConLeyApertura() ? (partida.isMesaAbierta() ? " [MESA ABIERTA]" : " [REQUIERE J-J]") : ""));
            System.out.println("ÚLTIMA ACCIÓN: " + partida.getUltimaAccion());
            System.out.println("--------------------------------------------------");

            IJugador turno = partida.getJugadorTurno();
            for (IJugador j : partida.getJugadores()) {
                boolean esTurnoDeEste = (turno != null && turno.getId().equals(j.getId()) && estadoActual != EstadoConsola.FIN_MANO);
                String puntero = esTurnoDeEste ? ">> " : "   ";
                System.out.printf("%s%-12s | Fichas: $%-5d | En ronda: $%-4d | %s%n",
                        puntero, j.getNombre(), j.getFichas(), j.getApuestaEnRonda(), j.getEstado());
            }

            if (miJugador != null && !miJugador.getMano().isEmpty()) {
                TipoJugada jugadaActual = partida.getJugadaActual(miJugador.getId());
                mostrarCartasPropias(miJugador.getMano(), jugadaActual);
            }

            mostrarOpcionesDisponibles();
        } catch (RemoteException e) {
            mostrarMensaje("Error al actualizar mesa: " + e.getMessage());
        }
    }

    private void mostrarCartasPropias(List<ICarta> mano, TipoJugada jugadaActual) {
        System.out.println("--------------------------------------------------");
        String etiquetaJugada = (jugadaActual != null) ? "  [Jugada actual: " + jugadaActual.name() + "]" : "";
        System.out.println("TUS CARTAS (ordenadas):" + etiquetaJugada);
        StringBuilder lineaCartas = new StringBuilder("  ");
        for (int i = 0; i < mano.size(); i++) {
            lineaCartas.append("[").append(i + 1).append(": ").append(formatearCartaCorta(mano.get(i))).append("]  ");
        }
        System.out.println(lineaCartas);
    }

    private void mostrarOpcionesDisponibles() {
        System.out.println("--------------------------------------------------");
        switch (estadoActual) {
            case EN_MENU -> System.out.println("OPCIONES: Escribe tu NOMBRE para unirte ($1000) | [R] Ver Top 5 Histórico");
            case EN_SALA_ESPERA -> System.out.println("OPCIONES: [I]niciar partida | [C S/N <ante>] Configurar (ej: C S 10) | [R]anking");
            case EN_APUESTAS -> {
                try {
                    if (controlador.esMiTurno() && ultimaPartida != null && ultimoMiJugador != null) {
                        int faltante = Math.max(0, ultimaPartida.getApuestaActual() - ultimoMiJugador.getApuestaEnRonda());
                        if (faltante == 0) {
                            System.out.println("TU TURNO: [P]asar | [A <monto>] Apostar | [ALL] All-In | [F]old (Retirarse) | [R]anking");
                        } else {
                            System.out.println("TU TURNO (Faltan $" + faltante + " para igualar): [I]gualar ($" + faltante + ") | [A <monto>] Subir | [ALL] All-In | [F]old | [R]anking");
                        }
                    } else if (ultimaPartida != null && ultimaPartida.getJugadorTurno() != null) {
                        System.out.println("Aguardando turno de: " + ultimaPartida.getJugadorTurno().getNombre() + "...");
                    }
                } catch (RemoteException ignored) {
                }
            }
            case EN_DESCARTE -> {
                try {
                    if (controlador.esMiTurno()) {
                        System.out.println("TU TURNO DE DESCARTE: Escribe los números de carta (1-5) separados por espacio (ej: 1 4), o [0] para servido | [R]anking");
                    } else if (ultimaPartida != null && ultimaPartida.getJugadorTurno() != null) {
                        System.out.println("Aguardando descarte de: " + ultimaPartida.getJugadorTurno().getNombre() + "...");
                    }
                } catch (RemoteException ignored) {
                }
            }
            case FIN_MANO -> System.out.println("OPCIONES: [S]iguiente mano | [R] Ver Top 5 Histórico");
            case FIN_PARTIDA -> System.out.println("OPCIONES: [R] Ver Top 5 Histórico");
        }
    }

    private String formatearCartaCorta(ICarta c) {
        String val = switch (c.getValor()) {
            case AS -> "A";
            case REY -> "K";
            case REINA -> "Q";
            case JOTA -> "J";
            default -> String.valueOf(c.getValorNumerico());
        };
        String palo = switch (c.getPalo()) {
            case CORAZONES -> "♥";
            case DIAMANTES -> "♦";
            case TREBOLES -> "♣";
            case PICAS -> "♠";
        };
        return val + palo;
    }

    private String formatearFase(FaseMano fase) {
        return switch (fase) {
            case ESPERANDO_JUGADORES -> "SALA DE ESPERA";
            case APUESTAS_PRE_DESCARTE -> "1ª RONDA DE APUESTAS";
            case DESCARTE -> "DESCARTE";
            case APUESTAS_POST_DESCARTE -> "2ª RONDA DE APUESTAS";
            case SHOWDOWN -> "SHOWDOWN";
            case FIN_MANO -> "FIN DE MANO";
            case FIN_PARTIDA -> "FIN DE PARTIDA";
        };
    }

    @Override
    public void mostrarShowdown(List<ResultadoShowdown> resultados) {
        this.estadoActual = EstadoConsola.FIN_MANO;
        System.out.println("\n*************** RESULTADOS DE LA MANO ***************");
        for (ResultadoShowdown r : resultados) {
            String jugada = (r.getJugadaFormada() != null) ? r.getJugadaFormada().name() : "VICTORIA POR ABANDONO";
            System.out.println(" • " + r.getNombreJugador() + ": " + jugada + " | Ganó: $" + r.getFichasGanadas());
            if (!r.getCartasMostradas().isEmpty()) {
                System.out.println("   Cartas: " + r.getCartasMostradas());
            }
        }
        mostrarOpcionesDisponibles();
    }

    @Override
    public void mostrarMensaje(String mensaje) {
        System.out.println("\n[AVISO] " + mensaje);
        mostrarOpcionesDisponibles();
    }

    @Override
    public void mostrarRanking(List<String> top5) {
        System.out.println("\n=== TOP 5 HISTÓRICO ===");
        if (top5.isEmpty()) {
            System.out.println("Todavía no hay victorias registradas.");
        } else {
            top5.forEach(System.out::println);
        }
        mostrarOpcionesDisponibles();
    }

    @Override
    public void mostrarFinPartida(IJugador ganador) {
        this.estadoActual = EstadoConsola.FIN_PARTIDA;
        System.out.println("\n==================================================");
        System.out.println("¡FIN DE LA PARTIDA! GANADOR ABSOLUTO: "
                + (ganador != null ? ganador.getNombre() + " ($" + ganador.getFichas() + ")" : "Desconocido"));
        mostrarOpcionesDisponibles();
    }
}