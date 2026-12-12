import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Válida los datos introducidos por el cliente y recibidos por el servidor.
 * Salvo edad, email, usuario e id las demás las busqué en: <a href="https://www.regexlib.com"/a>
 */
public class Validador {

    /**
     * Patrón para nombres y apellidos de 2 a 30 letras o espacios.
     */
    public static final String NOMBRE = "[A-Za-zÁÉÍÓÚáéíóúÑñ ]{2,30}";

    /**
     * Patrón para edades entre 18 y 99 años.
     */
    public static final String EDAD = "1[89]|[2-9][0-9]";

    /**
     * Patrón básico para direcciones de correo electrónico.
     */
    public static final String EMAIL = "[A-Za-z0-9._-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,6}";

    /**
     * Patrón para nombres de usuario de 4 a 15 caracteres.
     */
    public static final String USUARIO = "[A-Za-z0-9_]{4,15}";

    /**
     * Patrón para contraseñas de 8 a 20 caracteres.
     */
    public static final String PASSWORD = "[A-Za-z0-9@#$%&*._-]{8,20}";

    /**
     * Patrón para identificadores numéricos de artículos.
     */
    public static final String ID = "[0-9]{1,5}";

    /**
     * Patrón para importes con hasta dos decimales.
     */
    public static final String IMPORTE = "[0-9]{1,9}(\\.[0-9]{1,2})?";

    /**
     * Indica si el texto coincide con el patrón completo.
     */
    public static boolean validar(String texto, String patron) {
        if (texto == null) {
            return false;
        }
        Pattern pat = Pattern.compile(patron);
        Matcher mat = pat.matcher(texto);
        return mat.matches();
    }
}
