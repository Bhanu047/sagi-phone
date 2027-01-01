package com.bhanuvejendla.sagi;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothHidDevice;
import android.bluetooth.BluetoothHidDeviceAppSdpSettings;
import android.bluetooth.BluetoothManager;
import android.bluetooth.BluetoothProfile;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * This phone as a Bluetooth keyboard and mouse, for a computer where nothing can be installed. The computer sees an ordinary keyboard.
 * It only presses keys that the owner tapped on the deck. It cannot read anything from the computer.
 * It remembers the computer from last time and connects again by itself while the app is on the screen.
 */
@SuppressWarnings("MissingPermission")
final class Hands extends BluetoothHidDevice.Callback implements BluetoothProfile.ServiceListener {
    interface Told { void state(String json); }
    // Keyboard (1), sound, music and brightness (2), mouse with a wheel (3), gamepad (4).
    private static final byte[] MAP = hex("05010906a1018501050719e029e71500250175019508810295017508810195067508150026ff000507190029ff8100c0"
        + "050c0901a10185021500 26ff0319002aff03751095018100c0".replace(" ", "")
        + "05010902a10185030901a100050919012903150025019503750181029501750581030501093009310938158125 7f750895038106c0c0".replace(" ", "")
        + "05010905a101850409300931093209351581257f75089504810205091901291015002501750195108102c0");
    private static byte[] hex(String s) { byte[] b = new byte[s.length() / 2]; for (int i = 0; i < b.length; i++) b[i] = (byte) Integer.parseInt(s.substring(i * 2, i * 2 + 2), 16); return b; }

