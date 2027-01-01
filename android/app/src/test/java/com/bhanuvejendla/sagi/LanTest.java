package com.bhanuvejendla.sagi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

/** Tests for the checked plain-HTTP socket that talks to Sagi on the owner's computer. Runs on the computer (JUnit), not on the phone. */
public class LanTest {
    private ServerSocket server; private Thread thread; private volatile boolean up; private int port;
    private final AtomicReference<String> seen = new AtomicReference<>("");

    @Before public void start() throws Exception {
        server = new ServerSocket(0, 8, InetAddress.getLoopbackAddress()); port = server.getLocalPort(); up = true;
        thread = new Thread(this::serve, "lan-test-server"); thread.setDaemon(true); thread.start();
    }
    @After public void stop() throws Exception { up = false; if (server != null) server.close(); }

    private void serve() {
        while (up) {
            try (Socket s = server.accept()) {
                s.setSoTimeout(4000); InputStream in = s.getInputStream(); ByteArrayOutputStream raw = new ByteArrayOutputStream(); byte[] b = new byte[4096]; int n;
                while (headEnd(raw.toByteArray()) < 0) { n = in.read(b); if (n <= 0) break; raw.write(b, 0, n); }
                byte[] r = raw.toByteArray(); int cut = headEnd(r); if (cut < 0) continue;
                String req = new String(r, 0, cut, StandardCharsets.UTF_8); int len = 0;
                for (String line : req.split("\r\n")) if (line.toLowerCase().startsWith("content-length:")) len = Integer.parseInt(line.substring(15).trim());
                while (r.length < cut + 4 + len) { n = in.read(b); if (n <= 0) break; raw.write(b, 0, n); r = raw.toByteArray(); }
                String body = new String(r, cut + 4, Math.max(0, r.length - cut - 4), StandardCharsets.UTF_8);
                seen.set(req + "\n\n" + body);
                OutputStream out = s.getOutputStream(); String path = req.split(" ")[1];
                if (req.contains("X-Sagi-Key: bad")) send(out, "403 Forbidden", "forbidden", false);
                else if (path.equals("/p/read")) send(out, "200 OK", "{\"n\":1,\"done\":true}", true);
                else if (path.equals("/")) send(out, "200 OK", "<html><title>Sagi</title></html>", false);
                else send(out, "200 OK", "{\"ok\":true}", false);
                out.flush();
            } catch (SocketTimeoutException t) { /* a client that did not finish its request */ } catch (Exception ignored) { }
        }
    }
    private static void send(OutputStream out, String status, String body, boolean chunked) throws Exception {
        byte[] x = body.getBytes(StandardCharsets.UTF_8);
        String h = "HTTP/1.1 " + status + "\r\n" + (chunked ? "Transfer-Encoding: chunked\r\n" : "Content-Length: " + x.length + "\r\n") + "Connection: close\r\n\r\n";
        out.write(h.getBytes(StandardCharsets.UTF_8));
        if (chunked) { out.write((Integer.toHexString(x.length) + "\r\n").getBytes(StandardCharsets.UTF_8)); out.write(x); out.write("\r\n0\r\n\r\n".getBytes(StandardCharsets.UTF_8)); }
        else out.write(x);
    }
    private static int headEnd(byte[] r) { for (int i = 0; i + 3 < r.length; i++) if (r[i] == '\r' && r[i + 1] == '\n' && r[i + 2] == '\r' && r[i + 3] == '\n') return i; return -1; }

    private static byte[] b(String s) { return s.getBytes(StandardCharsets.UTF_8); }
    private static Map<String, String> head(String k, String v) { Map<String, String> m = new LinkedHashMap<>(); m.put(k, v); return m; }
    private void refused(String host, int p, String method, String path, int wait) {
        try { Lan.http(host, p, method, path, null, null, wait); fail("no error for " + host + " " + method + " " + path + " " + wait); }
        catch (Exception e) { assertEquals("no", e.getMessage()); }
    }

