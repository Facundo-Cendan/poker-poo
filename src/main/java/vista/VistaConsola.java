package vista;

import controlador.Controlador;
import enums.FaseMano;
import enums.TipoJugada;
import java.rmi.RemoteException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Scanner;
import modelo.ICarta;
import modelo.IJugador;
import modelo.IPartida;
import modelo.ResultadoShowdown;

public class VistaConsola implements IVista {
    private static final int FICHAS_POR_DEFECTO = 1000;
    private static final int MAX_FICHAS_INICIALES = 99999;

    private Controlador controlador;
    private EstadoConsola estadoActual;
    private final Scanner scanner;
    private IPartida ultimaPartida;
    private IJugador ultimoMiJugador;
    private volatile boolean uniendose;

    public VistaConsola() {
        this.scanner = new Scanner(System.in);
        this.estadoActual = EstadoConsola.EN_MENU;
        this.uniendose = false;
    }

    @Override
    public void setControlador(Controlador controlador) {
        this.controlador = controlador;
    }

    @Override
    public void iniciar() {
        mostrarMenuPrincipal();
        while (scanner.hasNextLine()) {
            procesarEntrada(scanner.nextLine());
        }
    }

    private void mostrarMenuPrincipal() {
        System.out.println("\n==================================================");
        System.out.println("                  PÓKER - CONSOLA                 ");
        System.out.println("==================================================");
        mostrarOpcionesDisponibles();
    }

    public void procesarEntrada(String entrada) {
        String cmd = entrada.trim();
        if (cmd.isEmpty()) {
            if (estadoActual == EstadoConsola.FIN_MANO) {
                controlador.continuarSiguienteMano();
            }
            return;
        }

        if (cmd.equalsIgnoreCase("R")) {
            if (controlador.getIdMiJugador() == null
                    || estadoActual == EstadoConsola.EN_SALA_ESPERA
                    || estadoActual == EstadoConsola.FIN_PARTIDA) {
                mostrarRanking(controlador.obtenerTop5());
            } else {
                System.out.println("[AVISO] El ranking solo puede verse antes de iniciar o al terminar la partida.");
            }
            return;
        }

        // 1. Si aún no se unió a la mesa: "<NOMBRE> [fichas]"
        if (controlador.getIdMiJugador() == null) {
            procesarIngresoJugador(cmd);
            return;
        }

        // 2. En Sala de Espera
        if (estadoActual == EstadoConsola.EN_SALA_ESPERA) {
            if (cmd.equalsIgnoreCase("I")) {
                controlador.iniciarPartida();
            } else if (cmd.equalsIgnoreCase("S")) {
                controlador.salirSala();
            } else if (cmd.toUpperCase().startsWith("C ")) {
                procesarConfiguracion(cmd);
            } else {
                System.out.println("[AVISO] Comando no válido en sala de espera.");
                mostrarOpcionesDisponibles();
            }
            return;
        }

        // 3. Fin de Mano -> Siguiente mano
        if (estadoActual == EstadoConsola.FIN_MANO) {
            if (cmd.equalsIgnoreCase("N") || cmd.equalsIgnoreCase("S")) {
                controlador.continuarSiguienteMano();
            } else {
                System.out.println("[AVISO] Presiona [N] o Enter para continuar a la siguiente mano.");
            }
            return;
        }

        // 4. Fin de Partida -> Volver al inicio / nueva partida
        if (estadoActual == EstadoConsola.FIN_PARTIDA) {
            if (cmd.equalsIgnoreCase("V") || cmd.equalsIgnoreCase("N")) {
                controlador.volverALobbyFinPartida();
            } else {
                System.out.println("[AVISO] Presiona [V] para volver al inicio o [R] para ver el Top 5.");
            }
            return;
        }

        // 5. En Apuestas
        if (estadoActual == EstadoConsola.EN_APUESTAS) {
            procesarAccionApuesta(cmd);
            return;
        }

        // 6. En Descarte
        if (estadoActual == EstadoConsola.EN_DESCARTE) {
            procesarAccionDescarte(cmd);
        }
    }

