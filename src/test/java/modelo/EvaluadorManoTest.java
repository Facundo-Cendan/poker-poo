package modelo;

import enums.Palo;
import enums.TipoJugada;
import enums.Valor;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class EvaluadorManoTest {

    private final EvaluadorMano evaluador = new EvaluadorMano();

    private Carta c(Valor valor, Palo palo) {
        return new Carta(palo, valor);
    }

    @Test
    void testIdentificacionDeTodasLasJugadas() {
        List<ICarta> escaleraReal = List.of(
                c(Valor.DIEZ, Palo.PICAS), c(Valor.JOTA, Palo.PICAS),
                c(Valor.REINA, Palo.PICAS), c(Valor.REY, Palo.PICAS), c(Valor.AS, Palo.PICAS)
        );
        assertEquals(TipoJugada.ESCALERA_REAL, evaluador.evaluar(escaleraReal).getTipoJugada());

        List<ICarta> escaleraColor = List.of(
                c(Valor.CINCO, Palo.TREBOLES), c(Valor.SEIS, Palo.TREBOLES),
                c(Valor.SIETE, Palo.TREBOLES), c(Valor.OCHO, Palo.TREBOLES), c(Valor.NUEVE, Palo.TREBOLES)
        );
        assertEquals(TipoJugada.ESCALERA_COLOR, evaluador.evaluar(escaleraColor).getTipoJugada());

        List<ICarta> poker = List.of(
                c(Valor.AS, Palo.PICAS), c(Valor.AS, Palo.CORAZONES),
                c(Valor.AS, Palo.DIAMANTES), c(Valor.AS, Palo.TREBOLES), c(Valor.REY, Palo.PICAS)
        );
        assertEquals(TipoJugada.POKER, evaluador.evaluar(poker).getTipoJugada());

        List<ICarta> full = List.of(
                c(Valor.REY, Palo.PICAS), c(Valor.REY, Palo.CORAZONES),
                c(Valor.REY, Palo.DIAMANTES), c(Valor.DIEZ, Palo.TREBOLES), c(Valor.DIEZ, Palo.PICAS)
        );
        assertEquals(TipoJugada.FULL_HOUSE, evaluador.evaluar(full).getTipoJugada());

        List<ICarta> color = List.of(
                c(Valor.DOS, Palo.CORAZONES), c(Valor.CINCO, Palo.CORAZONES),
                c(Valor.OCHO, Palo.CORAZONES), c(Valor.JOTA, Palo.CORAZONES), c(Valor.AS, Palo.CORAZONES)
        );
        assertEquals(TipoJugada.COLOR, evaluador.evaluar(color).getTipoJugada());

        List<ICarta> escaleraBaja = List.of(
                c(Valor.AS, Palo.PICAS), c(Valor.DOS, Palo.CORAZONES),
                c(Valor.TRES, Palo.DIAMANTES), c(Valor.CUATRO, Palo.TREBOLES), c(Valor.CINCO, Palo.PICAS)
        );
        assertEquals(TipoJugada.ESCALERA, evaluador.evaluar(escaleraBaja).getTipoJugada());

        List<ICarta> trio = List.of(
                c(Valor.SIETE, Palo.PICAS), c(Valor.SIETE, Palo.CORAZONES),
                c(Valor.SIETE, Palo.DIAMANTES), c(Valor.REY, Palo.TREBOLES), c(Valor.DOS, Palo.PICAS)
        );
        assertEquals(TipoJugada.TRIO, evaluador.evaluar(trio).getTipoJugada());

        List<ICarta> doblePar = List.of(
                c(Valor.JOTA, Palo.PICAS), c(Valor.JOTA, Palo.CORAZONES),
                c(Valor.CUATRO, Palo.DIAMANTES), c(Valor.CUATRO, Palo.TREBOLES), c(Valor.AS, Palo.PICAS)
        );
        assertEquals(TipoJugada.DOBLE_PAR, evaluador.evaluar(doblePar).getTipoJugada());

        List<ICarta> par = List.of(
                c(Valor.REINA, Palo.PICAS), c(Valor.REINA, Palo.CORAZONES),
                c(Valor.NUEVE, Palo.DIAMANTES), c(Valor.CINCO, Palo.TREBOLES), c(Valor.DOS, Palo.PICAS)
        );
        assertEquals(TipoJugada.PAR, evaluador.evaluar(par).getTipoJugada());

        List<ICarta> cartaAlta = List.of(
                c(Valor.AS, Palo.PICAS), c(Valor.REY, Palo.CORAZONES),
                c(Valor.NUEVE, Palo.DIAMANTES), c(Valor.SEIS, Palo.TREBOLES), c(Valor.TRES, Palo.PICAS)
        );
        assertEquals(TipoJugada.CARTA_ALTA, evaluador.evaluar(cartaAlta).getTipoJugada());
    }

    @Test
    void testDesempateEntreJugadasIguales() {
        List<ICarta> parReyes = List.of(
                c(Valor.REY, Palo.PICAS), c(Valor.REY, Palo.CORAZONES),
                c(Valor.CUATRO, Palo.DIAMANTES), c(Valor.TRES, Palo.TREBOLES), c(Valor.DOS, Palo.PICAS)
        );
        List<ICarta> parJotas = List.of(
                c(Valor.JOTA, Palo.PICAS), c(Valor.JOTA, Palo.CORAZONES),
                c(Valor.AS, Palo.DIAMANTES), c(Valor.REINA, Palo.TREBOLES), c(Valor.DIEZ, Palo.PICAS)
        );

        ResultadoMano resReyes = evaluador.evaluar(parReyes);
        ResultadoMano resJotas = evaluador.evaluar(parJotas);

        assertTrue(resReyes.compareTo(resJotas) > 0);
        assertEquals(0, resReyes.compareTo(resReyes));
    }
}