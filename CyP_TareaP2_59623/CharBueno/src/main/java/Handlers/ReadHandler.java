package Handlers;

import java.io.IOException;
import java.net.Socket;
import java.net.SocketException;
import java.util.logging.Level;
import java.util.logging.Logger;

public class ReadHandler extends Handler implements Runnable {

    private String messageRx = "_";

    public ReadHandler(Socket socket) {
        super(socket);
    }

    @Override
    public void run() {
        try {
            // El bucle ahora comprueba la bandera 'running'
            while (running && !messageRx.equalsIgnoreCase("/exit")) {

                // in.ready() es bueno, pero in.readLine() es donde se bloquea
                // esperando datos.
                messageRx = in.readLine(); // Esto se bloqueará

                if (messageRx == null) {
                    // El servidor cerró la conexión
                    System.out.println("El servidor cerró la conexión.");
                    break;
                }

                System.out.println("servidor: " + messageRx);
            }
        } catch (SocketException e) {
            // Esto es ESPERADO cuando el cliente cierra el socket para reconectar
            if (running) { // Si 'running' es true, fue inesperado
                System.err.println("Conexión perdida (SocketException): " + e.getMessage());
            } else {
                // Si 'running' es false, es un cierre normal para reconexión
                System.out.println("Socket cerrado para reconexión.");
            }
        } catch (IOException ex) {
            if(running) {
                Logger.getLogger(ReadHandler.class.getName()).log(Level.SEVERE, "Error de lectura", ex);
            }
        } finally {
            dismiss(); // Llama al dismiss() modificado
            System.out.println("ReadHandler detenido.");
        }
    }
}