package modelo;

import enums.TipoJugada;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ResultadoMano implements Comparable<ResultadoMano>, Serializable {
    private static final long serialVersionUID = 1L;
    private final TipoJugada tipoJugada;
    private final List<Integer> valoresDesempate;

    public ResultadoMano(TipoJugada tipoJugada, List<Integer> valoresDesempate) {
        this.tipoJugada = tipoJugada;
        this.valoresDesempate = Collections.unmodifiableList(new ArrayList<>(valoresDesempate));
    }

    public TipoJugada getTipoJugada() {
        return tipoJugada;
    }

    public List<Integer> getValoresDesempate() {
        return valoresDesempate;
    }

    @Override
    public int compareTo(ResultadoMano otro) {
        int comparacionTipo = Integer.compare(this.tipoJugada.ordinal(), otro.tipoJugada.ordinal());
        if (comparacionTipo != 0) {
            return comparacionTipo;
        }
        int limite = Math.min(this.valoresDesempate.size(), otro.valoresDesempate.size());
        for (int i = 0; i < limite; i++) {
            int cmp = Integer.compare(this.valoresDesempate.get(i), otro.valoresDesempate.get(i));
            if (cmp != 0) {
                return cmp;
            }
        }
        return 0;
    }

    @Override
    public String toString() {
        return tipoJugada.name() + " " + valoresDesempate;
    }
}