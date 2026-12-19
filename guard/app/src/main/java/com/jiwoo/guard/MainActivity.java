package com.jiwoo.guard;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.text.DateFormat;
import java.util.Date;

/** One screen: status, first-time setup, asking for a pass, and the screen inspector. */
public class MainActivity extends Activity {
    static final String UNLOCK_PAGE = "https://claude.ai/artifact/AJeksYj3jzeP2cswWUr32p#guard";
    static final int BG = Color.parseColor("#1a0f1f"), CARD = Color.parseColor("#24172b"),
            ROSE = Color.parseColor("#ff8fa3"), MUT = Color.parseColor("#bcaec8");

    private LinearLayout box;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(BG);
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(BG);
        box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(20);
        box.setPadding(pad, dp(28), pad, dp(40));
        sv.addView(box);
        setContentView(sv);
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }

    private void render() {
        box.removeAllViews();
        text("Jiwoo Guard", 34, Color.WHITE, true);

        boolean on = serviceOn();
        boolean unlocked = Guard.unlocked(this);
        String state = !on ? "Off. Turn it on below."
                : unlocked ? "Unlocked until " + DateFormat.getTimeInstance(DateFormat.SHORT).format(new Date(Guard.passUntil(this)))
                : "Locked. Instagram is DMs only.";
        text(state, 18, unlocked || !on ? ROSE : MUT, false);

        if (!on) {
            card();
            text("Step 1. Turn on the service", 18, Color.WHITE, true);
            text("Open Accessibility, find Jiwoo Guard (on Samsung: Installed apps), and switch it on.", 15, MUT, false);
            button("Open Accessibility settings", v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        }

        if (!Guard.setupDone(this)) {
            card();
            text("Step 2. Link to Jiwoo OS (once)", 18, Color.WHITE, true);
            text("Copy this setup code, open Jiwoo OS, and paste it into the Instagram pass section. It's shown only once, so don't save it anywhere else.", 15, MUT, false);
            String s = Guard.secret(this);
            text(s.replaceAll("(.{8})", "$1 ").trim(), 20, ROSE, true);
            button("Copy setup code", v -> copy(s));
            button("Open Jiwoo OS", v -> open());
            button("Done, I pasted it", v -> { Guard.finishSetup(this); render(); });
            return;
        }

        card();
        if (unlocked) {
            text("You have a pass", 18, Color.WHITE, true);
            button("Lock again now", v -> { Guard.relock(this); render(); });
        } else {
            text("Ask for a pass", 18, Color.WHITE, true);
            text("Pick how long, then make your case to Claude in Jiwoo OS. Claude gives you a 6-digit code if you convince it.", 15, MUT, false);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            for (int m : new int[]{15, 30, 60, Guard.OFF_MINUTES}) {
                Button bt = styled(m == Guard.OFF_MINUTES ? "Off 24h" : m + " min");
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(48), 1);
                lp.setMargins(dp(3), dp(6), dp(3), 0);
                bt.setLayoutParams(lp);
                bt.setOnClickListener(v -> { Guard.newChallenge(this, m); render(); });
                row.addView(bt);
            }
            box.addView(row);

            String ch = Guard.challenge(this);
            if (ch != null) {
                int m = Guard.challengeMinutes(this);
                text("Your request: " + (m == Guard.OFF_MINUTES ? "off for 24 hours" : m + " minutes"), 15, MUT, false);
                text(ch, 40, ROSE, true);
                button("Copy request code and open Jiwoo OS", v -> { copy(ch); open(); });
                EditText in = new EditText(this);
                in.setHint("6-digit code from Claude");
                in.setInputType(InputType.TYPE_CLASS_NUMBER);
                in.setTextColor(Color.WHITE);
                in.setHintTextColor(MUT);
                in.setTextSize(22);
                box.addView(in);
                button("Unlock", v -> {
                    if (Guard.redeem(this, in.getText().toString())) toast("Unlocked. Use it for what you said.");
                    else toast("That code doesn't match this request.");
                    render();
                });
                text("Request codes expire after 20 minutes and work once.", 13, MUT, false);
            }
        }

        card();
        text("Inspector", 18, Color.WHITE, true);
        text("If DMs get blocked by mistake, turn this on, open your DMs, come back, and send Claude the screen IDs below.", 15, MUT, false);
        CheckBox cb = new CheckBox(this);
        cb.setText("Record Instagram screen IDs");
        cb.setTextColor(Color.WHITE);
        cb.setChecked(Guard.inspect(this));
        cb.setOnCheckedChangeListener((x, c) -> { Guard.setInspect(this, c); render(); });
        box.addView(cb);
        if (Guard.inspect(this)) {
            String ids = Guard.ids(this);
            text(ids.isEmpty() ? "Nothing recorded yet. Open Instagram." : ids, 12, MUT, false);
            if (!ids.isEmpty()) button("Copy screen IDs", v -> copy(ids));
        }
        if (unlocked) {
            text("Allowed screens (only editable with a pass)", 15, MUT, false);
            EditText pat = new EditText(this);
            pat.setText(Guard.patterns(this));
            pat.setTextColor(Color.WHITE);
            pat.setTextSize(14);
            box.addView(pat);
            button("Save allowed screens", v -> { Guard.setPatterns(this, pat.getText().toString().trim()); toast("Saved"); });
        }
    }

    private boolean serviceOn() {
        String s = Settings.Secure.getString(getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        return s != null && s.contains(getPackageName() + "/");
    }

    private void card() {
        View gap = new View(this);
        gap.setLayoutParams(new LinearLayout.LayoutParams(1, dp(18)));
        box.addView(gap);
        View line = new View(this);
        line.setBackgroundColor(CARD);
        line.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(2)));
        box.addView(line);
    }

    private void text(String s, int sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setTextIsSelectable(true);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(0, dp(8), 0, 0);
        box.addView(t);
    }

    private Button styled(String label) {
        Button bt = new Button(this);
        bt.setText(label);
        bt.setAllCaps(false);
        bt.setTextColor(Color.WHITE);
        GradientDrawable g = new GradientDrawable();
        g.setColor(CARD);
        g.setCornerRadius(dp(12));
        g.setStroke(dp(1), Color.parseColor("#3a2a42"));
        bt.setBackground(g);
        bt.setGravity(Gravity.CENTER);
        return bt;
    }

    private void button(String label, View.OnClickListener l) {
        Button bt = styled(label);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(50));
        lp.setMargins(0, dp(10), 0, 0);
        bt.setLayoutParams(lp);
        bt.setOnClickListener(l);
        box.addView(bt);
    }

    private void copy(String s) {
        ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Jiwoo Guard", s));
        toast("Copied");
    }

    private void open() {
        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(UNLOCK_PAGE))); }
        catch (Exception e) { toast("Open Jiwoo OS in your browser"); }
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }
}
