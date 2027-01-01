package com.bhanuvejendla.sagi;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Locale;
import java.util.Map;

/**
 * Plain HTTP to Sagi on the owner's computer, at a private IPv4 address only. Android's network security config blocks
 * plain HTTP for every network stack and cannot write an IP range, so this is the single path for Sagi on the computer.
 * It has no Android imports, so its tests run on the computer with JUnit.
 */
final class Lan {
    private Lan() { }

    /** The private IPv4 addresses this phone may reach Sagi on: 10/8, 172.16/12, 192.168/16, 100.64/10 and 127/8. */
    static boolean isPrivate(String h) {
        String[] p = h.split("\\.");
        if (p.length != 4) return false;
        int[] o = new int[4];
        for (int i = 0; i < 4; i++) { if (!p[i].matches("\\d{1,3}")) return false; try { o[i] = Integer.parseInt(p[i]); } catch (NumberFormatException e) { return false; } if (o[i] > 255 || !String.valueOf(o[i]).equals(p[i])) return false; }
        return o[0] == 10 || o[0] == 127 || o[0] == 192 && o[1] == 168 || o[0] == 172 && o[1] >= 16 && o[1] <= 31 || o[0] == 100 && o[1] >= 64 && o[1] <= 127;
    }

    /**
     * One plain-HTTP request over a raw socket, to a private address only. It checks the address, port, wait, method,
     * path and header names before it sends a byte. Returns {status code, body}.
     */
    static String[] http(String host, int port, String method, String path, byte[] body, Map<String, String> head, int wait) throws Exception {
        if (!isPrivate(host) || port < 1 || port > 65535 || wait < 1 || !path.matches("^(/|/p/(send|read))$") || !("GET".equals(method) || "POST".equals(method))) throw new IOException("no");
        try (Socket s = new Socket()) {
            s.connect(new InetSocketAddress(host, port), Math.min(wait, 6000)); s.setSoTimeout(Math.max(1, wait));
            StringBuilder q = new StringBuilder(method + " " + path + " HTTP/1.1\r\nHost: " + host + ":" + port + "\r\nConnection: close\r\n");
            if (head != null) for (Map.Entry<String, String> e : head.entrySet()) {
                String k = e.getKey();
                if (k == null || !k.matches("[A-Za-z0-9-]+")) throw new IOException("no");
                String v = e.getValue() == null ? "" : e.getValue().replace("\r", "").replace("\n", "");
                q.append(k).append(": ").append(v).append("\r\n");
            }
            if (body != null) q.append("Content-Type: application/json\r\nContent-Length: ").append(body.length).append("\r\n");
            q.append("\r\n");
            OutputStream o = s.getOutputStream(); o.write(q.toString().getBytes(StandardCharsets.UTF_8)); if (body != null) o.write(body); o.flush();
            InputStream in = s.getInputStream(); ByteArrayOutputStream all = new ByteArrayOutputStream(); byte[] b = new byte[16384]; int n;
            while ((n = in.read(b)) > 0) { all.write(b, 0, n); if (all.size() > 8_000_000) throw new IOException("too long"); }
            byte[] r = all.toByteArray(); int cut = -1;
            for (int i = 0; i + 3 < r.length && cut < 0; i++) if (r[i] == '\r' && r[i + 1] == '\n' && r[i + 2] == '\r' && r[i + 3] == '\n') cut = i;
            if (cut < 0) throw new IOException("http");
            String hd = new String(r, 0, cut, StandardCharsets.ISO_8859_1), first = hd.split("\r\n")[0], parts[] = first.split(" ");
            if (parts.length < 2) throw new IOException("http");
            byte[] rest = Arrays.copyOfRange(r, cut + 4, r.length);
            boolean chunked = false;
            for (String line : hd.split("\r\n")) { int c = line.indexOf(':'); if (c > 0 && line.substring(0, c).trim().equalsIgnoreCase("transfer-encoding") && line.substring(c + 1).toLowerCase(Locale.ROOT).contains("chunked")) chunked = true; }
            if (chunked) {
                ByteArrayOutputStream plain = new ByteArrayOutputStream(); int at = 0;
                while (at < rest.length) {
                    int eol = at; while (eol + 1 < rest.length && !(rest[eol] == '\r' && rest[eol + 1] == '\n')) eol++;
                    if (eol + 1 >= rest.length) throw new IOException("http");
                    int size; try { size = Integer.parseInt(new String(rest, at, eol - at, StandardCharsets.ISO_8859_1).trim().split(";")[0], 16); } catch (NumberFormatException e) { throw new IOException("http"); }
                    at = eol + 2; if (size == 0) break; if (size < 0 || at + size > rest.length) throw new IOException("http");
                    plain.write(rest, at, size); at += size + 2;
                }
                rest = plain.toByteArray();
            }
            return new String[]{parts[1], new String(rest, StandardCharsets.UTF_8)};
        }
    }
}
