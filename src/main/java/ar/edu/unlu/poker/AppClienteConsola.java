package ar.edu.unlu.poker;

import ar.edu.unlu.rmimvc.RMIMVCException;
import ar.edu.unlu.rmimvc.cliente.Cliente;
import controlador.Controlador;
import java.rmi.RemoteException;
import java.util.Scanner;
import vista.VistaConsola;

public class AppClienteConsola {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        System.out.print("IP del Servidor [Enter para 127.0.0.1]: ");
        String entrada = sc.nextLine().trim();

        String ipServidor = entrada.isEmpty() ? ConfigRed.IP_LOOPBACK : entrada;
        String ipCliente = ConfigRed.resolverIpClienteParaServidor(ipServidor);
        int puertoCliente = ConfigRed.obtenerPuertoClienteLibre();

        System.setProperty("java.rmi.server.hostname", ipCliente);
        System.out.println("Iniciando Cliente Consola en " + ipCliente + ":" + puertoCliente
                + " -> Servidor " + ipServidor + ":" + ConfigRed.PUERTO_SERVIDOR);

        Controlador controlador = new Controlador();
        VistaConsola vista = new VistaConsola();
        controlador.setVista(vista);
        vista.setControlador(controlador);

        Cliente cliente = new Cliente(ipCliente, puertoCliente, ipServidor, ConfigRed.PUERTO_SERVIDOR);

        try {
            cliente.iniciar(controlador);
            vista.iniciar();
        } catch (RemoteException | RMIMVCException e) {
            System.err.println("Error al conectar con el servidor: " + e.getMessage());
        }
    }
}