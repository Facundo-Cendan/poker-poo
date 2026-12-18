package vista;

import controlador.Controlador;
import enums.EstadoJugador;
import enums.FaseMano;
import enums.Palo;
import enums.TipoJugada;
import enums.Valor;
import java.io.InputStream;
import java.rmi.RemoteException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Rectangle;
import modelo.ICarta;
import modelo.IJugador;
import modelo.IPartida;
import modelo.ResultadoShowdown;

public class VistaGrafica implements IVista {
    private static final double ANCHO_BASE = 1672.0;
    private static final double ALTO_BASE = 941.0;

    // Tamaño unificado para TODAS las cartas de la mesa (propias y de rivales)
    private static final double ANCHO_CARTA = 74.0;
    private static final double ALTO_CARTA = 103.0;
    private static final double REDONDEZ_CARTA = 14.0;

    // Coordenadas de los 6 sectores de rivales alrededor de la mesa:
    // [0] Abajo-Izquierda, [1] Medio-Izquierda, [2] Arriba-Izquierda,
    // [3] Arriba-Derecha, [4] Medio-Derecha, [5] Abajo-Derecha
    private static final double[][] POS_CARTAS_RIVAL = {
            {300, 650},  // 0: Jugador 2 (Abajo-Izquierda)
            {195, 425},  // 1: Jugador 3 (Medio-Izquierda, centrado entre líneas)
            {485, 210},  // 2: Jugador 4 (Arriba-Izquierda, centrado en el paño superior)
            {907, 210},  // 3: Jugador 5 (Arriba-Derecha, centrado en el paño superior)
            {1197, 425}, // 4: Jugador 6 (Medio-Derecha, centrado entre líneas)
            {1107, 650}  // 5: Jugador 7 (Abajo-Derecha)
    };

    private static final double[][] POS_FICHAS_RIVAL = {
            {445, 585}, // 0: Abajo-Izquierda
            {485, 435}, // 1: Medio-Izquierda
            {520, 330}, // 2: Arriba-Izquierda
            {1090, 330}, // 3: Arriba-Derecha
            {1120, 435}, // 4: Medio-Derecha
            {1165, 585}  // 5: Abajo-Derecha
    };

    private static final double[][] POS_BADGE_RIVAL = {
            {210, 815}, // 0: Borde madera Abajo-Izquierda
            {28, 415},  // 1: Borde madera Medio-Izquierda
            {360, 96},  // 2: Borde madera Arriba-Izquierda
            {1152, 96}, // 3: Borde madera Arriba-Derecha
            {1484, 415}, // 4: Borde madera Medio-Derecha
            {1302, 815}  // 5: Borde madera Abajo-Derecha
    };

    // Coordenadas del jugador local (sector Abajo-Centro)
    private static final double[] POS_BADGE_LOCAL = {756, 862};
    private static final double[] POS_FICHAS_LOCAL = {805, 595};

    private Controlador controlador;
    private final List<Integer> indicesDescarte = new ArrayList<>();
    private IPartida ultimaPartida;
    private IJugador ultimoMiJugador;
    private List<ResultadoShowdown> resultadosActuales = new ArrayList<>();

    private final Map<String, Image> cacheImagenesCartas = new HashMap<>();
    private final Map<String, Image> cacheImagenesFichas = new HashMap<>();
    private Image imagenDorso;

    private final GestorSonido gestorSonido = new GestorSonido();
    private int cantidadAllInPrevios = 0;
    private int ultimoBoteRegistrado = 0;
    private FaseMano ultimaFaseRegistrada = null;

    @FXML private StackPane rootContainer;
    @FXML private Group grupoEscalado;
    @FXML private Pane lienzoPrincipal;
    @FXML private ImageView imgMesa;
    @FXML private Pane capaSectores;

    @FXML private StackPane panelLobby;
    @FXML private VBox boxIngreso;
    @FXML private VBox boxSalaEspera;
    @FXML private VBox listaJugadoresSala;
    @FXML private TextField txtNombre;
    @FXML private TextField txtFichasIniciales;
    @FXML private CheckBox chkLeyApertura;
    @FXML private TextField txtApuestaBase;
    @FXML private Label lblMensajeLobby;

    @FXML private Label lblFase;
    @FXML private Label lblBote;
    @FXML private HBox boxBoteUnico;
    @FXML private VBox contenedorPozosIzquierda;
    @FXML private VBox contenedorPozosDerecha;
    @FXML private Label lblApuestaRonda;
    @FXML private Label lblLeyEstado;
    @FXML private Label lblUltimaAccion;
    @FXML private HBox contenedorFichasPozo;
    @FXML private Button btnSiguienteMano;
    @FXML private Button btnVolverLobby;

