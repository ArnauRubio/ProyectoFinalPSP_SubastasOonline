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
    private volatile String usuarioLogueado = null;

    public HiloCliente(Socket socket) {
        this.socket = socket;
    }

    @Override
    public void run() {
        try (Socket cliente = socket;
             DataInputStream entradaSocket = new DataInputStream(cliente.getInputStream());
             DataOutputStream salidaSocket = new DataOutputStream(cliente.getOutputStream())) {

            entrada = entradaSocket;
            salida = salidaSocket;
            clavePublicaCliente = recibirClavePublica(entrada);
            claveAES = KeyGenerator.getInstance("AES").generateKey();
            Cipher rsa = Cipher.getInstance("RSA/ECB/OAEPWithSHA-256AndMGF1Padding");
            rsa.init(Cipher.ENCRYPT_MODE, clavePublicaCliente);
            Cifrado.enviarBytes(salida, rsa.doFinal(claveAES.getEncoded()));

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
                            String nombreIntentado = partes.length > 1
                                    && Validador.validar(partes[1], Validador.USUARIO)
                                    ? partes[1]
                                    : "(formato no válido)";
                            ServidorSocket.registrarLog("Login fallido: usuario=" + nombreIntentado);
                            respuesta = "ERROR; Usuario o contraseña incorrectos";
                        } else {
                            usuarioActual = usuario;
                            usuarioLogueado = usuario.getUsuario();
                            ServidorSocket.registrarLog("Login correcto: usuario=" + usuario.getUsuario());
                            respuesta = "OK; Sesión iniciada";
                        }
                        break;
                    case "LISTAR":
                        respuesta = usuarioActual == null ? "ERROR;Debes iniciar sesión" : "OK;" + ServidorSocket.listarArticulos();
                        break;
                    case "VER": {
                        if (usuarioActual == null) {
                            respuesta = "ERROR;Debes iniciar sesión";
                        } else if (partes.length != 2 || !Validador.validar(partes[1], Validador.ID)) {
                            respuesta = "ERROR;ID de artículo no válido";
                        } else {
                            Articulo articulo = ServidorSocket.buscarArticulo(Integer.parseInt(partes[1]));
                            respuesta = articulo == null
                                    ? "ERROR;No existe ese artículo"
                                    : "OK;" + articulo.getPrecio();
                        }
                        break;
                    }
                    case "PUJA":
                        byte[] firma = Cifrado.recibirBytes(entrada);
                        respuesta = procesarPuja(partes, firma, clavePublicaCliente, usuarioActual);
                        break;
                    case "SALIR":
                        ServidorSocket.registrarLog("Logout: usuario="
                                + (usuarioActual == null ? "(sin sesión)" : usuarioActual.getUsuario()));
                        usuarioLogueado = null;
                        respuesta = "OK; Desconectado";
                        conectado = false;
                        break;
                    default:
                        ServidorSocket.registrarLog("Solicitud inválida: comando desconocido, usuario="
                                + (usuarioActual == null ? "(sin sesión)" : usuarioActual.getUsuario()));
                        respuesta = "ERROR; Solicitud no válida";
                }

                enviarMensaje(respuesta);
            }
        } catch (Exception e) {
            System.err.println("[" + Thread.currentThread().getName()
                    + "] Error con el cliente: " + e.getMessage());
        } finally {
            usuarioLogueado = null;
            ServidorSocket.quitarCliente(this);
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

    private String procesarPuja(String[] partes, byte[] firma, PublicKey clavePublica,
                                Usuario usuario) throws Exception {
        String idTransaccion = ServidorSocket.generarIdTransaccion();
        if (usuario == null || partes.length != 3
                || !Validador.validar(partes[1], Validador.ID)
                || !Validador.validar(partes[2], Validador.IMPORTE)) {
            return rechazarPuja(idTransaccion, "Datos de puja no válidos o sesión no iniciada", usuario);
        }

        String datosPuja = partes[1] + ";" + partes[2];
        Signature verificador = Signature.getInstance("SHA256withRSA");
        verificador.initVerify(clavePublica);
        verificador.update(datosPuja.getBytes(StandardCharsets.UTF_8));
        if (!verificador.verify(firma)) {
            return rechazarPuja(idTransaccion, "Firma digital no válida", usuario);
        }

        Articulo articulo = ServidorSocket.buscarArticulo(Integer.parseInt(partes[1]));
        if (articulo == null) {
            return rechazarPuja(idTransaccion, "No existe ese artículo", usuario);
        }
        double importe = Double.parseDouble(partes[2]);
        if (!articulo.pujar(usuario.getUsuario(), importe)) {
            return rechazarPuja(idTransaccion, "La puja debe superar el precio actual", usuario);
        }

        ServidorSocket.registrarLog("Puja aceptada: usuario=" + usuario.getUsuario()
                + ", artículo=" + articulo.getId() + ", importe=" + importe
                + ", transacción=" + idTransaccion);
        ServidorSocket.avisarATodos("Nueva puja de " + usuario.getNombreCompleto()
                + ": " + importe + " € por el artículo " + articulo.getId(), this);
        return "OK;" + idTransaccion + ";Puja aceptada";
    }

    private static String rechazarPuja(String idTransaccion, String motivo, Usuario usuario) {
        String nombreUsuario = usuario == null ? "(sin sesión)" : usuario.getUsuario();
        ServidorSocket.registrarLog("Puja rechazada: usuario=" + nombreUsuario
                + ", motivo=" + motivo + ", transacción=" + idTransaccion);
        return "ERROR;" + idTransaccion + ";" + motivo;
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