    @Test public void privateAddressesPass() {
        for (String h : new String[]{"10.0.0.1", "10.255.255.255", "127.0.0.1", "192.168.1.5", "172.16.0.1", "172.31.255.255", "100.64.0.1"}) assertTrue(h, Lan.isPrivate(h));
    }
    @Test public void publicAndMalformedAddressesFail() {
        for (String h : new String[]{"8.8.8.8", "172.15.0.1", "172.32.0.1", "192.169.1.1", "100.63.0.1", "100.128.0.1", "10.0.0.256", "010.0.0.1", "10.0.0", "example.com", "10.0.0.1.evil", "11.0.0.1", "1270.0.0.1", ""}) assertFalse(h, Lan.isPrivate(h));
    }
    @Test public void postSendsBodyAndHeaders() throws Exception {
        Map<String, String> h = new LinkedHashMap<>(); h.put("Origin", "http://127.0.0.1:" + port); h.put("X-Sagi-Key", "secret");
        String[] r = Lan.http("127.0.0.1", port, "POST", "/p/send", b("{\"text\":\"hi\"}"), h, 3000);
        assertEquals("200", r[0]); assertTrue(r[1], r[1].contains("\"ok\":true"));
        String s = seen.get(); assertTrue(s, s.startsWith("POST /p/send HTTP/1.1\r\n") && s.contains("Host: 127.0.0.1:" + port + "\r\n") && s.contains("Origin: http://127.0.0.1:" + port + "\r\n") && s.contains("X-Sagi-Key: secret\r\n") && s.endsWith("\n\n{\"text\":\"hi\"}"));
    }
    @Test public void chunkedReplyIsDecoded() throws Exception {
        String[] r = Lan.http("127.0.0.1", port, "POST", "/p/read", b("{\"n\":0}"), head("X-Sagi-Key", "k"), 3000);
        assertEquals("200", r[0]); assertEquals("{\"n\":1,\"done\":true}", r[1]);
    }
    @Test public void forbiddenStatusReturned() throws Exception {
        String[] r = Lan.http("127.0.0.1", port, "POST", "/p/send", b("{}"), head("X-Sagi-Key", "bad"), 3000);
        assertEquals("403", r[0]); assertEquals("forbidden", r[1]);
    }
    @Test public void getForDoctorFindsSagi() throws Exception {
        String[] r = Lan.http("127.0.0.1", port, "GET", "/", null, null, 3000);
        assertEquals("200", r[0]); assertTrue(r[1].contains("Sagi"));
    }
    @Test public void nonPrivateHostIsRefusedBeforeConnect() { refused("8.8.8.8", port, "POST", "/p/send", 500); }
    @Test public void badPathMethodPortAndWaitAreRefused() {
        refused("127.0.0.1", port, "POST", "/p/evil", 500);
        refused("127.0.0.1", port, "PUT", "/p/send", 500);
        refused("127.0.0.1", 0, "POST", "/p/send", 500);
        refused("127.0.0.1", 70000, "POST", "/p/send", 500);
        refused("127.0.0.1", port, "POST", "/p/send", 0);
    }
    @Test public void badHeaderNameIsRefused() throws Exception {
        try { Lan.http("127.0.0.1", port, "POST", "/p/send", b("{}"), head("Bad Header", "v"), 3000); fail(); }
        catch (Exception e) { assertEquals("no", e.getMessage()); }
    }
    @Test public void newlinesInHeaderValueAreRemoved() throws Exception {
        Lan.http("127.0.0.1", port, "POST", "/p/send", b("{}"), head("X-Sagi-Key", "a\r\nInjected: 1"), 3000);
        String s = seen.get(); assertTrue(s, s.contains("X-Sagi-Key: aInjected: 1\r\n")); assertFalse(s, s.contains("\r\nInjected: 1"));
    }
}
