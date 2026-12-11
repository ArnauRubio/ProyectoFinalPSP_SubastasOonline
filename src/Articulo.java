/** Representa un artículo y su precio actual en la subasta. */
public class Articulo {
    int id;
    String nombre;
    double precio;
    String mejorPostor;

    public Articulo(int id, String nombre, double precio) {
        this.id = id;
        this.nombre = nombre;
        this.precio = precio;
        this.mejorPostor = "-";
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public synchronized double getPrecio() {
        return precio;
    }

    public synchronized void setPrecio(double precio) {
        this.precio = precio;
    }

    /** Actualiza el precio y el mejor postor si la puja es superior. */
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
