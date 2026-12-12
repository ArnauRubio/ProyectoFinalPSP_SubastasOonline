import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.util.logging.Level;

/**
 * Atiende las solicitudes de un cliente conectado al servidor.
 */
public class HiloCliente implements Runnable {
    private final Socket socket;
    private DataOutputStream salida;

    /**
     * Clave pública del cliente para verificar sus firmas.
     */
    private PublicKey clavePublicaCliente;
    private SecretKey claveAES;
    private volatile String usuarioLogueado = null;
    private int intentosLoginFallidos;

    public HiloCliente(Socket socket) {
        this.socket = socket;
    }

    @Override
    public void run() {
        try (Socket cliente = socket;
             DataInputStream entradaSocket = new DataInputStream(cliente.getInputStream());
             DataOutputStream salidaSocket = new DataOutputStream(cliente.getOutputStream())) {

            salida = salidaSocket;
            clavePublicaCliente = recibirClavePublica(entradaSocket);
            claveAES = KeyGenerator.getInstance("AES").generateKey();
            Cipher rsa = Cipher.getInstance("RSA/ECB/OAEPWithSHA-256AndMGF1Padding");
            rsa.init(Cipher.ENCRYPT_MODE, clavePublicaCliente);
            Cifrado.enviarBytes(salida, rsa.doFinal(claveAES.getEncoded()));

            ServidorSocket.agregarCliente(this);

            Usuario usuarioActual = null;
            boolean conectado = true;
            while (conectado) {
                String solicitud = Cifrado.recibirCifrado(entradaSocket, claveAES);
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
                            RegistroSesiones.registrarFallo(nombreIntentado);
                            intentosLoginFallidos++;
                            ServidorSocket.registrarLog(Level.WARNING,
                                    "Login fallido: usuario=" + nombreIntentado
                                            + ", intento=" + intentosLoginFallidos);
                            if (intentosLoginFallidos >= 3) {
                                RegistroSesiones.registrarBloqueo();
                                ServidorSocket.registrarLog(Level.SEVERE,
                                        "Máximo de intentos de login alcanzado para usuario="
                                                + nombreIntentado);
                                intentosLoginFallidos = 0;
                                respuesta = "ERROR;Máximo de intentos alcanzado. Vuelve al menú de inicio";
                            } else {
                                respuesta = "ERROR;Usuario o contraseña incorrectos";
                            }
                        } else {
                            usuarioActual = usuario;
                            usuarioLogueado = usuario.getUsuario();
                            intentosLoginFallidos = 0;
                            RegistroSesiones.registrarAcceso(usuario.getUsuario());
                            ServidorSocket.registrarLog(Level.INFO,
                                    "Login correcto: usuario=" + usuario.getUsuario());
                            respuesta = "OK;Sesión iniciada";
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
                        byte[] firma = Cifrado.recibirBytes(entradaSocket);
                        respuesta = procesarPuja(partes, firma, usuarioActual);
                        break;
                    case "SALIR":
                        if (usuarioActual != null) {
                            RegistroSesiones.registrarCierre(usuarioActual.getUsuario());
                        } else {
                            ServidorSocket.registrarLog("Desconexión sin sesión");
                        }
                        usuarioLogueado = null;
                        respuesta = "OK; Desconectado";
                        conectado = false;
                        break;
                    default:
                        ServidorSocket.registrarLog(Level.WARNING,
                                "Solicitud inválida: comando desconocido, usuario="
                                        + (usuarioActual == null ? "(sin sesión)" : usuarioActual.getUsuario()));
                        respuesta = "ERROR; Solicitud no válida";
                }

                enviarMensaje(respuesta);
            }
        } catch (EOFException e) {
            ServidorSocket.registrarLog(Level.INFO, "Cliente desconectado: "
                    + Thread.currentThread().getName());
        } catch (Exception e) {
            ServidorSocket.registrarLog(Level.SEVERE, "Error con cliente "
                    + Thread.currentThread().getName() + ": " + e.getMessage());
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
            ServidorSocket.registrarLog(Level.WARNING, "Registro rechazado: datos no válidos");
            return "ERROR;Datos de registro no válidos";
        }

        Usuario nuevo = new Usuario(partes[1], partes[2], Integer.parseInt(partes[3]),
                partes[4], partes[5], partes[6]);
        if (!ServidorSocket.registrarUsuario(nuevo)) {
            ServidorSocket.registrarLog(Level.WARNING,
                    "Registro rechazado: usuario ya existente=" + nuevo.getUsuario());
            return "ERROR;El nombre de usuario ya existe";
        }
        RegistroSesiones.registrarAlta(nuevo.getUsuario());
        ServidorSocket.registrarLog(Level.INFO, "Usuario registrado: " + nuevo.getUsuario());
        return "OK;Usuario registrado";
    }

    private static Usuario autenticar(String[] partes) throws Exception {
        if (partes.length != 3 || !Validador.validar(partes[1], Validador.USUARIO)
                || !Validador.validar(partes[2], Validador.PASSWORD)) {
            return null;
        }
        Usuario usuario = ServidorSocket.buscarUsuario(partes[1]);
        return usuario != null && usuario.comprobarPassword(partes[2]) ? usuario : null;
    }

    private String procesarPuja(String[] partes, byte[] firma, Usuario usuario) {
        String idTransaccion = ServidorSocket.generarIdTransaccion();
        if (usuario == null || partes.length != 3
                || !Validador.validar(partes[1], Validador.ID)
                || !Validador.validar(partes[2], Validador.IMPORTE)) {
            return rechazarPuja("RECHAZADA", idTransaccion, "Datos de puja no válidos o sesión no iniciada", usuario);
        }

        String datosPuja = partes[1] + ";" + partes[2];
        if (!verificarFirma(datosPuja, firma)) {
            return rechazarPuja("RECHAZADA", idTransaccion, "Firma digital no válida", usuario);
        }

        Articulo articulo = ServidorSocket.buscarArticulo(Integer.parseInt(partes[1]));
        if (articulo == null) {
            return rechazarPuja("RECHAZADA", idTransaccion, "No existe ese artículo", usuario);
        }
        double importe = Double.parseDouble(partes[2]);
        if (!articulo.pujar(usuario.getUsuario(), importe)) {
            return rechazarPuja("SUPERADA", idTransaccion, "La puja debe superar el precio actual (" + articulo.getPrecio() + " €) ", usuario);
        }

        ServidorSocket.registrarLog("Puja aceptada: usuario=" + usuario.getUsuario()
                + ", artículo=" + articulo.getId() + ", importe=" + importe
                + ", transacción=" + idTransaccion);
        ServidorSocket.avisarATodos(usuario.getUsuario() + ", ha pujado por un valor de: " + importe
                + " € por el artículo " + articulo.getNombre(), this);
        return "ACEPTADA;" + idTransaccion + ";Puja aceptada, eres el mejor postor";
    }

    private static String rechazarPuja(String estado, String idTransaccion, String motivo, Usuario usuario) {
        String nombreUsuario = usuario == null ? "(sin sesión)" : usuario.getUsuario();
        ServidorSocket.registrarLog(Level.WARNING, "Puja rechazada: usuario=" + nombreUsuario
                + ", motivo=" + motivo + ", transacción=" + idTransaccion);
        return estado + ";" + idTransaccion + ";" + motivo;
    }

    public synchronized void enviarMensaje(String texto) throws Exception {
        Cifrado.enviarCifrado(salida, texto, claveAES);
    }

    public void enviarAviso(String aviso) {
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
     * Comprueba que la firma del cliente corresponde a los datos recibidos.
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
