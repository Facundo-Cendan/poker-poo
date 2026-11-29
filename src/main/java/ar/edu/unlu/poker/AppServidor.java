package ar.edu.unlu.poker;

import ar.edu.unlu.rmimvc.RMIMVCException;
import ar.edu.unlu.rmimvc.servidor.Servidor;
import java.rmi.RemoteException;
import java.util.Scanner;
import modelo.IPartida;
import modelo.Partida;

public class AppServidor {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        System.out.print("IP del Servidor [127.0.0.1]: ");
        String ip = sc.nextLine().trim();
        if (ip.isEmpty()) ip = "127.0.0.1";

        System.out.print("Puerto del Servidor [8888]: ");
        String portStr = sc.nextLine().trim();
        int port = portStr.isEmpty() ? 8888 : Integer.parseInt(portStr);

        IPartida partida = new Partida();
        Servidor servidor = new Servidor(ip, port);

        try {
            servidor.iniciar(partida);
            System.out.println("Servidor de Póker iniciado en " + ip + ":" + port);
            System.out.println("Presiona ENTER para detener el servidor...");
            sc.nextLine();
            System.exit(0);
        } catch (RemoteException | RMIMVCException e) {
            System.err.println("Error al iniciar servidor: " + e.getMessage());
        }
    }
}