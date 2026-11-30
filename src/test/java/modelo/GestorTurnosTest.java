package modelo;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class GestorTurnosTest {

    @Test
    void testRotacionManoYFlujoDeRonda() {
        GestorTurnos turnos = new GestorTurnos();
        Jugador j1 = new Jugador("J1", 1000);
        Jugador j2 = new Jugador("J2", 1000);
        Jugador j3 = new Jugador("J3", 1000);
        List<Jugador> lista = List.of(j1, j2, j3);

        turnos.rotarJugadorMano(lista);
        assertEquals(j1, turnos.getJugadorActual(lista));

        turnos.iniciarRondaApuestas(lista, j1);
        turnos.registrarAccionJugador(j1.getId());
        assertTrue(turnos.avanzarTurnoApuestas(lista, 3));
        assertEquals(j2, turnos.getJugadorActual(lista));

        // J2 sube: se reabre la ronda para J3 y J1
        turnos.reabrirRondaExcepto(lista, j2.getId());
        assertTrue(turnos.avanzarTurnoApuestas(lista, 3));
        assertEquals(j3, turnos.getJugadorActual(lista));

        turnos.registrarAccionJugador(j3.getId());
        assertTrue(turnos.avanzarTurnoApuestas(lista, 3));
        assertEquals(j1, turnos.getJugadorActual(lista));

        turnos.registrarAccionJugador(j1.getId());
        assertFalse(turnos.avanzarTurnoApuestas(lista, 3)); // Ronda cerrada
    }
}