package ar.edu.unlu.poker;

import ar.edu.unlu.rmimvc.RMIMVCException;
import ar.edu.unlu.rmimvc.cliente.Cliente;
import controlador.Controlador;
import java.rmi.RemoteException;
import java.util.Optional;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.control.Alert;
import javafx.scene.control.TextInputDialog;
import javafx.stage.Stage;
import vista.VistaConsola;

public class AppClienteConsola extends Application {

    @Override
    public void start(Stage stage) {
        TextInputDialog dialog = new TextInputDialog(ConfigRed.IP_LOOPBACK);
        dialog.setTitle("Conexión al Servidor");
        dialog.setHeaderText("Póker - Consola");
        dialog.setContentText("IP del Servidor (Enter para jugar en esta PC):");

        Optional<String> resultado = dialog.showAndWait();
        if (resultado.isEmpty()) {
            Platform.exit();
            return;
        }

        String ipServidor = resultado.get().trim().isEmpty()
                ? ConfigRed.IP_LOOPBACK
                : resultado.get().trim();
        String ipCliente = ConfigRed.resolverIpClienteParaServidor(ipServidor);
        int puertoCliente = ConfigRed.obtenerPuertoClienteLibre();

        System.setProperty("java.rmi.server.hostname", ipCliente);

        Controlador controlador = new Controlador();
        VistaConsola vista = new VistaConsola();
        controlador.setVista(vista);
        vista.setControlador(controlador);

        Cliente cliente = new Cliente(ipCliente, puertoCliente, ipServidor, ConfigRed.PUERTO_SERVIDOR);

        try {
            cliente.iniciar(controlador);
            vista.iniciar();
        } catch (RemoteException | RMIMVCException e) {
            Alert error = new Alert(Alert.AlertType.ERROR);
            error.setTitle("Error de conexión");
            error.setHeaderText("No se pudo conectar con el servidor");
            error.setContentText(e.getMessage());
            error.showAndWait();
            Platform.exit();
            System.exit(1);
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
