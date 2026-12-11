/**
 * Almacena las respuestas que recibe el cliente.
 */
public class Buzon {

    private String mensaje = null;

    /** Guarda una respuesta y activa al hilo que la espera. */
    public synchronized void dejar(String nuevoMensaje) {
        mensaje = nuevoMensaje;
        notify();
    }

    /** Espera una respuesta y la devuelve cuando está disponible. */
    public synchronized String recoger() throws InterruptedException {

        try {
            while (mensaje == null) {
                wait();
            }
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
        String recogido = mensaje;
        mensaje = null;
        return recogido;
    }
}