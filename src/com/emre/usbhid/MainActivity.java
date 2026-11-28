package com.emre.usbhid;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {
    private static final int REQ_OPEN = 1;
    private static final int MENU_SETTINGS = 1;

    private Settings s;
    private EditText box;
    private RadioGroup rg;
    private RadioButton rbText, rbDucky;
    private TextView hidChip, status, current;
    private Button btnPlay, btnPause, btnStop, btnFromStart, btnClean;
    private boolean applyingMode;

    private final Handler ui = new Handler(Looper.getMainLooper());
    private volatile Player player;
    private volatile boolean busy;

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private int accent() {
        TypedValue tv = new TypedValue();
        getTheme().resolveAttribute(android.R.attr.colorAccent, tv, true);
        return tv.data;
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        s = Settings.load(this);
        buildUi();
        handleShare(getIntent());
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!busy) {
            s = Settings.load(this); // ayarlar ekranından dönünce tazele
            applyModeUi();
        }
        refreshHidChip();
    }

    @Override
    protected void onPause() {
        super.onPause();
        storeBox();
        s.save(this);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        handleShare(intent);
    }

    private void handleShare(Intent i) {
        if (i == null) return;
        if (Intent.ACTION_VIEW.equals(i.getAction()) && i.getData() != null) { loadUri(i.getData()); return; }
        if (Intent.ACTION_SEND.equals(i.getAction())) {
            Uri st = i.getParcelableExtra(Intent.EXTRA_STREAM);
            if (st != null) { loadUri(st); return; }
            CharSequence t = i.getCharSequenceExtra(Intent.EXTRA_TEXT);
            if (t != null) setLoaded(t.toString(), "Paylaşılan metin");
        }
    }

    /** Dosya/paylaşım metnini kutuya koy ve 32 sınırına göre kontrol et. */
    private void setLoaded(String t, String what) {
        t = t.replace("\uFEFF", "").replace("\r\n", "\n").replace('\r', '\n');
        while (t.endsWith("\n")) t = t.substring(0, t.length() - 1);
        setMode(false);
        box.setText(t);
        storeBox();
        s.startLine = 1;
        s.save(this);
        refreshStartInfo();
        String[] ls = t.split("\n", -1);
        int max = 0, longL = 0, longN = 0, odd = 0, oddL = 0;
        int lim = s.maxLen > 0 ? s.maxLen : 32;
        for (int k = 0; k < ls.length; k++) {
            String l = ls[k];
            if (l.length() > max) max = l.length();
            if (l.length() > lim) { longN++; if (longL == 0) longL = k + 1; }
            for (int c = 0; c < l.length(); c++) {
                char ch = l.charAt(c);
                if (ch < 32 || ch > 126) { odd++; if (oddL == 0) oddL = k + 1; }
            }
        }
        StringBuilder m = new StringBuilder(what).append(": ").append(ls.length).append(" satır, ")
                .append(t.replace("\n", "").length()).append(" karakter, en uzun ").append(max);
        boolean bad = false;
        if (s.nintendo && longN > 0) { m.append(" · ⚠ ").append(longN).append(" satır ").append(lim).append("'den uzun (ilki ").append(longL).append(")"); bad = true; }
        if (s.nintendo && odd > 0) { m.append(" · ⚠ ").append(odd).append(" garip karakter (ilki satır ").append(oddL).append(")"); bad = true; }
        if (!bad) m.append(" ✔");
        setStatus(m.toString(), bad);
    }

    private void loadUri(Uri u) {
        try (InputStream in = getContentResolver().openInputStream(u);
             BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            char[] buf = new char[8192];
            int n;
            while ((n = r.read(buf)) > 0) {
                sb.append(buf, 0, n);
                if (sb.length() > 2_000_000) throw new IOException("dosya çok büyük");
            }
            setLoaded(sb.toString(), "Dosya");
        } catch (Exception e) {
            setStatus("Dosya okunamadı: " + e.getMessage(), true);
        }
    }

    // ---------------- Arayüz ----------------

    private Button smallBtn(String t, View.OnClickListener c) {
        Button b = new Button(this, null, android.R.attr.borderlessButtonStyle);
        b.setText(t);
        b.setAllCaps(false);
        b.setTextSize(14);
        b.setOnClickListener(c);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setPadding(dp(6), 0, dp(6), 0);
        return b;
    }

    private static LinearLayout.LayoutParams w(float weight) {
        return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, weight);
    }

    private void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(10), dp(4), dp(10), dp(10));

        // Üst satır: mod seçimi + HID durumu
        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        rg = new RadioGroup(this);
        rg.setOrientation(RadioGroup.HORIZONTAL);
        rbText = new RadioButton(this); rbText.setText("Metin"); rbText.setId(View.generateViewId());
        rbDucky = new RadioButton(this); rbDucky.setText("Ducky"); rbDucky.setId(View.generateViewId());
        rg.addView(rbText); rg.addView(rbDucky);
        top.addView(rg, w(1));
        hidChip = new TextView(this);
        hidChip.setTextSize(13);
        hidChip.setPadding(dp(10), dp(6), dp(4), dp(6));
        hidChip.setOnClickListener(v -> { if (!busy) new Thread(() -> doSetup()).start(); });
        top.addView(hidChip);
        root.addView(top);

        // Araç satırı
        LinearLayout tools = new LinearLayout(this);
        tools.addView(smallBtn("Yapıştır", v -> paste()), w(1));
        tools.addView(smallBtn("Sil", v -> box.setText("")), w(0.7f));
        btnClean = smallBtn("⏎ Temizle", v -> cleanEnters());
        tools.addView(btnClean, w(1.2f));
        tools.addView(smallBtn("Dosya", v -> openFile()), w(1));
        tools.addView(smallBtn("→ Ducky", v -> toDucky()), w(1));
        root.addView(tools);

        // Yazı alanı
        box = new EditText(this);
        box.setGravity(Gravity.TOP | Gravity.START);
        box.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        box.setHorizontallyScrolling(false);
        box.setTypeface(Typeface.MONOSPACE);
        box.setTextSize(14);
        box.setVerticalScrollBarEnabled(true);
        root.addView(box, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // Durum
        status = new TextView(this);
        status.setTextSize(13);
        status.setPadding(dp(4), dp(4), dp(4), 0);
        root.addView(status);
        current = new TextView(this);
        current.setTypeface(Typeface.MONOSPACE);
        current.setTextSize(12);
        current.setSingleLine(true);
        current.setEllipsize(android.text.TextUtils.TruncateAt.START);
        current.setPadding(dp(4), 0, dp(4), dp(4));
        root.addView(current);

        btnFromStart = smallBtn("", v -> { s.startLine = 1; s.save(this); refreshStartInfo(); });
        btnFromStart.setTextSize(12);
        root.addView(btnFromStart);

        // Kontrol satırı
        LinearLayout ctl = new LinearLayout(this);
        ctl.setGravity(Gravity.CENTER_VERTICAL);
        btnPlay = new Button(this);
        btnPlay.setText("▶  OYNAT");
        btnPlay.setTextSize(18);
        btnPlay.setTypeface(null, Typeface.BOLD);
        btnPlay.setTextColor(Color.WHITE);
        btnPlay.setBackgroundTintList(ColorStateList.valueOf(accent()));
        btnPlay.setOnClickListener(v -> play());
        btnPause = new Button(this);
        btnPause.setText("⏸");
        btnPause.setTextSize(18);
        btnPause.setOnClickListener(v -> togglePause());
        btnStop = new Button(this);
        btnStop.setText("■");
        btnStop.setTextSize(18);
        btnStop.setOnClickListener(v -> { Player p = player; if (p != null) p.stop = true; });
        ctl.addView(btnPlay, new LinearLayout.LayoutParams(0, dp(60), 2.2f));
        ctl.addView(btnPause, new LinearLayout.LayoutParams(0, dp(60), 1f));
        ctl.addView(btnStop, new LinearLayout.LayoutParams(0, dp(60), 1f));
        root.addView(ctl);

        setContentView(root);

        rg.setOnCheckedChangeListener((g, id) -> { if (!applyingMode) setMode(id == rbDucky.getId()); });
        applyModeUi();
        updateButtons();
        setStatus("Yaz/yapıştır ve ▶ OYNAT'a bas. Ayarlar sağ üstte ⚙.", false);
    }

    private void applyModeUi() {
        applyingMode = true;
        (s.duckyMode ? rbDucky : rbText).setChecked(true);
        applyingMode = false;
        box.setText(s.duckyMode ? s.duckyBuf : s.textBuf);
        btnClean.setVisibility(s.duckyMode ? View.GONE : View.VISIBLE);
        box.setHint(s.duckyMode
                ? "Ducky Script…\nSTRING merhaba\nENTER\nDELAY 500\nGUI r\nPAD A   (Switch kumandası)"
                : "Yazılacak metni buraya yapıştır…");
        refreshStartInfo();
    }

    private void storeBox() {
        if (box == null || s == null) return;
        if (s.duckyMode) s.duckyBuf = box.getText().toString();
        else s.textBuf = box.getText().toString();
    }

    private void setMode(boolean ducky) {
        if (ducky == s.duckyMode) return;
        storeBox();
        s.duckyMode = ducky;
        s.startLine = 1;
        s.save(this);
        applyModeUi();
    }

    private void refreshStartInfo() {
        if (btnFromStart == null) return;
        btnFromStart.setVisibility(s.startLine > 1 ? View.VISIBLE : View.GONE);
        btnFromStart.setText("Kaldığı yer: " + s.startLine + ". satır" + " · ↺ baştan al");
    }

    private void refreshHidChip() {
        final boolean nin = s.nintendo;
        final int lay = s.layout;
        new Thread(() -> {
            boolean ok;
            try { ok = Hid.get().isReady(nin); } catch (IOException e) { ok = false; }
            final boolean r = ok;
            ui.post(() -> {
                String mode = nin ? "🎮 Switch" : (lay == 0 ? "⌨ TR-Q" : "⌨ US");
                hidChip.setText((r ? "● " : "○ ") + mode + (r ? "" : " · kur"));
                hidChip.setTextColor(r ? Color.rgb(46, 125, 50) : Color.rgb(198, 40, 40));
            });
        }).start();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        MenuItem it = menu.add(0, MENU_SETTINGS, 0, "Ayarlar");
        it.setIcon(android.R.drawable.ic_menu_preferences);
        it.setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == MENU_SETTINGS) {
            if (busy) { setStatus("Oynatma sürerken ayarlar açılamaz.", true); return true; }
            storeBox();
            s.save(this);
            startActivity(new Intent(this, SettingsActivity.class));
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void paste() {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        ClipData cd = cm.getPrimaryClip();
        if (cd != null && cd.getItemCount() > 0) {
            CharSequence t = cd.getItemAt(0).coerceToText(this);
            box.setText(t);
            s.startLine = 1;
            refreshStartInfo();
            setStatus("Yapıştırıldı (" + t.length() + " karakter).", false);
        } else setStatus("Pano boş.", true);
    }

    private void openFile() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        i.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"text/*", "application/octet-stream", "application/x-lua"});
        try { startActivityForResult(i, REQ_OPEN); }
        catch (Exception e) { setStatus("Dosya seçici açılamadı.", true); }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != REQ_OPEN || res != RESULT_OK || data == null || data.getData() == null) return;
        loadUri(data.getData());
    }

    private void cleanEnters() {
        String before = box.getText().toString();
        if (before.trim().isEmpty()) { setStatus("Kutu boş.", true); return; }
        int max = s.maxLen > 0 ? s.maxLen : 32;
        String after = Ducky.cleanEnters(before, max);
        box.setText(after);
        storeBox();
        s.startLine = 1;
        s.save(this);
        refreshStartInfo();
        int lb = before.split("\n", -1).length, la = after.split("\n", -1).length;
        setStatus("⏎ Temizlendi: " + lb + " → " + la + " satır · " + Ducky.cleanJoined + " bölünmüş parça ("
                + max + " karakter) birleştirildi · " + Ducky.cleanEmpty + " boş satır silindi. Kontrol et!", false);
    }

    private void toDucky() {
        if (s.duckyMode) { setStatus("Zaten Ducky modundasın. Metin moduna geçip metni çevirebilirsin.", true); return; }
        storeBox();
        if (s.textBuf.trim().isEmpty()) { setStatus("Önce metin gir.", true); return; }
        s.startLine = 1;
        s.duckyBuf = Ducky.fromText(s.textBuf, s);
        s.duckyMode = true;
        s.save(this);
        applyModeUi();
        setStatus("Metin Ducky script'e çevrildi. İstersen düzenle, ▶ OYNAT ile çalıştır."
                + (LineWrap.hardBreaks > 0 ? " ⚠ " + LineWrap.hardBreaks + " yerde zorla bölündü, kontrol et!" : ""),
                LineWrap.hardBreaks > 0);
    }

    private void setStatus(String t, boolean err) {
        ui.post(() -> {
            status.setText(t);
            status.setTextColor(err ? Color.rgb(198, 40, 40) : Color.rgb(46, 125, 50));
        });
    }

    private void updateButtons() {
        ui.post(() -> {
            Player p = player;
            btnPlay.setEnabled(!busy);
            btnPause.setEnabled(busy && p != null);
            btnStop.setEnabled(busy && p != null);
            btnPause.setText(p != null && p.paused ? "▶" : "⏸");
            box.setEnabled(!busy);
            if (busy) getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        });
    }

    private void togglePause() {
        Player p = player;
        if (p == null) return;
        p.paused = !p.paused;
        updateButtons();
    }

    /** HID'i kurar (arka plan iş parçacığında çağrılmalı). Başarılı mı döner. */
    private boolean doSetup() {
        setStatus(s.nintendo ? "Klavye + Switch kumandası kuruluyor… (root izni ver)"
                : "HID klavye kuruluyor… (root izni ver)", false);
        boolean ok = false;
        try {
            RootShell.Result r = Hid.get().setup(s);
            ok = Hid.get().isReady(s.nintendo);
            setStatus(ok ? "HID hazır ✔" : "HID kurulamadı ✘\n" + r.out, !ok);
        } catch (IOException e) {
            setStatus("Kurulum hatası: " + e.getMessage(), true);
        }
        refreshHidChip();
        return ok;
    }

    private void play() {
        if (busy) return;
        storeBox();
        s.save(this);
        final boolean textMode = !s.duckyMode;
        String script;
        if (textMode) {
            if (s.textBuf.isEmpty()) { setStatus("Kutu boş.", true); return; }
            script = Ducky.fromText(s.textBuf, s);
        } else {
            script = s.duckyBuf;
            if (script.trim().isEmpty()) { setStatus("Script boş.", true); return; }
        }
        Ducky.Program prog = Ducky.compile(script, s.keyMap(), s.nAPress);
        if (!prog.errors.isEmpty()) {
            StringBuilder sb = new StringBuilder("Script hataları (" + prog.errors.size() + "):\n");
            for (int i = 0; i < Math.min(5, prog.errors.size()); i++) sb.append(prog.errors.get(i)).append('\n');
            setStatus(sb.toString().trim(), true);
            return;
        }
        if (!textMode && s.startLine > 1) {
            Ducky.Program cut = new Ducky.Program();
            for (Ducky.Op o : prog.ops)
                if (o.line >= s.startLine || o.type == Ducky.T_DEFDELAY) cut.ops.add(o);
            cut.usesPad = prog.usesPad;
            prog = cut;
        }
        if (prog.usesPad && !s.nintendo) {
            setStatus("Script PAD komutu içeriyor: Ayarlar ⚙ > Nintendo modunu aç.", true);
            return;
        }
        final Ducky.Program fp = prog;
        final Settings fs = s;
        busy = true;
        player = null;
        updateButtons();
        new Thread(() -> {
            boolean ready;
            try { ready = Hid.get().isReady(fs.nintendo); } catch (IOException e) { ready = false; }
            if (!ready && !doSetup()) { busy = false; updateButtons(); return; }
            Player p = new Player(fs, new Player.Listener() {
                @Override public void status(String t, boolean err) { setStatus(t, err); }
                @Override public void current(String t) { ui.post(() -> current.setText(t)); }
                @Override public void cue() { beep(); }
                @Override public void finished(boolean ok, int tag, int line) {
                    int resume = textMode ? tag : line;
                    fs.startLine = ok ? 1 : Math.max(1, resume);
                    ui.post(() -> {
                        fs.save(MainActivity.this);
                        refreshStartInfo();
                        if (!ok && resume > 1)
                            status.append("\n▶ tekrar basınca " + resume + ". satırdan" + " devam eder.");
                    });
                }
            });
            player = p;
            updateButtons();
            p.run(fp, fs.startDelay);
            player = null;
            busy = false;
            updateButtons();
        }, "player").start();
    }

    private android.media.ToneGenerator tone;

    private void beep() {
        try {
            if (tone == null) tone = new android.media.ToneGenerator(android.media.AudioManager.STREAM_MUSIC, 100);
            tone.startTone(android.media.ToneGenerator.TONE_PROP_BEEP2, 300);
        } catch (Exception ignored) {}
        try {
            android.os.Vibrator v = (android.os.Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
            if (v != null) v.vibrate(200);
        } catch (Exception ignored) {}
    }

    @Override
    protected void onDestroy() {
        Player p = player;
        if (p != null) p.stop = true;
        super.onDestroy();
    }
}