    private final Context ctx; private final Told told; private final BluetoothAdapter blue; private final ExecutorService line = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
    private volatile BluetoothHidDevice hid; private volatile BluetoothDevice pc; private volatile boolean ready, closed, trying;
    private String last = ""; private boolean asked, want, active = true; private int tries;
    // Tries again after a break: 2, 4, 8, 16, then every 30 seconds, only while the app is on the screen.
    private final Runnable retry = () -> { if (!closed && want && active && pc == null && on()) { trying = false; go(); } };
    // Some phones accept connect() and then never send a callback. End that wait, so the next try can start.
    private final Runnable timeout = () -> { if (!closed && pc == null && trying) { trying = false; say("ready", ""); again(); } };
    private final BroadcastReceiver radio = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            if (closed) return;
            int s = i.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR);
            if (s == BluetoothAdapter.STATE_ON) { tries = 0; if (want && active) { trying = false; go(); } }
            else if (s == BluetoothAdapter.STATE_TURNING_OFF || s == BluetoothAdapter.STATE_OFF) { main.removeCallbacks(retry); main.removeCallbacks(timeout); trying = false; pc = null; say("off", ""); }
        }
    };

    Hands(Context c, Told t) {
        ctx = c.getApplicationContext(); told = t; BluetoothManager m = c.getSystemService(BluetoothManager.class); blue = m == null ? null : m.getAdapter();
        try { if (Build.VERSION.SDK_INT >= 33) ctx.registerReceiver(radio, new IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED), Context.RECEIVER_NOT_EXPORTED); else ctx.registerReceiver(radio, new IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED)); } catch (Exception e) { }
    }
    boolean on() { try { return blue != null && blue.isEnabled(); } catch (Exception e) { return false; } }
    boolean has() { return blue != null; }
    BluetoothAdapter adapter() { return blue; }

    /** Starts being a keyboard, and goes back to the computer from last time when its address is given. */
    synchronized void start(String address) {
        if (closed) return;
        if (address != null && !address.isEmpty() && !address.equals(last)) { trying = false; main.removeCallbacks(timeout); }
        if (address != null && !address.isEmpty()) last = address;
        want = !last.isEmpty(); active = true;
        if (blue == null) { say("none", ""); return; }
        if (!on()) { say("off", ""); return; }
        go();
    }
    private void go() {
        if (closed || blue == null || !on()) return;
        if (hid == null) { if (!asked) { asked = true; try { if (!blue.getProfileProxy(ctx, this, BluetoothProfile.HID_DEVICE)) { asked = false; say("none", ""); } } catch (Exception e) { asked = false; say("no", ""); } } return; }
        if (!ready) register(); else if (pc == null) { if (active) back(); } else say("on", name(pc));
    }
    /** The app is back on the screen: try the remembered computer now. */
    synchronized void resume() {
        if (closed) return;
        active = true;
        if (!want || pc != null || !on()) return;
        tries = 0; main.removeCallbacks(retry); go();
    }
    /** The app is not on the screen: do not wake the radio for retries. */
    synchronized void pause() { active = false; main.removeCallbacks(retry); }
    private void register() {
        if (closed || hid == null) return;
        BluetoothHidDeviceAppSdpSettings s = new BluetoothHidDeviceAppSdpSettings("Sagi", "Sagi control deck", "Sagi", BluetoothHidDevice.SUBCLASS1_COMBO, MAP);
        try { if (!hid.registerApp(s, null, null, line, this)) say("none", ""); } catch (Exception e) { say("no", ""); }
    }
    private void back() {
        main.removeCallbacks(retry);
        if (closed || hid == null || !ready) return;
        if (!want || !BluetoothAdapter.checkBluetoothAddress(last)) { trying = false; say("ready", ""); return; }
        if (!on()) { trying = false; say("off", ""); return; }
        if (trying) return;
        trying = true;
        say("wait", "");
        boolean ok;
        try { ok = hid.connect(blue.getRemoteDevice(last)); }
        catch (SecurityException e) { trying = false; want = false; say("no", ""); return; }
        catch (Exception e) { ok = false; }
        if (!ok) { trying = false; say("ready", ""); again(); return; }
        main.removeCallbacks(timeout);
        main.postDelayed(timeout, 9000);
    }
    private void again() {
        main.removeCallbacks(retry);
        if (!want || !active || pc != null || !on()) return;
        main.postDelayed(retry, Math.min(30000, 2000 << Math.min(tries++, 4)));
    }
    @Override public void onServiceConnected(int p, BluetoothProfile x) { if (closed) return; hid = (BluetoothHidDevice) x; try { register(); } catch (SecurityException e) { say("no", ""); } }
    @Override public void onServiceDisconnected(int p) { if (closed) return; hid = null; ready = false; pc = null; asked = false; trying = false; main.removeCallbacks(timeout); say(on() ? "ready" : "off", ""); again(); }
    @Override public void onAppStatusChanged(BluetoothDevice d, boolean r) {
        if (closed) return;
        ready = r;
        if (r) { if (d != null && last.isEmpty()) last = d.getAddress(); if (d != null) want = true; if (pc == null && active) back(); }
        else { pc = null; trying = false; main.removeCallbacks(timeout); say(on() ? "ready" : "off", ""); again(); }
    }
    @Override public void onConnectionStateChanged(BluetoothDevice d, int s) {
        if (closed) return;
        String at = d.getAddress();
        if (s == BluetoothProfile.STATE_CONNECTED) {
            if (!last.isEmpty() && !last.equalsIgnoreCase(at)) { try { hid.disconnect(d); } catch (Exception e) { } return; }
            trying = false; main.removeCallbacks(timeout); main.removeCallbacks(retry); pc = d; last = at; want = true; tries = 0; say("on", name(d));
        }
        else if (s == BluetoothProfile.STATE_DISCONNECTED && (pc != null ? pc.equals(d) : (last.isEmpty() || last.equalsIgnoreCase(at)))) { trying = false; main.removeCallbacks(timeout); pc = null; say("ready", ""); again(); }
    }
    @Override public void onGetReport(BluetoothDevice d, byte type, byte id, int n) { BluetoothHidDevice h = hid; if (h != null) h.replyReport(d, type, id, new byte[id == 1 ? 8 : id == 2 ? 2 : id == 4 ? 6 : 4]); }
    private static String name(BluetoothDevice d) { String n = null; try { n = d.getName(); } catch (SecurityException e) { } return n == null ? "computer" : n; }
    private void say(String s, String n) { if (closed) return; try { told.state(new JSONObject().put("s", s).put("name", n).put("at", last).toString()); } catch (Exception e) { } }

    /** Steps, one after the other: ["k", modifiers, key], ["c", sound or music key], ["t", "text"], ["w", milliseconds]. */
    boolean play(String json) {
        if (pc == null) return false; final JSONArray l; try { l = new JSONArray(json); } catch (Exception e) { return false; }
        line.execute(() -> { try { for (int i = 0; i < l.length() && pc != null; i++) { JSONArray s = l.getJSONArray(i); switch (s.getString(0)) {
            case "k": key(s.getInt(1), s.getInt(2)); break; case "w": Thread.sleep(Math.min(3000, s.getInt(1))); break;
            case "c": int u = s.getInt(1); send(2, new byte[]{(byte) u, (byte) (u >> 8)}); Thread.sleep(18); send(2, new byte[2]); Thread.sleep(18); break;
            case "t": for (char c : s.getString(1).toCharArray()) type(c); break; default: } } } catch (Exception e) { } finally { try { send(1, new byte[8]); } catch (Exception e) { } } });
        return true;
    }
    private void send(int id, byte[] b) { BluetoothHidDevice h = hid; BluetoothDevice d = pc; if (h != null && d != null) h.sendReport(d, id, b); }
    private void key(int mod, int k) throws InterruptedException {
        if (mod != 0) { send(1, new byte[]{(byte) mod, 0, 0, 0, 0, 0, 0, 0}); Thread.sleep(14); }
        send(1, new byte[]{(byte) mod, 0, (byte) k, 0, 0, 0, 0, 0}); Thread.sleep(22); if (mod != 0) { send(1, new byte[]{(byte) mod, 0, 0, 0, 0, 0, 0, 0}); Thread.sleep(10); } send(1, new byte[8]); Thread.sleep(12);
    }
    private static final String PLAIN = "-=[]\\ ;'`,./", SHIFT = "_+{}| :\"~<>?", DIGIT = ")!@#$%^&*(";
    private static final int[] AT = {45, 46, 47, 48, 49, 44, 51, 52, 53, 54, 55, 56};
    private void type(char c) throws InterruptedException {
        int i; if (c >= 'a' && c <= 'z') key(0, 4 + c - 'a'); else if (c >= 'A' && c <= 'Z') key(2, 4 + c - 'A'); else if (c >= '1' && c <= '9') key(0, 30 + c - '1'); else if (c == '0') key(0, 39);
        else if ((i = PLAIN.indexOf(c)) >= 0) key(0, AT[i]); else if ((i = SHIFT.indexOf(c)) >= 0) key(2, AT[i]); else if ((i = DIGIT.indexOf(c)) >= 0) key(2, i == 0 ? 39 : 29 + i);
        else if (c == '\n') key(2, 40); // a new line, never "send"
    }
    void mouse(int x, int y, int buttons, int wheel) { if (pc != null) line.execute(() -> send(3, new byte[]{(byte) (buttons & 7), clip(x), clip(y), clip(wheel)})); }
    /** Ctrl and the wheel together: zoom in (positive) or out (negative). */
    void zoom(int wheel) {
        if (pc == null) return;
        line.execute(() -> { try { send(1, new byte[]{1, 0, 0, 0, 0, 0, 0, 0}); Thread.sleep(16); send(3, new byte[]{0, 0, 0, clip(wheel)}); Thread.sleep(22); send(3, new byte[4]); Thread.sleep(14); send(1, new byte[8]); } catch (Exception e) { } });
    }
    /** Gamepad: 4 axes (-127 to 127), then 16 buttons in two bytes. */
    void game(int buttons, int x, int y, int z, int r) {
        if (pc != null) line.execute(() -> send(4, new byte[]{clip(x), clip(y), clip(z), clip(r), (byte) (buttons & 255), (byte) ((buttons >> 8) & 255)}));
    }
    /** One arrow key, for the phone volume buttons as a presentation clicker. */
    void tap(int code) { if (pc != null) line.execute(() -> { try { key(0, code); } catch (InterruptedException e) { } }); }
    boolean up() { return pc != null; }
    private static byte clip(int v) { return (byte) Math.max(-127, Math.min(127, v)); }
    /** The owner pressed Disconnect: stop now, and wait for a new Connect. */
    synchronized void disconnect() {
        want = false; trying = false; tries = 0;
        main.removeCallbacks(retry); main.removeCallbacks(timeout);
        BluetoothHidDevice h = hid; BluetoothDevice d = pc; pc = null;
        if (h != null && d != null) { try { h.disconnect(d); } catch (Exception e) { } }
        say("ready", "");
    }
    void forget() {
        want = false; trying = false; main.removeCallbacks(retry); main.removeCallbacks(timeout);
        BluetoothHidDevice h = hid; BluetoothDevice d = pc; last = ""; pc = null;
        if (h != null && d != null) { try { h.disconnect(d); } catch (Exception e) { } }
        say("ready", "");
    }
    void close() { closed = true; want = false; trying = false; main.removeCallbacks(retry); main.removeCallbacks(timeout); try { ctx.unregisterReceiver(radio); } catch (Exception e) { } BluetoothHidDevice h = hid; if (h != null) { try { h.unregisterApp(); } catch (Exception e) { } try { blue.closeProfileProxy(BluetoothProfile.HID_DEVICE, h); } catch (Exception e) { } } hid = null; pc = null; ready = false; asked = false; }
}