    private void procesarIngresoJugador(String cmd) {
        String[] partes = cmd.split("\\s+");
        String nombre = cmd;
        int fichas = FICHAS_POR_DEFECTO;

        if (partes.length >= 2 && partes[partes.length - 1].matches("-?\\d+")) {
            try {
                fichas = Integer.parseInt(partes[partes.length - 1]);
            } catch (NumberFormatException e) {
                System.out.println("[AVISO] Cantidad de fichas inválida.");
                mostrarOpcionesDisponibles();
                return;
            }
            if (fichas <= 0 || fichas > MAX_FICHAS_INICIALES) {
                System.out.println("[AVISO] Las fichas iniciales deben estar entre 1 y " + MAX_FICHAS_INICIALES + ".");
                mostrarOpcionesDisponibles();
                return;
            }
            nombre = String.join(" ", Arrays.copyOf(partes, partes.length - 1));
        }

        uniendose = true;
        try {
            controlador.unirse(nombre, fichas);
        } finally {
            uniendose = false;
        }
    }

    private void procesarConfiguracion(String cmd) {
        String[] partes = cmd.split("\\s+");
        if (partes.length != 3 || (!partes[1].equalsIgnoreCase("S") && !partes[1].equalsIgnoreCase("N"))) {
            System.out.println("[AVISO] Formato correcto: C <S/N> <ante> (ej: C S 10)");
            return;
        }
        try {
            boolean conLey = partes[1].equalsIgnoreCase("S");
            int ante = Integer.parseInt(partes[2]);
            controlador.configurarPartida(conLey, ante);
        } catch (NumberFormatException e) {
            System.out.println("[AVISO] El valor del Ante debe ser un número entero.");
        }
    }

    private void procesarAccionApuesta(String cmd) {
        String upper = cmd.toUpperCase();
        if (upper.equals("P")) {
            controlador.pasar();
        } else if (upper.equals("I")) {
            controlador.igualar();
        } else if (upper.equals("ALL")) {
            controlador.irAllIn();
        } else if (upper.equals("F")) {
            controlador.retirarse();
        } else if (upper.startsWith("A ")) {
            try {
                int monto = Integer.parseInt(cmd.substring(2).trim());
                controlador.apostarOSubir(monto);
            } catch (NumberFormatException e) {
                System.out.println("[AVISO] Ingresa un monto numérico válido (ej: A 50).");
            }
        } else {
            System.out.println("[AVISO] Comando de apuesta no reconocido.");
            mostrarOpcionesDisponibles();
        }
    }

    private void procesarAccionDescarte(String cmd) {
        String upper = cmd.toUpperCase();
        if (upper.equals("S") || upper.equals("0")) {
            controlador.descartar(new ArrayList<>());
            return;
        }
        if (upper.startsWith("D ")) {
            String[] tokens = cmd.substring(2).trim().split("\\s+");
            List<Integer> indices = new ArrayList<>();
            try {
                for (String t : tokens) {
                    int pos = Integer.parseInt(t);
                    if (pos < 1 || pos > 5) {
                        System.out.println("[AVISO] Las posiciones de cartas van de 1 a 5.");
                        return;
                    }
                    indices.add(pos - 1);
                }
                controlador.descartar(indices);
            } catch (NumberFormatException e) {
                System.out.println("[AVISO] Indica posiciones numéricas de 1 a 5 (ej: D 1 3 5).");
            }
        } else {
            System.out.println("[AVISO] Usa [D 1 3] para descartar o [S] para plantarte servido.");
        }
    }