    @FXML private Label lblTurno;
    @FXML private Label lblJugadaPropia;
    @FXML private HBox contenedorCartasPropias;

    @FXML private HBox panelControlesApuesta;
    @FXML private HBox panelControlesDescarte;
    @FXML private Button btnPasar;
    @FXML private Button btnIgualar;
    @FXML private Button btnApostarSubir;
    @FXML private Button btnAllIn;
    @FXML private Button btnRetirarse;
    @FXML private TextField txtMontoSubida;
    @FXML private Button btnConfirmarDescarte;

    @FXML
    public void initialize() {
        rootContainer.widthProperty().addListener((obs, oldV, newV) -> ajustarEscala());
        rootContainer.heightProperty().addListener((obs, oldV, newV) -> ajustarEscala());

        cargarImagenMesa();
        cargarImagenesCartas();
        cargarImagenesFichas();
        gestorSonido.iniciarMusica();
    }

    private void cargarImagenMesa() {
        InputStream stream = getClass().getResourceAsStream("/imagenes/mesa.png");
        if (stream == null) {
            stream = getClass().getResourceAsStream("/imagenes/mesa.jpg");
        }
        if (stream != null) {
            Image img = new Image(stream);
            if (!img.isError()) {
                imgMesa.setImage(img);
            } else {
                System.err.println("ERROR: La imagen de la mesa tiene un formato no soportado (ej. WebP).");
            }
        } else {
            System.err.println("ERROR: No se encontró /imagenes/mesa.png ni mesa.jpg");
        }
    }

    private void cargarImagenesCartas() {
        double anchoCarga = ANCHO_CARTA * 2;
        double altoCarga = ALTO_CARTA * 2;

        for (Palo p : Palo.values()) {
            for (Valor v : Valor.values()) {
                String clave = p.name() + "_" + v.name();
                InputStream is = getClass().getResourceAsStream("/imagenes/cartas/" + clave + ".png");
                if (is != null) {
                    Image img = new Image(is, anchoCarga, altoCarga, false, true);
                    if (!img.isError()) {
                        cacheImagenesCartas.put(clave, img);
                    }
                }
            }
        }
        InputStream isDorso = getClass().getResourceAsStream("/imagenes/cartas/dorso.png");
        if (isDorso != null) {
            Image img = new Image(isDorso, anchoCarga, altoCarga, false, true);
            if (!img.isError()) {
                imagenDorso = img;
            }
        }
    }

    private void cargarImagenesFichas() {
        double tamanoCarga = 72.0; // Doble del tamaño máximo en mesa (36 px)
        String[] nombres = {
                "ficha_azul", "ficha_roja", "ficha_verde",
                "ficha_violeta", "ficha_amarilla", "ficha_allin"
        };
        for (String nombre : nombres) {
            InputStream is = getClass().getResourceAsStream("/imagenes/fichas/" + nombre + ".png");
            if (is != null) {
                Image img = new Image(is, tamanoCarga, tamanoCarga, false, true);
                if (!img.isError()) {
                    cacheImagenesFichas.put(nombre, img);
                }
            }
        }
    }

    private void ajustarEscala() {
        double anchoVentana = rootContainer.getWidth();
        double altoVentana = rootContainer.getHeight();
        if (anchoVentana <= 0 || altoVentana <= 0) return;

        double escala = Math.min(anchoVentana / ANCHO_BASE, altoVentana / ALTO_BASE);
        grupoEscalado.setScaleX(escala);
        grupoEscalado.setScaleY(escala);
    }

    @Override
    public void setControlador(Controlador controlador) {
        this.controlador = controlador;
    }

    @Override
    public void iniciar() {
    }

    @FXML
    public void onBotonUnirseClick() {
        String nombre = txtNombre.getText().trim();
        if (nombre.isEmpty()) {
            lblMensajeLobby.setText("Ingresa un nombre para sentarte.");
            return;
        }
        try {
            int fichas = Integer.parseInt(txtFichasIniciales.getText().trim());
            if (fichas <= 0 || fichas > 99999) {
                lblMensajeLobby.setText("Las fichas iniciales deben estar entre 1 y 99999.");
                return;
            }
            controlador.unirse(nombre, fichas);
        } catch (NumberFormatException e) {
            lblMensajeLobby.setText("Las fichas iniciales deben ser un número válido.");
        }
    }

    @FXML
    public void onBotonSalirSalaClick() {
        controlador.salirSala();
    }

    @FXML
    public void onBotonVolverLobbyClick() {
        resultadosActuales.clear();
        controlador.volverALobbyFinPartida();
    }

    @FXML
    public void onBotonIniciarClick() {
        try {
            int ante = Integer.parseInt(txtApuestaBase.getText().trim());
            if (controlador.configurarPartida(chkLeyApertura.isSelected(), ante)) {
                controlador.iniciarPartida();
            }
        } catch (NumberFormatException e) {
            lblMensajeLobby.setText("El Ante debe ser un número entero válido.");
        }
    }

