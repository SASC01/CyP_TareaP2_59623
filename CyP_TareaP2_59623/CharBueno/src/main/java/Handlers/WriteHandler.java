package Handlers;

import concurrentChat.Cliente; // Importamos la clase Cliente

import java.net.Socket;
import java.util.Scanner;

public class WriteHandler extends Handler implements Runnable {

    private String messageTx = "_";

    public WriteHandler(Socket socket) {
        super(socket);
    }

    @Override
    public void run() {
        Scanner messageScanner = new Scanner(System.in);

        // El bucle ahora comprueba la bandera 'running'
        while (running && out != null && !messageTx.equalsIgnoreCase("/exit")) {

            // Usamos hasNextLine para evitar que se bloquee si System.in se cierra
            if (!messageScanner.hasNextLine()) {
                break;
            }

            messageTx = messageScanner.nextLine();

            // --- INICIO DE NUEVA LÓGICA ---
            if (messageTx.startsWith("/reconnect ")) {
                String[] parts = messageTx.split(" ");
                if (parts.length == 3) {
                    try {
                        String newIp = parts[1];
                        int newPort = Integer.parseInt(parts[2]);

                        // Llamamos al orquestador en la clase Cliente
                        Cliente.requestReconnection(newIp, newPort);

                        // Rompemos el bucle para que este hilo termine
                        break;

                    } catch (NumberFormatException e) {
                        System.out.println("Comando inválido. Uso: /reconnect <ip> <puerto>");
                    }
                } else {
                    System.out.println("Comando inválido. Uso: /reconnect <ip> <puerto>");
                }
                // --- FIN DE NUEVA LÓGICA ---

            } else if (messageTx.equalsIgnoreCase("/exit")) {
                out.print(messageTx + "\r\n"); // Enviar /exit al servidor
                out.flush();
                break; // Romper el bucle para que este hilo termine

            } else {
                // Enviar mensaje normal
                out.print(messageTx + "\r\n");
                System.out.println("me: " + messageTx);
                out.flush();
            }
        }

        // No cerramos el 'messageScanner' aquí porque eso cerraría System.in
        // y no podríamos volver a leer de la consola tras la reconexión.

        dismiss(); // Llama al dismiss() modificado (solo cierra socket/streams)
        System.out.println("WriteHandler detenido.");
    }
}