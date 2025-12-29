package com.kiennguyen.vinabank.utils;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public class HashUtils {

    /**
     * Hashes a string using SHA-256
     * @param input The text to hash
     * @return Hashed hexadecimal string
     */
    public static String hashSHA256(String input) {
        if (input == null) return null;
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes());
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * Verifies if a plain string matches a hashed string
     * @param plainText The plain text to verify (e.g. entered PIN)
     * @param hashedText The previously hashed text (e.g. stored PIN)
     * @return true if matches
     */
    public static boolean verifyHash(String plainText, String hashedText) {
        if (plainText == null || hashedText == null) return false;
        String hashedInput = hashSHA256(plainText);
        return hashedInput != null && hashedInput.equalsIgnoreCase(hashedText);
    }
}
