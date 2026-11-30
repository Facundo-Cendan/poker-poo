package ar.edu.unlu.poker;

import ar.edu.unlu.rmimvc.RMIMVCException;
import ar.edu.unlu.rmimvc.cliente.Cliente;
import controlador.Controlador;
import java.rmi.RemoteException;
import java.util.Optional;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.TextInputDialog;
import javafx.stage.Stage;
import vista.VistaGrafica;

public class AppClienteGrafica extends Application {

    @Override
    public void start(Stage stage) throws Exception {
        TextInputDialog dialog = new TextInputDialog(ConfigRed.IP_LOOPBACK);
        dialog.setTitle("Conexión al Servidor");
        dialog.setHeaderText("Póker");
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
        System.out.println("Iniciando Cliente Gráfico en " + ipCliente + ":" + puertoCliente
                + " -> Servidor " + ipServidor + ":" + ConfigRed.PUERTO_SERVIDOR);

        FXMLLoader fxmlLoader = new FXMLLoader(getClass().getResource("/vista/vista-grafica.fxml"));
        Scene scene = new Scene(fxmlLoader.load(), 1280, 720);

        VistaGrafica vista = fxmlLoader.getController();
        Controlador controlador = new Controlador();
        controlador.setVista(vista);
        vista.setControlador(controlador);

        Cliente cliente = new Cliente(ipCliente, puertoCliente, ipServidor, ConfigRed.PUERTO_SERVIDOR);

        try {
            cliente.iniciar(controlador);
            vista.iniciar();
        } catch (RemoteException | RMIMVCException e) {
            System.err.println("Error al conectar con el servidor: " + e.getMessage());
        }

        stage.setTitle("Póker - Puerto " + puertoCliente);
        stage.setScene(scene);
        stage.setMaximized(true);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}