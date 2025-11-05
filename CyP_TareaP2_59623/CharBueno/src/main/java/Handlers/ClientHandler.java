package Handlers;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.net.SocketException;
import java.util.Set;

public class ClientHandler implements Runnable {

    private final Socket socket;
    private final Set<ClientHandler> clients;
    private BufferedReader in;
    private PrintWriter out; // Habilitamos autoFlush en el constructor

    public String username = "";

    /**
     * Constructor: Inicializa el handler con el socket del cliente y la lista
     * de todos los clientes.
     */
    public ClientHandler(Socket clientSocket, Set<ClientHandler> clients) {
        this.socket = clientSocket;
        this.clients = clients;
    }

    /**
     * Método principal del hilo: Maneja toda la lógica de conexión, escucha de
     * mensajes y desconexión.
     */
    @Override
    public void run() {

        try {
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            // 'true' en el constructor de PrintWriter habilita autoFlush
            out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream()), true);

            // Eliminamos el Thread.sleep(500), no es garantía

            out.println("se ha establecido la conexión");
            out.println("introduce tu nombre de usuario:");

            // --- MODIFICACIÓN 1: Eliminamos busy-waiting para el username ---
            // El bucle 'while(username.isEmpty())' con 'in.ready()' es ineficiente.
            // Simplemente leemos la línea. Se bloqueará hasta que el usuario la envíe.
            username = in.readLine();
            if (username == null || username.trim().isEmpty()) {
                username = "Invitado_" + (int)(Math.random() * 1000); // Nombre por defecto si está vacío o nulo
            }
            username = username.trim();

            System.err.println(username + " se ha unido al chat.");
            globalMessage("**" + username + "** se ha unido al chat.", this);


            // --- MODIFICACIÓN 2: Eliminamos busy-waiting para mensajes ---
            String inputMessage;

            // in.readLine() se bloqueará hasta que llegue un mensaje.
            // Si el cliente se desconecta, lanzará una excepción o devolverá null.
            while ((inputMessage = in.readLine()) != null) {

                inputMessage = inputMessage.trim();

                if (inputMessage.startsWith("/exit")) {
                    break;
                } else if (inputMessage.equalsIgnoreCase("/list-users")) {
                    listConnectedUsers();
                } else if (inputMessage.startsWith("/change-userName ")) {
                    String newUsername = inputMessage.substring(17).trim();
                    ChangeUserName(newUsername);
                } else if (inputMessage.startsWith("/send-msg ")) {
                    String[] parts = inputMessage.split(" ", 3);
                    if (parts.length == 3) {
                        privateMessage(parts[1], parts[2]);
                    } else {
                        out.println("Uso: /send-msg <usuario> <mensaje>");
                    }
                } else if (inputMessage.startsWith("/global-msg ")) {
                    String message = inputMessage.substring(12).trim();
                    globalMessage(message, this);
                } else if (!inputMessage.isEmpty()) {
                    globalMessage(inputMessage, this);
                }
                // Si inputMessage es vacío, simplemente lo ignoramos y esperamos el siguiente
            }

            // Si salimos del bucle (por /exit o desconexión), cerramos.
            System.err.println(username + " se ha desconectado.");
            globalMessage("**" + username + "** ha abandonado el chat.", this);

        } catch (SocketException e) {
            // Esto es normal si el cliente se desconecta abruptamente (para reconectar)
            System.err.println(username + " (IP: " + socket.getInetAddress() + ") se desconectó inesperadamente.");
        } catch (IOException ex) {
            System.getLogger(ClientHandler.class.getName()).log(System.Logger.Level.WARNING, "Error de I/O con " + username, ex);
        } catch (Exception ex) {
            System.getLogger(ClientHandler.class.getName()).log(System.Logger.Level.ERROR, "Error inesperado en el hilo del cliente " + username, ex);
        } finally {
            // Lógica de limpieza
            clients.remove(this);
            try {
                if (socket != null && !socket.isClosed()) {
                    socket.close();
                }
            } catch (IOException e) {
                System.err.println("Error al cerrar el socket: " + e.getMessage());
            }
        }
    }

    /**
     * Función para cambiar el nombre de usuario (comando /change-userName).
     */
    public void ChangeUserName(String newUsername) {
        if (newUsername.isEmpty()) {
            out.println("Error: El nombre de usuario no puede estar vacío.");
            return;
        }
        String oldUsername = this.username;
        this.username = newUsername;

        String notification = String.format("[Servidor]: El usuario **%s** ha cambiado su nombre a **%s**.", oldUsername, newUsername);
        globalMessage(notification, null);
        out.println("Tu nombre de usuario ha sido cambiado a: **" + newUsername + "**");
        System.err.println(oldUsername + " cambió su nombre a " + newUsername);
    }

    /**
     * Función para enviar un mensaje privado a un usuario específico (comando
     * /send-msg).
     */
    public void privateMessage(String targetUsername, String message) {
        boolean found = false;
        String formattedMessage = String.format("(Privado de %s): %s", this.username, message);

        for (ClientHandler client : clients) {
            if (client.username.equalsIgnoreCase(targetUsername)) {
                client.out.println(formattedMessage);
                found = true;
                break;
            }
        }

        if (found) {
            out.println("Mensaje privado enviado a " + targetUsername);
        } else {
            out.println("Error: El usuario '" + targetUsername + "' no está en línea o no existe.");
        }
    }

    /**
     * Función para enviar un mensaje a todos los clientes conectados (excepto al
     * emisor).
     */
    public void globalMessage(String message, ClientHandler sender) {
        String formattedMessage = sender == null
                ? message // Mensaje del servidor (sin remitente)
                : String.format("%s: %s", sender.username, message);

        for (ClientHandler client : clients) {
            if (sender == null || !client.equals(sender)) {
                client.out.println(formattedMessage);
            }
        }

        // Ya no enviamos "Mensaje global enviado..." al remitente,
        // el cliente ya muestra "me: ..."

        if (sender != null) {
            System.out.println("Mensaje global de " + sender.username);
        } else {
            System.out.println("Notificación del Servidor enviada.");
        }
    }

    /**
     * Función para mostrar al cliente una lista de todos los usuarios
     * conectados (comando /list-users).
     */
    public void listConnectedUsers() {
        StringBuilder userList = new StringBuilder();
        userList.append("--- Usuarios Conectados (").append(clients.size()).append(") ---\n");

        for (ClientHandler client : clients) {
            userList.append("- ").append(client.username);

            if (client.equals(this)) {
                userList.append(" (Tú)");
            }
            userList.append("\n");
        }
        userList.append("------------------------------------------");

        out.println(userList.toString());
    }
}