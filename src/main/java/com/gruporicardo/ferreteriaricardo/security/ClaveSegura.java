package com.gruporicardo.ferreteriaricardo.security;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public final class ClaveSegura {
    private static final int ITERACIONES = 210000;
    private static final int BITS = 256;
    private static final SecureRandom RANDOM = new SecureRandom();

    private ClaveSegura() { }

    public static String codificar(String clave) {
        byte[] sal = new byte[16];
        RANDOM.nextBytes(sal);
        byte[] hash = derivar(clave, sal);
        return "pbkdf2$" + ITERACIONES + "$" + Base64.getEncoder().encodeToString(sal) + "$"
                + Base64.getEncoder().encodeToString(hash);
    }

    public static boolean coincide(String clave, String almacenada) {
        try {
            String[] partes = almacenada.split("\\$");
            if (partes.length != 4 || !partes[0].equals("pbkdf2")) return false;
            byte[] sal = Base64.getDecoder().decode(partes[2]);
            byte[] hash = Base64.getDecoder().decode(partes[3]);
            byte[] intento = derivar(clave, sal, Integer.parseInt(partes[1]), hash.length * 8);
            return MessageDigest.isEqual(hash, intento);
        } catch (RuntimeException ex) {
            return false;
        }
    }

    private static byte[] derivar(String clave, byte[] sal) {
        return derivar(clave, sal, ITERACIONES, BITS);
    }

    private static byte[] derivar(String clave, byte[] sal, int iteraciones, int bits) {
        PBEKeySpec spec = new PBEKeySpec(clave.toCharArray(), sal, iteraciones, bits);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        } finally {
            spec.clearPassword();
        }
    }
}
