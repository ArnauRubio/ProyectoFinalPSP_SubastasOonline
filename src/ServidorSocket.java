import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;

public class ServidorSocket {
    public static void main(String[] args) throws IOException {
        ServerSocket servidor = new ServerSocket(6000);
        System.out.println("Servidor esperando conexión...");
        Socket cliente = servidor.accept(); // Espera conexión
        System.out.println("Cliente conectado");
        BufferedReader entrada = new BufferedReader(new InputStreamReader(cliente.getInputStream()));
        PrintWriter salida = new PrintWriter(cliente.getOutputStream(), true);
        try {
            System.out.println("Servidor TCP multicliente escuchando en el puerto 6000");

            while(true) {
                Socket socket = servidor.accept();
                System.out.println("Cliente conectado desde " + String.valueOf(socket.getInetAddress()));
                HiloCliente hilo = new HiloCliente(socket);
                hilo.run();
            }
        } catch (Throwable var6) {
            try {
                servidor.close();
            } catch (Throwable var5) {
                var6.addSuppressed(var5);
            }

            throw var6;
        }
    }
}
