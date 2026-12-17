package ar.edu.unlu.poker;

import ar.edu.unlu.rmimvc.RMIMVCException;
import ar.edu.unlu.rmimvc.servidor.Servidor;
import java.rmi.RemoteException;
import java.util.Optional;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.control.Alert;
import javafx.scene.control.TextInputDialog;
import javafx.stage.Stage;
import modelo.Partida;

public class AppServidor extends Application {

    @Override
    public void start(Stage stage) {
        String ipLan = ConfigRed.obtenerIpRedLocal();

        TextInputDialog dialog = new TextInputDialog(ConfigRed.IP_LOOPBACK);
        dialog.setTitle("Servidor de Póker");
        dialog.setHeaderText("Póker - Servidor (Red local: " + ipLan + ")");
        dialog.setContentText("IP del Servidor (Enter para 127.0.0.1 o L para LAN):");

        Optional<String> resultado = dialog.showAndWait();
        if (resultado.isEmpty()) {
            Platform.exit();
            return;
        }

        String texto = resultado.get().trim();
        String ipServidor = texto.equalsIgnoreCase("L")
                ? ipLan
                : (texto.isEmpty() ? ConfigRed.IP_LOOPBACK : texto);

        System.setProperty("java.rmi.server.hostname", ipServidor);

        Partida modelo = new Partida();
        Servidor servidor = new Servidor(ipServidor, ConfigRed.PUERTO_SERVIDOR);

        try {
            servidor.iniciar(modelo);
            Alert alerta = new Alert(Alert.AlertType.INFORMATION);
            alerta.setTitle("Servidor de Póker");
            alerta.setHeaderText("Servidor iniciado");
            alerta.setContentText("Dirección: " + ipServidor + ":" + ConfigRed.PUERTO_SERVIDOR
                    + (ipServidor.equals(ConfigRed.IP_LOOPBACK)
                    ? "\nModo local (solo esta PC)."
                    : "\nModo red local. Compartí esta IP con los demás jugadores."));
            alerta.showAndWait();
        } catch (RemoteException | RMIMVCException e) {
            Alert error = new Alert(Alert.AlertType.ERROR);
            error.setTitle("Error");
            error.setHeaderText("Error al iniciar el servidor");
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
