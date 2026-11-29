package ar.edu.unlu.poker;

import ar.edu.unlu.rmimvc.RMIMVCException;
import ar.edu.unlu.rmimvc.cliente.Cliente;
import controlador.Controlador;
import java.rmi.RemoteException;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;
import vista.VistaGrafica;

public class AppClienteGrafica extends Application {

    @Override
    public void start(Stage stage) throws Exception {
        int puertoCliente = ConfigRed.obtenerPuertoClienteLibre();
        System.out.println("Iniciando Cliente Gráfico en " + ConfigRed.IP_LOCAL + ":" + puertoCliente
                + " -> Servidor " + ConfigRed.IP_SERVIDOR + ":" + ConfigRed.PUERTO_SERVIDOR);

        FXMLLoader fxmlLoader = new FXMLLoader(getClass().getResource("/vista/vista-grafica.fxml"));
        Scene scene = new Scene(fxmlLoader.load(), 1280, 720);

        VistaGrafica vista = fxmlLoader.getController();
        Controlador controlador = new Controlador();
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

        stage.setTitle("Póker Cerrado (Fournier) - Puerto " + puertoCliente);
        stage.setScene(scene);
        stage.setMaximized(true);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}