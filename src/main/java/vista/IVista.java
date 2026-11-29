package vista;

import controlador.Controlador;
import java.util.List;
import modelo.IJugador;
import modelo.IPartida;
import modelo.ResultadoShowdown;

public interface IVista {
    void setControlador(Controlador controlador);
    void iniciar();
    void mostrarSalaEspera(List<IJugador> jugadores);
    void mostrarMesa(IPartida partida, IJugador miJugador);
    void mostrarShowdown(List<ResultadoShowdown> resultados);
    void mostrarMensaje(String mensaje);
    void mostrarRanking(List<String> top5);
    void mostrarFinPartida(IJugador ganador);
}