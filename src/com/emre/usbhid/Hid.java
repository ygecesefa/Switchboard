package com.emre.usbhid;

import java.io.IOException;

/**
 * USB HID gadget (ConfigFS, kelexine/hid-gadget-module yöntemi).
 *  - Klavye : functions/hid.gs1 -> /dev/hidg0
 *  - Nintendo modunda ek olarak Switch kumandası (HORI uyumlu): functions/hid.pad -> /dev/hidg1
 *    Kumanda arayüzü 0, klavye arayüzü 1 olur (eski script'teki sırayla aynı).
 * Tüm işlemler kalıcı bir "su" kabuğu üzerinden yapılır.
 */
public class Hid {
    private static final Hid INSTANCE = new Hid();
    public static Hid get() { return INSTANCE; }

    public static final String KBD = "/dev/hidg0";
    public static final String PAD = "/dev/hidg1";
    private static final String SAVED = "/data/local/tmp/usbklavye_saved";

    // Standart boot klavye (modüldeki keyboard-desc.bin ile aynı)
    private static final int[] KBD_DESC = hex(
        "05 01 09 06 a1 01 05 07 19 e0 29 e7 15 00 25 01 75 01 95 08 81 02 95 01 75 08 81 03 95 05 75 01" +
        " 05 08 19 01 29 05 91 02 95 01 75 03 91 03 95 06 75 08 15 00 25 65 05 07 19 00 29 65 81 00 c0");
    // Switch kumandası (eski script'teki GAMEPAD_DESCRIPTOR ile aynı)
    private static final int[] PAD_DESC = hex(
        "05 01 09 05 a1 01 15 00 25 01 35 00 45 01 75 01 95 10 05 09 19 01 29 10" +
        " 81 02 05 01 25 07 46 3b 01 75 04 95 01 65 14 09 39 81 42 65 00 95 01 81" +
        " 01 26 ff 00 46 ff 00 09 30 09 31 09 32 09 35 75 08 95 04 81 02 06 00 ff" +
        " 09 20 95 01 81 02 0a 21 26 95 08 91 02 c0");

    // Switch kumanda tuşları
    public static final int BTN_Y = 0x01, BTN_B = 0x02, BTN_A = 0x04, BTN_X = 0x08,
            BTN_L = 0x10, BTN_R = 0x20, BTN_ZL = 0x40, BTN_ZR = 0x80,
            BTN_MINUS = 0x100, BTN_PLUS = 0x200, BTN_LSTICK = 0x400, BTN_RSTICK = 0x800,
            BTN_HOME = 0x1000, BTN_CAPTURE = 0x2000;
    public static final int HAT_NONE = 8;

    private final RootShell sh = new RootShell();
    private boolean kbdOpen = false, padOpen = false;

    private static int[] hex(String s) {
        String[] p = s.trim().split("\\s+");
        int[] r = new int[p.length];
        for (int i = 0; i < p.length; i++) r[i] = Integer.parseInt(p[i], 16);
        return r;
    }

