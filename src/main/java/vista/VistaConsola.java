package vista;

import controlador.Controlador;
import enums.FaseMano;
import enums.TipoJugada;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.rmi.RemoteException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;
import modelo.ICarta;
import modelo.IJugador;
import modelo.IPartida;
import modelo.ResultadoShowdown;

public class VistaConsola implements IVista {
    private static final int FICHAS_POR_DEFECTO = 1000;
    private static final int MAX_FICHAS_INICIALES = 99999;

    private static final Color COLOR_FONDO = new Color(10, 10, 10);
    private static final Color COLOR_FONDO_INPUT = new Color(18, 18, 18);
    private static final Color COLOR_TEXTO = new Color(0, 230, 64);
    private static final Color COLOR_BORDE = new Color(0, 130, 40);
    private static final Font FUENTE_CONSOLA = new Font(Font.MONOSPACED, Font.PLAIN, 14);
    private static final Font FUENTE_PROMPT = new Font(Font.MONOSPACED, Font.BOLD, 14);

    private Controlador controlador;
    private EstadoConsola estadoActual;
    private IPartida ultimaPartida;
    private IJugador ultimoMiJugador;
    private volatile boolean uniendose;
    private volatile boolean esperandoIpServidor;
    private Consumer<String> manejadorIpServidor;

    private JFrame ventana;
    private JTextArea areaSalida;
    private JTextField campoEntrada;

    public VistaConsola() {
        this.estadoActual = EstadoConsola.EN_MENU;
        this.uniendose = false;
        this.esperandoIpServidor = false;
        inicializarComponentesGraficos();
    }