    @FXML public void onBotonPasarClick() { controlador.pasar(); }
    @FXML public void onBotonIgualarClick() { controlador.igualar(); }
    @FXML public void onBotonRetirarseClick() { controlador.retirarse(); }
    @FXML public void onBotonAllInClick() { controlador.irAllIn(); }

    @FXML
    public void onBotonApostarSubirClick() {
        try {
            int monto = Integer.parseInt(txtMontoSubida.getText().trim());
            controlador.apostarOSubir(monto);
        } catch (NumberFormatException e) {
            mostrarMensaje("Monto numérico inválido.");
        }
    }

    @FXML
    public void onBotonConfirmarDescarteClick() {
        if (!indicesDescarte.isEmpty()) {
            gestorSonido.reproducirDescarte();
        }
        controlador.descartar(new ArrayList<>(indicesDescarte));
        indicesDescarte.clear();
    }

    @FXML
    public void onBotonSiguienteManoClick() {
        resultadosActuales.clear();
        controlador.continuarSiguienteMano();
    }

    @FXML
    public void onBotonRankingClick() {
        mostrarRanking(controlador.obtenerTop5());
    }

    @Override
    public void mostrarSalaEspera(List<IJugador> jugadores) {
        Platform.runLater(() -> {
            ultimaFaseRegistrada = FaseMano.ESPERANDO_JUGADORES;
            ultimoBoteRegistrado = 0;
            cantidadAllInPrevios = 0;

            lblMensajeLobby.setText("");
            panelLobby.setVisible(true);
            panelLobby.setManaged(true);

            boolean yaUnido = (controlador != null && controlador.getIdMiJugador() != null);
            boxIngreso.setVisible(!yaUnido);
            boxIngreso.setManaged(!yaUnido);
            boxSalaEspera.setVisible(yaUnido);
            boxSalaEspera.setManaged(yaUnido);

            listaJugadoresSala.getChildren().clear();
            for (IJugador j : jugadores) {
                Label lbl = new Label("• " + j.getNombre() + " — $" + j.getFichas());
                lbl.setStyle("-fx-text-fill: white; -fx-font-size: 16px;");
                listaJugadoresSala.getChildren().add(lbl);
            }
        });
    }

    @Override
    public void mostrarMesa(IPartida partida, IJugador miJugador) {
        Platform.runLater(() -> {
            lblMensajeLobby.setText("");
            this.ultimaPartida = partida;
            this.ultimoMiJugador = miJugador;

            try {
                FaseMano fase = partida.getFaseActual();
                int boteActual = partida.getBoteTotal();
                long allInActuales = partida.getJugadores().stream()
                        .filter(j -> j.getEstado() == EstadoJugador.ALL_IN)
                        .count();

                // 1. Nueva mano / siguiente ronda -> sonido de baraja
                if (fase == FaseMano.APUESTAS_PRE_DESCARTE
                        && ultimaFaseRegistrada != FaseMano.APUESTAS_PRE_DESCARTE) {
                    cantidadAllInPrevios = (int) allInActuales;
                    ultimoBoteRegistrado = boteActual;
                    gestorSonido.reproducirBaraja();
                } else if (boteActual > ultimoBoteRegistrado) {
                    // 2. Aumentó el bote -> All-In o apuesta normal de fichas
                    if (allInActuales > cantidadAllInPrevios) {
                        gestorSonido.reproducirAllIn();
                        cantidadAllInPrevios = (int) allInActuales;
                    } else {
                        gestorSonido.reproducirFichas();
                    }
                    ultimoBoteRegistrado = boteActual;
                } else {
                    ultimoBoteRegistrado = boteActual;
                    cantidadAllInPrevios = (int) allInActuales;
                }
                ultimaFaseRegistrada = fase;

                if (fase != FaseMano.FIN_MANO && fase != FaseMano.FIN_PARTIDA && fase != FaseMano.SHOWDOWN) {
                    this.resultadosActuales.clear();
                }
            } catch (RemoteException ignored) {
            }

            panelLobby.setVisible(false);
            panelLobby.setManaged(false);

            dibujarBarraSuperiorYCentro();
            dibujarSectoresJugadores();
            dibujarPanelPropio();
        });
    }

