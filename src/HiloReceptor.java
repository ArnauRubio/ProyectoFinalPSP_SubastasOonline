import java.io.DataInputStream;
import javax.crypto.SecretKey;

/**
 * Lee las respuestas y los avisos que envía el servidor.
 */
public class HiloReceptor extends Thread {

    private DataInputStream entrada;
    private SecretKey claveAES;
    private Buzon buzon;

    public HiloReceptor(DataInputStream entrada, SecretKey claveAES, Buzon buzon) {
        this.entrada = entrada;
        this.claveAES = claveAES;
        this.buzon = buzon;
    }

    @Override
    public void run() {
        try {
            while (true) {
                String mensaje = Cifrado.recibirCifrado(entrada, claveAES);

                if (mensaje.startsWith("AVISO;")) {
                    System.out.println("\n*** NUEVA PUJA: " + mensaje.substring(6) + " ***");
                } else {
                    try {
                        buzon.dejar(mensaje);
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                }
            }
        } catch (Exception e) {
            /*El servidor ha cerrado la conexión (normal después de SALIR).
            Dejamos un mensaje en el buzón por si el hilo principal estaba esperando,
            así no se queda bloqueado para siempre si el servidor se cae.*/
            buzon.dejar("ERROR;Conexión con el servidor cerrada");
        }
    }
}