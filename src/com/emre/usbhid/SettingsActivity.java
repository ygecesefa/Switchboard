package com.emre.usbhid;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.Gravity;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class SettingsActivity extends Activity {
    interface IntSet { void set(int v); }
    interface BoolSet { void set(boolean v); }
    interface StrSet { void set(String v); }

    private Settings s;
    private LinearLayout root;
    private final List<Runnable> commits = new ArrayList<>();
    private final Handler ui = new Handler(Looper.getMainLooper());
    private TextView hidStatus;
    private EditText[] timing;
    private Spinner profileSpin, layoutSpin;
    private CheckBox cbNintendo;
    private EditText maxLenField;
    private CheckBox trimBox;
    private int lastProfile;

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setTitle("Ayarlar");
        if (getActionBar() != null) getActionBar().setDisplayHomeAsUpEnabled(true);
        s = Settings.load(this);
        ScrollView sv = new ScrollView(this);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(14), dp(4), dp(14), dp(24));
        sv.addView(root);
        build();
        setContentView(sv);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) { finish(); return true; }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onPause() {
        super.onPause();
        commit();
    }

    private void commit() {
        for (Runnable r : commits) r.run();
        Settings cur = Settings.load(this); // ana ekrandaki metinleri koru
        s.textBuf = cur.textBuf; s.duckyBuf = cur.duckyBuf; s.duckyMode = cur.duckyMode;
        s.save(this);
    }

    // ---------- yardımcılar ----------

    private void header(String t) {
        TextView h = new TextView(this);
        h.setText(t);
        h.setTextSize(16);
        h.setTypeface(null, Typeface.BOLD);
        h.setPadding(0, dp(18), 0, dp(4));
        root.addView(h);
    }

    private void note(String t) {
        TextView n = new TextView(this);
        n.setText(t);
        n.setTextSize(12);
        n.setTextColor(Color.GRAY);
        n.setPadding(0, 0, 0, dp(4));
        root.addView(n);
    }

    private LinearLayout row() {
        LinearLayout l = new LinearLayout(this);
        l.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(l);
        return l;
    }

    private static LinearLayout.LayoutParams w(float f) {
        return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, f);
    }

    private LinearLayout labeled(String label, View v) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(0, 0, dp(6), 0);
        TextView t = new TextView(this);
        t.setText(label);
        t.setTextSize(12);
        l.addView(t);
        l.addView(v, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return l;
    }

    private static int num(EditText e, int def) {
        try { return Math.max(0, Integer.parseInt(e.getText().toString().trim())); }
        catch (NumberFormatException ex) { return def; }
    }

    private EditText num(LinearLayout parent, String label, int value, IntSet set) {
        EditText e = new EditText(this);
        e.setInputType(InputType.TYPE_CLASS_NUMBER);
        e.setSelectAllOnFocus(true);
        e.setGravity(Gravity.CENTER);
        e.setText(String.valueOf(value));
        commits.add(() -> set.set(num(e, value)));
        parent.addView(labeled(label, e), w(1));
        return e;
    }

    private EditText text(LinearLayout parent, String label, String value, StrSet set) {
        EditText e = new EditText(this);
        e.setSingleLine(true);
        e.setGravity(Gravity.CENTER);
        e.setText(value);
        commits.add(() -> set.set(e.getText().toString().trim()));
        parent.addView(labeled(label, e), w(1));
        return e;
    }

    private CheckBox check(String label, boolean value, BoolSet set) {
        CheckBox c = new CheckBox(this);
        c.setText(label);
        c.setChecked(value);
        commits.add(() -> set.set(c.isChecked()));
        root.addView(c);
        return c;
    }

    private Spinner spinner(String label, String[] items, int sel) {
        Spinner sp = new Spinner(this);
        ArrayAdapter<String> a = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, items);
        a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        sp.setAdapter(a);
        sp.setSelection(Math.min(sel, items.length - 1));
        root.addView(labeled(label, sp));
        return sp;
    }

    private Button button(LinearLayout parent, String t, View.OnClickListener c) {
        Button b = new Button(this);
        b.setText(t);
        b.setAllCaps(false);
        b.setOnClickListener(c);
        parent.addView(b, w(1));
        return b;
    }

    private void setHidStatus(String t, boolean err) {
        ui.post(() -> {
            hidStatus.setText(t);
            hidStatus.setTextColor(err ? Color.rgb(198, 40, 40) : Color.rgb(46, 125, 50));
        });
    }

    // ---------- ekran ----------

    private void build() {
        // --- Bağlantı ---
        header("Bağlantı (USB HID)");
        hidStatus = new TextView(this);
        hidStatus.setTextSize(13);
        root.addView(hidStatus);
        LinearLayout r = row();
        button(r, "HID Kur", v -> {
            commit();
            setHidStatus("Kuruluyor… (root izni ver)", false);
            new Thread(() -> {
                try {
                    RootShell.Result res = Hid.get().setup(s);
                    boolean ok = Hid.get().isReady(s.nintendo);
                    setHidStatus((ok ? "Hazır ✔\n" : "Kurulamadı ✘\n") + res.out, !ok);
                } catch (IOException e) { setHidStatus("Hata: " + e.getMessage(), true); }
            }).start();
        });
        button(r, "HID Kaldır", v -> {
            setHidStatus("Normal USB moduna dönülüyor…", false);
            new Thread(() -> {
                try { setHidStatus(Hid.get().teardown().out, false); }
                catch (IOException e) { setHidStatus("Hata: " + e.getMessage(), true); }
            }).start();
        });
        note("▶ OYNAT, HID kurulu değilse kendisi kurar. 'HID Kaldır' telefonun normal USB moduna (ADB/MTP) döner.");

        // --- Nintendo ---
        header("🎮 Nintendo Switch");
        cbNintendo = check("Nintendo modu (klavye + Switch kumandası)", s.nintendo, v -> s.nintendo = v);
        cbNintendo.setOnCheckedChangeListener((c, on) -> {
            if (on) {
                layoutSpin.setSelection(1);
                if (num(maxLenField, 0) == 0) maxLenField.setText("32");
                profileSpin.setSelection(0);
            }
        });
        check("★ Her satırdan sonra klavyeyi OTOMATİK aç (A = Keyboard +)", s.nAutoOpen, v -> s.nAutoOpen = v);
        note("Akış: Klavye KAPALI, seçim Keyboard + üstünde → ▶ OYNAT. Uygulama klavyeyi açar, satırı yazar → OK (+ +) → 'Satır arası bekleme' kadar bekler → "
                + "A ile Keyboard +'ı açar → sonraki satır. Enter basılmaz, yazılar peş peşe eklenir (rehberdeki yöntem). "
                + "★ kapalıysa her seferinde klavyeyi sen açarsın. Ayar değiştirince 'HID Kur'a tekrar bas.");
        check("Diğer USB fonksiyonlarını (ADB/MTP) geçici kapat — Switch için önerilir", s.nIsolate, v -> s.nIsolate = v);
        LinearLayout n2 = row();
        num(n2, "Satır arası bekleme (ms)", s.nLinePause, v -> s.nLinePause = v);
        num(n2, "Kumanda tuşu basılı (ms)", s.nAPress, v -> s.nAPress = v);
        template("Onayla (OK)", s.tOk, Settings.DEF_OK, v -> s.tOk = v);
        note("OTOMATİK (rehberdeki yöntem): 32'lik satırları alt alta yapıştır. Uygulama satırı yazar → OK (+ +) → "
                + "bekler → 'Klavyeyi aç' kutusundakini yapar (varsayılan: A = Keyboard +) → sonraki satır. Hepsi peş peşe eklenir, "
                + "Enter basılmaz. 'Klavyeyi aç' boşsa eski usul: klavyeyi sen açarsın. "
                + "'Alt satıra in' sadece editörde gerçekten alt satıra geçmek istersen doldurulur (genelde BOŞ bırak). "
                + "Kumanda tuşlarını kutuya kaydetmek için aşağıdan 'Kaydet' seç ve tuşlara bas.");
        tDownEdit = template("Alt satıra in (genelde boş)", s.tDown, "", v -> s.tDown = v);
        tOpenEdit = template("Klavyeyi aç (Keyboard +) — doluysa otomatik", s.tOpen, Settings.DEF_OPEN, v -> s.tOpen = v);
        recSpin = spinner("Kumanda tuşuna basınca kaydet:", new String[]{"Kaydetme (sadece gönder)", "→ Alt satıra in", "→ Klavyeyi aç"}, 0);
        LinearLayout n0 = row();
        text(n0, "USB VID", s.vid, v -> s.vid = v);
        text(n0, "USB PID", s.pid, v -> s.pid = v);
        TextView pt = new TextView(this);
        pt.setText("Kumanda testi:");
        pt.setTextSize(12);
        root.addView(pt);
        LinearLayout p1 = row();
        padBtn(p1, "A", Hid.BTN_A, Hid.HAT_NONE, "A");
        padBtn(p1, "B", Hid.BTN_B, Hid.HAT_NONE, "B");
        padBtn(p1, "X", Hid.BTN_X, Hid.HAT_NONE, "X");
        padBtn(p1, "Y", Hid.BTN_Y, Hid.HAT_NONE, "Y");
        padBtn(p1, "+", Hid.BTN_PLUS, Hid.HAT_NONE, "PLUS");
        padBtn(p1, "−", Hid.BTN_MINUS, Hid.HAT_NONE, "MINUS");
        LinearLayout p2 = row();
        padBtn(p2, "↑", 0, 0, "UP");
        padBtn(p2, "↓", 0, 4, "DOWN");
        padBtn(p2, "←", 0, 6, "LEFT");
        padBtn(p2, "→", 0, 2, "RIGHT");
        padBtn(p2, "L", Hid.BTN_L, Hid.HAT_NONE, "L");
        padBtn(p2, "R", Hid.BTN_R, Hid.HAT_NONE, "R");
        padBtn(p2, "⌂", Hid.BTN_HOME, Hid.HAT_NONE, "HOME");

        // --- Klavye ---
        header("Klavye");
        layoutSpin = spinner("Hedef cihazdaki klavye düzeni:", new String[]{"Türkçe Q", "İngilizce (US)"}, s.layout);
        commits.add(() -> s.layout = layoutSpin.getSelectedItemPosition());
        check("Türkçe harfleri sadeleştir (ş→s, ı→i …)", s.ascii, v -> s.ascii = v);

        // --- Hız ---
        header("Yazma hızı (her tuşta rastgele süre)");
        profileSpin = spinner("Hazır profil:", Settings.PROFILE_NAMES, s.profile);
        lastProfile = s.profile;
        commits.add(() -> s.profile = profileSpin.getSelectedItemPosition());
        LinearLayout h1 = row();
        EditText cMin = num(h1, "Tuş arası en az", s.charMin, v -> s.charMin = v);
        EditText cMax = num(h1, "Tuş arası en çok", s.charMax, v -> s.charMax = v);
        LinearLayout h2 = row();
        EditText hMin = num(h2, "Basılı tutma en az", s.holdMin, v -> s.holdMin = v);
        EditText hMax = num(h2, "Basılı tutma en çok", s.holdMax, v -> s.holdMax = v);
        LinearLayout h3 = row();
        EditText wp = num(h3, "Kelime sonu ek (ms)", s.wordPause, v -> s.wordPause = v);
        EditText ld = num(h3, "Satır sonu bekle (ms)", s.lineDelay, v -> s.lineDelay = v);
        LinearLayout h4 = row();
        EditText pc = num(h4, "Mola %", s.pauseChance, v -> s.pauseChance = v);
        EditText pMin = num(h4, "Mola en az", s.pauseMin, v -> s.pauseMin = v);
        EditText pMax = num(h4, "Mola en çok", s.pauseMax, v -> s.pauseMax = v);
        timing = new EditText[]{cMin, cMax, hMin, hMax, wp, ld, pc, pMin, pMax};
        profileSpin.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                if (pos == lastProfile) return;
                lastProfile = pos;
                if (pos < Settings.PROFILES.length)
                    for (int i = 0; i < timing.length; i++) timing[i].setText(String.valueOf(Settings.PROFILES[pos][i]));
            }
            @Override public void onNothingSelected(AdapterView<?> p) {}
        });
        note("Süreler milisaniye. Karşı cihaz harf kaçırırsa önce 'basılı tutma en az'ı, sonra 'tuş arası en az'ı artır.");

        // --- Metin ---
        header("Metin modu");
        check("Her satırdan sonra Enter bas", s.enterAfterLine, v -> s.enterAfterLine = v);
        trimBox = check("Satır başındaki boşlukları (girinti) atla", s.trim, v -> s.trim = v);
        LinearLayout m1 = row();
        maxLenField = num(m1, "Satır uzunluğu sınırı (0 = yok)", s.maxLen, v -> s.maxLen = v);
        num(m1, "Başlangıç satırı", s.startLine, v -> s.startLine = Math.max(1, v));
        note("Satır sınırı: uzun satırlar kelime ve \"metin\" bölünmeden, kod için güvenli yerlerden bölünür.");
        LinearLayout m2 = row();
        num(m2, "Başlamadan bekle (sn)", s.startDelay, v -> s.startDelay = v);
        Spinner fin = spinner("Bitince otomatik bas:", Settings.FINISH_NAMES, s.finish);
        commits.add(() -> s.finish = fin.getSelectedItemPosition());

        // --- Test ---
        header("Tek tuş testi (klavye)");
        String[][] keys = {
                {"Enter", "ENTER"}, {"Numpad Enter", "KP_ENTER"}, {"Ctrl+Enter", "CTRL ENTER"}, {"Shift+Enter", "SHIFT ENTER"},
                {"Tab", "TAB"}, {"Esc", "ESC"}, {"↓", "DOWN"}, {"→", "RIGHT"},
                {"←", "LEFT"}, {"↑", "UP"}, {"Backspace", "BACKSPACE"}, {"F1", "F1"}};
        LinearLayout kr = null;
        for (int i = 0; i < keys.length; i++) {
            if (i % 4 == 0) kr = row();
            final String[] k = keys[i];
            Button kb = button(kr, k[0], v -> sendKey(k[0], k[1]));
            kb.setTextSize(12);
        }
        note("USB Klavye · kelexine/hid-gadget-module yöntemi (ConfigFS HID). Root gerekir.");
    }

    private EditText tDownEdit, tOpenEdit;
    private Spinner recSpin;

    private EditText template(String label, String value, String def, StrSet set) {
        TextView t = new TextView(this);
        t.setText(label);
        t.setTextSize(13);
        t.setPadding(0, dp(8), 0, 0);
        root.addView(t);
        EditText e = new EditText(this);
        e.setTypeface(Typeface.MONOSPACE);
        e.setTextSize(12);
        e.setGravity(Gravity.TOP | Gravity.START);
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        e.setHorizontallyScrolling(false);
        e.setText(value);
        root.addView(e, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        commits.add(() -> set.set(e.getText().toString()));
        LinearLayout r = row();
        button(r, "▶ Bu adımı test et", v -> runSnippet(label, e.getText().toString()));
        button(r, "Varsayılan", v -> e.setText(def));
        return e;
    }

    private void runSnippet(String label, String script) {
        commit();
        Ducky.Program p = Ducky.compile(script, s.keyMap(), s.nAPress);
        if (!p.errors.isEmpty()) { setHidStatus("Hata: " + p.errors.get(0), true); return; }
        setHidStatus("Test: " + label + " … (3 sn sonra)", false);
        new Thread(() -> {
            try {
                if (!Hid.get().isReady(s.nintendo)) { setHidStatus("HID kurulu değil: 'HID Kur'a bas.", true); return; }
                Thread.sleep(3000);
                new Player(s, new Player.Listener() {
                    @Override public void status(String t, boolean err) { if (err) setHidStatus(t, true); }
                    @Override public void current(String t) {}
                    @Override public void finished(boolean ok, int tag, int line) {
                        if (ok) setHidStatus("Test bitti: " + label, false);
                    }
                }).run(p, 0);
            } catch (Exception ex) { setHidStatus("Hata: " + ex.getMessage(), true); }
        }).start();
    }

    private void padBtn(LinearLayout parent, String label, int buttons, int hat, String ducky) {
        Button b = button(parent, label, v -> { record(ducky); new Thread(() -> {
            try {
                if (!Hid.get().isReady(true)) { setHidStatus("Kumanda yok: Nintendo modunu aç, 'HID Kur'a bas.", true); return; }
                Hid.get().pad(buttons, hat);
                Thread.sleep(Math.max(30, s.nAPress));
                Hid.get().pad(0, Hid.HAT_NONE);
                setHidStatus("Kumanda: " + label + " gönderildi", false);
            } catch (Exception e) { setHidStatus("Hata: " + e.getMessage(), true); }
        }).start(); });
        b.setMinWidth(0);
        b.setMinimumWidth(0);
    }

    /** Öğrenme: seçili şablon kutusuna "PAD X" + bekleme ekle. */
    private void record(String ducky) {
        int w = recSpin == null ? 0 : recSpin.getSelectedItemPosition();
        EditText e = w == 1 ? tDownEdit : w == 2 ? tOpenEdit : null;
        if (e == null) return;
        String cur = e.getText().toString();
        if (!cur.isEmpty() && !cur.endsWith("\n")) cur += "\n";
        e.setText(cur + "PAD " + ducky + "\nDELAY 400\n");
    }

    private void sendKey(String name, String ducky) {
        new Thread(() -> {
            try {
                Ducky.Program p = Ducky.compile(ducky, KeyMap.us(), 50);
                Ducky.Op o = p.ops.get(0);
                if (!Hid.get().isReady(s.nintendo)) { setHidStatus("HID kurulu değil: 'HID Kur'a bas.", true); return; }
                Hid.get().tap(o.mod, o.key);
                setHidStatus("Gönderildi: " + name, false);
            } catch (Exception e) { setHidStatus("Hata: " + e.getMessage(), true); }
        }).start();
    }
}
