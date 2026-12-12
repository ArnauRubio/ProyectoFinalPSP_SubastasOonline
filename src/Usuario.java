import java.security.NoSuchAlgorithmException;

/**
 * Guarda los datos de un usuario y el hash de su contraseña.
 */
public class Usuario {
    private String nombre;
    private String apellido;
    private int edad;
    private String email;
    private String usuario;
    private String salt;
    private String hashPassword;

    /**
     * Crea un usuario y guarda su contraseña con un salt único.
     */
    public Usuario(String nombre, String apellido, int edad, String email,
                   String usuario, String password) throws NoSuchAlgorithmException {
        this.nombre = nombre;
        this.apellido = apellido;
        this.edad = edad;
        this.email = email;
        this.usuario = usuario;
        this.salt = Cifrado.generarSalt();
        this.hashPassword = Cifrado.hashPassword(password, salt);
    }

    /**
     * Comprueba la contraseña comparando su hash con el guardado.
     */
    public boolean comprobarPassword(String password) throws NoSuchAlgorithmException {
        String hashIntroducido = Cifrado.hashPassword(password, salt);
        return hashIntroducido.equals(hashPassword);
    }

    public String getUsuario() {
        return usuario;
    }

    public String getNombreCompleto() {
        return nombre + " " + apellido;
    }

    public int getEdad() {
        return edad;
    }

    public String getEmail() {
        return email;
    }
}
