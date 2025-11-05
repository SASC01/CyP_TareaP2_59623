package Handlers;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.logging.Level;
import java.util.logging.Logger;

public class Handler {

    protected Socket socket;
    protected BufferedReader in;
    protected PrintWriter out;

    // Bandera volátil para controlar el estado del hilo desde otras clases
    protected volatile boolean running = true;

    // Constructor obsoleto eliminado
    // public Handler(Socket socket, String IP){ ... }

    public Handler(Socket socket) {
        this.socket = socket;
        try {
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream()));
        } catch (IOException ex) {
            Logger.getLogger(Handler.class.getName()).log(Level.SEVERE, "Error al inicializar streams", ex);
        }
    }

    /**
     * Señal para detener la ejecución del bucle run().
     */
    public void stopRunning() {
        this.running = false;
    }

    /**
     * Cierra los recursos (streams y socket) sin matar la aplicación.
     */
    public void dismiss() {
        // Marcamos como no-corriendo
        stopRunning();

        System.out.println("Cerrando recursos del handler...");
        try {
            if (in != null) in.close();
            if (out != null) out.close();
            if (socket != null && !socket.isClosed()) socket.close();

            // ¡¡¡ELIMINADO!!!
            // System.exit(0); // <-- Esto mataba la aplicación.

        } catch (IOException ex) {
            Logger.getLogger(WriteHandler.class.getName()).log(Level.WARNING, "Error al cerrar socket/streams", ex);
        }
    }
}