package org.example;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Servidor {
    public static void main(String[] args) {
            HashMap<String, List<Registro>> hashMapDNS = obtenerRegistrosDNS();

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

                            mensajeRecibido = limpiarConRegex(mensajeRecibido);

                            try {
                                if (mensajeRecibido.matches("^LOOKUP [A-Z]+ .+$")) {
                                    responderLookUp(hashMapDNS, writerSocket, mensajeRecibido);
                                } else if (mensajeRecibido.equalsIgnoreCase("list")) {
                                    enviarLista(hashMapDNS, writerSocket);
                                } else if (mensajeRecibido.matches("^REGISTER .+ (A|MX|CNAME) .+$")) {
                                    introducirRegistro(mensajeRecibido, writerSocket, hashMapDNS);
                                    hashMapDNS = obtenerRegistrosDNS();
                                } else if (mensajeRecibido.equalsIgnoreCase("EXIT")) {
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
    }

    public static void enviarLista(HashMap<String, List<Registro>> hashMapDNS, PrintWriter writerSocket) {
        writerSocket.println("150 Inicio listado");
        for (HashMap.Entry<String, List<Registro>> entry : hashMapDNS.entrySet()) {
            for (Registro registro : entry.getValue()) {
                StringBuilder mensajeAMandar = new StringBuilder();
                mensajeAMandar.append(entry.getKey()).append(" ");
                mensajeAMandar.append(" ").append(registro.getTipo()).append(" ").append(registro.getValor());
                writerSocket.println(mensajeAMandar);
            }

        }
        writerSocket.println("226 Fin listado");
    }

    public static void responderLookUp(HashMap<String, List<Registro>> hashMapDNS, PrintWriter writerSocket, String mensajeRecibido) {
        try {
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
        } catch (NullPointerException e) {
            writerSocket.println("404 Not Found");
        }
    }

    public static HashMap<String, List<Registro>> obtenerRegistrosDNS() {
    try {
        File archivoDNS = new File("archivoDNS");
            HashMap<String, List<Registro>> hashMapDNS = new HashMap<>();
            BufferedReader reader = new BufferedReader(new FileReader(archivoDNS));
            String linea;
            while ((linea = reader.readLine()) != null) {
                String[] infoDNS = linea.split("\\s+");
                if (hashMapDNS.containsKey(infoDNS[0])) {
                    List<Registro> listaRegistros = hashMapDNS.get(infoDNS[0]);
                    listaRegistros.add(new Registro(infoDNS[1], infoDNS[2]));
                    hashMapDNS.put(infoDNS[0], listaRegistros);
                } else {
                    Registro registro = new Registro(infoDNS[1], infoDNS[2]);
                    ArrayList<Registro> listaRegistros = new ArrayList<>();
                    listaRegistros.add(registro);
                    hashMapDNS.put(infoDNS[0], listaRegistros);
                }
            }
        return hashMapDNS;
    } catch (IOException e) {
        System.out.println("El archivo DNS no existe.");
        throw new RuntimeException();
        }
    }

    // Versión alternativa con Regex (más concisa)
    public static String limpiarConRegex(String mensajeRecibido) {
        if (mensajeRecibido == null) return "";

        // Eliminar secuencias ANSI completas (ESC[....X)
        String sinANSI = mensajeRecibido.replaceAll("\\x1B\\[[0-9;]*[A-Za-z]", "");
        sinANSI = sinANSI.replaceAll("\\x1B\\[[0-9;]*~", ""); // Para teclas como F1-F12

        // Eliminar ESC individual seguido de cualquier cosa (secuencias cortas)
        sinANSI = sinANSI.replaceAll("\\x1B.", "");

        // Procesar backspaces manualmente
        StringBuilder sb = new StringBuilder();
        for (char c : sinANSI.toCharArray()) {
            if (c == '\b' || c == 0x7F) {
                if (sb.length() > 0) {
                    sb.deleteCharAt(sb.length() - 1);
                }
            } else if (c >= 0x20 || c == '\n' || c == '\r' || c == '\t') {
                sb.append(c);
            }
            // Ignorar otros caracteres de control
        }

        return sb.toString();
    }

    public static void introducirRegistro(String mensajeRecibido, PrintWriter writerSocket, HashMap<String, List<Registro>> hashMapDNS) {
        File archivoDNS = new File("archivoDNS");
        try (FileWriter fileWriter = new FileWriter(archivoDNS, true)) {
             String[] infoDNS = mensajeRecibido.split("\\s+");
             StringBuilder registro = new StringBuilder();
             registro.append(infoDNS[1]).append(" ").append(infoDNS[2]).append(" ").append(infoDNS[3]).append("\n");
             boolean cnameRepetido = false;
             boolean registroRepetido = false;
             for (Map.Entry<String, List<Registro>> entry : hashMapDNS.entrySet()) {
                 if (infoDNS[1].equals(entry.getKey())) {
                     for (Registro r: entry.getValue()) {
                         if (r.getTipo().equals(infoDNS[2]) && r.getValor().equals(infoDNS[3])) {
                             registroRepetido = true;
                         }
                         if (r.getTipo().equals("CNAME") && infoDNS[2].equals("CNAME")) {
                             cnameRepetido = true;
                         }
                     }
                 }
             }
             if (!cnameRepetido && !registroRepetido) {
                 fileWriter.write(registro.toString());
                 writerSocket.println("200 Record added");
             } else if (cnameRepetido) {
                 writerSocket.println("Error: un mismo dominio no puede tener varios CNAME.");
             } else {writerSocket.println("Error: El registro que quiere anadir ya existe.");}

        } catch (IOException e) {
            throw new RuntimeException();
        }

    }


}