    private void inicializarComponentesGraficos() {
        ventana = new JFrame("Póker Cerrado - Consola Remota");
        ventana.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        ventana.setSize(920, 640);
        ventana.setLocationRelativeTo(null);
        ventana.setLayout(new BorderLayout());

        areaSalida = new JTextArea();
        areaSalida.setEditable(false);
        areaSalida.setBackground(COLOR_FONDO);
        areaSalida.setForeground(COLOR_TEXTO);
        areaSalida.setFont(FUENTE_CONSOLA);
        areaSalida.setLineWrap(true);
        areaSalida.setWrapStyleWord(true);
        areaSalida.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));

        JScrollPane scroll = new JScrollPane(areaSalida);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(COLOR_FONDO);
        ventana.add(scroll, BorderLayout.CENTER);

        JPanel panelInferior = new JPanel(new BorderLayout());
        panelInferior.setBackground(COLOR_FONDO_INPUT);
        panelInferior.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, COLOR_BORDE),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)
        ));

        JLabel lblPrompt = new JLabel("> ");
        lblPrompt.setForeground(COLOR_TEXTO);
        lblPrompt.setFont(FUENTE_PROMPT);

        campoEntrada = new JTextField();
        campoEntrada.setBackground(COLOR_FONDO_INPUT);
        campoEntrada.setForeground(COLOR_TEXTO);
        campoEntrada.setCaretColor(COLOR_TEXTO);
        campoEntrada.setFont(FUENTE_CONSOLA);
        campoEntrada.setBorder(BorderFactory.createEmptyBorder(2, 4, 2, 4));
        campoEntrada.addActionListener(e -> manejarEnvioDesdeTeclado());

        panelInferior.add(lblPrompt, BorderLayout.WEST);
        panelInferior.add(campoEntrada, BorderLayout.CENTER);
        ventana.add(panelInferior, BorderLayout.SOUTH);

        ventana.addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent e) {
                campoEntrada.requestFocusInWindow();
            }
        });
    }

    private void manejarEnvioDesdeTeclado() {
        String entrada = campoEntrada.getText();
        campoEntrada.setText("");
        imprimir("> " + entrada);

        if (esperandoIpServidor && manejadorIpServidor != null) {
            esperandoIpServidor = false;
            campoEntrada.setEnabled(false);
            String ip = entrada.trim();
            new Thread(() -> manejadorIpServidor.accept(ip), "RMI-Conexion-Cliente").start();
            return;
        }

        new Thread(() -> procesarEntrada(entrada), "Consola-Comando").start();
    }

    private void imprimir(String texto) {
        Runnable tarea = () -> {
            areaSalida.append(texto + "\n");
            areaSalida.setCaretPosition(areaSalida.getDocument().getLength());
        };
        if (SwingUtilities.isEventDispatchThread()) {
            tarea.run();
        } else {
            SwingUtilities.invokeLater(tarea);
        }
    }

    private void limpiarConsola() {
        Runnable tarea = () -> areaSalida.setText("");
        if (SwingUtilities.isEventDispatchThread()) {
            tarea.run();
        } else {
            SwingUtilities.invokeLater(tarea);
        }
    }

    @Override
    public void setControlador(Controlador controlador) {
        this.controlador = controlador;
    }

    @Override
    public void iniciar() {
        SwingUtilities.invokeLater(() -> {
            ventana.setVisible(true);
            campoEntrada.requestFocusInWindow();
            mostrarMenuPrincipal();
        });
    }

    public void iniciarConConexion(Consumer<String> onIpIngresada) {
        this.manejadorIpServidor = onIpIngresada;
        this.esperandoIpServidor = true;
        SwingUtilities.invokeLater(() -> {
            ventana.setVisible(true);
            campoEntrada.setEnabled(true);
            campoEntrada.requestFocusInWindow();
            imprimir("==================================================");
            imprimir("               PÓKER CERRADO - CONSOLA            ");
            imprimir("==================================================");
            imprimir("IP del Servidor [Enter para 127.0.0.1]:");
        });
    }

    public void habilitarEntradaTrasConexion(boolean conectoBien) {
        SwingUtilities.invokeLater(() -> {
            campoEntrada.setEnabled(true);
            campoEntrada.requestFocusInWindow();
            if (conectoBien) {
                esperandoIpServidor = false;
                mostrarMenuPrincipal();
            } else {
                esperandoIpServidor = true;
                imprimir("Ingresa nuevamente la IP del Servidor [Enter para 127.0.0.1]:");
            }
        });
    }

    private void mostrarMenuPrincipal() {
        imprimir("\n==================================================");
        imprimir("                  PÓKER - CONSOLA                 ");
        imprimir("==================================================");
        mostrarOpcionesDisponibles();
    }

    public void procesarEntrada(String entrada) {
        String cmd = entrada.trim();

        if (cmd.equalsIgnoreCase("CLS") || cmd.equalsIgnoreCase("CLEAR")) {
            limpiarConsola();
            mostrarOpcionesDisponibles();
            return;
        }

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
                imprimir("[AVISO] El ranking solo puede verse antes de iniciar o al terminar la partida.");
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
                imprimir("[AVISO] Comando no válido en sala de espera.");
                mostrarOpcionesDisponibles();
            }
            return;
        }

        // 3. Fin de Mano -> Siguiente mano
        if (estadoActual == EstadoConsola.FIN_MANO) {
            if (cmd.equalsIgnoreCase("N") || cmd.equalsIgnoreCase("S")) {
                controlador.continuarSiguienteMano();
            } else {
                imprimir("[AVISO] Presiona [N] o Enter para continuar a la siguiente mano.");
            }
            return;
        }

        // 4. Fin de Partida -> Volver al inicio / nueva partida
        if (estadoActual == EstadoConsola.FIN_PARTIDA) {
            if (cmd.equalsIgnoreCase("V") || cmd.equalsIgnoreCase("N")) {
                controlador.volverALobbyFinPartida();
            } else {
                imprimir("[AVISO] Presiona [V] para volver al inicio o [R] para ver el Top 5.");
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
                imprimir("[AVISO] Cantidad de fichas inválida.");
                mostrarOpcionesDisponibles();
                return;
            }
            if (fichas <= 0 || fichas > MAX_FICHAS_INICIALES) {
                imprimir("[AVISO] Las fichas iniciales deben estar entre 1 y " + MAX_FICHAS_INICIALES + ".");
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
            imprimir("[AVISO] Formato correcto: C <S/N> <ante> (ej: C S 10)");
            return;
        }
        try {
            boolean conLey = partes[1].equalsIgnoreCase("S");
            int ante = Integer.parseInt(partes[2]);
            controlador.configurarPartida(conLey, ante);
        } catch (NumberFormatException e) {
            imprimir("[AVISO] El valor del Ante debe ser un número entero.");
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
                imprimir("[AVISO] Ingresa un monto numérico válido (ej: A 50).");
            }
        } else {
            imprimir("[AVISO] Comando de apuesta no reconocido.");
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
                        imprimir("[AVISO] Las posiciones de cartas van de 1 a 5.");
                        return;
                    }
                    indices.add(pos - 1);
                }
                controlador.descartar(indices);
            } catch (NumberFormatException e) {
                imprimir("[AVISO] Indica posiciones numéricas de 1 a 5 (ej: D 1 3 5).");
            }
        } else {
            imprimir("[AVISO] Usa [D 1 3] para descartar o [S] para plantarte servido.");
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

        StringBuilder sb = new StringBuilder();
        sb.append("\n--- SALA DE ESPERA (").append(jugadores.size()).append("/7 jugadores) ---\n");
        for (IJugador j : jugadores) {
            sb.append("- ").append(j.getNombre()).append(" ($").append(j.getFichas()).append(")\n");
        }
        imprimir(sb.toString().stripTrailing());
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

            StringBuilder sb = new StringBuilder();
            sb.append("\n==================================================\n");
            sb.append("FASE: ").append(formatearFase(fase))
                    .append(" | BOTE TOTAL: $").append(partida.getBoteTotal())
                    .append(" | Apuesta ronda: $").append(partida.getApuestaActual()).append("\n");

            List<Integer> pozos = partida.getMontosPozos();
            if (pozos.size() > 1) {
                sb.append("POZOS DIVIDIDOS: ");
                for (int i = 0; i < pozos.size(); i++) {
                    if (i > 0) sb.append(" | ");
                    sb.append(i == 0 ? "Principal: $" : "Secundario " + i + ": $").append(pozos.get(i));
                }
                sb.append("\n");
            }

            sb.append("INFO: ").append(partida.getUltimaAccion()).append("\n");
            sb.append("--------------------------------------------------\n");

            for (IJugador j : partida.getJugadores()) {
                String marcaTurno = (partida.getJugadorTurno() != null
                        && partida.getJugadorTurno().getId().equals(j.getId()))
                        ? " <-- TURNO" : "";
                sb.append(" * ").append(j.getNombre()).append(" | $").append(j.getFichas())
                        .append(" | Apuesta: $").append(j.getApuestaEnRonda())
                        .append(" | [").append(j.getEstado()).append("]").append(marcaTurno).append("\n");
            }

            imprimir(sb.toString().stripTrailing());

            if (miJugador != null && !miJugador.getMano().isEmpty()) {
                TipoJugada jugada = (miJugador.getMano().size() == 5)
                        ? partida.getJugadaActual(miJugador.getId()) : null;
                mostrarCartasPropias(miJugador.getMano(), jugada);
            }

            if (fase != FaseMano.FIN_MANO && fase != FaseMano.FIN_PARTIDA) {
                mostrarOpcionesDisponibles();
            }
        } catch (RemoteException e) {
            imprimir("[ERROR RED] " + e.getMessage());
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
        imprimir(sb.toString());
    }

    private void mostrarOpcionesDisponibles() {
        StringBuilder sb = new StringBuilder("--------------------------------------------------\n");
        if (controlador == null || controlador.getIdMiJugador() == null) {
            sb.append("OPCIONES: Escribe <NOMBRE> [fichas] para unirte (máx 99999, defecto $1000) (ej: facu 2000) | [R]anking");
            imprimir(sb.toString());
            return;
        }

        if (estadoActual == EstadoConsola.EN_SALA_ESPERA) {
            sb.append("OPCIONES: [I]niciar partida | [C S/N <ante>] Configurar (ej: c n 10) | [S]alir de la sala | [R]anking");
            imprimir(sb.toString());
            return;
        }

        if (estadoActual == EstadoConsola.FIN_MANO) {
            sb.append("OPCIONES: [N] o Enter para Siguiente Mano");
            imprimir(sb.toString());
            return;
        }

        if (estadoActual == EstadoConsola.FIN_PARTIDA) {
            sb.append("PARTIDA FINALIZADA | [V]olver al inicio (Nueva partida) | [R]anking");
            imprimir(sb.toString());
            return;
        }

        if (!controlador.esMiTurno()) {
            sb.append("Esperando jugada del jugador en turno...");
            imprimir(sb.toString());
            return;
        }

        if (estadoActual == EstadoConsola.EN_DESCARTE) {
            sb.append("TU TURNO (DESCARTE): [D 1 3 ...] Elegir posiciones a cambiar | [S] Plantarse servido");
            imprimir(sb.toString());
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
                    sb.append("TU TURNO (Sin Par de Jotas+ para abrir): [P]asar | [F]old (Retirarse)");
                } else if (faltante > 0 && misFichas < faltante) {
                    sb.append("TU TURNO (Fichas insuficientes para igualar $").append(faltante)
                            .append("): [ALL] All-In ($").append(misFichas).append(") | [F]old (Retirarse)");
                } else if (faltante > 0) {
                    sb.append("TU TURNO: [I]gualar ($").append(faltante)
                            .append(") | [A <monto>] Subir | [ALL] All-In | [F]old");
                } else {
                    sb.append("TU TURNO: [P]asar | [A <monto>] Apostar | [ALL] All-In | [F]old (Retirarse)");
                }
            } catch (RemoteException e) {
                sb.append("TU TURNO: [P]asar | [I]gualar | [A <monto>] | [ALL] | [F]old");
            }
            imprimir(sb.toString());
        }
    }

    @Override
    public void mostrarShowdown(List<ResultadoShowdown> resultados) {
        StringBuilder sb = new StringBuilder("\n================ RESULTADO DE LA MANO ================\n");
        for (ResultadoShowdown r : resultados) {
            String jugada = (r.getJugadaFormada() != null) ? r.getJugadaFormada().name() : "GANADOR POR ABANDONO";
            StringBuilder cartasStr = new StringBuilder();
            for (ICarta c : r.getCartasMostradas()) {
                cartasStr.append(formatearCartaCorta(c)).append(" ");
            }
            sb.append(" * ").append(r.getNombreJugador()).append(" -> ").append(jugada)
                    .append(cartasStr.length() > 0 ? " [" + cartasStr.toString().trim() + "]" : "")
                    .append(r.getFichasGanadas() > 0 ? " | GANÓ +$" + r.getFichasGanadas() : "")
                    .append("\n");
        }
        sb.append("======================================================");
        imprimir(sb.toString());
        if (estadoActual == EstadoConsola.FIN_MANO) {
            mostrarOpcionesDisponibles();
        }
    }

    @Override
    public void mostrarMensaje(String mensaje) {
        imprimir("\n[AVISO] " + mensaje);
    }

    @Override
    public void mostrarRanking(List<String> top5) {
        StringBuilder sb = new StringBuilder("\n--- TOP 5 HISTÓRICO ---\n");
        if (top5.isEmpty()) {
            sb.append("Sin registros todavía.\n");
        } else {
            for (String linea : top5) {
                sb.append(" ").append(linea).append("\n");
            }
        }
        sb.append("-----------------------");
        imprimir(sb.toString());
    }

    @Override
    public void mostrarFinPartida(IJugador ganador) {
        estadoActual = EstadoConsola.FIN_PARTIDA;
        StringBuilder sb = new StringBuilder("\n**************************************************\n");
        sb.append(" ¡CAMPEÓN DE LA MESA: ")
                .append(ganador != null ? ganador.getNombre() + " ($" + ganador.getFichas() + ")" : "")
                .append("!\n");
        sb.append("**************************************************");
        imprimir(sb.toString());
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