    @Override
    public void mostrarSalaEspera(List<IJugador> jugadores) {
        if (uniendose && controlador.getIdMiJugador() == null) {
            return;
        }

        estadoActual = (controlador.getIdMiJugador() != null)
                ? EstadoConsola.EN_SALA_ESPERA
                : EstadoConsola.EN_MENU;

        System.out.println("\n--- SALA DE ESPERA (" + jugadores.size() + "/7 jugadores) ---");
        for (IJugador j : jugadores) {
            System.out.println("- " + j.getNombre() + " ($" + j.getFichas() + ")");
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
            } else if (fase == FaseMano.FIN_PARTIDA) {
                estadoActual = EstadoConsola.FIN_PARTIDA;
            }

            System.out.println("\n==================================================");
            System.out.println("FASE: " + formatearFase(fase)
                    + " | BOTE TOTAL: $" + partida.getBoteTotal()
                    + " | Apuesta ronda: $" + partida.getApuestaActual());

            List<Integer> pozos = partida.getMontosPozos();
            if (pozos.size() > 1) {
                StringBuilder sbPozos = new StringBuilder("POZOS DIVIDIDOS: ");
                for (int i = 0; i < pozos.size(); i++) {
                    if (i > 0) sbPozos.append(" | ");
                    sbPozos.append(i == 0 ? "Principal: $" : "Secundario " + i + ": $").append(pozos.get(i));
                }
                System.out.println(sbPozos);
            }

            System.out.println("INFO: " + partida.getUltimaAccion());
            System.out.println("--------------------------------------------------");

            for (IJugador j : partida.getJugadores()) {
                String marcaTurno = (partida.getJugadorTurno() != null && partida.getJugadorTurno().getId().equals(j.getId()))
                        ? " <-- TURNO" : "";
                System.out.println(" * " + j.getNombre() + " | $" + j.getFichas()
                        + " | Apuesta: $" + j.getApuestaEnRonda()
                        + " | [" + j.getEstado() + "]" + marcaTurno);
            }

            if (miJugador != null && !miJugador.getMano().isEmpty()) {
                TipoJugada jugada = (miJugador.getMano().size() == 5)
                        ? partida.getJugadaActual(miJugador.getId()) : null;
                mostrarCartasPropias(miJugador.getMano(), jugada);
            }

            if (fase != FaseMano.FIN_MANO && fase != FaseMano.FIN_PARTIDA) {
                mostrarOpcionesDisponibles();
            }
        } catch (RemoteException e) {
            System.out.println("[ERROR RED] " + e.getMessage());
        }
    }

    private void mostrarCartasPropias(List<ICarta> mano, TipoJugada jugadaActual) {
        StringBuilder sb = new StringBuilder("\nTUS CARTAS: ");
        for (int i = 0; i < mano.size(); i++) {
            sb.append("[").append(i + 1).append(": ").append(formatearCartaCorta(mano.get(i))).append("] ");
        }
        if (jugadaActual != null) {
            sb.append(" -> (").append(jugadaActual).append(")");
        }
        System.out.println(sb);
    }

    private void mostrarOpcionesDisponibles() {
        System.out.println("--------------------------------------------------");
        if (controlador == null || controlador.getIdMiJugador() == null) {
            System.out.println("OPCIONES: Escribe <NOMBRE> [fichas] para unirte (máx 99999, defecto $1000) (ej: facu 2000)| [R]anking");
            return;
        }

        if (estadoActual == EstadoConsola.EN_SALA_ESPERA) {
            System.out.println("OPCIONES: [I]niciar partida | [C S/N <ante>] Configurar (ej: c n 10) | [S]alir de la sala | [R]anking");
            return;
        }

        if (estadoActual == EstadoConsola.FIN_MANO) {
            System.out.println("OPCIONES: [N] o Enter para Siguiente Mano");
            return;
        }

        if (estadoActual == EstadoConsola.FIN_PARTIDA) {
            System.out.println("PARTIDA FINALIZADA | [V]olver al inicio (Nueva partida) | [R]anking");
            return;
        }

        if (!controlador.esMiTurno()) {
            System.out.println("Esperando jugada del jugador en turno...");
            return;
        }

        if (estadoActual == EstadoConsola.EN_APUESTAS) {
            try {
                int faltante = (ultimaPartida != null && ultimoMiJugador != null)
                        ? Math.max(0, ultimaPartida.getApuestaActual() - ultimoMiJugador.getApuestaEnRonda())
                        : 0;
                int misFichas = (ultimoMiJugador != null) ? ultimoMiJugador.getFichas() : 0;
                boolean habilitadoAbrir = (ultimaPartida == null || ultimoMiJugador == null
                        || ultimaPartida.getFaseActual() != FaseMano.APUESTAS_PRE_DESCARTE
                        || ultimaPartida.puedeAbrir(ultimoMiJugador.getId()));

                if (!habilitadoAbrir) {
                    System.out.println("TU TURNO (Sin Par de Jotas+ para abrir): [P]asar | [F]old (Retirarse)");
                } else if (faltante > 0 && misFichas < faltante) {
                    System.out.println("TU TURNO (Fichas insuficientes para igualar $" + faltante + "): [ALL] All-In ($" + misFichas + ") | [F]old (Retirarse)");
                } else if (faltante > 0) {
                    System.out.println("TU TURNO: [I]gualar ($" + faltante + ") | [A <monto>] Subir | [ALL] All-In | [F]old");
                } else {
                    System.out.println("TU TURNO: [P]asar | [A <monto>] Apostar | [ALL] All-In | [F]old (Retirarse)");
                }
            } catch (RemoteException e) {
                System.out.println("TU TURNO: [P]asar | [I]gualar | [A <monto>] | [ALL] | [F]old");
            }
        }
    }

    @Override
    public void mostrarShowdown(List<ResultadoShowdown> resultados) {
        System.out.println("\n================ RESULTADO DE LA MANO ================");
        for (ResultadoShowdown r : resultados) {
            String jugada = (r.getJugadaFormada() != null) ? r.getJugadaFormada().name() : "GANADOR POR ABANDONO";
            StringBuilder cartasStr = new StringBuilder();
            for (ICarta c : r.getCartasMostradas()) {
                cartasStr.append(formatearCartaCorta(c)).append(" ");
            }
            System.out.println(" * " + r.getNombreJugador() + " -> " + jugada
                    + (cartasStr.length() > 0 ? " [" + cartasStr.toString().trim() + "]" : "")
                    + (r.getFichasGanadas() > 0 ? " | GANÓ +$" + r.getFichasGanadas() : ""));
        }
        System.out.println("======================================================");
        if (estadoActual == EstadoConsola.FIN_MANO) {
            mostrarOpcionesDisponibles();
        }
    }

    @Override
    public void mostrarMensaje(String mensaje) {
        System.out.println("\n[AVISO] " + mensaje);
    }

    @Override
    public void mostrarRanking(List<String> top5) {
        System.out.println("\n--- TOP 5 HISTÓRICO ---");
        if (top5.isEmpty()) {
            System.out.println("Sin registros todavía.");
        } else {
            for (String linea : top5) {
                System.out.println(" " + linea);
            }
        }
        System.out.println("-----------------------");
    }

    @Override
    public void mostrarFinPartida(IJugador ganador) {
        estadoActual = EstadoConsola.FIN_PARTIDA;
        System.out.println("\n**************************************************");
        System.out.println(" ¡CAMPEÓN DE LA MESA: "
                + (ganador != null ? ganador.getNombre() + " ($" + ganador.getFichas() + ")" : "") + "!");
        System.out.println("**************************************************");
        mostrarOpcionesDisponibles();
    }

    private String formatearCartaCorta(ICarta c) {
        String val = switch (c.getValor()) {
            case AS -> "A";
            case REY -> "K";
            case REINA -> "Q";
            case JOTA -> "J";
            default -> String.valueOf(c.getValor().getNumero());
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
            case APUESTAS_PRE_DESCARTE -> "1ª RONDA APUESTAS";
            case DESCARTE -> "DESCARTE";
            case APUESTAS_POST_DESCARTE -> "2ª RONDA APUESTAS";
            case SHOWDOWN -> "SHOWDOWN";
            case FIN_MANO -> "FIN DE MANO";
            case FIN_PARTIDA -> "FIN DE PARTIDA";
        };
    }
}