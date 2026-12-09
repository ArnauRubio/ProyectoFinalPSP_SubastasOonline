import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;

public class HiloCliente implements Runnable {
    private final Socket socket;
    private DataInputStream entrada;
    private DataOutputStream salida;

    private PublicKey clavePublicaCliente; // para verificar sus firmas
    private SecretKey claveAES;
    private String usuarioLogueado = null;

    public HiloCliente(Socket socket) {
        this.socket = socket;
    }

    @Override
    public void run() {
        try (Socket cliente = socket;
             DataInputStream entrada = new DataInputStream(cliente.getInputStream());
             DataOutputStream salida = new DataOutputStream(cliente.getOutputStream())) {

            PublicKey clavePublica = recibirClavePublica(entrada);
            SecretKey claveAES = KeyGenerator.getInstance("AES").generateKey();
            Cipher rsa = Cipher.getInstance("RSA/ECB/OAEPWithSHA-256AndMGF1Padding");
            rsa.init(Cipher.ENCRYPT_MODE, clavePublica);
            Cifrado.enviarBytes(salida, rsa.doFinal(claveAES.getEncoded()));

            intercambiarClaves();
            ServidorSocket.agregarCliente(this);

            Usuario usuarioActual = null;
            boolean conectado = true;
            while (conectado) {
                String solicitud = Cifrado.recibirCifrado(entrada, claveAES);
                String[] partes = solicitud.split(";", -1);
                String respuesta;

                switch (partes[0]) {
                    case "REGISTRO":
                        respuesta = registrar(partes);
                        break;
                    case "LOGIN":
                        Usuario usuario = autenticar(partes);
                        if (usuario == null) {
                            respuesta = "ERROR;Usuario o contraseña incorrectos";
                        } else {
                            usuarioActual = usuario;
                            respuesta = "OK;Sesión iniciada";
                        }
                        break;
                    case "LISTAR":
                        respuesta = usuarioActual == null
                                ? "ERROR;Debes iniciar sesión"
                                : "OK;" + ServidorSocket.listarArticulos();
                        break;
                    case "PUJA":
                        byte[] firma = Cifrado.recibirBytes(entrada);
                        respuesta = procesarPuja(partes, firma, clavePublica, usuarioActual);
                        break;
                    case "SALIR":
                        respuesta = "OK;Desconectado";
                        conectado = false;
                        break;
                    default:
                        respuesta = "ERROR;Solicitud no válida";
                }

                Cifrado.enviarCifrado(salida, respuesta, claveAES);
            }
        } catch (Exception e) {
            System.err.println("[" + Thread.currentThread().getName()
                    + "] Error con el cliente: " + e.getMessage());
        }
    }

    private static PublicKey recibirClavePublica(DataInputStream entrada) throws Exception {
        byte[] codificada = Cifrado.recibirBytes(entrada);
        return KeyFactory.getInstance("RSA")
                .generatePublic(new X509EncodedKeySpec(codificada));
    }

    private static String registrar(String[] partes) throws Exception {
        if (partes.length != 7
                || !Validador.validar(partes[1], Validador.NOMBRE)
                || !Validador.validar(partes[2], Validador.NOMBRE)
                || !Validador.validar(partes[3], Validador.EDAD)
                || !Validador.validar(partes[4], Validador.EMAIL)
                || !Validador.validar(partes[5], Validador.USUARIO)
                || !Validador.validar(partes[6], Validador.PASSWORD)) {
            return "ERROR;Datos de registro no válidos";
        }

        Usuario nuevo = new Usuario(partes[1], partes[2], Integer.parseInt(partes[3]),
                partes[4], partes[5], partes[6]);
        return ServidorSocket.registrarUsuario(nuevo)
                ? "OK;Usuario registrado"
                : "ERROR;El nombre de usuario ya existe";
    }

