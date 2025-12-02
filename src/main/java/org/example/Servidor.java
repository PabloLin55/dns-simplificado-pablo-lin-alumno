package org.example;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

public class Servidor {
    public static void main(String[] args) {
        try {
            File archivoDNS = new File("archivoDNS");
            if (archivoDNS.exists()) {
                HashMap<String, List<Registro>> hashMapDNS = new HashMap<>();
                BufferedReader reader = new BufferedReader(new FileReader(archivoDNS));
                String linea;
                while ((linea = reader.readLine()) != null) {
                    //para futuro -> si esta clave esta en e, hashmap, entonces dame su lista para ñadir otro regsitro.
                    String[] infoDNS = linea.split("   ");
                    Registro registro = new Registro(infoDNS[1], infoDNS[2]);
                    ArrayList<Registro> listaRegistros = new ArrayList<>();
                    listaRegistros.add(registro);
                    hashMapDNS.put(infoDNS[0], listaRegistros);
                }
                try (ServerSocket serverSocket = new ServerSocket(5000)) {
                    while (true) {
                        try {
                            System.out.println("Esperando Conexión...");
                            Socket socket = serverSocket.accept();
                            System.out.println("Conectado");

                            BufferedReader readerSocket = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                            PrintWriter writerSocket = new PrintWriter(socket.getOutputStream(), true);

                            String mensajeRecibido;

                            while ((mensajeRecibido = readerSocket.readLine()) != null && !socket.isClosed()) {

                                try {
                                    if (mensajeRecibido.matches("^LOOKUP [A-Z] .+$")) {
                                        String[] infoDNS = mensajeRecibido.split(" ");
                                        List<Registro> registros = hashMapDNS.get(infoDNS[2]);
                                        boolean encontrado = false;
                                        for (Registro registro : registros) {
                                            if (registro.getTipo().equals(infoDNS[1])) {
                                                writerSocket.println("200 " + registro.getValor());
                                                encontrado = true;
                                            }
                                        }
                                        if (!encontrado) {writerSocket.println("404 Not Found");}
                                    } else if (mensajeRecibido.equalsIgnoreCase("list")) {
                                        writerSocket.println("150 Inicio listado");
                                        for (HashMap.Entry<String, List<Registro>> entry : hashMapDNS.entrySet()) {
                                            StringBuilder mensajeAMandar = new StringBuilder();
                                            mensajeAMandar.append(entry.getKey()).append(" ");
                                            for (Registro registro : entry.getValue()) {
                                                mensajeAMandar.append(registro.getTipo()).append(" ").append(registro.getValor());
                                                writerSocket.println(entry.getKey() + " " + mensajeAMandar);
                                            }
                                        }
                                        writerSocket.println("226 Fin listado");

                                    } else if (mensajeRecibido.equalsIgnoreCase("EXIT")) {
                                        System.out.println("hola");
                                        socket.close();
                                    } else {writerSocket.println("400 BAD REQUEST");}
                                } catch (Exception e) {
                                    writerSocket.println("500 Server Error");
                                    e.printStackTrace();
                                }
                            }
                        } catch (IOException e) {
                            System.out.println("Cliente ha salido...");
                        }
                    }
                } catch (IOException e) {
                    System.out.println("cliente fuera");
                }
            } else {
                System.out.println("El archivo DNS no existe.");
            }

        } catch(IOException e) {
            e.printStackTrace();
        }
    }
}
