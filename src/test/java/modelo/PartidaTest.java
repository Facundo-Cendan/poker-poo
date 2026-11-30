package modelo;

import enums.FaseMano;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PartidaTest {

    @Test
    void testFlujoManoConRetiroYSiguienteMano() throws Exception {
        Partida partida = new Partida();
        IJugador j1 = partida.agregarJugador("Facu", 1000);
        IJugador j2 = partida.agregarJugador("Rival", 1000);

        partida.configurarPartida(false, 10);
        partida.iniciarPartida();

        assertEquals(FaseMano.APUESTAS_PRE_DESCARTE, partida.getFaseActual());
        assertEquals(20, partida.getBoteTotal());
        assertEquals(j1.getId(), partida.getJugadorTurno().getId());

        partida.apostarOSubir(j1.getId(), 50);
        partida.retirarse(j2.getId());

        assertEquals(FaseMano.FIN_MANO, partida.getFaseActual());
        assertEquals(1010, partida.getJugadorPorId(j1.getId()).getFichas());
        assertEquals(990, partida.getJugadorPorId(j2.getId()).getFichas());

        partida.continuarSiguienteMano();
        assertEquals(FaseMano.APUESTAS_PRE_DESCARTE, partida.getFaseActual());
    }
}