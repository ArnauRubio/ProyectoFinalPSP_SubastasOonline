import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.HexFormat;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.IvParameterSpec;

/**
 * Métodos de ayuda que usan el cliente y el servidor:
 * - Enviar y recibir arrays de bytes por el socket.
 * - Cifrar y descifrar mensajes con AES (clave simétrica de sesión).
 * - Calcular el hash de la contraseña con SHA-256 y salt.
 */
public class Cifrado {

    // AES en modo CBC con relleno PKCS5. Necesita un IV (vector de inicialización)
    // aleatorio en cada mensaje para que dos mensajes iguales no se cifren igual.
    // (En los apuntes se recomienda GCM, pero usamos CBC + IvParameterSpec
    //  porque es la clase que tenemos en la lista de paquetes permitidos).
    private static final String ALGORITMO_AES = "AES/CBC/PKCS5Padding";

    // ================== ENVÍO Y RECEPCIÓN DE BYTES ==================

    /**
     * Envía un array de bytes: primero su longitud y luego los bytes.
     */
    public static void enviarBytes(DataOutputStream salida, byte[] datos) throws IOException {
        salida.writeInt(datos.length);
        salida.write(datos);
        salida.flush();
    }

    /**
     * Recibe un array de bytes enviado con enviarBytes().
     */
    public static byte[] recibirBytes(DataInputStream entrada) throws IOException {
        int longitud = entrada.readInt();
        byte[] datos = new byte[longitud];
        entrada.readFully(datos); // espera hasta tener todos los bytes
        return datos;
    }

    // ================== CIFRADO SIMÉTRICO (AES) ==================

    /**
     * Cifra un texto con la clave AES y lo envía (primero el IV y luego el texto cifrado).
     */
    public static void enviarCifrado(DataOutputStream salida, String texto, SecretKey clave) throws Exception {
        // 1. Generamos un IV aleatorio de 16 bytes
        byte[] iv = new byte[16];
        new SecureRandom().nextBytes(iv);

        // 2. Ciframos el texto
        Cipher cipher = Cipher.getInstance(ALGORITMO_AES);
        cipher.init(Cipher.ENCRYPT_MODE, clave, new IvParameterSpec(iv));
        byte[] cifrado = cipher.doFinal(texto.getBytes(StandardCharsets.UTF_8));

        // 3. Enviamos el IV (no es secreto) y el mensaje cifrado
        enviarBytes(salida, iv);
        enviarBytes(salida, cifrado);
    }

    /**
     * Recibe un mensaje cifrado con enviarCifrado() y lo devuelve descifrado.
     */
    public static String recibirCifrado(DataInputStream entrada, SecretKey clave) throws Exception {
        byte[] iv = recibirBytes(entrada);
        byte[] cifrado = recibirBytes(entrada);

        Cipher cipher = Cipher.getInstance(ALGORITMO_AES);
        cipher.init(Cipher.DECRYPT_MODE, clave, new IvParameterSpec(iv));
        byte[] descifrado = cipher.doFinal(cifrado);

        return new String(descifrado, StandardCharsets.UTF_8);
    }

    // ================== HASH DE CONTRASEÑAS ==================

    /**
     * Genera un salt aleatorio de 16 bytes y lo devuelve en hexadecimal.
     */
    public static String generarSalt() {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        return HexFormat.of().formatHex(salt);
    }

    /**
     * Calcula SHA-256(salt + contraseña) y lo devuelve en hexadecimal.
     * Así nunca guardamos la contraseña en claro, y dos usuarios con la
     * misma contraseña tendrán hashes distintos gracias al salt.
     */
    public static String hashPassword(String password, String salt) throws NoSuchAlgorithmException {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        md.update(salt.getBytes(StandardCharsets.UTF_8)); // primero el salt
        byte[] hash = md.digest(password.getBytes(StandardCharsets.UTF_8));
        return HexFormat.of().formatHex(hash);
    }
}
