import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.UUID;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

/**
 * Inicia el servidor y coordina los usuarios, artículos y clientes conectados.
 */
public class ServidorSocket {
    private static HashMap<String, Usuario> usuarios = new HashMap<>();
    private static ArrayList<Articulo> articulos = new ArrayList<>();
    private static ArrayList<String> logs = new ArrayList<>();
    private static ArrayList<HiloCliente> clientes = new ArrayList<>();
    private static Logger logger = Logger.getLogger("Subastas");


    public static void main(String[] args) throws IOException {
        configurarLogger();
        cargarArticulos();
        try (ServerSocket servidor = new ServerSocket(6000)) {
            System.out.println("Servidor TCP multicliente escuchando en el puerto 6000");
            while (true) {
                Socket socket = servidor.accept();
                System.out.println("Cliente conectado desde " + socket.getInetAddress());
                HiloCliente hilo = new HiloCliente(socket);
                new Thread(hilo, "cliente-" + socket.getPort()).start();
            }
        }
    }

    private static void configurarLogger() {
        try {
            FileHandler fh = new FileHandler("subastas.log", true);
            fh.setFormatter(new SimpleFormatter());
            logger.addHandler(fh);
            logger.setLevel(Level.ALL);
        } catch (IOException e) {
            System.out.println("No se pudo crear el fichero de log: " + e.getMessage());
        }
    }

    private static void cargarArticulos() {
        articulos.add(new Articulo(1, "Reloj Rolex Submariner 1965", 5000));
        articulos.add(new Articulo(2, "Guitarra Fender Stratocaster firmada", 3000));
        articulos.add(new Articulo(3, "Primera edición de El Quijote (facsímil)", 1200));
        articulos.add(new Articulo(4, "Cuadro abstracto original", 800));
    }

    /**
     * Registra un usuario si su nombre aún no está ocupado.
     */
    public static synchronized boolean registrarUsuario(Usuario u) {
        if (usuarios.containsKey(u.getUsuario())) {
            return false;
        }
        usuarios.put(u.getUsuario(), u);
        return true;
    }

    /**
     * Busca un usuario por su nombre de acceso.
     */
    public static synchronized Usuario buscarUsuario(String nombreUsuario) {
        return usuarios.get(nombreUsuario);
    }

    /**
     * Busca un artículo por su identificador.
     */
    public static Articulo buscarArticulo(int id) {
        for (Articulo a : articulos) {
            if (a.getId() == id) {
                return a;
            }
        }
        return null;
    }

    /**
     * Devuelve la lista de artículos disponibles.
     */
    public static String listarArticulos() {
        String texto = "";
        for (Articulo a : articulos) {
            texto = texto + a.toString() + "\n";
        }
        return texto;
    }

    /**
     * Genera un identificador único para una transacción.
     */
    public static String generarIdTransaccion() {
        return UUID.randomUUID().toString();
    }

    /**
     * Registra un mensaje con nivel informativo.
     */
    public static void registrarLog(String mensaje) {
        registrarLog(Level.INFO, mensaje);
    }

    /**
     * Registra un mensaje con el nivel indicado.
     */
    public static synchronized void registrarLog(Level nivel, String mensaje) {
        logs.add(mensaje);
        logger.log(nivel, mensaje);
    }

    /**
     * Añade un cliente a la lista de conexiones activas.
     */
    public static synchronized void agregarCliente(HiloCliente hilo) {
        clientes.add(hilo);
    }

    /**
     * Quita un cliente de la lista de conexiones activas.
     */
    public static synchronized void quitarCliente(HiloCliente hilo) {
        clientes.remove(hilo);
    }

    /**
     * Envía un aviso a los clientes conectados, excepto al cliente de origen.
     */
    public static synchronized void avisarATodos(String aviso, HiloCliente origen) {
        for (HiloCliente hilo : clientes) {
            if (hilo != origen) {
                hilo.enviarAviso(aviso);
            }
        }
    }
}
