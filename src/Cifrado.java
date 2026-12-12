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
 * Proporciona métodos para cifrar datos y proteger contraseñas.
 */
public class Cifrado {

    private static final String ALGORITMO_AES = "AES/CBC/PKCS5Padding";

    /**
     * Envía bytes precedidos por su longitud.
     */
    public static void enviarBytes(DataOutputStream salida, byte[] datos) throws IOException {
        salida.writeInt(datos.length);
        salida.write(datos);
        salida.flush();
    }

    /**
     * Recibe bytes enviados junto con su longitud.
     */
    public static byte[] recibirBytes(DataInputStream entrada) throws IOException {
        int longitud = entrada.readInt();
        byte[] datos = new byte[longitud];
        entrada.readFully(datos);
        return datos;
    }

    /**
     * Cifra y envía un mensaje mediante AES.
     */
    public static void enviarCifrado(DataOutputStream salida, String texto, SecretKey clave) throws Exception {

        byte[] bi = new byte[16];
        new SecureRandom().nextBytes(bi);

        Cipher cipher = Cipher.getInstance(ALGORITMO_AES);
        cipher.init(Cipher.ENCRYPT_MODE, clave, new IvParameterSpec(bi));
        byte[] cifrado = cipher.doFinal(texto.getBytes(StandardCharsets.UTF_8));

        enviarBytes(salida, bi);
        enviarBytes(salida, cifrado);
    }

    /**
     * Recibe y descifra un mensaje AES.
     */
    public static String recibirCifrado(DataInputStream entrada, SecretKey clave) throws Exception {
        byte[] bi = recibirBytes(entrada);
        byte[] cifrado = recibirBytes(entrada);

        Cipher cipher = Cipher.getInstance(ALGORITMO_AES);
        cipher.init(Cipher.DECRYPT_MODE, clave, new IvParameterSpec(bi));
        byte[] descifrado = cipher.doFinal(cifrado);

        return new String(descifrado, StandardCharsets.UTF_8);
    }

    /**
     * Genera un salt aleatorio en formato hexadecimal.
     */
    public static String generarSalt() {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        return HexFormat.of().formatHex(salt);
    }

    /**
     * Calcula el hash SHA-256 de una contraseña junto con su salt.
     */
    public static String hashPassword(String password, String salt) throws NoSuchAlgorithmException {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        md.update(salt.getBytes(StandardCharsets.UTF_8));
        byte[] hash = md.digest(password.getBytes(StandardCharsets.UTF_8));
        return HexFormat.of().formatHex(hash);
    }
}
