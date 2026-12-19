package com.jiwoo.guard;

import android.content.Context;
import android.content.SharedPreferences;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/** Saved state and the unlock maths. The page in Jiwoo OS computes the same code. */
final class Guard {
    static final String ALPHA = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";
    static final int OFF_MINUTES = 1440;
    static final String DEFAULT_ALLOW = "direct_thread|direct_inbox|row_inbox|row_thread|thread_composer|thread_title";

    private Guard() {}

    static SharedPreferences p(Context c) { return c.getSharedPreferences("guard", Context.MODE_PRIVATE); }

    static String secret(Context c) {
        SharedPreferences s = p(c);
        String k = s.getString("secret", null);
        if (k == null) {
            byte[] b = new byte[16];
            new SecureRandom().nextBytes(b);
            StringBuilder sb = new StringBuilder();
            for (byte x : b) sb.append(String.format("%02x", x));
            k = sb.toString();
            s.edit().putString("secret", k).apply();
        }
        return k;
    }

    static boolean setupDone(Context c) { return p(c).getBoolean("setup", false); }
    static void finishSetup(Context c) { p(c).edit().putBoolean("setup", true).apply(); }

    static long passUntil(Context c) { return p(c).getLong("until", 0); }
    static int passMinutes(Context c) { return p(c).getInt("passMin", 0); }
    static boolean unlocked(Context c) { return System.currentTimeMillis() < passUntil(c); }
    static boolean fullyOff(Context c) { return unlocked(c) && passMinutes(c) >= OFF_MINUTES; }
    static void relock(Context c) { p(c).edit().putLong("until", 0).apply(); }

    static String newChallenge(Context c, int minutes) {
        SecureRandom r = new SecureRandom();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 5; i++) sb.append(ALPHA.charAt(r.nextInt(ALPHA.length())));
        // Last letter says how long: A 15 min, B 30, C 60, D off for 24h. The page reads it.
        sb.append(minutes == 15 ? 'A' : minutes == 30 ? 'B' : minutes == 60 ? 'C' : 'D');
        String ch = sb.toString();
        p(c).edit().putString("ch", ch).putInt("chMin", minutes)
                .putLong("chExp", System.currentTimeMillis() + 20 * 60_000L).apply();
        return ch;
    }

    static String challenge(Context c) {
        if (System.currentTimeMillis() > p(c).getLong("chExp", 0)) return null;
        return p(c).getString("ch", null);
    }

    static int challengeMinutes(Context c) { return p(c).getInt("chMin", 15); }

    /** HMAC-SHA256(secret, "CHALLENGE|MINUTES"), first 4 bytes as a positive int, mod 1,000,000. */
    static String code(String secret, String ch, int minutes) {
        try {
            Mac m = Mac.getInstance("HmacSHA256");
            m.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] h = m.doFinal((ch + "|" + minutes).getBytes(StandardCharsets.UTF_8));
            int v = ((h[0] & 0x7f) << 24) | ((h[1] & 0xff) << 16) | ((h[2] & 0xff) << 8) | (h[3] & 0xff);
            return String.format("%06d", v % 1_000_000);
        } catch (Exception e) {
            return "invalid";
        }
    }

    static boolean redeem(Context c, String entered) {
        String ch = challenge(c);
        if (ch == null) return false;
        int min = challengeMinutes(c);
        if (!code(secret(c), ch, min).equals(entered.trim())) return false;
        p(c).edit().remove("ch").putLong("chExp", 0)
                .putLong("until", System.currentTimeMillis() + min * 60_000L)
                .putInt("passMin", min).apply();
        return true;
    }

    static String patterns(Context c) { return p(c).getString("allow", DEFAULT_ALLOW); }
    static void setPatterns(Context c, String v) { p(c).edit().putString("allow", v).apply(); }
    static boolean inspect(Context c) { return p(c).getBoolean("inspect", false); }
    static void setInspect(Context c, boolean v) { p(c).edit().putBoolean("inspect", v).apply(); }
    static String ids(Context c) { return p(c).getString("ids", ""); }
    static void saveIds(Context c, String v) { p(c).edit().putString("ids", v).apply(); }
}
