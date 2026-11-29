package modelo;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import serializacion.Serializador;

public class Ranking implements Serializable {
    private static final long serialVersionUID = 1L;
    private static final String ARCHIVO_RANKING = "ranking.dat";
    private Map<String, Integer> puntajes;

    public Ranking() {
        this.puntajes = new HashMap<>();
        cargar();
    }

    public void registrarVictoria(String nombre, int fichasGanadas) {
        if (nombre == null || nombre.isBlank() || fichasGanadas <= 0) {
            return;
        }
        puntajes.merge(nombre, fichasGanadas, Integer::sum);
        guardar();
    }

    public List<String> obtenerTop5() {
        List<String> nombresOrdenados = new ArrayList<>(puntajes.keySet());
        nombresOrdenados.sort((a, b) -> Integer.compare(puntajes.get(b), puntajes.get(a)));

        List<String> top5 = new ArrayList<>();
        int limite = Math.min(5, nombresOrdenados.size());
        for (int i = 0; i < limite; i++) {
            String nombre = nombresOrdenados.get(i);
            top5.add((i + 1) + ". " + nombre + " - " + puntajes.get(nombre) + " fichas");
        }
        return top5;
    }

    private void guardar() {
        Serializador serializador = new Serializador(ARCHIVO_RANKING);
        serializador.writeOneObject(this);
    }

    private void cargar() {
        Serializador serializador = new Serializador(ARCHIVO_RANKING);
        Object obj = serializador.readFirstObject();
        if (obj instanceof Ranking rankingGuardado) {
            this.puntajes = rankingGuardado.puntajes;
        }
    }
}