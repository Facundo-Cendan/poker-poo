package vista;

import javafx.scene.media.AudioClip;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import java.net.URL;

public class GestorSonido {

    private MediaPlayer musicaFondo;
    private AudioClip sonidoGanador;
    private AudioClip sonidoFichas;
    private AudioClip sonidoAllIn;
    private AudioClip sonidoDescarte;
    private AudioClip sonidoBaraja;
    private boolean silenciado = false;

    public GestorSonido() {
        try {
            URL urlMusica = getClass().getResource("/sonidos/musica_fondo.mp3");
            if (urlMusica != null) {
                musicaFondo = new MediaPlayer(new Media(urlMusica.toExternalForm()));
                musicaFondo.setCycleCount(MediaPlayer.INDEFINITE);
                musicaFondo.setVolume(0.22); // Suave para no tapar los efectos
            }

            sonidoGanador  = cargarEfecto("/sonidos/sonido_ganador.mp3", 0.85);
            sonidoFichas   = cargarEfecto("/sonidos/sonido_fichas.mp3", 0.75);
            sonidoAllIn    = cargarEfecto("/sonidos/sonido_allin.mp3", 0.85);
            sonidoDescarte = cargarEfecto("/sonidos/sonido_descarte.mp3", 0.75);
            sonidoBaraja   = cargarEfecto("/sonidos/sonido_baraja.mp3", 0.75);
        } catch (Exception e) {
            // Protección: si una PC de la facultad no tiene placa de audio, el juego sigue funcionando
            System.err.println("Sistema de audio no disponible: " + e.getMessage());
        }
    }

    private AudioClip cargarEfecto(String ruta, double volumen) {
        URL url = getClass().getResource(ruta);
        if (url == null) return null;
        AudioClip clip = new AudioClip(url.toExternalForm());
        clip.setVolume(volumen);
        return clip;
    }

    public void iniciarMusica() {
        if (musicaFondo != null && !silenciado) musicaFondo.play();
    }

    public void reproducirGanador() {
        if (sonidoGanador != null && !silenciado) sonidoGanador.play();
    }

    public void reproducirFichas() {
        if (sonidoFichas != null && !silenciado) sonidoFichas.play();
    }

    public void reproducirAllIn() {
        if (sonidoAllIn != null && !silenciado) sonidoAllIn.play();
    }

    public void reproducirDescarte() {
        if (sonidoDescarte != null && !silenciado) sonidoDescarte.play();
    }

    public void reproducirBaraja() {
        if (sonidoBaraja != null && !silenciado) sonidoBaraja.play();
    }

    public boolean alternarSilencio() {
        silenciado = !silenciado;
        if (musicaFondo != null) {
            if (silenciado) musicaFondo.pause();
            else musicaFondo.play();
        }
        return silenciado;
    }
}