package com.emre.usbhid;

import java.util.ArrayList;
import java.util.List;

/**
 * Uzun satırları en fazla N karakterlik satırlara böler; kelime, sayı ve
 * "..." / '...' içinde ASLA bölmez. Kod (Lua vb.) için güvenli noktalar:
 * boşluklar ve ( ) , ; { } gibi ayraçlar. "--" yorumu bölünürse devam
 * satırı yine "--" ile başlar.
 */
public class LineWrap {
    public static int hardBreaks = 0; // güvenli yer bulunamayıp zorla bölünen sayısı
    public static int stringSplits = 0; // ".." ile ikiye ayrılan uzun metin sayısı

    private static boolean ident(char c) {
        return Character.isLetterOrDigit(c) || c == '_';
    }

    private static final String SEP = "(){},;";

    public static String wrapText(String text, int max) {
        hardBreaks = 0;
        stringSplits = 0;
        if (max <= 0) return text;
        StringBuilder sb = new StringBuilder();
        String[] lines = text.split("\n", -1);
        for (int i = 0; i < lines.length; i++) {
            if (i > 0) sb.append('\n');
            List<String> parts = wrapLine(lines[i], max);
            for (int j = 0; j < parts.size(); j++) {
                if (j > 0) sb.append('\n');
                sb.append(parts.get(j));
            }
        }
        return sb.toString();
    }

    public static List<String> wrapLine(String line, int max) {
        List<String> out = new ArrayList<>();
        String rest = line;
        boolean contComment = false;
        while (true) {
            String cur = contComment ? "--" + rest : rest;
            if (cur.length() <= max) { out.add(cur); break; }
            int prefix = contComment ? 2 : 0;
            int brk = findBreak(cur, max, prefix);
            String head, tail;
            int[] sp = brk < 0 && !contComment ? stringSplit(cur, max) : null;
            if (sp != null) {
                // uzun "metin" -> "met" ..  /  "in"   (Lua'da değer aynı kalır)
                char q = (char) sp[1];
                out.add(cur.substring(0, sp[0]) + q + " ..");
                rest = q + cur.substring(sp[0]);
                contComment = false;
                stringSplits++;
                continue;
            }
            if (brk < 0) {
                hardBreaks++;
                head = cur.substring(0, max);
                tail = cur.substring(max);
            } else {
                head = cur.substring(0, brk);
                tail = cur.substring(brk);
            }
            boolean inComment = commentAt(cur, head.length());
            head = rtrim(head);
            tail = ltrim(tail);
            if (head.isEmpty()) { // güvenlik: sonsuz döngüye girmesin
                head = cur.substring(0, max);
                tail = cur.substring(max);
                hardBreaks++;
            }
            out.add(head);
            if (tail.isEmpty()) break;
            rest = tail;
            contComment = inComment;
        }
        return out;
    }

    /** cur içinde [0,max] aralığında en sağdaki güvenli bölme noktası (yeni satır bu indeksten başlar). */
    private static int findBreak(String s, int max, int from) {
        int best = -1;
        char quote = 0;
        boolean comment = false;
        int limit = Math.min(max, s.length());
        for (int i = 0; i <= limit; i++) {
            if (i > from && quote == 0) {
                char l = s.charAt(i - 1);
                char r = i < s.length() ? s.charAt(i) : ' ';
                boolean ok;
                if (l == ' ' || l == '\t' || r == ' ' || r == '\t') ok = true;
                else if (comment) ok = false;
                else if (SEP.indexOf(l) >= 0 || SEP.indexOf(r) >= 0) ok = true;
                else ok = false;
                if (ok && i > from) best = i;
            }
            if (i >= s.length()) break;
            char c = s.charAt(i);
            if (comment) continue;
            if (quote != 0) {
                if (c == '\\') { i++; continue; }
                if (c == quote) quote = 0;
            } else if (c == '"' || c == '\'') {
                quote = c;
            } else if (c == '-' && i + 1 < s.length() && s.charAt(i + 1) == '-') {
                comment = true;
            }
        }
        return best;
    }

    /** pos noktası "--" yorumunun içinde mi (string dışında)? */
    private static boolean commentAt(String s, int pos) {
        char quote = 0;
        for (int i = 0; i < pos && i < s.length(); i++) {
            char c = s.charAt(i);
            if (quote != 0) {
                if (c == '\\') { i++; continue; }
                if (c == quote) quote = 0;
            } else if (c == '"' || c == '\'') {
                quote = c;
            } else if (c == '-' && i + 1 < s.length() && s.charAt(i + 1) == '-') {
                return true;
            }
        }
        return false;
    }

    /**
     * s'nin [0,max-4] aralığında bir "..." / '...' metninin içinde, kaçış dizisini
     * (\\n, \\0, \\123, \\x41 …) bölmeyen en sağdaki nokta. {indeks, tırnak} ya da null.
     * Kesilen satır: s[0..k] + tırnak + " .." (uzunluk k+4 <= max).
     */
    private static int[] stringSplit(String s, int max) {
        int limit = max - 4;
        char quote = 0;
        int qStart = -1, best = -1;
        char bestQ = 0;
        for (int i = 0; i < s.length() && i <= limit; i++) {
            char c = s.charAt(i);
            if (quote != 0) {
                // i noktasında bölmek güvenli mi? (metnin içinde, en az 1 karakter sonra)
                if (i > qStart + 1 && c != quote) { best = i; bestQ = quote; }
                if (c == '\\') {
                    int j = i + 1;
                    if (j < s.length()) {
                        char e = s.charAt(j);
                        if (Character.isDigit(e)) {
                            int n = 0;
                            while (j < s.length() && n < 3 && Character.isDigit(s.charAt(j))) { j++; n++; }
                            i = j - 1;
                        } else if (e == 'x') {
                            i = Math.min(s.length() - 1, j + 2);
                        } else if (e == 'u' && j + 1 < s.length() && s.charAt(j + 1) == '{') {
                            int close = s.indexOf('}', j);
                            i = close < 0 ? s.length() - 1 : close;
                        } else {
                            i = j;
                        }
                    }
                    continue;
                }
                if (c == quote) { quote = 0; }
            } else if (c == '"' || c == '\'') {
                quote = c; qStart = i;
            } else if (c == '-' && i + 1 < s.length() && s.charAt(i + 1) == '-') {
                break; // yorumun içindeki tırnaklar metin değildir
            }
        }
        return best > 0 ? new int[]{best, bestQ} : null;
    }

    private static String rtrim(String s) {
        int e = s.length();
        while (e > 0 && (s.charAt(e - 1) == ' ' || s.charAt(e - 1) == '\t')) e--;
        return s.substring(0, e);
    }

    private static String ltrim(String s) {
        int b = 0;
        while (b < s.length() && (s.charAt(b) == ' ' || s.charAt(b) == '\t')) b++;
        return s.substring(b);
    }
}
