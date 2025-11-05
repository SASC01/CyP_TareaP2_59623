package concurrentChat;

import Handlers.WriteHandler;
import Handlers.ReadHandler;
import java.io.IOException;
import java.net.Socket;
import java.util.Scanner;

public class Cliente {

    // El socket sigue siendo estático para que los Handlers (desde otro hilo)
    // puedan solicitar una reconexión a esta clase.
    public static Socket conection = null;

    // Hacemos estáticos los Handlers y Threads para poder controlarlos
    // desde el método estático requestReconnection
    private static WriteHandler writer;
    private static ReadHandler reader;
    private static Thread writeThread;
    private static Thread readThread;

    public static void main(String[] args) throws IOException {

        Scanner scanner = new Scanner(System.in);

        System.out.println("Introduce el comando 'start-conection' para iniciar:");
        String command = scanner.nextLine();

        if (command.equalsIgnoreCase("start-conection")) {
            System.out.println("IP (e.g., localhost o 127.0.0.1):");
            String address = scanner.nextLine();
            if (address.isEmpty()) address = "localhost"; // Default

            System.out.println("Puerto (e.g., 8080):");
            int port;
            try {
                port = Integer.parseInt(scanner.nextLine());
            } catch (NumberFormatException e) {
                System.err.println("Puerto inválido. Usando el puerto por defecto 8080.");
                port = 8080;
            }

            // Iniciar la conexión y los hilos por primera vez
            if (StartConection(port, address)) {
                startThreads();
            } else {
                System.err.println("Fallo al conectar. Terminando.");
            }

        } else {
            System.err.println("Comando no reconocido. Terminando aplicación.");
        }
    }

    /**
     * Intenta establecer una conexión con el servidor.
     * @return true si la conexión fue exitosa, false en caso contrario.
     */
    public static boolean StartConection(int port, String address) {
        try {
            System.out.println("Intentando conectar a " + address + ":" + port + "...");
            conection = new Socket(address, port);
            System.out.println("Conexión establecida con éxito.");
            return true;
        } catch (IOException ex) {
            System.err.println("Error de conexión: " + ex.getMessage());
            conection = null;
            return false;
        }
    }

    /**
     * Crea e inicia los hilos de lectura y escritura para el socket 'conection' actual.
     */
    public static void startThreads() {
        if (conection == null || !conection.isConnected()) {
            System.err.println("No se pueden iniciar hilos, no hay conexión activa.");
            return;
        }

        System.out.println("Iniciando hilos de lectura y escritura...");
        writer = new WriteHandler(conection);
        reader = new ReadHandler(conection);

        writeThread = new Thread(writer);
        readThread = new Thread(reader);

        writeThread.start();
        readThread.start();
    }

    /**
     * Detiene de forma segura los hilos de lectura y escritura actuales.
     */
    public static void stopThreads() {
        System.out.println("Deteniendo hilos actuales...");

        // 1. Indicar a los hilos que dejen de ejecutarse
        if (reader != null) reader.stopRunning();
        if (writer != null) writer.stopRunning();

        // 2. Cerrar el socket. Esto interrumpirá la espera (bloqueo)
        // del ReadHandler (in.readLine()) y el WriteHandler (scanner.nextLine()
        // no se interrumpe, pero la flag 'running' lo detendrá).
        if (conection != null) {
            try {
                conection.close();
            } catch (IOException e) {
                System.err.println("Error cerrando socket: " + e.getMessage());
            }
        }

        // 3. Esperar a que los hilos mueran (join)
        try {
            if (readThread != null) readThread.join();
            if (writeThread != null) writeThread.join();
        } catch (InterruptedException e) {
            System.err.println("Hilos interrumpidos mientras se esperaba: " + e.getMessage());
        }
        System.out.println("Hilos detenidos.");
    }

    /**
     * Orquesta la reconexión. Este método es llamado por el WriteHandler.
     */
    public static void requestReconnection(String newAddress, int newPort) {
        System.out.println("\n--- INICIANDO RECONEXIÓN ---");

        // 1. Detener todo lo actual
        stopThreads();

        // 2. Intentar nueva conexión
        if (StartConection(newPort, newAddress)) {
            // 3. Si es exitosa, iniciar nuevos hilos
            startThreads();
        } else {
            System.err.println("Fallo al reconectar. La aplicación terminará.");
            // Si falla la reconexión, ahora sí terminamos.
            System.exit(1);
        }
    }
}