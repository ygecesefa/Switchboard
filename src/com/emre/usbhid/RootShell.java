package com.emre.usbhid;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

/** Kalıcı bir "su" kabuğu. Komut gönderir, bitiş işaretine kadar çıktıyı okur. */
public class RootShell {
    public static class Result {
        public final int code;
        public final String out;
        Result(int code, String out) { this.code = code; this.out = out; }
        public boolean ok() { return code == 0; }
    }

    private static final String MARK = "__HIDEND__";
    private static final String EOF_LINE = "\u0000EOF";

    private Process proc;
    private OutputStream stdin;
    private final LinkedBlockingQueue<String> lines = new LinkedBlockingQueue<>();

    public synchronized void open() throws IOException {
        if (isAlive()) return;
        lines.clear();
        proc = new ProcessBuilder("su").redirectErrorStream(true).start();
        stdin = proc.getOutputStream();
        final Process p = proc;
        Thread reader = new Thread(() -> {
            try (BufferedReader r = new BufferedReader(
                    new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
                String l;
                while ((l = r.readLine()) != null) lines.offer(l);
            } catch (IOException ignored) {
            } finally {
                lines.offer(EOF_LINE);
            }
        }, "su-reader");
        reader.setDaemon(true);
        reader.start();
    }

    public synchronized boolean isAlive() {
        if (proc == null) return false;
        try { proc.exitValue(); return false; } catch (IllegalThreadStateException e) { return true; }
    }

    /** Komutu çalıştırır; timeoutMs içinde bitmezse kabuğu öldürür ve IOException atar. */
    public synchronized Result run(String cmd, long timeoutMs) throws IOException {
        open();
        String full = cmd + "\necho \"" + MARK + "$?\"\n";
        stdin.write(full.getBytes(StandardCharsets.UTF_8));
        stdin.flush();
        StringBuilder sb = new StringBuilder();
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (true) {
            long left = deadline - System.currentTimeMillis();
            String l;
            try {
                l = left > 0 ? lines.poll(left, TimeUnit.MILLISECONDS) : null;
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                close();
                throw new IOException(L.t("interrupted", "kesildi"));
            }
            if (l == null) {
                close();
                throw new IOException(L.t("timeout (the host may not be reading reports)", "zaman aşımı (bilgisayar raporu okumuyor olabilir)"));
            }
            if (l.equals(EOF_LINE)) {
                close();
                throw new IOException(L.t("root shell closed (was root access denied?)\n", "root kabuğu kapandı (root izni reddedildi mi?)\n") + sb);
            }
            int i = l.indexOf(MARK);
            if (i >= 0) {
                if (i > 0) sb.append(l, 0, i).append('\n');
                int code;
                try { code = Integer.parseInt(l.substring(i + MARK.length()).trim()); }
                catch (NumberFormatException e) { code = -1; }
                return new Result(code, sb.toString().trim());
            }
            sb.append(l).append('\n');
        }
    }

    public synchronized void close() {
        if (proc != null) {
            try { stdin.close(); } catch (IOException ignored) {}
            proc.destroy();
            proc = null;
        }
    }
}