    private static String oct(int[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (int b : bytes) sb.append('\\').append(String.format("%03o", b & 0xff));
        return sb.toString();
    }

    private static final String COMMON = String.join("\n",
        "G=/config/usb_gadget/g1",
        "[ -d /config/usb_gadget ] || mount -t configfs none /config 2>/dev/null",
        "C=''; for c in b.1 c.1; do [ -d $G/configs/$c ] && { C=$G/configs/$c; break; }; done",
        "[ -z \"$C\" ] && for d in $G/configs/*; do [ -d \"$d\" ] && { C=$d; break; }; done",
        "U=$(cat $G/UDC 2>/dev/null)",
        "[ -z \"$U\" ] && U=$(ls /sys/class/udc | head -n1)",
        "mk() { [ -e /dev/hidg$1 ] || { [ -f /sys/class/hidg/hidg$1/dev ] && mknod /dev/hidg$1 c $(cut -d: -f1 /sys/class/hidg/hidg$1/dev) $(cut -d: -f2 /sys/class/hidg/hidg$1/dev); }; chmod 666 /dev/hidg$1 2>/dev/null; }",
        "mkfn() { F=$G/functions/$1; mkdir -p $F && echo $2 > $F/protocol && echo $3 > $F/subclass && echo $4 > $F/report_length && printf \"$5\" > $F/report_desc; }",
        "");

    private static String setupScript(Settings s) {
        if (!s.nintendo) {
            return COMMON + String.join("\n",
                "if [ ! -d $G ]; then echo \"" + L.t("ERROR: $G missing (kernel lacks ConfigFS gadget support)", "HATA: $G yok (çekirdek ConfigFS gadget desteklemiyor)") + "\"; false; else",
                "echo \"config: $C  UDC: $U\"",
                "echo '' > $G/UDC 2>/dev/null; sleep 1",
                "rm -f $C/hid.gs1 $C/hid.pad 2>/dev/null; rmdir $G/functions/hid.pad 2>/dev/null; rmdir $G/functions/hid.gs1 2>/dev/null",
                "mkfn hid.gs1 1 1 8 '" + oct(KBD_DESC) + "' && ln -s $G/functions/hid.gs1 $C/hid.gs1 || echo '" + L.t("ERROR: could not create HID function (CONFIG_USB_CONFIGFS_F_HID may be missing)", "HATA: hid fonksiyonu oluşturulamadı (CONFIG_USB_CONFIGFS_F_HID yok olabilir)") + "'",
                "echo \"$U\" > $G/UDC || echo '" + L.t("ERROR: could not bind UDC", "HATA: UDC bağlanamadı") + "'",
                "sleep 1; mk 0; ls -l " + KBD,
                "fi");
        }
        String vid = s.vid.trim(), pid = s.pid.trim();
        return COMMON + String.join("\n",
            "S=" + SAVED,
            "if [ ! -d $G ]; then echo \"" + L.t("ERROR: $G missing", "HATA: $G yok") + "\"; false; else",
            "echo \"config: $C  UDC: $U\"",
            // ilk seferde orijinal USB ayarlarını kaydet (geri dönmek için)
            "if [ ! -f $S ]; then { echo \"VID $(cat $G/idVendor)\"; echo \"PID $(cat $G/idProduct)\";" +
                " echo \"CLS $(cat $G/bDeviceClass)\"; echo \"SUB $(cat $G/bDeviceSubClass)\"; echo \"PRO $(cat $G/bDeviceProtocol)\";" +
                " for l in $C/*; do [ -L \"$l\" ] && echo \"LNK $(basename $l) $(readlink $l)\"; done; } > $S; fi",
            "echo '' > $G/UDC 2>/dev/null; sleep 1",
            (s.nIsolate
                ? "for l in $C/*; do [ -L \"$l\" ] && rm -f \"$l\"; done"
                : "for l in $C/hid.*; do [ -L \"$l\" ] && rm -f \"$l\"; done"),
            "for f in $G/functions/hid.*; do [ -d \"$f\" ] && rmdir \"$f\" 2>/dev/null; done",
            "echo " + vid + " > $G/idVendor; echo " + pid + " > $G/idProduct",
            "echo 0 > $G/bDeviceClass; echo 0 > $G/bDeviceSubClass; echo 0 > $G/bDeviceProtocol",
            // önce klavye (hidg0), sonra kumanda (hidg1); bağlarken kumanda önce (arayüz 0)
            "mkfn hid.gs1 1 1 8 '" + oct(KBD_DESC) + "' || echo '" + L.t("ERROR: keyboard function", "HATA: klavye fonksiyonu") + "'",
            "mkfn hid.pad 0 0 64 '" + oct(PAD_DESC) + "' || echo '" + L.t("ERROR: controller function", "HATA: kumanda fonksiyonu") + "'",
            "ln -s $G/functions/hid.pad $C/hid.pad; ln -s $G/functions/hid.gs1 $C/hid.gs1",
            "echo \"$U\" > $G/UDC || echo '" + L.t("ERROR: could not bind UDC", "HATA: UDC bağlanamadı") + "'",
            "sleep 1; mk 0; mk 1",
            "echo \"VID/PID: $(cat $G/idVendor)/$(cat $G/idProduct)\"; ls $C",
            "fi");
    }

    private static String teardownScript() {
        return COMMON + String.join("\n",
            "S=" + SAVED,
            "echo '' > $G/UDC 2>/dev/null; sleep 1",
            "for c in $G/configs/*; do for l in $c/hid.*; do [ -L \"$l\" ] && rm -f \"$l\"; done; done",
            "rmdir $G/functions/hid.pad 2>/dev/null; rmdir $G/functions/hid.gs1 2>/dev/null",
            "if [ -f $S ]; then",
            "  while read k a b; do case $k in",
            "    VID) echo $a > $G/idVendor;; PID) echo $a > $G/idProduct;;",
            "    CLS) echo $a > $G/bDeviceClass;; SUB) echo $a > $G/bDeviceSubClass;; PRO) echo $a > $G/bDeviceProtocol;;",
            "    LNK) [ -e \"$C/$a\" ] || ln -s \"$b\" \"$C/$a\" 2>/dev/null;;",
            "  esac; done < $S",
            "  rm -f $S",
            "fi",
            "echo \"$U\" > $G/UDC",
            "echo '" + L.t("Back to normal USB mode.", "Normal USB moduna dönüldü.") + "'");
    }

    public synchronized RootShell.Result checkRoot() throws IOException { return sh.run("id", 20000); }

    /** Gerekli cihaz dosyaları var mı? */
    public synchronized boolean isReady(boolean needPad) throws IOException {
        String c = "[ -c " + KBD + " ] && [ -L /config/usb_gadget/g1/configs/*/hid.gs1 ]";
        if (needPad) c += " && [ -c " + PAD + " ] && [ -L /config/usb_gadget/g1/configs/*/hid.pad ]";
        else c += " && ! [ -L /config/usb_gadget/g1/configs/*/hid.pad ]";
        return sh.run(c, 15000).ok();
    }

    public synchronized RootShell.Result setup(Settings s) throws IOException {
        closeFds();
        RootShell.Result id = checkRoot();
        if (!id.out.contains("uid=0")) throw new IOException(L.t("could not get root: ", "root alınamadı: ") + id.out);
        return sh.run(setupScript(s), 40000);
    }

    public synchronized RootShell.Result teardown() throws IOException {
        closeFds();
        return sh.run(teardownScript(), 40000);
    }

    private void openKbd() throws IOException {
        if (kbdOpen && sh.isAlive()) return;
        RootShell.Result r = sh.run("exec 3>" + KBD, 5000);
        if (!r.ok()) throw new IOException(KBD + L.t(" could not be opened: ", " açılamadı: ") + r.out);
        kbdOpen = true;
    }

    private void openPad() throws IOException {
        if (padOpen && sh.isAlive()) return;
        RootShell.Result r = sh.run("exec 4>" + PAD, 5000);
        if (!r.ok()) throw new IOException(PAD + L.t(" could not be opened (did you run 'Set up HID' in Nintendo mode?): ", " açılamadı (Nintendo modunda 'HID Kur' yaptın mı?): ") + r.out);
        padOpen = true;
    }

    public synchronized void closeFds() {
        if (sh.isAlive()) {
            try { sh.run("exec 3>&- 4>&-", 3000); } catch (IOException ignored) {}
        }
        kbdOpen = padOpen = false;
    }

    private static final String KBD_RELEASE = oct(new int[8]);

    public synchronized void report(int mod, int key) throws IOException {
        openKbd();
        write("printf '" + oct(new int[]{mod, 0, key, 0, 0, 0, 0, 0}) + "' >&3");
    }

    public synchronized void release() throws IOException {
        openKbd();
        write("printf '" + KBD_RELEASE + "' >&3");
    }

    public synchronized void tap(int mod, int key) throws IOException {
        openKbd();
        String cmd = "";
        if (mod != 0) cmd = "printf '" + oct(new int[]{mod, 0, 0, 0, 0, 0, 0, 0}) + "' >&3 && ";
        write(cmd + "printf '" + oct(new int[]{mod, 0, key, 0, 0, 0, 0, 0}) + "' >&3 && printf '" + KBD_RELEASE + "' >&3");
    }

    /** Kumanda raporu: butonlar (u16 LE), hat, lx, ly, rx, ry, 0 */
    public synchronized void pad(int buttons, int hat) throws IOException {
        openPad();
        int[] r = {buttons & 0xff, (buttons >> 8) & 0xff, hat, 0x80, 0x80, 0x80, 0x80, 0};
        write("printf '" + oct(r) + "' >&4");
    }

    private void write(String cmd) throws IOException {
        RootShell.Result r;
        try {
            r = sh.run(cmd, 5000);
        } catch (IOException e) {
            kbdOpen = padOpen = false;
            throw e;
        }
        if (!r.ok()) {
            kbdOpen = padOpen = false;
            throw new IOException(L.t("write error: ", "yazma hatası: ") + (r.out.isEmpty() ? L.t("code ", "kod ") + r.code : r.out)
                    + L.t("\nIs the USB cable connected? If needed: Settings > Set up HID.", "\nUSB kablosu takılı mı? Gerekirse Ayarlar > HID Kur."));
        }
    }

    public synchronized void close() {
        closeFds();
        sh.close();
    }
}
