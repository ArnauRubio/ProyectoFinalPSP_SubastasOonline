import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Clase con los patrones (expresiones regulares) para validar los datos.
 * La usan tanto el cliente (para volver a pedir un dato mal escrito)
 * como el servidor (para no fiarse nunca de lo que llega por la red).
 */
public class Validador {

    // Nombre y apellido: letras (con tildes y ñ) y espacios, de 2 a 30 caracteres
    public static final String NOMBRE = "[A-Za-zÁÉÍÓÚáéíóúÑñ ]{2,30}";

    // Edad: de 18 a 99 años
    public static final String EDAD = "1[89]|[2-9][0-9]";

    // Email: texto@dominio.extension
    public static final String EMAIL = "[A-Za-z0-9._-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,6}";

    // Usuario: letras, números o guion bajo, de 4 a 15 caracteres
    public static final String USUARIO = "[A-Za-z0-9_]{4,15}";

    // Contraseña: de 8 a 20 caracteres (letras, números y algunos símbolos)
    public static final String PASSWORD = "[A-Za-z0-9@#$%&*._-]{8,20}";

    // Identificador de artículo: solo números
    public static final String ID = "[0-9]{1,5}";

    // Importe: números con 1 o 2 decimales opcionales (ej: 150 o 150.50)
    public static final String IMPORTE = "[0-9]{1,9}(\\.[0-9]{1,2})?";

    /**
     * Devuelve true si el texto cumple el patrón completo.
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