    private static Usuario autenticar(String[] partes) throws Exception {
        if (partes.length != 3 || !Validador.validar(partes[1], Validador.USUARIO)
                || !Validador.validar(partes[2], Validador.PASSWORD)) {
            return null;
        }
        Usuario usuario = ServidorSocket.buscarUsuario(partes[1]);
        return usuario != null && usuario.comprobarPassword(partes[2]) ? usuario : null;
    }

    private static String procesarPuja(String[] partes, byte[] firma, PublicKey clavePublica,
                                       Usuario usuario) throws Exception {
        String idTransaccion = ServidorSocket.generarIdTransaccion();
        if (usuario == null || partes.length != 3
                || !Validador.validar(partes[1], Validador.ID)
                || !Validador.validar(partes[2], Validador.IMPORTE)) {
            return "ERROR;" + idTransaccion + ";Datos de puja no válidos o sesión no iniciada";
        }

        String datosPuja = partes[1] + ";" + partes[2];
        Signature verificador = Signature.getInstance("SHA256withRSA");
        verificador.initVerify(clavePublica);
        verificador.update(datosPuja.getBytes(StandardCharsets.UTF_8));
        if (!verificador.verify(firma)) {
            return "ERROR;" + idTransaccion + ";Firma digital no válida";
        }

        Articulo articulo = ServidorSocket.buscarArticulo(Integer.parseInt(partes[1]));
        if (articulo == null) {
            return "ERROR;" + idTransaccion + ";No existe ese artículo";
        }
        double importe = Double.parseDouble(partes[2]);
        if (!articulo.pujar(usuario.getUsuario(), importe)) {
            return "ERROR;" + idTransaccion + ";La puja debe superar el precio actual";
        }

        ServidorSocket.registrarLog("Puja aceptada: usuario=" + usuario.getUsuario()
                + ", artículo=" + articulo.getId() + ", importe=" + importe
                + ", transacción=" + idTransaccion);
        return "OK;" + idTransaccion + ";Puja aceptada";
    }

    public synchronized void enviarMensaje(String texto) throws Exception {
        Cifrado.enviarCifrado(salida, texto, claveAES);
    }
    public void enviarAviso (String aviso){
        if (usuarioLogueado == null) {
            return;
        }
        try {
            enviarMensaje("AVISO;" + aviso);
        } catch (Exception e) {
            System.out.println("No se pudo avisar a " + usuarioLogueado);
        }
    }

    private void intercambiarClaves () throws Exception {
        // 1. Recibimos la clave pública del cliente y la reconstruimos
        byte[] clavePublicaBytes = Cifrado.recibirBytes(ClienteSocket.entrada);
        KeyFactory kf = KeyFactory.getInstance("RSA");
        clavePublicaCliente = kf.generatePublic(new X509EncodedKeySpec(clavePublicaBytes));

        // 2. Generamos la clave AES de sesión
        KeyGenerator kg = KeyGenerator.getInstance("AES");
        kg.init(256);
        claveAES = kg.generateKey();

        // 3. La ciframos con la clave pública del cliente (RSA con OAEP) y se la enviamos
        Cipher rsa = Cipher.getInstance("RSA/ECB/OAEPWithSHA-256AndMGF1Padding");
        rsa.init(Cipher.ENCRYPT_MODE, clavePublicaCliente);
        byte[] claveCifrada = rsa.doFinal(ClienteSocket.claveAES.getEncoded());
        Cifrado.enviarBytes(ClienteSocket.salida, claveCifrada);
    }

    /**
     * Comprueba con la clave pública del cliente que la firma corresponde a los datos.
     */
    private boolean verificarFirma(String datos, byte[] firma) {
        try {
            Signature verificador = Signature.getInstance("SHA256withRSA");
            verificador.initVerify(clavePublicaCliente);
            verificador.update(datos.getBytes(StandardCharsets.UTF_8));
            return verificador.verify(firma);
        } catch (Exception e) {
            return false;
        }
    }
}
