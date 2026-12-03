import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.security.GeneralSecurityException;
import java.util.Arrays;

public class ClienteSocket {
    static BufferedReader br = new BufferedReader(new InputStreamReader(System.in));
    public static void main(String[] args) throws IOException {
        Socket socket = new Socket("localhost", 6000);
        BufferedReader entrada = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        PrintWriter salida = new PrintWriter(socket.getOutputStream(), true);
        System.out.println("Servidor dice: " + entrada.readLine());
        salida.println("Hola servidor, soy el cliente");
        socket.close();

        iniciarSesion();
        pedirLogin();
        registrarUsuario();

    }

    private static String iniciarSesion() throws IOException, GeneralSecurityException {

        int intentosFallidos = 0;
        while (true) {
            System.out.print("=========\n" +
                    "\tACCESO\n" +
                    "=========\n" +
                    "\t1) Iniciar sesión\n" +
                    "\t2) Registrarse\n" +
                    "\t3) Salir\n" +
                    "--> Opción: ");
            String opcion = br.readLine();
            if (opcion == null) {
                return null;
            }

            switch (opcion.trim()) {
                case "1":
                    String usuario = pedirLogin();
                    if (usuario != null) {
                        return usuario;
                    }
                    intentosFallidos++;
                    if (intentosFallidos == 3) {
                        RegistroSesiones.registrarBloqueo();
                        System.out.println("Se ha alcanzado el máximo de intentos.");
                        return null;
                    }
                    System.out.println("Usuario o contraseña incorrectos. Intentos restantes: " + (3 - intentosFallidos));
                    break;
                case "2":
                    registrarUsuario();
                    break;
                case "3":
                    return null;
                default:
                    System.out.println("Selecciona una opción válida entre el 1 y 3");
            }
        }
    }

    /** Solicita las credenciales e intenta autenticar al usuario. */
    private static String pedirLogin() throws IOException, GeneralSecurityException {
        System.out.print("Usuario: ");
        String usuario = br.readLine();
        char[] contrasena = leerContrasena("Contraseña: ");
        try {
            if (GestorCredenciales.autenticar(usuario, contrasena)) {
                RegistroSesiones.registrarAcceso(usuario);
                System.out.println("Acceso correcto. Bienvenido/a, " + usuario + ".");
                return usuario;
            }
        } finally {
            Arrays.fill(contrasena, '\0');
        }
        RegistroSesiones.registrarFallo(usuario);
        return null;
    }

    /** Solicita y registra un usuario nuevo. */
    private static void registrarUsuario() throws IOException, GeneralSecurityException {
        System.out.print("Nuevo usuario (4-20 letras o números): ");
        String usuario = br.readLine();
        char[] contrasena = leerContrasena("Contraseña (3-8 caracteres, mayúscula, minúscula y número): ");
        char[] confirmacion = leerContrasena("Repite la contraseña: ");
        try {
            if (!Arrays.equals(contrasena, confirmacion)) {
                System.out.println("Las contraseñas no coinciden.");
                return;
            }
            GestorCredenciales.crearUsuario(usuario, contrasena);
            RegistroSesiones.registrarAlta(usuario);
            System.out.println("Usuario creado. Ya puedes iniciar sesión.");
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        } finally {
            Arrays.fill(contrasena, '\0');
            Arrays.fill(confirmacion, '\0');
        }
    }
}
