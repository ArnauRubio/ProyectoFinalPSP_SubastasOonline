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

public class ServidorSocket {
    private static HashMap<String, Usuario> usuarios = new HashMap<>();
    private static ArrayList<Articulo> articulos = new ArrayList<>();
    private static ArrayList<String> logs = new ArrayList<>();
    private static ArrayList<HiloCliente> clientes = new ArrayList<>();
    // Logger que escribe la auditoría en el fichero subastas.log
    private static Logger logger = Logger.getLogger("Subastas");


    public static void main(String[] args) throws IOException {
        configurarLogger();
        cargarArticulos();
        try (ServerSocket servidor = new ServerSocket(6000)) {
            System.out.println("Servidor TCP multicliente escuchando en el puerto 6000");
            while (true) {
                Socket socket = servidor.accept();
                System.out.println("Cliente conectado desde " + String.valueOf(socket.getInetAddress()));
                HiloCliente hilo = new HiloCliente(socket);
                new Thread(hilo, "cliente-" + socket.getPort()).start();
            }
        }
    }

    private static void configurarLogger() {
        try {
            FileHandler fh = new FileHandler("subastas.log", true); // true = añadir al final
            fh.setFormatter(new SimpleFormatter());                   // texto plano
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

    // ================== USUARIOS (métodos sincronizados) ==================

    /**
     * Da de alta un usuario. Devuelve false si el nombre de usuario ya existe.
     * Es synchronized para que dos clientes no puedan registrar a la vez el mismo usuario.
     */
    public static synchronized boolean registrarUsuario(Usuario u) {
        if (usuarios.containsKey(u.getUsuario())) {
            return false;
        }
        usuarios.put(u.getUsuario(), u);
        return true;
    }

    public static synchronized Usuario buscarUsuario(String nombreUsuario) {
        return usuarios.get(nombreUsuario);
    }

    // ================== ARTÍCULOS ==================

    /**
     * La lista de artículos no cambia después de arrancar, solo cambia el precio
     * de cada artículo, que ya está protegido dentro de la clase Articulo.
     */
    public static Articulo buscarArticulo(int id) {
        for (Articulo a : articulos) {
            if (a.getId() == id) {
                return a;
            }
        }
        return null;
    }

    public static String listarArticulos() {
        String texto = "";
        for (Articulo a : articulos) {
            texto = texto + a.toString() + "\n";
        }
        return texto;
    }

    // ================== AUDITORÍA ==================

    /**
     * Genera un identificador único para cada transacción (puja).
     */
    public static String generarIdTransaccion() {
        return UUID.randomUUID().toString();
    }

    /**
     * Guarda un evento en la lista de logs en memoria y en el fichero de log.
     */
    public static synchronized void registrarLog(String mensaje) {
        logs.add(mensaje);
        logger.log(Level.INFO, mensaje);
    }

    // ================== CLIENTES CONECTADOS Y AVISOS ==================

    public static synchronized void agregarCliente(HiloCliente hilo) {
        clientes.add(hilo);
    }

    public static synchronized void quitarCliente(HiloCliente hilo) {
        clientes.remove(hilo);
    }

    /**
     * Envía un aviso a todos los clientes conectados excepto al que hizo la puja.
     * Es synchronized para que nadie se conecte o desconecte mientras recorremos la lista.
     */
    public static synchronized void avisarATodos(String aviso, HiloCliente origen) {
        for (HiloCliente hilo : clientes) {
            if (hilo != origen) {
                hilo.enviarAviso(aviso);
            }
        }
    }
}
