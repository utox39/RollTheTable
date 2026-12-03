package util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public class HashUtil {
    private static final String HEX_DIGITS = "0123456789abcdef";

    private HashUtil() {
    }

    /*@ public behavior
      @ requires hash != null;
      @ requires hash.length <= Integer.MAX_VALUE / 2;
      @ ensures \result != null;
      @ ensures \result.length() == 2 * hash.length;
      @*/
    public static String hashToHexString(byte[] hash) {
        StringBuilder hexString = new StringBuilder(2 * hash.length);
        int i = 0;
        //@ loop_writes hexString.*, i;
        //@ maintaining 0 <= i && i <= hash.length;
        //@ maintaining hexString.length() == 2 * i;
        for (; i < hash.length; i++) {
            int value = 0xff & hash[i];
            hexString.append(HEX_DIGITS.charAt(value >>> 4));
            hexString.append(HEX_DIGITS.charAt(value & 0x0f));
        }
        return hexString.toString();
    }

    /*@ public behavior
      @ requires s != null;
      @ ensures \result != null;
      @ ensures \result.length == 32;
      @*/
    public static byte[] digest(String s) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(s.getBytes(StandardCharsets.UTF_8));
            if (digest.length != 32) {
                throw new IllegalStateException("SHA-256 returned an unexpected digest length");
            }
            return digest;
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is unavailable", e);
        }
    }

}
