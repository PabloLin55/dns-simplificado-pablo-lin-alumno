package org.example;

import java.io.*;
import java.net.Socket;
import java.util.Scanner;

public class Cliente {
    public static void main(String[] args) {
        try (Socket socket = new Socket("localhost", 5000)) {

            BufferedReader reader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            PrintWriter writer = new PrintWriter(socket.getOutputStream(), true);
            Scanner sc = new Scanner(System.in);
            while (true) {
                String mensaje = sc.nextLine();
                writer.println(mensaje);
                if (mensaje.equalsIgnoreCase("exit")) {
                    break;
                }
                String mensajeRecibido;
                while ((mensajeRecibido = reader.readLine()) != null) {
                    System.out.println(mensajeRecibido);
                }
            }


        } catch(IOException e) {
            throw new RuntimeException(e);
        }
    }
}
