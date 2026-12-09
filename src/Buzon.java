/**
 * Buzón (monitor) donde el hilo receptor del cliente deja las respuestas del servidor
 * y el hilo principal las recoge.
 *
 * Usa wait() y notify() como en los apuntes de multihilo:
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
        // Se comprueba en un while (no en un if), como dicen los apuntes
        while (mensaje == null) {
            wait();
        }
        String recogido = mensaje;
        mensaje = null; // el buzón queda vacío para la siguiente respuesta
        return recogido;
    }
}