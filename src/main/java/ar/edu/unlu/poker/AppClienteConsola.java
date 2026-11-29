package ar.edu.unlu.poker;

import ar.edu.unlu.rmimvc.RMIMVCException;
import ar.edu.unlu.rmimvc.cliente.Cliente;
import controlador.Controlador;
import java.rmi.RemoteException;
import vista.VistaConsola;

public class AppClienteConsola {
    public static void main(String[] args) {
        int puertoCliente = ConfigRed.obtenerPuertoClienteLibre();
        System.out.println("Iniciando Cliente Consola en " + ConfigRed.IP_LOCAL + ":" + puertoCliente
                + " -> Servidor " + ConfigRed.IP_SERVIDOR + ":" + ConfigRed.PUERTO_SERVIDOR);

        Controlador controlador = new Controlador();
        VistaConsola vista = new VistaConsola();
        controlador.setVista(vista);
        vista.setControlador(controlador);

        Cliente cliente = new Cliente(
                ConfigRed.IP_LOCAL,
                puertoCliente,
                ConfigRed.IP_SERVIDOR,
                ConfigRed.PUERTO_SERVIDOR
        );

        try {
            cliente.iniciar(controlador);
            vista.iniciar();
        } catch (RemoteException | RMIMVCException e) {
            System.err.println("Error al conectar con el servidor: " + e.getMessage());
        }
    }
}