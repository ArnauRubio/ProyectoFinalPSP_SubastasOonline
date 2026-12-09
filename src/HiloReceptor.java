import java.io.DataInputStream;
import javax.crypto.SecretKey;

/**
 * Hilo del cliente que está SIEMPRE leyendo lo que llega del servidor.
 *  - Si es un AVISO (otro cliente ha pujado), lo muestra en pantalla al momento.
 *  - Si es cualquier otra cosa, es la respuesta a una orden nuestra:
 *    la deja en el buzón para que la recoja el hilo principal.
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
                    buzon.dejar(mensaje);
                }
            }
        } catch (Exception e) {
            // El servidor cerró la conexión (por ejemplo, después de SALIR): el hilo termina
        }
    }
}