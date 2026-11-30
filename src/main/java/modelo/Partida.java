package modelo;

import ar.edu.unlu.rmimvc.observer.ObservableRemoto;
import enums.EstadoJugador;
import enums.EventoPoker;
import enums.FaseMano;
import enums.TipoJugada;

import java.rmi.RemoteException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class Partida extends ObservableRemoto implements IPartida {
    private static final int MAX_JUGADORES = 7;
    private static final int MIN_JUGADORES = 2;

    private final Mazo mazo;
    private final ManejadorJugadores manejadorJugadores;
    private final GestorApuestas gestorApuestas;
    private final EvaluadorMano evaluador;
    private final Ranking ranking;

    private boolean conLeyApertura;
    private boolean mesaAbierta;
    private int apuestaBase;
    private FaseMano faseActual;
    private List<ResultadoShowdown> ultimosResultados;
    private Jugador jugadorQueAbrio;
    private final Set<UUID> pendientesEnRonda;
    private String ultimaAccion;

    public Partida() {
        this.mazo = new Mazo();
        this.manejadorJugadores = new ManejadorJugadores();
        this.gestorApuestas = new GestorApuestas();
        this.evaluador = new EvaluadorMano();
        this.ranking = new Ranking();

        this.conLeyApertura = true;
        this.mesaAbierta = false;
        this.apuestaBase = 10;
        this.faseActual = FaseMano.ESPERANDO_JUGADORES;
        this.ultimosResultados = new ArrayList<>();
        this.jugadorQueAbrio = null;
        this.pendientesEnRonda = new HashSet<>();
        this.ultimaAccion = "Esperando inicio de partida...";
    }

    @Override
    public synchronized IJugador agregarJugador(String nombre, int fichasIniciales) throws RemoteException {
        if (faseActual != FaseMano.ESPERANDO_JUGADORES) {
            throw new IllegalStateException("La partida ya comenzó; no pueden unirse más jugadores.");
        }
        if (fichasIniciales <= 0 || fichasIniciales > 99999) {
            throw new IllegalArgumentException("Las fichas iniciales deben estar entre 1 y 99999.");
        }
        if (manejadorJugadores.getJugadores().size() >= MAX_JUGADORES) {
            throw new IllegalStateException("La mesa está llena (máximo " + MAX_JUGADORES + " jugadores).");
        }
        Jugador nuevo = manejadorJugadores.agregarJugador(nombre, fichasIniciales);
        notificarObservadores(EventoPoker.JUGADOR_UNIDO);
        return nuevo;
    }

    @Override
    public synchronized void salirDeSala(UUID idJugador) throws RemoteException {
        if (faseActual != FaseMano.ESPERANDO_JUGADORES) {
            throw new IllegalStateException("No puedes salir de la sala una vez iniciada la partida.");
        }
        if (manejadorJugadores.removerJugador(idJugador)) {
            notificarObservadores(EventoPoker.JUGADOR_UNIDO);
        }
    }

    @Override
    public synchronized void reiniciarSala() throws RemoteException {
        if (faseActual != FaseMano.FIN_PARTIDA) {
            throw new IllegalStateException("La partida todavía no ha finalizado.");
        }
        manejadorJugadores.limpiarJugadores();
        gestorApuestas.reiniciarParaNuevaMano(false);
        ultimosResultados.clear();
        mesaAbierta = false;
        jugadorQueAbrio = null;
        pendientesEnRonda.clear();
        faseActual = FaseMano.ESPERANDO_JUGADORES;
        ultimaAccion = "Esperando inicio de partida...";
        notificarObservadores(EventoPoker.JUGADOR_UNIDO);
    }

    @Override
    public synchronized void configurarPartida(boolean conLeyApertura, int apuestaBase) throws RemoteException {
        if (faseActual != FaseMano.ESPERANDO_JUGADORES) {
            throw new IllegalStateException("Solo se puede configurar la partida antes de iniciarla.");
        }
        if (apuestaBase <= 0) {
            throw new IllegalArgumentException("La apuesta base debe ser mayor a cero.");
        }
        this.conLeyApertura = conLeyApertura;
        this.apuestaBase = apuestaBase;
    }

    @Override
    public synchronized void iniciarPartida() throws RemoteException {
        if (faseActual != FaseMano.ESPERANDO_JUGADORES) {
            throw new IllegalStateException("La partida ya fue iniciada.");
        }
        if (manejadorJugadores.getJugadores().size() < MIN_JUGADORES) {
            throw new IllegalStateException("Se necesitan al menos " + MIN_JUGADORES + " jugadores para comenzar.");
        }
        iniciarNuevaMano(false);
    }

    @Override
    public synchronized void continuarSiguienteMano() throws RemoteException {
        if (faseActual != FaseMano.FIN_MANO) {
            throw new IllegalStateException("No se puede iniciar una nueva mano en la fase actual.");
        }
        if (verificarFinPartida()) {
            faseActual = FaseMano.FIN_PARTIDA;
            notificarObservadores(EventoPoker.FIN_PARTIDA);
            return;
        }
        iniciarNuevaMano(false);
    }

    private void iniciarNuevaMano(boolean arrastrarPozoManoDesierta) throws RemoteException {
        ultimosResultados.clear();
        mesaAbierta = !conLeyApertura;
        jugadorQueAbrio = null;

        mazo.reiniciarYBarajar();
        gestorApuestas.reiniciarParaNuevaMano(arrastrarPozoManoDesierta);

        for (Jugador j : manejadorJugadores.getJugadores()) {
            j.resetearParaMano();
        }

        manejadorJugadores.rotarJugadorMano();
        cobrarAnte();

        for (Jugador j : manejadorJugadores.getJugadores()) {
            if (j.getEstado() != EstadoJugador.ELIMINADO) {
                j.recibirCartas(mazo.darCartas(5));
            }
        }

        gestorApuestas.calcularPozos(manejadorJugadores.getJugadores());
        prepararRondaApuestas(FaseMano.APUESTAS_PRE_DESCARTE, manejadorJugadores.getJugadorActual());
        this.ultimaAccion = "Nueva mano repartida. Ante cobrado: $" + apuestaBase + ".";
        notificarObservadores(EventoPoker.INICIO_MANO);
    }

    private void cobrarAnte() {
        for (Jugador j : manejadorJugadores.getJugadores()) {
            if (j.getEstado() == EstadoJugador.ACTIVO) {
                j.descontarFichas(apuestaBase);
                j.resetearParaRonda();
            }
        }
    }

    private void prepararRondaApuestas(FaseMano nuevaFase, Jugador primerJugador) {
        this.faseActual = nuevaFase;
        this.gestorApuestas.reiniciarParaNuevaRonda();
        this.pendientesEnRonda.clear();

        for (Jugador j : manejadorJugadores.getJugadores()) {
            j.resetearParaRonda();
            if (j.getEstado() == EstadoJugador.ACTIVO) {
                pendientesEnRonda.add(j.getId());
            }
        }

        if (primerJugador != null && primerJugador.getEstado() == EstadoJugador.ACTIVO) {
            manejadorJugadores.posicionarTurnoEn(primerJugador);
        } else {
            manejadorJugadores.siguienteJugadorActivo();
        }
    }

    @Override
    public synchronized void pasar(UUID idJugador) throws RemoteException {
        Jugador jugador = validarTurnoApuesta(idJugador);
        int diferencia = gestorApuestas.getApuestaMaximaRonda() - jugador.getApuestaEnRonda();
        if (diferencia > 0) {
            throw new IllegalStateException("No puedes pasar: debes igualar " + diferencia + " fichas o retirarte.");
        }

        pendientesEnRonda.remove(idJugador);
        this.ultimaAccion = jugador.getNombre() + " pasó.";
        avanzarTurnoApuestas();
    }

    @Override
    public synchronized void igualar(UUID idJugador) throws RemoteException {
        Jugador jugador = validarTurnoApuesta(idJugador);
        int diferencia = gestorApuestas.getApuestaMaximaRonda() - jugador.getApuestaEnRonda();
        if (diferencia <= 0) {
            throw new IllegalStateException("No hay apuesta que igualar; puedes pasar o apostar.");
        }

        gestorApuestas.registrarApuesta(jugador, diferencia, false);
        pendientesEnRonda.remove(idJugador);

        this.ultimaAccion = jugador.getNombre() + " igualó ($" + diferencia + ").";
        avanzarTurnoApuestas();
    }

    @Override
    public synchronized void apostarOSubir(UUID idJugador, int montoSubida) throws RemoteException {
        Jugador jugador = validarTurnoApuesta(idJugador);
        if (montoSubida <= 0) {
            throw new IllegalArgumentException("El monto a apostar o subir debe ser mayor a cero.");
        }

        if (faseActual == FaseMano.APUESTAS_PRE_DESCARTE && conLeyApertura && !mesaAbierta) {
            if (!validarLeyApertura(jugador)) {
                notificarObservadores(EventoPoker.LEY_APERTURA_NO_CUMPLIDA);
                throw new IllegalStateException("Ley de apertura: necesitas al menos Par de Jotas para abrir.");
            }
            mesaAbierta = true;
            jugadorQueAbrio = jugador;
        }

        int apuestaPrevia = gestorApuestas.getApuestaMaximaRonda();
        int diferenciaParaIgualar = apuestaPrevia - jugador.getApuestaEnRonda();
        int totalADescontar = diferenciaParaIgualar + montoSubida;
        if (jugador.getFichas() < totalADescontar) {
            throw new IllegalArgumentException("No tienes suficientes fichas. Usa la opción All-In.");
        }

        gestorApuestas.registrarApuesta(jugador, totalADescontar, true);

        this.ultimaAccion = jugador.getNombre()
                + (apuestaPrevia == 0 ? " apostó $" + montoSubida : " subió $" + montoSubida) + ".";

        reiniciarPendientesExcepto(jugador.getId());
        avanzarTurnoApuestas();
    }

    @Override
    public synchronized void irAllIn(UUID idJugador) throws RemoteException {
        Jugador jugador = validarTurnoApuesta(idJugador);
        if (jugador.getFichas() <= 0) {
            throw new IllegalStateException("El jugador ya no tiene fichas disponibles.");
        }

        boolean esApertura = (faseActual == FaseMano.APUESTAS_PRE_DESCARTE && conLeyApertura && !mesaAbierta);
        if (esApertura) {
            if (!validarLeyApertura(jugador)) {
                notificarObservadores(EventoPoker.LEY_APERTURA_NO_CUMPLIDA);
                throw new IllegalStateException("Ley de apertura: necesitas al menos Par de Jotas para abrir con All-In.");
            }
            mesaAbierta = true;
            jugadorQueAbrio = jugador;
        }

        int apuestaPrevia = gestorApuestas.getApuestaMaximaRonda();
        int fichasApostadas = jugador.getFichas();
        int nuevaApuestaTotalRonda = jugador.getApuestaEnRonda() + fichasApostadas;
        boolean superaApuestaActual = nuevaApuestaTotalRonda > apuestaPrevia;

        gestorApuestas.registrarApuesta(jugador, fichasApostadas, superaApuestaActual);

        this.ultimaAccion = jugador.getNombre() + " fue ALL-IN ($" + fichasApostadas + ").";

        if (superaApuestaActual) {
            reiniciarPendientesExcepto(jugador.getId());
        } else {
            pendientesEnRonda.remove(idJugador);
        }

        avanzarTurnoApuestas();
    }

    @Override
    public synchronized void retirarse(UUID idJugador) throws RemoteException {
        Jugador jugador = validarTurnoApuesta(idJugador);
        jugador.setEstado(EstadoJugador.RETIRADO);
        pendientesEnRonda.remove(idJugador);

        this.ultimaAccion = jugador.getNombre() + " se retiró (Fold).";

        if (manejadorJugadores.contarJugadoresEnPie() == 1) {
            resolverVictoriaPorAbandono();
            return;
        }
        avanzarTurnoApuestas();
    }

    private boolean validarLeyApertura(Jugador jugador) {
        return evaluador.cumpleLeyApertura(jugador.getMano());
    }

    private void reiniciarPendientesExcepto(UUID idApostador) {
        pendientesEnRonda.clear();
        for (Jugador j : manejadorJugadores.getJugadores()) {
            if (j.getEstado() == EstadoJugador.ACTIVO && !j.getId().equals(idApostador)) {
                pendientesEnRonda.add(j.getId());
            }
        }
    }

    private void avanzarTurnoApuestas() throws RemoteException {
        if (pendientesEnRonda.isEmpty() || manejadorJugadores.contarJugadoresQuePuedenApostar() == 0) {
            finalizarRondaApuestas();
            return;
        }

        Jugador siguiente = manejadorJugadores.siguienteJugadorActivo();
        while (siguiente != null && !pendientesEnRonda.contains(siguiente.getId())) {
            siguiente = manejadorJugadores.siguienteJugadorActivo();
        }
        notificarObservadores(EventoPoker.CAMBIO_TURNO);
    }

    private void finalizarRondaApuestas() throws RemoteException {
        gestorApuestas.calcularPozos(manejadorJugadores.getJugadores());

        if (faseActual == FaseMano.APUESTAS_PRE_DESCARTE && conLeyApertura && !mesaAbierta) {
            this.ultimaAccion = "Nadie abrió la mesa. Se acumula el pozo de $" + gestorApuestas.getBoteTotal() + ".";
            notificarObservadores(EventoPoker.MANO_DESIERTA_SIN_APERTURA);
            iniciarNuevaMano(true);
            return;
        }

        if (faseActual == FaseMano.APUESTAS_PRE_DESCARTE) {
            pasarADescarte();
        } else if (faseActual == FaseMano.APUESTAS_POST_DESCARTE) {
            resolverShowdown();
        }
    }

    private void pasarADescarte() throws RemoteException {
        faseActual = FaseMano.DESCARTE;
        pendientesEnRonda.clear();
        for (Jugador j : manejadorJugadores.getJugadores()) {
            if (j.getEstado() == EstadoJugador.ACTIVO || j.getEstado() == EstadoJugador.ALL_IN) {
                pendientesEnRonda.add(j.getId());
            }
        }

        Jugador primero = (jugadorQueAbrio != null && pendientesEnRonda.contains(jugadorQueAbrio.getId()))
                ? jugadorQueAbrio
                : manejadorJugadores.siguienteJugadorEnPie();
        manejadorJugadores.posicionarTurnoEn(primero);

        notificarObservadores(EventoPoker.CAMBIO_FASE);
    }

    @Override
    public synchronized void descartarCartas(UUID idJugador, List<Integer> indices) throws RemoteException {
        if (faseActual != FaseMano.DESCARTE) {
            throw new IllegalStateException("No estamos en fase de descarte.");
        }
        Jugador actual = manejadorJugadores.getJugadorActual();
        if (actual == null || !actual.getId().equals(idJugador)) {
            throw new IllegalStateException("No es tu turno para descartar.");
        }
        if (indices == null) {
            indices = Collections.emptyList();
        }
        if (indices.size() > 5) {
            throw new IllegalArgumentException("No puedes descartar más de 5 cartas.");
        }
        Set<Integer> unicos = new HashSet<>(indices);
        if (unicos.size() != indices.size()) {
            throw new IllegalArgumentException("Hay índices de cartas duplicados en el descarte.");
        }

        if (!indices.isEmpty()) {
            List<ICarta> nuevas = mazo.darCartas(indices.size());
            List<ICarta> descartadas = actual.reemplazarCartas(indices, nuevas);
            mazo.recibirDescarte(descartadas);
        }

        this.ultimaAccion = actual.getNombre() + (indices.isEmpty()
                ? " se plantó (servido)."
                : " descartó " + indices.size() + (indices.size() == 1 ? " carta." : " cartas."));

        pendientesEnRonda.remove(idJugador);

        if (pendientesEnRonda.isEmpty()) {
            if (manejadorJugadores.contarJugadoresQuePuedenApostar() <= 1) {
                resolverShowdown();
            } else {
                Jugador primerApostador = (jugadorQueAbrio != null && jugadorQueAbrio.getEstado() == EstadoJugador.ACTIVO)
                        ? jugadorQueAbrio
                        : manejadorJugadores.getJugadorActual();
                prepararRondaApuestas(FaseMano.APUESTAS_POST_DESCARTE, primerApostador);
                notificarObservadores(EventoPoker.CAMBIO_FASE);
            }
        } else {
            Jugador siguiente = manejadorJugadores.siguienteJugadorEnPie();
            while (siguiente != null && !pendientesEnRonda.contains(siguiente.getId())) {
                siguiente = manejadorJugadores.siguienteJugadorEnPie();
            }
            notificarObservadores(EventoPoker.CAMBIO_TURNO);
        }
    }

    private void resolverVictoriaPorAbandono() throws RemoteException {
        gestorApuestas.calcularPozos(manejadorJugadores.getJugadores());
        Jugador ganador = manejadorJugadores.getJugadores().stream()
                .filter(j -> j.getEstado() == EstadoJugador.ACTIVO || j.getEstado() == EstadoJugador.ALL_IN)
                .findFirst()
                .orElseThrow();

        int bote = gestorApuestas.getBoteTotal();
        ganador.sumarFichas(bote);
        ranking.registrarVictoria(ganador.getNombre(), bote);

        ultimosResultados = List.of(new ResultadoShowdown(
                ganador.getNombre(),
                null,
                bote,
                Collections.emptyList()
        ));

        cerrarMano();
    }

    private void resolverShowdown() throws RemoteException {
        faseActual = FaseMano.SHOWDOWN;
        gestorApuestas.calcularPozos(manejadorJugadores.getJugadores());
        repartirPozos();
        cerrarMano();
    }

    private void repartirPozos() {
        Map<UUID, ResultadoMano> evaluaciones = new HashMap<>();
        Map<UUID, Integer> gananciasPorJugador = new HashMap<>();

        for (Jugador j : manejadorJugadores.getJugadores()) {
            if (j.getEstado() == EstadoJugador.ACTIVO || j.getEstado() == EstadoJugador.ALL_IN) {
                evaluaciones.put(j.getId(), evaluador.evaluar(j.getMano()));
                gananciasPorJugador.put(j.getId(), 0);
            }
        }

        for (Pozo pozo : gestorApuestas.getPozos()) {
            List<Jugador> elegibles = pozo.getJugadoresElegibles();
            if (elegibles.isEmpty()) continue;

            ResultadoMano mejorMano = null;
            List<Jugador> ganadoresPozo = new ArrayList<>();

            for (Jugador candidato : elegibles) {
                ResultadoMano res = evaluaciones.get(candidato.getId());
                if (mejorMano == null || res.compareTo(mejorMano) > 0) {
                    mejorMano = res;
                    ganadoresPozo.clear();
                    ganadoresPozo.add(candidato);
                } else if (res.compareTo(mejorMano) == 0) {
                    ganadoresPozo.add(candidato);
                }
            }

            int premioBase = pozo.getFichasAcumuladas() / ganadoresPozo.size();
            int resto = pozo.getFichasAcumuladas() % ganadoresPozo.size();

            for (int i = 0; i < ganadoresPozo.size(); i++) {
                Jugador g = ganadoresPozo.get(i);
                int premio = premioBase + (i == 0 ? resto : 0);
                g.sumarFichas(premio);
                gananciasPorJugador.merge(g.getId(), premio, Integer::sum);
            }
        }

        ultimosResultados = new ArrayList<>();
        for (Jugador j : manejadorJugadores.getJugadores()) {
            if (evaluaciones.containsKey(j.getId())) {
                int ganado = gananciasPorJugador.getOrDefault(j.getId(), 0);
                if (ganado > 0) {
                    ranking.registrarVictoria(j.getNombre(), ganado);
                }
                ultimosResultados.add(new ResultadoShowdown(
                        j.getNombre(),
                        evaluaciones.get(j.getId()).getTipoJugada(),
                        ganado,
                        j.getMano()
                ));
            }
        }
    }

    private void cerrarMano() throws RemoteException {
        eliminarJugadoresSinFichas();
        if (verificarFinPartida()) {
            faseActual = FaseMano.FIN_PARTIDA;
            notificarObservadores(EventoPoker.FIN_PARTIDA);
        } else {
            faseActual = FaseMano.FIN_MANO;
            notificarObservadores(EventoPoker.SHOWDOWN_COMPLETADO);
        }
    }

    private void eliminarJugadoresSinFichas() throws RemoteException {
        boolean huboEliminados = false;
        for (Jugador j : manejadorJugadores.getJugadores()) {
            if (j.getEstado() != EstadoJugador.ELIMINADO && j.getFichas() == 0) {
                j.setEstado(EstadoJugador.ELIMINADO);
                huboEliminados = true;
            }
        }
        if (huboEliminados) {
            notificarObservadores(EventoPoker.JUGADOR_ELIMINADO);
        }
    }

    private boolean verificarFinPartida() {
        return manejadorJugadores.contarJugadoresConFichas() <= 1;
    }

    private Jugador validarTurnoApuesta(UUID idJugador) {
        if (faseActual != FaseMano.APUESTAS_PRE_DESCARTE && faseActual != FaseMano.APUESTAS_POST_DESCARTE) {
            throw new IllegalStateException("No estamos en una ronda de apuestas.");
        }
        Jugador actual = manejadorJugadores.getJugadorActual();
        if (actual == null || !actual.getId().equals(idJugador)) {
            throw new IllegalStateException("No es tu turno.");
        }
        if (actual.getEstado() != EstadoJugador.ACTIVO) {
            throw new IllegalStateException("No puedes apostar en tu estado actual (" + actual.getEstado() + ").");
        }
        return actual;
    }

    @Override
    public List<IJugador> getJugadores() throws RemoteException {
        return new ArrayList<>(manejadorJugadores.getJugadores());
    }

    @Override
    public IJugador getJugadorPorId(UUID id) throws RemoteException {
        return manejadorJugadores.buscarPorId(id);
    }

    @Override
    public IJugador getJugadorTurno() throws RemoteException {
        return manejadorJugadores.getJugadorActual();
    }

    @Override
    public FaseMano getFaseActual() throws RemoteException {
        return faseActual;
    }

    @Override
    public int getApuestaActual() throws RemoteException {
        return gestorApuestas.getApuestaMaximaRonda();
    }

    @Override
    public int getBoteTotal() throws RemoteException {
        return gestorApuestas.getBoteTotal();
    }

    @Override
    public boolean isMesaAbierta() throws RemoteException {
        return mesaAbierta;
    }

    @Override
    public boolean isConLeyApertura() throws RemoteException {
        return conLeyApertura;
    }

    @Override
    public List<ResultadoShowdown> getResultadosShowdown() throws RemoteException {
        return new ArrayList<>(ultimosResultados);
    }

    @Override
    public List<String> obtenerTop5() throws RemoteException {
        return ranking.obtenerTop5();
    }

    @Override
    public String getUltimaAccion() throws RemoteException {
        return ultimaAccion;
    }

    @Override
    public TipoJugada getJugadaActual(UUID idJugador) throws RemoteException {
        Jugador j = manejadorJugadores.buscarPorId(idJugador);
        if (j.getMano().size() != 5) {
            return null;
        }
        return evaluador.evaluar(j.getMano()).getTipoJugada();
    }
    @Override
    public List<Integer> getMontosPozos() throws RemoteException {
        List<Integer> montos = new ArrayList<>();
        for (Pozo p : gestorApuestas.getPozos()) {
            if (p.getFichasAcumuladas() > 0) {
                montos.add(p.getFichasAcumuladas());
            }
        }
        return montos;
    }
}