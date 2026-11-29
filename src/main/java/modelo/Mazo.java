package modelo;

import enums.Palo;
import enums.Valor;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Mazo {
    private final List<ICarta> disponibles;
    private final List<ICarta> descartadas;

    public Mazo() {
        this.disponibles = new ArrayList<>();
        this.descartadas = new ArrayList<>();
        reiniciarYBarajar();
    }

    public void reiniciarYBarajar() {
        disponibles.clear();
        descartadas.clear();
        for (Palo palo : Palo.values()) {
            for (Valor valor : Valor.values()) {
                disponibles.add(new Carta(palo, valor));
            }
        }
        Collections.shuffle(disponibles);
    }

    public ICarta darCarta() {
        if (disponibles.isEmpty()) {
            if (descartadas.isEmpty()) {
                throw new IllegalStateException("No quedan cartas disponibles ni descartadas en el mazo.");
            }
            disponibles.addAll(descartadas);
            descartadas.clear();
            Collections.shuffle(disponibles);
        }
        return disponibles.remove(0);
    }

    public List<ICarta> darCartas(int cantidad) {
        List<ICarta> repartidas = new ArrayList<>();
        for (int i = 0; i < cantidad; i++) {
            repartidas.add(darCarta());
        }
        return repartidas;
    }

    public void recibirDescarte(List<ICarta> cartas) {
        if (cartas != null) {
            descartadas.addAll(cartas);
        }
    }
}
