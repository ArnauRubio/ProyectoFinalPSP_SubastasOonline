/**
 * Buzón (monitor) donde el hilo receptor del cliente deja las respuestas del servidor
 * y el hilo principal las recoge.
 *
 *  - recoger(): si todavía no hay respuesta, el hilo principal se queda esperando (wait).
 *  - dejar():   el hilo receptor guarda la respuesta y despierta al principal (notify).
 */
public class Buzon {

    private String mensaje = null;

    public synchronized void dejar(String nuevoMensaje) {
        mensaje = nuevoMensaje;
        notify();
    }

    public synchronized String recoger() throws InterruptedException {

        while (mensaje == null) {
            wait();
        }
        String recogido = mensaje;
        mensaje = null; // el buzón queda vacío para la siguiente respuesta
        return recogido;
    }
}