package modelo;

import enums.EstadoJugador;
import java.io.Serializable;
import java.util.List;
import java.util.UUID;

public interface IJugador extends Serializable {
    UUID getId();
    String getNombre();
    int getFichas();
    int getApuestaEnRonda();
    int getApuestaTotalMano();
    EstadoJugador getEstado();
    List<ICarta> getMano();
    int getCantidadCartasDescartadas();
    String getUltimaAccion();
}