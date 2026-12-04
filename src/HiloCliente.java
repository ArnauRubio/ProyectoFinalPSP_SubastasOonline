import javax.crypto.*;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.PrintStream;
import java.net.Socket;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.util.logging.Level;
import java.util.logging.Logger;

public class HiloCliente implements Runnable {
    private Socket socket;

    public HiloCliente(Socket socket) {
        this.socket = socket;
    }

    public void run() {
        try {
            ObjectOutputStream salida = new ObjectOutputStream(this.socket.getOutputStream());

            try {
                ObjectInputStream entrada = new ObjectInputStream(this.socket.getInputStream());

                llaveCif();

                try {
                    Articulo articulo = (Articulo) entrada.readObject();
                    PrintStream ps = System.out;
                    String n_articulo = Thread.currentThread().getName();
//                    var23.println("[" + var25 + "] Objeto recibido: num1=" + articulo.getNum1() + ", num2=" + articulo.getNum2());
//                    int resultado = articulo.getNum1() * articulo.getNum2();
//                    articulo.setResultado(resultado);
                    ps = System.out;
                    n_articulo = Thread.currentThread().getName();
                    ps.println("[" + n_articulo + "] Resultado calculado: ");
                    salida.writeObject(articulo);
                    System.out.println("[" + Thread.currentThread().getName() + "] Objeto enviado al cliente.\n");
                } catch (Throwable var19) {
                    try {
                        entrada.close();
                    } catch (Throwable var18) {
                        var19.addSuppressed(var18);
                    }

                    throw var19;
                }

                entrada.close();
            } catch (Throwable var20) {
                try {
                    salida.close();
                } catch (Throwable var17) {
                    var20.addSuppressed(var17);
                }

                throw var20;
            }

            salida.close();
        } catch (ClassNotFoundException | IOException e) {
            PrintStream var10000 = System.err;
            String var10001 = Thread.currentThread().getName();
            var10000.println("[" + var10001 + "] Error con el cliente: " + ((Exception) e).getMessage());
        } finally {
            try {
                this.socket.close();
            } catch (IOException e) {
                e.printStackTrace();
            }

        }

    }

    public void llaveCif() {
        try {
            byte[] mensajeRecibido = null;

            KeyGenerator keygen = null;
            Cipher desCipher = null;
            String mensajeRecibidoDescifrado = "";

            System.out.println("Obteniendo generador de claves con cifrado DES");
            try {
                keygen = KeyGenerator.getInstance("AES");
            } catch (NoSuchAlgorithmException e) {
                // TODO Auto-generated catch block
                e.printStackTrace();
            }
            System.out.println("Generando clave");
            keygen.init(128);
            SecretKey key = keygen.generateKey();
            // //////////////////////////////////////////////////////////////
            // CONVERTIR CLAVE A STRING Y VISUALIZAR/////////////////////////
            // obteniendo la version codificada en base 64 de la clave

            System.out.println("La clave es: " + key);

            // //////////////////////////////////////////////////////////////
            // CREAR CIFRADOR Y PONER EN MODO DESCIFRADO//////////////////
            System.out.println("Obteniendo objeto Cipher con cifraddo DES");
            try {
                desCipher = Cipher.getInstance("AES");
            } catch (NoSuchAlgorithmException e) {
                // TODO Auto-generated catch block
                e.printStackTrace();
            } catch (NoSuchPaddingException e) {
                // TODO Auto-generated catch block
                e.printStackTrace();
            }
            System.out.println("Configurando Cipher para desencriptar");
            try {
                desCipher.init(Cipher.DECRYPT_MODE, key);
            } catch (InvalidKeyException e) {
                // TODO Auto-generated catch block
                e.printStackTrace();
            }

            // Enviamos la clave
            ObjectOutputStream oos = new ObjectOutputStream(socket.getOutputStream());
            ObjectInputStream ois = new ObjectInputStream(socket.getInputStream());
            oos.writeObject(key);
            try {
                do {
                    try {
                        //
                        mensajeRecibido = (byte[]) ois.readObject();

                    } catch (ClassNotFoundException ex) {
                        Logger.getLogger(HiloCliente.class.getName()).log(Level.SEVERE, null, ex);
                    }
                    if (mensajeRecibido != null) {
                        mensajeRecibidoDescifrado = new String(desCipher.doFinal(mensajeRecibido));
                        System.out.println("El texto enviado por el cliente y descifrado por el servidor es : " + mensajeRecibidoDescifrado);
                    }

                } while (!mensajeRecibidoDescifrado.equals("end"));

            } catch (IllegalBlockSizeException | BadPaddingException ex) {
                Logger.getLogger(ServidorSocket.class.getName()).log(Level.SEVERE, null, ex);
            }

            // cierra los paquetes de datos, el socket y el servidor
            ois.close();
            oos.close();

            socket.close();

            System.out.println("Fin de la conexion");


        } catch (IOException ex) {
            Logger.getLogger(HiloCliente.class.getName()).log(Level.SEVERE, null, ex);
        }


    }
}
