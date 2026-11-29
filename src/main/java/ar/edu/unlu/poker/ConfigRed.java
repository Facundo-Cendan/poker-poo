package ar.edu.unlu.poker;

import java.io.IOException;
import java.net.ServerSocket;

public class ConfigRed {
    public static final String IP_LOCAL = "127.0.0.1";
    public static final String IP_SERVIDOR = "127.0.0.1";
    public static final int PUERTO_SERVIDOR = 8888;
    private static final int PUERTO_CLIENTE_BASE = 9991;

    public static int obtenerPuertoClienteLibre() {
        int puerto = PUERTO_CLIENTE_BASE;
        while (puerto < 65535) {
            try (ServerSocket socket = new ServerSocket(puerto)) {
                socket.setReuseAddress(true);
                return puerto;
            } catch (IOException e) {
                puerto++; // Si está ocupado (ej. 9991), prueba el siguiente (9992)
            }
        }
        throw new RuntimeException("No se encontró ningún puerto libre para el cliente.");
    }
}