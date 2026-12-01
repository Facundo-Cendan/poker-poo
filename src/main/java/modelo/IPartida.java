package modelo;

import ar.edu.unlu.rmimvc.observer.IObservableRemoto;
import enums.FaseMano;
import java.rmi.RemoteException;
import java.util.List;
import java.util.UUID;
import enums.TipoJugada;

public interface IPartida extends IObservableRemoto {
    IJugador agregarJugador(String nombre, int fichasIniciales) throws RemoteException;
    void configurarPartida(boolean conLeyApertura, int apuestaBase) throws RemoteException;
    void iniciarPartida() throws RemoteException;

    void pasar(UUID idJugador) throws RemoteException;
    void igualar(UUID idJugador) throws RemoteException;
    void apostarOSubir(UUID idJugador, int montoSubida) throws RemoteException;
    void irAllIn(UUID idJugador) throws RemoteException;
    void retirarse(UUID idJugador) throws RemoteException;
    void descartarCartas(UUID idJugador, List<Integer> indices) throws RemoteException;
    void continuarSiguienteMano() throws RemoteException;
    void salirDeSala(UUID idJugador) throws RemoteException;
    void reiniciarSala() throws RemoteException;

    List<IJugador> getJugadores() throws RemoteException;
    IJugador getJugadorPorId(UUID id) throws RemoteException;
    IJugador getJugadorTurno() throws RemoteException;
    FaseMano getFaseActual() throws RemoteException;
    int getApuestaActual() throws RemoteException;
    int getBoteTotal() throws RemoteException;
    boolean isMesaAbierta() throws RemoteException;
    boolean isConLeyApertura() throws RemoteException;
    boolean puedeAbrir(UUID idJugador) throws RemoteException;
    List<ResultadoShowdown> getResultadosShowdown() throws RemoteException;
    List<String> obtenerTop5() throws RemoteException;
    List<Integer> getMontosPozos() throws RemoteException;
    String getUltimaAccion() throws RemoteException;
    TipoJugada getJugadaActual(UUID idJugador) throws RemoteException;
}