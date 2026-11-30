package ar.edu.unlu.poker;

import java.io.IOException;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.ServerSocket;
import java.util.Enumeration;

public class ConfigRed {
    public static final String IP_LOOPBACK = "127.0.0.1";
    public static final int PUERTO_SERVIDOR = 8888;
    private static final int PUERTO_CLIENTE_BASE = 9991;

    public static int obtenerPuertoClienteLibre() {
        int puerto = PUERTO_CLIENTE_BASE;
        while (puerto < 65535) {
            try (ServerSocket socket = new ServerSocket(puerto)) {
                socket.setReuseAddress(true);
                return puerto;
            } catch (IOException e) {
                puerto++;
            }
        }
        throw new RuntimeException("No se encontró ningún puerto libre para el cliente.");
    }

    public static String obtenerIpRedLocal() {
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces.hasMoreElements()) {
                NetworkInterface iface = interfaces.nextElement();
                if (!iface.isUp() || iface.isLoopback() || iface.isVirtual()) continue;

                Enumeration<InetAddress> direcciones = iface.getInetAddresses();
                while (direcciones.hasMoreElements()) {
                    InetAddress addr = direcciones.nextElement();
                    if (addr instanceof Inet4Address && !addr.isLoopbackAddress()) {
                        return addr.getHostAddress();
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return IP_LOOPBACK;
    }

    public static String resolverIpClienteParaServidor(String ipServidor) {
        if (ipServidor == null || ipServidor.isBlank()
                || ipServidor.equals("127.0.0.1") || ipServidor.equalsIgnoreCase("localhost")) {
            return IP_LOOPBACK;
        }
        return obtenerIpRedLocal();
    }
}