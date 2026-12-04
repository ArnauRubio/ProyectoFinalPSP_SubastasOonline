import java.io.File;
import java.io.IOException;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

/**
 * Guarda en un fichero de texto los accesos y cambios de sesión.
 * El formato del registro incluye la fecha y la hora.
 */
public class RegistroSesiones {

    private static final String CARPETA = "Seguridad_Controles";
    private static final String FICHERO = CARPETA + File.separator + "sesiones.txt";

    private static final Logger logger = Logger.getLogger("RegistroSesiones");
    private static boolean iniciado = false;

    private RegistroSesiones() {
    }

    /**
     * Configura el fichero y el formato del registro la primera vez que se usa.
     */
    private static void iniciar() throws IOException {
        if (iniciado) return;

        new File(CARPETA).mkdirs();
        FileHandler fh = new FileHandler(FICHERO, true);
        fh.setFormatter(new SimpleFormatter());
        logger.addHandler(fh);
        logger.setUseParentHandlers(false);
        logger.setLevel(Level.ALL);

        iniciado = true;
    }

    /**
     * Registra un inicio de sesión correcto.
     */
    public static void registrarAcceso(String usuario) throws IOException {
        iniciar();
        logger.log(Level.INFO, "Inicio de sesión correcto. Usuario: " + limpiar(usuario));
    }

    /**
     * Registra un intento de acceso fallido.
     */
    public static void registrarFallo(String usuario) throws IOException {
        iniciar();
        logger.log(Level.WARNING, "Intento de acceso fallido. Usuario: " + limpiar(usuario));
    }

    /**
     * Registra el bloqueo tras alcanzar el límite de intentos.
     */
    public static void registrarBloqueo() throws IOException {
        iniciar();
        logger.log(Level.SEVERE, "Máximo de intentos alcanzado. Acceso bloqueado.");
    }

    /**
     * Registra el alta de un usuario.
     */
    public static void registrarAlta(String usuario) throws IOException {
        iniciar();
        logger.log(Level.INFO, "Nuevo usuario registrado: " + limpiar(usuario));
    }

    /**
     * Registra un cambio de contraseña.
     */
    public static void registrarCambioContrasena(String usuario) throws IOException {
        iniciar();
        logger.log(Level.INFO, "Contraseña cambiada. Usuario: " + limpiar(usuario));
    }

    /**
     * Registra el cierre de sesión de un usuario.
     */
    public static void registrarCierre(String usuario) throws IOException {
        iniciar();
        logger.log(Level.INFO, "Cierre de sesión. Usuario: " + limpiar(usuario));
    }

    /**
     * Quita saltos de línea para evitar entradas falsas en el registro.
     */
    private static String limpiar(String texto) {
        if (texto == null) return "(vacío)";
        return texto.replace("\r", "").replace("\n", "");
    }
}