    private void dibujarBarraSuperiorYCentro() {
        try {
            FaseMano fase = ultimaPartida.getFaseActual();
            lblFase.setText(formatearFase(fase));
            lblApuestaRonda.setText("Apuesta ronda: $" + ultimaPartida.getApuestaActual());
            lblUltimaAccion.setStyle("-fx-text-fill: #ffeaa7; -fx-font-size: 14px;");
            lblUltimaAccion.setText(ultimaPartida.getUltimaAccion());

            if (ultimaPartida.isConLeyApertura()) {
                lblLeyEstado.setText(ultimaPartida.isMesaAbierta() ? "Mesa Abierta" : "Abre con J-J+");
            } else {
                lblLeyEstado.setText("Sin Ley Apertura");
            }

            int bote = ultimaPartida.getBoteTotal();
            List<Integer> pozos = ultimaPartida.getMontosPozos();

            contenedorPozosIzquierda.getChildren().clear();
            contenedorPozosDerecha.getChildren().clear();
            contenedorFichasPozo.getChildren().clear();

            if (pozos.size() > 1) {
                boxBoteUnico.setVisible(false);
                boxBoteUnico.setManaged(false);

                for (int i = 0; i < pozos.size(); i++) {
                    String etiqueta = (i == 0 ? "Principal: $" : "Sec. " + i + ": $") + pozos.get(i);
                    HBox badgePozo = crearBadgePozoLateral(etiqueta, pozos.get(i));
                    if (i % 2 == 0) {
                        contenedorPozosIzquierda.getChildren().add(badgePozo);
                    } else {
                        contenedorPozosDerecha.getChildren().add(badgePozo);
                    }
                }
            } else {
                boxBoteUnico.setVisible(true);
                boxBoteUnico.setManaged(true);
                lblBote.setText("BOTE: $" + bote);
                if (bote > 0) {
                    contenedorFichasPozo.getChildren().add(crearPilaFichas(bote, true, false));
                }
            }

            boolean esFinMano = (fase == FaseMano.FIN_MANO);
            btnSiguienteMano.setVisible(esFinMano);
            btnSiguienteMano.setManaged(esFinMano);

            boolean esFinPartida = (fase == FaseMano.FIN_PARTIDA);
            btnVolverLobby.setVisible(esFinPartida);
            btnVolverLobby.setManaged(esFinPartida);
        } catch (RemoteException e) {
            mostrarMensaje("Error de red: " + e.getMessage());
        }
    }

    private HBox crearBadgePozoLateral(String texto, int monto) {
        HBox box = new HBox(6);
        box.setAlignment(Pos.CENTER);
        box.setStyle("-fx-background-color: rgba(0, 0, 0, 0.80); -fx-padding: 3 10; "
                + "-fx-background-radius: 12; -fx-border-color: #f1c40f; -fx-border-width: 1.5; -fx-border-radius: 12;");

        Label lbl = new Label(texto);
        lbl.setStyle("-fx-text-fill: #2ecc71; -fx-font-size: 12px; -fx-font-weight: bold;");
        box.getChildren().addAll(crearPilaFichas(monto, true, false), lbl);
        return box;
    }

