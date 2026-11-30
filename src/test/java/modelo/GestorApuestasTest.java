package modelo;

import enums.EstadoJugador;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class GestorApuestasTest {

    @Test
    void testCalculoPozoPrincipalYSecundarioConAllIn() {
        GestorApuestas gestor = new GestorApuestas();
        Jugador j1 = new Jugador("Ana", 100);
        Jugador j2 = new Jugador("Beto", 500);
        Jugador j3 = new Jugador("Carla", 500);

        gestor.registrarApuesta(j1, 100, true);  // Queda ALL_IN con 100
        gestor.registrarApuesta(j2, 300, true);  // Sube a 300
        gestor.registrarApuesta(j3, 300, false); // Iguala 300

        gestor.calcularPozos(List.of(j1, j2, j3));

        assertEquals(700, gestor.getBoteTotal());
        assertEquals(2, gestor.getPozos().size());
        assertEquals(300, gestor.getPozos().get(0).getFichasAcumuladas()); // 100 x 3
        assertEquals(3, gestor.getPozos().get(0).getJugadoresElegibles().size());
        assertEquals(400, gestor.getPozos().get(1).getFichasAcumuladas()); // 200 x 2
        assertEquals(2, gestor.getPozos().get(1).getJugadoresElegibles().size());
    }

    @Test
    void testUnificaPozoCuandoUnJugadorSeRetira() {
        GestorApuestas gestor = new GestorApuestas();
        Jugador j1 = new Jugador("Ana", 1000);
        Jugador j2 = new Jugador("Beto", 1000);

        gestor.registrarApuesta(j1, 10, false);   // Ante
        gestor.registrarApuesta(j2, 10, false);   // Ante
        gestor.registrarApuesta(j1, 990, true);   // All-In total 1000
        j2.setEstado(EstadoJugador.RETIRADO);

        gestor.calcularPozos(List.of(j1, j2));

        assertEquals(1010, gestor.getBoteTotal());
        assertEquals(1, gestor.getPozos().size());
        assertEquals(List.of(j1), gestor.getPozos().get(0).getJugadoresElegibles());
    }
}