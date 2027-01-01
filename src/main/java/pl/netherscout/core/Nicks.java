package pl.netherscout.core;

import java.security.SecureRandom;

/** Losowe nicki. Minecraft dopuszcza najwyżej 16 znaków. */
public final class Nicks {
    public static final int LENGTH = 16;
    private static final String CHARS = "abcdefghijklmnopqrstuvwxyz0123456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private Nicks() {}

    public static String random() {
        StringBuilder b = new StringBuilder(LENGTH);
        for (int i = 0; i < LENGTH; i++) b.append(CHARS.charAt(RANDOM.nextInt(CHARS.length())));
        return b.toString();
    }

    public static boolean valid(String nick) {
        return nick != null && nick.matches("[A-Za-z0-9_]{3,16}");
    }
}
