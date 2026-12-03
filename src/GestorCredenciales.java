import java.io.File;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class GestorCredenciales {
    private static final String CARPETA = "Seguridad_Controles";
    private static final String FICHERO = CARPETA + File.separator + "credenciales.dat";

    /** Patrón de usuario: entre 4 y 20 caracteres alfanuméricos. */
    private static final Pattern PATRON_USUARIO = Pattern.compile("[a-zA-Z0-9]{4,20}");
    /** Patrón de longitud de contraseña, sin espacios. */
    private static final Pattern PATRON_LONGITUD = Pattern.compile("\\S{3,8}");
    private static final Pattern PATRON_MAYUSCULA = Pattern.compile("[A-Z]");
    private static final Pattern PATRON_MINUSCULA = Pattern.compile("[a-z]");
    private static final Pattern PATRON_NUMERO = Pattern.compile("[0-9]");

    public static boolean esUsuarioValido(String usuario) {
        if (usuario == null) return false;
        Matcher mat = PATRON_USUARIO.matcher(usuario);
        return mat.matches();
    }

    /** Comprueba que la contraseña tenga entre 3 y 8 caracteres y cumpla los requisitos de composición. */
    public static boolean esContrasenaValida(char[] contrasena) {
        if (contrasena == null) return false;
        String texto = new String(contrasena);
        return PATRON_LONGITUD.matcher(texto).matches() && PATRON_MAYUSCULA.matcher(texto).find() && PATRON_MINUSCULA.matcher(texto).find() && PATRON_NUMERO.matcher(texto).find();
    }
}
