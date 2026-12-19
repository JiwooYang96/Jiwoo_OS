package com.jiwoo.guard;

import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
import android.net.Uri;
import android.os.SystemClock;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Toast;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;

/** Keeps Instagram on DMs, and keeps its own settings shut while locked. */
public class GuardService extends AccessibilityService {
    static final String IG = "com.instagram.android";
    static final String PREFIX = IG + ":id/";
    private long last = 0, backoffUntil = 0;
    private final ArrayDeque<Long> hits = new ArrayDeque<>();

    @Override
    public void onAccessibilityEvent(AccessibilityEvent e) {
        if (e == null || e.getPackageName() == null) return;
        String pkg = e.getPackageName().toString();
        boolean ig = pkg.equals(IG);
        boolean settings = pkg.contains("settings") || pkg.contains("packageinstaller")
                || pkg.contains("permissioncontroller") || pkg.equals("com.samsung.accessibility");
        if (!ig && !settings) return;

        long now = SystemClock.uptimeMillis();
        if (now - last < 700) return;
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null || root.getPackageName() == null || !root.getPackageName().toString().equals(pkg)) return;

        if (ig) {
            Set<String> ids = new TreeSet<>();
            collect(root, ids, 0, new int[]{0});
            if (Guard.inspect(this) && !ids.isEmpty()) Guard.saveIds(this, String.join(", ", ids));
            if (Guard.unlocked(this) || ids.isEmpty()) return;
            Pattern allow;
            try { allow = Pattern.compile(Guard.patterns(this)); }
            catch (Exception ex) { allow = Pattern.compile(Guard.DEFAULT_ALLOW); }
            for (String id : ids) if (allow.matcher(id).find()) return;
            last = now;
            block(now);
        } else {
            if (Guard.fullyOff(this)) return;
            if (mentionsUs(root, 0, new int[]{0})) {
                last = now;
                performGlobalAction(GLOBAL_ACTION_HOME);
                Toast.makeText(this, "Jiwoo Guard is locked. Make your case in Jiwoo OS.", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void block(long now) {
        if (now < backoffUntil) { performGlobalAction(GLOBAL_ACTION_HOME); return; }
        hits.addLast(now);
        while (!hits.isEmpty() && now - hits.peekFirst() > 6000) hits.removeFirst();
        if (hits.size() >= 4) {
            hits.clear();
            backoffUntil = now + 15000;
            performGlobalAction(GLOBAL_ACTION_HOME);
            Toast.makeText(this, "Jiwoo Guard couldn't find your DMs. Turn on Inspector and send Claude the screen IDs.", Toast.LENGTH_LONG).show();
            return;
        }
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.instagram.com/direct/inbox/"));
            i.setPackage(IG);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(i);
        } catch (Exception ex) {
            performGlobalAction(GLOBAL_ACTION_BACK);
        }
    }

    private void collect(AccessibilityNodeInfo n, Set<String> out, int depth, int[] count) {
        if (n == null || depth > 40 || count[0]++ > 800) return;
        String id = n.getViewIdResourceName();
        if (id != null) out.add(id.startsWith(PREFIX) ? id.substring(PREFIX.length()) : id);
        for (int i = 0; i < n.getChildCount(); i++) collect(n.getChild(i), out, depth + 1, count);
    }

    private boolean mentionsUs(AccessibilityNodeInfo n, int depth, int[] count) {
        if (n == null || depth > 40 || count[0]++ > 1200) return false;
        CharSequence t = n.getText(), d = n.getContentDescription();
        if (t != null && t.toString().toLowerCase(Locale.ROOT).contains("jiwoo guard")) return true;
        if (d != null && d.toString().toLowerCase(Locale.ROOT).contains("jiwoo guard")) return true;
        for (int i = 0; i < n.getChildCount(); i++) if (mentionsUs(n.getChild(i), depth + 1, count)) return true;
        return false;
    }

    @Override
    public void onInterrupt() {}
}