    private void dibujarSectoresJugadores() {
        capaSectores.getChildren().clear();
        try {
            List<IJugador> todos = ultimaPartida.getJugadores();
            if (todos.isEmpty()) return;

            Map<String, ResultadoShowdown> mapaShowdown = new HashMap<>();
            for (ResultadoShowdown r : resultadosActuales) {
                mapaShowdown.put(r.getNombreJugador(), r);
            }

            IJugador turnoActual = ultimaPartida.getJugadorTurno();
            FaseMano fase = ultimaPartida.getFaseActual();
            boolean mostrarCartasEnMesa = !mapaShowdown.isEmpty()
                    || fase == FaseMano.FIN_MANO || fase == FaseMano.FIN_PARTIDA;

            // 1. Dibujar recuadro y fichas del jugador local en el sector Abajo-Centro
            if (ultimoMiJugador != null) {
                IJugador localActualizado = todos.stream()
                        .filter(j -> j.getId().equals(ultimoMiJugador.getId()))
                        .findFirst()
                        .orElse(ultimoMiJugador);
                this.ultimoMiJugador = localActualizado;

                boolean esTurnoLocal = (turnoActual != null && turnoActual.getId().equals(localActualizado.getId()) && !mostrarCartasEnMesa);
                VBox badgeLocal = crearRecuadroJugador(localActualizado, esTurnoLocal, mapaShowdown.get(localActualizado.getNombre()));
                badgeLocal.setLayoutX(POS_BADGE_LOCAL[0]);
                badgeLocal.setLayoutY(POS_BADGE_LOCAL[1]);
                capaSectores.getChildren().add(badgeLocal);

                if (localActualizado.getApuestaEnRonda() > 0) {
                    boolean esAllInLocal = (localActualizado.getEstado() == EstadoJugador.ALL_IN);
                    Node fichasLocal = crearPilaFichas(localActualizado.getApuestaEnRonda(), false, esAllInLocal);
                    fichasLocal.setLayoutX(POS_FICHAS_LOCAL[0]);
                    fichasLocal.setLayoutY(POS_FICHAS_LOCAL[1]);
                    capaSectores.getChildren().add(fichasLocal);
                }
            }

            // 2. Ordenar los rivales manteniendo el orden de turno relativo al jugador local
            int indiceLocal = 0;
            if (ultimoMiJugador != null) {
                for (int i = 0; i < todos.size(); i++) {
                    if (todos.get(i).getId().equals(ultimoMiJugador.getId())) {
                        indiceLocal = i;
                        break;
                    }
                }
            }

            List<IJugador> rivales = new ArrayList<>();
            for (int i = 1; i < todos.size(); i++) {
                rivales.add(todos.get((indiceLocal + i) % todos.size()));
            }

            // Distribuir hasta 6 rivales en los 6 sectores disponibles alrededor de la mesa
            int cantRivales = Math.min(rivales.size(), 6);
            for (int asiento = 0; asiento < cantRivales; asiento++) {
                IJugador rival = rivales.get(asiento);
                boolean esTurno = (turnoActual != null && turnoActual.getId().equals(rival.getId()) && !mostrarCartasEnMesa);

                VBox badge = crearRecuadroJugador(rival, esTurno, mapaShowdown.get(rival.getNombre()));
                badge.setLayoutX(POS_BADGE_RIVAL[asiento][0]);
                badge.setLayoutY(POS_BADGE_RIVAL[asiento][1]);
                capaSectores.getChildren().add(badge);

                if (rival.getApuestaEnRonda() > 0) {
                    boolean esAllInRival = (rival.getEstado() == EstadoJugador.ALL_IN);
                    Node fichasRonda = crearPilaFichas(rival.getApuestaEnRonda(), false, esAllInRival);
                    fichasRonda.setLayoutX(POS_FICHAS_RIVAL[asiento][0]);
                    fichasRonda.setLayoutY(POS_FICHAS_RIVAL[asiento][1]);
                    capaSectores.getChildren().add(fichasRonda);
                }

                ResultadoShowdown resShowdown = mapaShowdown.get(rival.getNombre());
                if (mostrarCartasEnMesa && resShowdown != null && !resShowdown.getCartasMostradas().isEmpty()) {
                    HBox cartasAbiertas = crearAbanicoCartasSector(resShowdown.getCartasMostradas(), true);
                    cartasAbiertas.setLayoutX(POS_CARTAS_RIVAL[asiento][0]);
                    cartasAbiertas.setLayoutY(POS_CARTAS_RIVAL[asiento][1]);
                    capaSectores.getChildren().add(cartasAbiertas);
                } else if (rival.getEstado() == EstadoJugador.ACTIVO || rival.getEstado() == EstadoJugador.ALL_IN) {
                    HBox cartasTapadas = crearAbanicoCartasSector(rival.getMano(), false);
                    cartasTapadas.setLayoutX(POS_CARTAS_RIVAL[asiento][0]);
                    cartasTapadas.setLayoutY(POS_CARTAS_RIVAL[asiento][1]);
                    capaSectores.getChildren().add(cartasTapadas);
                }
            }
        } catch (RemoteException e) {
            mostrarMensaje("Error al dibujar sectores.");
        }
    }

