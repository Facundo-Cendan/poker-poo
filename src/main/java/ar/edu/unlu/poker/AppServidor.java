package ar.edu.unlu.poker;

import ar.edu.unlu.rmimvc.RMIMVCException;
import ar.edu.unlu.rmimvc.servidor.Servidor;
import java.rmi.RemoteException;
import java.util.Scanner;
import modelo.Partida;

public class AppServidor {
    public static void main(String[] args) {
        String ipLan = ConfigRed.obtenerIpRedLocal();
        Scanner sc = new Scanner(System.in);

        System.out.println("==================================================");
        System.out.println(" IP Red Local detectada: " + ipLan);
        System.out.print(" Presiona [Enter] para jugar en esta PC (127.0.0.1) o escribe [L] para red local: ");
        String opcion = sc.nextLine().trim();

        String ipServidor = opcion.equalsIgnoreCase("L")
                ? ipLan
                : (opcion.isEmpty() ? ConfigRed.IP_LOOPBACK : opcion);

        System.setProperty("java.rmi.server.hostname", ipServidor);

        Partida modelo = new Partida();
        Servidor servidor = new Servidor(ipServidor, ConfigRed.PUERTO_SERVIDOR);

        try {
            servidor.iniciar(modelo);
            System.out.println("Servidor de Póker iniciado en " + ipServidor + ":" + ConfigRed.PUERTO_SERVIDOR);
            if (ipServidor.equals(ConfigRed.IP_LOOPBACK)) {
                System.out.println("Modo local activo (solo para clientes en esta misma PC).");
            } else {
                System.out.println("Modo red local activo. Comparte esta IP (" + ipServidor + ") con los demás jugadores.");
            }
        } catch (RemoteException | RMIMVCException e) {
            System.err.println("Error al iniciar el servidor: " + e.getMessage());
        }
    }
}