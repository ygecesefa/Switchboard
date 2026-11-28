package com.emre.usbhid;

/** Uygulama dili: varsayılan İngilizce, ikinci dil Türkçe (Ayarlar → Language). */
public final class L {
    private L() {}
    public static volatile boolean tr = false;

    /** İngilizce / Türkçe metinden geçerli dile uygun olanı döndürür. */
    public static String t(String en, String trk) { return tr ? trk : en; }
}
