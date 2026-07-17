package com.sistema.puntoventas.util;

import org.mindrot.jbcrypt.BCrypt;

public class PasswordHasher {

    public static String hash(String contrasena){
        return BCrypt.hashpw(contrasena, BCrypt.gensalt());
    }

    public static  boolean verificar(String contrasena, String hashAlmacenado){
        try{
            return BCrypt.checkpw(contrasena, hashAlmacenado);
        } catch (Exception e){
            return false;
        }

    }
}