    private VBox crearRecuadroJugador(IJugador jugador, boolean esTurno, ResultadoShowdown resultado) {
        VBox box = new VBox(2);
        box.setAlignment(Pos.CENTER);
        box.setPrefWidth(160);

        boolean retirado = (jugador.getEstado() == EstadoJugador.RETIRADO || jugador.getEstado() == EstadoJugador.ELIMINADO);
        boolean ganoRonda = (resultado != null && resultado.getFichasGanadas() > 0);
        String borde = ganoRonda ? "#f1c40f" : (esTurno ? "#f1c40f" : (retirado ? "#555555" : "#2ecc71"));
        String fondo = esTurno ? "rgba(35, 55, 25, 0.94)" : "rgba(12, 16, 15, 0.90)";

        box.setStyle("-fx-background-color: " + fondo + "; -fx-border-color: " + borde + ";"
                + "-fx-border-width: 2; -fx-background-radius: 10; -fx-border-radius: 10; -fx-padding: 4 10;");

        Label lblNombre = new Label(jugador.getNombre());
        lblNombre.setStyle("-fx-text-fill: " + (retirado ? "#95a5a6" : "#f1c40f") + "; -fx-font-weight: bold; -fx-font-size: 13px;");

        HBox filaNombre = new HBox(5);
        filaNombre.setAlignment(Pos.CENTER);
        filaNombre.getChildren().add(lblNombre);

        if (ganoRonda) {
            Polygon corona = new Polygon(
                    0.0, 12.0,
                    0.0, 2.0,
                    4.5, 7.0,
                    9.0, 0.0,
                    13.5, 7.0,
                    18.0, 2.0,
                    18.0, 12.0
            );
            corona.setFill(Color.web("#f1c40f"));
            corona.setStroke(Color.web("#b7950b"));
            corona.setStrokeWidth(1.0);
            filaNombre.getChildren().add(corona);
        }

        Label lblFichas = new Label("$" + jugador.getFichas());
        lblFichas.setStyle("-fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 14px;");

        String textoSub;
        String colorSub;
        if (resultado != null) {
            String jugada = (resultado.getJugadaFormada() != null) ? resultado.getJugadaFormada().name() : "GANADOR";
            textoSub = resultado.getFichasGanadas() > 0
                    ? jugada + " (+$" + resultado.getFichasGanadas() + ")"
                    : jugada;
            colorSub = resultado.getFichasGanadas() > 0 ? "#2ecc71" : "#bdc3c7";
        } else if (retirado) {
            textoSub = jugador.getEstado().name();
            colorSub = "#e74c3c";
        } else if (jugador.getUltimaAccion() != null && !jugador.getUltimaAccion().isEmpty()) {
            textoSub = jugador.getUltimaAccion();
            colorSub = "#74b9ff";
        } else {
            textoSub = jugador.getEstado().name();
            colorSub = "#a3e4d7";
        }

        Label lblEstado = new Label(textoSub);
        lblEstado.setStyle("-fx-text-fill: " + colorSub + "; -fx-font-size: 11px; -fx-font-weight: bold;");

        box.getChildren().addAll(filaNombre, lblFichas, lblEstado);
        return box;
    }

    private HBox crearAbanicoCartasSector(List<ICarta> cartas, boolean bocaArriba) {
        HBox fila = new HBox(-20);
        fila.setAlignment(Pos.CENTER);
        for (ICarta c : cartas) {
            fila.getChildren().add(bocaArriba ? crearNaipeVisual(c, false) : crearDorsoVisual());
        }
        return fila;
    }

    private Node crearNaipeVisual(ICarta carta, boolean seleccionada) {
        String clave = carta.getPalo().name() + "_" + carta.getValor().name();
        Image img = cacheImagenesCartas.get(clave);

        StackPane contenedor = new StackPane();
        contenedor.setPrefSize(ANCHO_CARTA, ALTO_CARTA);
        contenedor.setMaxSize(ANCHO_CARTA, ALTO_CARTA);

        if (img != null) {
            ImageView iv = new ImageView(img);
            iv.setFitWidth(ANCHO_CARTA);
            iv.setFitHeight(ALTO_CARTA);
            iv.setPreserveRatio(false);
            iv.setSmooth(true);

            Rectangle clip = new Rectangle(ANCHO_CARTA, ALTO_CARTA);
            clip.setArcWidth(REDONDEZ_CARTA);
            clip.setArcHeight(REDONDEZ_CARTA);
            iv.setClip(clip);

            contenedor.getChildren().add(iv);
            if (seleccionada) {
                contenedor.setStyle("-fx-border-color: #e67e22; -fx-border-width: 3; -fx-border-radius: 8; -fx-translate-y: -12;");
            }
            return contenedor;
        }

        VBox fallback = new VBox(4);
        fallback.setAlignment(Pos.CENTER);
        fallback.setPrefSize(ANCHO_CARTA, ALTO_CARTA);
        boolean esRoja = (carta.getPalo() == Palo.CORAZONES || carta.getPalo() == Palo.DIAMANTES);
        String colorTexto = esRoja ? "#c0392b" : "#1e272e";
        String borde = seleccionada ? "#e67e22" : "#bdc3c7";
        String translate = seleccionada ? "-fx-translate-y: -12;" : "";

        fallback.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-border-radius: 8;"
                + "-fx-border-color: " + borde + "; -fx-border-width: " + (seleccionada ? "3;" : "1.5;") + translate);

        Label lblValor = new Label(formatearValor(carta.getValor()));
        lblValor.setStyle("-fx-text-fill: " + colorTexto + "; -fx-font-size: 18px; -fx-font-weight: bold;");
        Label lblPalo = new Label(formatearPalo(carta.getPalo()));
        lblPalo.setStyle("-fx-text-fill: " + colorTexto + "; -fx-font-size: 24px;");

