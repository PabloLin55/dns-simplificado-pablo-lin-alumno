package org.example;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;

public class Servidor {
    public static void main(String[] args) {

        ArrayList<GestionCliente> gestionClientes = new ArrayList<>();
        while (true) {
            gestionClientes.removeIf(gestionCliente -> !gestionCliente.isAlive());
            if (gestionClientes.size() < 5) {
                try (ServerSocket serverSocket = new ServerSocket(5000)) {
                    System.out.println("Esperando Conexión...");
                    Socket socket = serverSocket.accept();
                    System.out.println("Conectado");
                    GestionCliente gestionCliente = new GestionCliente(socket);
                    gestionCliente.start();
                    gestionClientes.add(gestionCliente);
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }
        }

    }
}
