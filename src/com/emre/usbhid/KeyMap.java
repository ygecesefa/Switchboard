package com.emre.usbhid;

import java.util.HashMap;
import java.util.Map;

/**
 * Karakter -> USB HID klavye kodu eşlemesi.
 * Bilgisayar tarafında hangi klavye düzeni seçiliyse (Türkçe Q / US) aynısı seçilmeli,
 * çünkü HID sadece "tuş konumu" gönderir; harfi bilgisayardaki düzen belirler.
 */
public class KeyMap {
    public static final int MOD_SHIFT = 0x02;
    public static final int MOD_ALTGR = 0x40; // Sağ Alt

    public static final int KEY_ENTER = 0x28;
    public static final int KEY_SPACE = 0x2C;

    public static class Stroke {
        public final int mod, key;
        public final boolean dead; // ölü tuş: ardından boşluk gerekir
        Stroke(int mod, int key, boolean dead) { this.mod = mod; this.key = key; this.dead = dead; }
    }

    private final Map<Character, Stroke> map = new HashMap<>();
    public final String name;

    private KeyMap(String name) { this.name = name; }

    private void put(char c, int mod, int key) { map.put(c, new Stroke(mod, key, false)); }
    private void dead(char c, int mod, int key) { map.put(c, new Stroke(mod, key, true)); }

    public Stroke get(char c) { return map.get(c); }

    private void common() {
        for (int i = 0; i < 9; i++) put((char) ('1' + i), 0, 0x1E + i);
        put('0', 0, 0x27);
        put('\n', 0, KEY_ENTER);
        put('\t', 0, 0x2B);
        put(' ', 0, KEY_SPACE);
    }

    private void letters() {
        for (int i = 0; i < 26; i++) {
            put((char) ('a' + i), 0, 0x04 + i);
            put((char) ('A' + i), MOD_SHIFT, 0x04 + i);
        }
    }

    public static KeyMap us() {
        KeyMap m = new KeyMap("US");
        m.common();
        m.letters();
        String shifted = "!@#$%^&*()";
        for (int i = 0; i < 10; i++) m.put(shifted.charAt(i), MOD_SHIFT, i == 9 ? 0x27 : 0x1E + i);
        m.put('-', 0, 0x2D); m.put('_', MOD_SHIFT, 0x2D);
        m.put('=', 0, 0x2E); m.put('+', MOD_SHIFT, 0x2E);
        m.put('[', 0, 0x2F); m.put('{', MOD_SHIFT, 0x2F);
        m.put(']', 0, 0x30); m.put('}', MOD_SHIFT, 0x30);
        m.put('\\', 0, 0x31); m.put('|', MOD_SHIFT, 0x31);
        m.put(';', 0, 0x33); m.put(':', MOD_SHIFT, 0x33);
        m.put('\'', 0, 0x34); m.put('"', MOD_SHIFT, 0x34);
        m.put('`', 0, 0x35); m.put('~', MOD_SHIFT, 0x35);
        m.put(',', 0, 0x36); m.put('<', MOD_SHIFT, 0x36);
        m.put('.', 0, 0x37); m.put('>', MOD_SHIFT, 0x37);
        m.put('/', 0, 0x38); m.put('?', MOD_SHIFT, 0x38);
        return m;
    }

    /** Windows / Linux "Türkçe Q" düzeni. */
    public static KeyMap trQ() {
        KeyMap m = new KeyMap("TR-Q");
        m.common();
        m.letters();
        // i / ı / İ / I
        m.put('ı', 0, 0x0C);          m.put('I', MOD_SHIFT, 0x0C);
        m.put('i', 0, 0x34);          m.put('İ', MOD_SHIFT, 0x34);
        m.put('ğ', 0, 0x2F);          m.put('Ğ', MOD_SHIFT, 0x2F);
        m.put('ü', 0, 0x30);          m.put('Ü', MOD_SHIFT, 0x30);
        m.put('ş', 0, 0x33);          m.put('Ş', MOD_SHIFT, 0x33);
        m.put('ö', 0, 0x36);          m.put('Ö', MOD_SHIFT, 0x36);
        m.put('ç', 0, 0x37);          m.put('Ç', MOD_SHIFT, 0x37);
        m.put('.', 0, 0x38);          m.put(':', MOD_SHIFT, 0x38);
        m.put(',', 0, 0x31);          m.put(';', MOD_SHIFT, 0x31);
        m.put('<', 0, 0x64);          m.put('>', MOD_SHIFT, 0x64);
        m.put('"', 0, 0x35);          m.put('é', MOD_SHIFT, 0x35);
        m.put('*', 0, 0x2D);          m.put('?', MOD_SHIFT, 0x2D);
        m.put('-', 0, 0x2E);          m.put('_', MOD_SHIFT, 0x2E);
        // Shift + rakamlar
        m.put('!', MOD_SHIFT, 0x1E);
        m.put('\'', MOD_SHIFT, 0x1F);
        m.dead('^', MOD_SHIFT, 0x20);
        m.put('+', MOD_SHIFT, 0x21);
        m.put('%', MOD_SHIFT, 0x22);
        m.put('&', MOD_SHIFT, 0x23);
        m.put('/', MOD_SHIFT, 0x24);
        m.put('(', MOD_SHIFT, 0x25);
        m.put(')', MOD_SHIFT, 0x26);
        m.put('=', MOD_SHIFT, 0x27);
        // AltGr
        m.put('£', MOD_ALTGR, 0x1F);
        m.put('#', MOD_ALTGR, 0x20);
        m.put('$', MOD_ALTGR, 0x21);
        m.put('½', MOD_ALTGR, 0x22);
        m.put('{', MOD_ALTGR, 0x24);
        m.put('[', MOD_ALTGR, 0x25);
        m.put(']', MOD_ALTGR, 0x26);
        m.put('}', MOD_ALTGR, 0x27);
        m.put('\\', MOD_ALTGR, 0x2D);
        m.put('|', MOD_ALTGR, 0x2E);
        m.put('@', MOD_ALTGR, 0x14);  // AltGr+Q
        m.put('€', MOD_ALTGR, 0x08);  // AltGr+E
        m.put('æ', MOD_ALTGR, 0x04);
        m.put('ß', MOD_ALTGR, 0x16);
        m.dead('¨', MOD_ALTGR, 0x2F);
        m.dead('~', MOD_ALTGR, 0x30);
        m.dead('´', MOD_ALTGR, 0x33);
        m.dead('`', MOD_ALTGR, 0x31);
        return m;
    }

    /** Klavyede olmayan yaygın karakterleri benzerine çevirir. */
    public static String normalize(String s, boolean asciiOnly) {
        s = s.replace("\r\n", "\n").replace('\r', '\n')
             .replace(' ', ' ').replace(' ', ' ').replace(' ', ' ')
             .replace('“', '"').replace('”', '"').replace('„', '"')
             .replace('‘', '\'').replace('’', '\'').replace('‚', '\'')
             .replace('–', '-').replace('—', '-').replace('−', '-')
             .replace("…", "...").replace("​", "").replace("﻿", "");
        if (asciiOnly) {
            s = s.replace('ı', 'i').replace('İ', 'I').replace('ğ', 'g').replace('Ğ', 'G')
                 .replace('ş', 's').replace('Ş', 'S').replace('ç', 'c').replace('Ç', 'C')
                 .replace('ö', 'o').replace('Ö', 'O').replace('ü', 'u').replace('Ü', 'U');
        }
        return s;
    }
}