        fallback.getChildren().addAll(lblValor, lblPalo);
        return fallback;
    }

    private Node crearDorsoVisual() {
        StackPane contenedor = new StackPane();
        contenedor.setPrefSize(ANCHO_CARTA, ALTO_CARTA);
        contenedor.setMaxSize(ANCHO_CARTA, ALTO_CARTA);

        if (imagenDorso != null) {
            ImageView iv = new ImageView(imagenDorso);
            iv.setFitWidth(ANCHO_CARTA);
            iv.setFitHeight(ALTO_CARTA);
            iv.setPreserveRatio(false);
            iv.setSmooth(true);

            Rectangle clip = new Rectangle(ANCHO_CARTA, ALTO_CARTA);
            clip.setArcWidth(REDONDEZ_CARTA);
            clip.setArcHeight(REDONDEZ_CARTA);
            iv.setClip(clip);

            contenedor.getChildren().add(iv);
            return contenedor;
        }

        contenedor.setStyle("-fx-background-color: #8e1b1b; -fx-background-radius: 8; -fx-border-radius: 8;"
                + "-fx-border-color: white; -fx-border-width: 1.5;");
        return contenedor;
    }

    private HBox crearPilaFichas(int monto, boolean esPozoCentral, boolean esAllIn) {
        HBox contenedor = new HBox(6);
        contenedor.setAlignment(Pos.CENTER);

        double diametro = esPozoCentral ? 36.0 : 34.0;
        String claveFicha;
        Color colorFallback;

        if (esAllIn && !esPozoCentral) {
            claveFicha = "ficha_allin";
            colorFallback = Color.web("#111111");
        } else if (monto >= 1000) {
            claveFicha = "ficha_amarilla";
            colorFallback = Color.web("#f1c40f");
        } else if (monto >= 500) {
            claveFicha = "ficha_violeta";
            colorFallback = Color.web("#8e44ad");
        } else if (monto >= 100) {
            claveFicha = "ficha_verde";
            colorFallback = Color.web("#27ae60");
        } else if (monto >= 30) {
            claveFicha = "ficha_roja";
            colorFallback = Color.web("#c0392b");
        } else {
            claveFicha = "ficha_azul";
            colorFallback = Color.web("#2980b9");
        }

        StackPane ficha = new StackPane();
        Image img = cacheImagenesFichas.get(claveFicha);
        if (img != null) {
            ImageView iv = new ImageView(img);
            iv.setFitWidth(diametro);
            iv.setFitHeight(diametro);
            iv.setPreserveRatio(false);
            iv.setSmooth(true);

            double radio = diametro / 2.0;
            Circle recorteCircular = new Circle(radio, radio, radio - 0.5);
            iv.setClip(recorteCircular);

            ficha.getChildren().add(iv);
        } else {
            Circle circulo = new Circle(diametro / 2.0);
            circulo.setFill(colorFallback);
            circulo.setStroke(Color.WHITE);
            circulo.setStrokeWidth(2);
            ficha.getChildren().add(circulo);
        }

        if (!esPozoCentral) {
            Label lblMonto = new Label("$" + monto);
            lblMonto.setStyle("-fx-background-color: rgba(0,0,0,0.75); -fx-text-fill: #f1c40f; -fx-font-size: 12px;"
                    + "-fx-font-weight: bold; -fx-padding: 1 6; -fx-background-radius: 8;");
            contenedor.getChildren().addAll(ficha, lblMonto);
        } else {
            contenedor.getChildren().add(ficha);
        }
        return contenedor;
    }

    private void dibujarPanelPropio() {
        try {
            FaseMano fase = ultimaPartida.getFaseActual();
            boolean esMiTurno = controlador.esMiTurno();
            IJugador turno = ultimaPartida.getJugadorTurno();

            if (fase == FaseMano.FIN_MANO || fase == FaseMano.FIN_PARTIDA) {
                lblTurno.setText("Mano finalizada");
            } else if (turno != null) {
                lblTurno.setText(esMiTurno ? "¡ES TU TURNO!" : "Turno de: " + turno.getNombre());
            }

            if (ultimoMiJugador != null && ultimoMiJugador.getMano().size() == 5) {
                TipoJugada jugada = ultimaPartida.getJugadaActual(ultimoMiJugador.getId());
                lblJugadaPropia.setText(jugada != null ? "Tu mano: " + jugada.name() : "");
            } else {
                lblJugadaPropia.setText("");
            }

            boolean enApuestas = (fase == FaseMano.APUESTAS_PRE_DESCARTE || fase == FaseMano.APUESTAS_POST_DESCARTE);
            boolean enDescarte = (fase == FaseMano.DESCARTE);

            panelControlesApuesta.setVisible(enApuestas);
            panelControlesApuesta.setManaged(enApuestas);
            btnPasar.setDisable(!esMiTurno);
            btnIgualar.setDisable(!esMiTurno);
            btnApostarSubir.setDisable(!esMiTurno);
            btnAllIn.setDisable(!esMiTurno);
            btnRetirarse.setDisable(!esMiTurno);

            if (enApuestas && esMiTurno && ultimoMiJugador != null) {
                int faltante = Math.max(0, ultimaPartida.getApuestaActual() - ultimoMiJugador.getApuestaEnRonda());
                int misFichas = ultimoMiJugador.getFichas();
                boolean habilitadoAbrir = (fase != FaseMano.APUESTAS_PRE_DESCARTE)
                        || ultimaPartida.puedeAbrir(ultimoMiJugador.getId());

                btnIgualar.setText(faltante > 0 ? "Igualar ($" + faltante + ")" : "Igualar");
                btnIgualar.setDisable(faltante == 0 || misFichas < faltante);
                btnApostarSubir.setDisable(!habilitadoAbrir || misFichas <= faltante);
                btnAllIn.setDisable(!habilitadoAbrir);
                btnPasar.setDisable(faltante > 0);
            }

            panelControlesDescarte.setVisible(enDescarte);
            panelControlesDescarte.setManaged(enDescarte);
            btnConfirmarDescarte.setDisable(!esMiTurno);

            if (!enDescarte) {
                indicesDescarte.clear();
            }
            actualizarTextoBotonDescarte();
            dibujarCartasInteractivasPropias();
        } catch (RemoteException e) {
            mostrarMensaje("Error al actualizar controles.");
        }
    }

    private void dibujarCartasInteractivasPropias() {
        contenedorCartasPropias.getChildren().clear();
        if (ultimoMiJugador == null) return;

        List<ICarta> mano = ultimoMiJugador.getMano();
        for (int i = 0; i < mano.size(); i++) {
            final int indice = i;
            ICarta carta = mano.get(i);
            boolean seleccionada = indicesDescarte.contains(indice);

            Node naipe = crearNaipeVisual(carta, seleccionada);
            naipe.setStyle(naipe.getStyle() + "-fx-cursor: hand;");
            naipe.setOnMouseClicked(e -> {
                try {
                    if (ultimaPartida.getFaseActual() == FaseMano.DESCARTE && controlador.esMiTurno()) {
                        if (indicesDescarte.contains(indice)) {
                            indicesDescarte.remove(Integer.valueOf(indice));
                        } else {
                            indicesDescarte.add(indice);
                        }
                        actualizarTextoBotonDescarte();
                        dibujarCartasInteractivasPropias();
                    }
                } catch (RemoteException ignored) {
                }
            });
            contenedorCartasPropias.getChildren().add(naipe);
        }
    }

    private void actualizarTextoBotonDescarte() {
        int cant = indicesDescarte.size();
        btnConfirmarDescarte.setText(cant == 0
                ? "Servido (No descartar)"
                : "Descartar " + cant + (cant == 1 ? " carta" : " cartas"));
    }

    private String formatearValor(Valor v) {
        return switch (v) {
            case AS -> "A";
            case REY -> "K";
            case REINA -> "Q";
            case JOTA -> "J";
            default -> String.valueOf(v.getNumero());
        };
    }

    private String formatearPalo(Palo p) {
        return switch (p) {
            case CORAZONES -> "♥";
            case DIAMANTES -> "♦";
            case TREBOLES -> "♣";
            case PICAS -> "♠";
        };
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

    @Override
    public void mostrarShowdown(List<ResultadoShowdown> resultados) {
        Platform.runLater(() -> {
            this.resultadosActuales = new ArrayList<>(resultados);
            dibujarBarraSuperiorYCentro();
            dibujarSectoresJugadores();
            dibujarPanelPropio();
        });
    }

    @Override
    public void mostrarMensaje(String mensaje) {
        Platform.runLater(() -> {
            lblMensajeLobby.setText(mensaje);
            if (!panelLobby.isVisible()) {
                lblUltimaAccion.setStyle("-fx-text-fill: #ff7675; -fx-font-size: 14px; -fx-font-weight: bold;");
                lblUltimaAccion.setText(mensaje);
            }
        });
    }

    @Override
    public void mostrarRanking(List<String> top5) {
        Platform.runLater(() -> {
            String contenido = top5.isEmpty()
                    ? "Todavía no hay victorias registradas en ranking.dat."
                    : String.join("\n", top5);
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Top 5 Histórico");
            alert.setHeaderText("Mejores Jugadores de Póker");
            alert.setContentText(contenido);
            alert.showAndWait();
        });
    }

    @Override
    public void mostrarFinPartida(IJugador ganador) {
        Platform.runLater(() -> {
            gestorSonido.reproducirGanador();
            lblTurno.setText("¡CAMPEÓN DE LA MESA: "
                    + (ganador != null ? ganador.getNombre() + " ($" + ganador.getFichas() + ")" : "") + "!");
            btnSiguienteMano.setVisible(false);
            btnSiguienteMano.setManaged(false);
            btnVolverLobby.setVisible(true);
            btnVolverLobby.setManaged(true);
        });
    }
}