package modelo;

import enums.Palo;
import enums.TipoJugada;
import enums.Valor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class EvaluadorMano {

    public ResultadoMano evaluar(List<ICarta> cartas) {
        if (cartas == null || cartas.size() != 5) {
            throw new IllegalArgumentException("Se requieren exactamente 5 cartas para evaluar una mano.");
        }

        boolean color = esColor(cartas);
        boolean escalera = esEscalera(cartas);

        if (color && escalera) {
            int cartaAlta = obtenerValorAltoEscalera(cartas);
            TipoJugada tipo = (cartaAlta == Valor.AS.getNumero()) ? TipoJugada.ESCALERA_REAL : TipoJugada.ESCALERA_COLOR;
            return new ResultadoMano(tipo, List.of(cartaAlta));
        }

        Map<Integer, Integer> frecuencias = new HashMap<>();
        for (ICarta c : cartas) {
            frecuencias.merge(c.getValorNumerico(), 1, Integer::sum);
        }

        List<Integer> desempate = new ArrayList<>(frecuencias.keySet());
        desempate.sort((a, b) -> {
            int cmpFrecuencia = Integer.compare(frecuencias.get(b), frecuencias.get(a));
            return (cmpFrecuencia != 0) ? cmpFrecuencia : Integer.compare(b, a);
        });

        int maxRepeticiones = frecuencias.get(desempate.get(0));

        if (maxRepeticiones == 4) {
            return new ResultadoMano(TipoJugada.POKER, desempate);
        }
        if (maxRepeticiones == 3 && frecuencias.get(desempate.get(1)) == 2) {
            return new ResultadoMano(TipoJugada.FULL_HOUSE, desempate);
        }
        if (color) {
            List<Integer> ordenadas = cartas.stream()
                    .map(ICarta::getValorNumerico)
                    .sorted(Comparator.reverseOrder())
                    .toList();
            return new ResultadoMano(TipoJugada.COLOR, ordenadas);
        }
        if (escalera) {
            return new ResultadoMano(TipoJugada.ESCALERA, List.of(obtenerValorAltoEscalera(cartas)));
        }
        if (maxRepeticiones == 3) {
            return new ResultadoMano(TipoJugada.TRIO, desempate);
        }
        if (maxRepeticiones == 2 && frecuencias.get(desempate.get(1)) == 2) {
            return new ResultadoMano(TipoJugada.DOBLE_PAR, desempate);
        }
        if (maxRepeticiones == 2) {
            return new ResultadoMano(TipoJugada.PAR, desempate);
        }

        return new ResultadoMano(TipoJugada.CARTA_ALTA, desempate);
    }

    public boolean cumpleLeyApertura(List<ICarta> cartas) {
        ResultadoMano resultado = evaluar(cartas);
        if (resultado.getTipoJugada().ordinal() > TipoJugada.PAR.ordinal()) {
            return true;
        }
        return resultado.getTipoJugada() == TipoJugada.PAR
                && resultado.getValoresDesempate().get(0) >= Valor.JOTA.getNumero();
    }

    private boolean esColor(List<ICarta> cartas) {
        Palo primerPalo = cartas.get(0).getPalo();
        for (ICarta c : cartas) {
            if (c.getPalo() != primerPalo) {
                return false;
            }
        }
        return true;
    }

    private boolean esEscalera(List<ICarta> cartas) {
        List<Integer> valores = cartas.stream()
                .map(ICarta::getValorNumerico)
                .distinct()
                .sorted()
                .toList();

        if (valores.size() != 5) {
            return false;
        }

        if (valores.equals(List.of(2, 3, 4, 5, 14))) {
            return true;
        }

        return (valores.get(4) - valores.get(0)) == 4;
    }

    private int obtenerValorAltoEscalera(List<ICarta> cartas) {
        List<Integer> valores = cartas.stream()
                .map(ICarta::getValorNumerico)
                .sorted()
                .toList();

        if (valores.equals(List.of(2, 3, 4, 5, 14))) {
            return Valor.CINCO.getNumero();
        }
        return valores.get(4);
    }
}