package com.sistema.puntoventas.util;

import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

public class EncriptadorApiKey {

    private static final String CLAVE_SECRETA = "GALLETA_VINO9876";
    private static final String ALGORITMO = "AES";

    public static  String encriptar(String textoPlano) throws Exception{
        if(textoPlano == null || textoPlano.trim().isEmpty()) return "";

        SecretKeySpec secretKey = new SecretKeySpec(CLAVE_SECRETA.getBytes(StandardCharsets.UTF_8), ALGORITMO);
        Cipher cipher = Cipher.getInstance(ALGORITMO);
        cipher.init(Cipher.ENCRYPT_MODE, secretKey);
        byte[] textoEncriptado = cipher.doFinal(textoPlano.getBytes(StandardCharsets.UTF_8));
        // Lo convertimos a Base64 para que se pueda guardar como un String normal en SQLite
        return Base64.getEncoder().encodeToString(textoEncriptado);
    }


     //Desencripta la cadena Base64 de SQLite para recuperar la API Key original

    public static String desencriptar(String textoEncriptadoBase64) throws Exception {
        if (textoEncriptadoBase64 == null || textoEncriptadoBase64.isBlank()) return "";

        SecretKeySpec secretKey = new SecretKeySpec(CLAVE_SECRETA.getBytes(StandardCharsets.UTF_8), ALGORITMO);
        Cipher cipher = Cipher.getInstance(ALGORITMO);
        cipher.init(Cipher.DECRYPT_MODE, secretKey);

        byte[] textoPlanoBytes = cipher.doFinal(Base64.getDecoder().decode(textoEncriptadoBase64));
        return new String(textoPlanoBytes, StandardCharsets.UTF_8);
    }
}
