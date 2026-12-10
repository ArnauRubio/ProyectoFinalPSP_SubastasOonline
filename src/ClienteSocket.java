import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.security.spec.X509EncodedKeySpec;
import java.util.Scanner;

public class ClienteSocket {
    private static final String HOST = "localhost";
    private static final int PUERTO = 6000;

    private static Scanner sc = new Scanner(System.in);
    static DataInputStream entrada;
    static DataOutputStream salida;

    private static PrivateKey clavePrivada; // para firmar las pujas
    static SecretKey claveAES;
    private static Buzon buzon = new Buzon();

     static void main(String[] args) throws IOException, GeneralSecurityException {
        try {
            Socket socket = new Socket(HOST, PUERTO);
            entrada = new DataInputStream(socket.getInputStream());
            salida = new DataOutputStream(socket.getOutputStream());

            intercambiarClaves();
            System.out.println("Conectado al servidor de subastas (conexión cifrada).");

            new HiloReceptor(entrada, claveAES, buzon).start();

            boolean logueado = false;
            boolean seguir = true;

            while (seguir) {
                if (!logueado) {
                    // ---------- MENÚ DE INICIO ----------
                    System.out.println("\n===== MENÚ DE INICIO =====");
                    System.out.println("1. Registrarse");
                    System.out.println("2. Iniciar sesión");
                    System.out.println("3. Salir");
                    System.out.print("-->Opción: ");
                    String opcion = sc.nextLine().trim();

                    switch (opcion) {
                        case "1":
                            registrarse();
                            break;
                        case "2":
                            logueado = iniciarSesion();
                            break;
                        case "3":
                            salir();
                            seguir = false;
                            break;
                        default:
                            System.out.println("Opción no válida. Introduce un numero entre 1 y 3");
                    }
                } else {
                    // ---------- MENÚ DE SUBASTAS ----------
                    System.out.println("\n===== MENÚ DE SUBASTAS =====");
                    System.out.println("1. Ver artículos");
                    System.out.println("2. Pujar por un artículo");
                    System.out.println("3. Pujar con firma falsa (prueba de seguridad)");
                    System.out.println("4. Salir");
                    System.out.print("Opción: ");
                    String opcion = sc.nextLine().trim();

                    switch (opcion) {
                        case "1":
                            verArticulos();
                            break;
                        case "2":
                            pujar(false);
                            break;
                        case "3":
                            pujar(true);
                            break;
                        case "4":
                            salir();
                            seguir = false;
                            break;
                        default:
                            System.out.println("Opción no válida. Elige un numero entre 1 y 4");
                    }
                }
            }
            socket.close();
        } catch (Exception e) {
            System.out.println("Error de conexión con el servidor: " + e.getMessage());
        }
    }

    private static void intercambiarClaves() throws Exception {
        // Generamos nuestro par de claves RSA
        KeyPairGenerator generador = KeyPairGenerator.getInstance("RSA");
        generador.initialize(2048);
        KeyPair par = generador.generateKeyPair();
        clavePrivada = par.getPrivate();

        // Enviamos la clave pública al servidor
        Cifrado.enviarBytes(salida, par.getPublic().getEncoded());

        // Recibimos la clave AES cifrada y la desciframos con nuestra clave privada
        byte[] claveCifrada = Cifrado.recibirBytes(entrada);
        Cipher rsa = Cipher.getInstance("RSA/ECB/OAEPWithSHA-256AndMGF1Padding");
        rsa.init(Cipher.DECRYPT_MODE, clavePrivada);
        byte[] claveBytes = rsa.doFinal(claveCifrada);
        claveAES = new SecretKeySpec(claveBytes, "AES");
    }

    private static String enviar(String mensaje) throws Exception {
        Cifrado.enviarCifrado(salida, mensaje, claveAES);
        return buzon.recoger();
    }

    private static void mostrarRespuesta(String respuesta) {
        String[] partes = respuesta.split(";", 2);
        if (partes[0].equals("OK")) {
            System.out.println(">> " + partes[1]);
        } else {
            System.out.println(">> ERROR: " + partes[1]);
        }
    }

    private static void registrarse() throws Exception {
        System.out.println("\n--- REGISTRO ---");
        String nombre = pedirDatoSimple("Nombre: ", Validador.NOMBRE);
        String apellido = pedirDatoSimple("Apellido: ", Validador.NOMBRE);
        String edad = pedirDatoSimple("Edad (18-99): ", Validador.EDAD);
        String email = pedirDatoSimple("Email: ", Validador.EMAIL);
        String usuario = pedirDatoSimple("Usuario (4-15 letras/números/_): ", Validador.USUARIO);
        String password = pedirDatoSimple("Contraseña (8-20 caracteres): ", Validador.PASSWORD);

        String respuesta = enviar("REGISTRO;" + nombre + ";" + apellido + ";" + edad + ";"
                + email + ";" + usuario + ";" + password);
        mostrarRespuesta(respuesta);
    }

    private static boolean iniciarSesion() throws Exception {
        System.out.println("\n--- INICIAR SESIÓN ---");
        String usuario = pedirDatoSimple("Usuario: ", Validador.USUARIO);
        String password = pedirDatoSimple("Contraseña: ", Validador.PASSWORD);

        String respuesta = enviar("LOGIN;" + usuario + ";" + password);
        mostrarRespuesta(respuesta);
        return respuesta.startsWith("OK");
    }

    private static void verArticulos() throws Exception {
        String respuesta = enviar("LISTAR");
        System.out.println("\n--- ARTÍCULOS EN SUBASTA ---");
        System.out.println(respuesta.substring(respuesta.indexOf(";") + 1));
    }

    private static void pujar(boolean firmaFalsa) throws Exception {
        System.out.println("\n--- NUEVA PUJA ---");
        String id = pedirDatoSimple("ID del artículo: ", Validador.ID);
        String importe = pedirDatoSimple("Importe (ej: 150 o 150.50): ", Validador.IMPORTE);

        String datosPuja = id + ";" + importe;

        // Firmamos los datos con nuestra clave
        Signature firmador = Signature.getInstance("SHA256withRSA");
        firmador.initSign(clavePrivada);
        if (firmaFalsa) {
            firmador.update("datos manipulados".getBytes(StandardCharsets.UTF_8));
        } else {
            firmador.update(datosPuja.getBytes(StandardCharsets.UTF_8));
        }
        byte[] firma = firmador.sign();

        // Enviamos la puja cifrada y después la firma
        Cifrado.enviarCifrado(salida, "PUJA;" + datosPuja, claveAES);
        Cifrado.enviarBytes(salida, firma);

        // El hilo receptor es el único que lee del socket; recogemos su respuesta del buzón.
        String respuesta = buzon.recoger();
        String[] partes = respuesta.split(";");
        System.out.println("Estado de la puja: " + partes[0]);
        System.out.println("Código de transacción: " + partes[1]);
        System.out.println(partes[2]);

        String actualizado = enviar("VER;" + id);
        if (actualizado.startsWith("OK")) {
            System.out.println("Precio actualizado -> " + actualizado.substring(3));
        }
    }

    private static void salir() throws Exception {
        String respuesta = enviar("SALIR");
        mostrarRespuesta(respuesta);
    }

    private static String pedirDatoSimple(String texto, String patron) {
        String dato;
        System.out.print(texto);
        dato = sc.nextLine().trim();
        while (!Validador.validar(dato, patron)) {
            System.out.println("  Formato no válido, inténtalo de nuevo.");
            System.out.print(texto);
            dato = sc.nextLine().trim();
        }
        return dato;
    }

}
