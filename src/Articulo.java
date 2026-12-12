/**
 * Representa un artículo y su precio actual en la subasta.
 */
public class Articulo {
    private int id;
    private String nombre;
    private double precio;
    private String mejorPostor;

    public Articulo(int id, String nombre, double precio) {
        this.id = id;
        this.nombre = nombre;
        this.precio = precio;
        this.mejorPostor = "-";
    }

    public int getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public synchronized double getPrecio() {
        return precio;
    }

    /**
     * Actualiza el precio y el mejor postor si la puja es superior.
     */
    public synchronized boolean pujar(String usuario, double importe) {
        if (importe > precio) {
            precio = importe;
            mejorPostor = usuario;
            return true;
        }
        return false;
    }

    @Override
    public synchronized String toString() {
        return "[" + id + "] " + nombre + " | Precio actual: " + precio
                + "€ | Mejor postor: " + mejorPostor;
    }
}
