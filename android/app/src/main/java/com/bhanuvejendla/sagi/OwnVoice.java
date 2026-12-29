package com.bhanuvejendla.sagi;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Knows how its owner says "Hey Sagi". It compares the sound itself with a few examples. No words, no internet, no recording is kept. */
final class OwnVoice {
    static final int RATE = 16000, WIN = 400, HOP = 160; private static final int NF = 26, NC = 13, FFT = 512;
    private static final double[][] BANK = new double[NF][FFT / 2 + 1], DCT = new double[NC][NF]; private static final double[] HAM = new double[WIN], LIFT = new double[NC];
    static {
        double lo = 2595 * Math.log10(1 + 80 / 700.0), hi = 2595 * Math.log10(1 + 7000 / 700.0); int[] p = new int[NF + 2]; for (int i = 0; i < p.length; i++) p[i] = (int) ((FFT + 1) * 700 * (Math.pow(10, (lo + (hi - lo) * i / (NF + 1)) / 2595) - 1) / RATE);
        for (int i = 0; i < NF; i++) { for (int k = p[i]; k < p[i + 1]; k++) BANK[i][k] = (k - p[i]) / (double) Math.max(1, p[i + 1] - p[i]); for (int k = p[i + 1]; k < p[i + 2]; k++) BANK[i][k] = (p[i + 2] - k) / (double) Math.max(1, p[i + 2] - p[i + 1]); }
        for (int n = 0; n < NC; n++) { LIFT[n] = 1 + 11 * Math.sin(Math.PI * n / 22); for (int m = 0; m < NF; m++) DCT[n][m] = Math.cos(Math.PI * n * (m + .5) / NF) * Math.sqrt(2.0 / NF); } for (int i = 0; i < WIN; i++) HAM[i] = .54 - .46 * Math.cos(2 * Math.PI * i / (WIN - 1));
    }
    final List<float[][]> own = new ArrayList<>(); private final File file;
    OwnVoice(File f) { file = f; try (DataInputStream in = new DataInputStream(new FileInputStream(f))) { int n = in.readInt(); for (int i = 0; i < n && i < 9; i++) { int a = in.readInt(), b = in.readInt(); if (a > 400 || b != 24) break; float[][] t = new float[a][b]; for (float[] r : t) for (int k = 0; k < b; k++) r[k] = in.readFloat(); own.add(t); } } catch (Exception e) { own.clear(); } }
    synchronized void save() { try (DataOutputStream o = new DataOutputStream(new FileOutputStream(file))) { o.writeInt(own.size()); for (float[][] t : own) { o.writeInt(t.length); o.writeInt(t[0].length); for (float[] r : t) for (float v : r) o.writeFloat(v); } } catch (Exception ignored) { } }
    synchronized void clear() { own.clear(); file.delete(); }
    boolean knows() { return own.size() >= 3; }

    private static void fft(double[] re, double[] im) { int n = re.length; for (int i = 1, j = 0; i < n; i++) { int b = n >> 1; for (; (j & b) != 0; b >>= 1) j ^= b; j ^= b; if (i < j) { double t = re[i]; re[i] = re[j]; re[j] = t; t = im[i]; im[i] = im[j]; im[j] = t; } }
        for (int len = 2; len <= n; len <<= 1) { double a = -2 * Math.PI / len; for (int i = 0; i < n; i += len) for (int k = 0; k < len / 2; k++) { double c = Math.cos(a * k), s = Math.sin(a * k); int u = i + k, v = u + len / 2; double x = re[v] * c - im[v] * s, y = re[v] * s + im[v] * c; re[v] = re[u] - x; im[v] = im[u] - y; re[u] += x; im[u] += y; } } }
    /** From where to where somebody speaks, in samples. */
    static int[] spoken(short[] x, int n) { int m = n / HOP; if (m < 5) return new int[]{0, n}; double[] e = new double[m]; double top = 0; for (int i = 0; i < m; i++) { double s = 0; for (int k = i * HOP; k < (i + 1) * HOP; k++) s += (double) x[k] * x[k]; e[i] = Math.sqrt(s / HOP); top = Math.max(top, e[i]); } double[] q = e.clone(); Arrays.sort(q); double t = Math.max(q[m / 10] * 3, top * .08); int a = 0, b = m - 1; while (a < m && e[a] <= t) a++; while (b > a && e[b] <= t) b--; if (a >= m) return new int[]{0, n}; return new int[]{Math.max(0, a - 3) * HOP, Math.min(n, (b + 6) * HOP)}; }
    static float[][] shape(short[] x, int from, int to) {
        int n = to - from, f = Math.max(1, (n - WIN) / HOP + 1); double[] v = new double[Math.max(n, WIN)]; for (int i = 0; i < n; i++) v[i] = (x[from + i] - (i == 0 ? 0 : .97 * x[from + i - 1])) / 32768.0; double[][] e = new double[f][NF]; double top = -1e9;
        for (int i = 0; i < f; i++) { double[] re = new double[FFT], im = new double[FFT]; for (int k = 0; k < WIN; k++) re[k] = v[i * HOP + k] * HAM[k]; fft(re, im); for (int b = 0; b < NF; b++) { double s = 0; for (int k = 0; k <= FFT / 2; k++) if (BANK[b][k] > 0) s += BANK[b][k] * (re[k] * re[k] + im[k] * im[k]); e[i][b] = Math.log(s + 1e-8); top = Math.max(top, e[i][b]); } }
        int d = NC - 1; double[][] c = new double[f][d]; double[] mean = new double[d], dev = new double[d]; for (int i = 0; i < f; i++) for (int k = 0; k < d; k++) { double s = 0; for (int b = 0; b < NF; b++) s += Math.max(e[i][b], top - 9) * DCT[k + 1][b]; c[i][k] = s * LIFT[k + 1]; mean[k] += c[i][k] / f; } for (int i = 0; i < f; i++) for (int k = 0; k < d; k++) dev[k] += (c[i][k] - mean[k]) * (c[i][k] - mean[k]) / f;
        float[][] o = new float[f][d * 2]; for (int i = 0; i < f; i++) for (int k = 0; k < d; k++) o[i][k] = (float) ((c[i][k] - mean[k]) / (Math.sqrt(dev[k]) + 1e-3)); for (int i = 1; i < f - 1; i++) for (int k = 0; k < d; k++) o[i][k + d] = (o[i + 1][k] - o[i - 1][k]) / 2 * 1.2f;
        for (float[] r : o) { double s = 0; for (float a : r) s += a * a; s = Math.sqrt(s) + 1e-9; for (int k = 0; k < r.length; k++) r[k] /= s; } return o;
    }
    /** How far the example t is from the beginning of s: {distance, where it ends}. */
    static double[] far(float[][] t, float[][] s, boolean open) {
        int n = t.length, m = Math.min(s.length, open ? n * 2 + 20 : s.length); double[] a = new double[m + 1], b = new double[m + 1]; Arrays.fill(a, 1e9); for (int j = 0; j <= (open ? Math.min(12, m) : 0); j++) a[j] = 0;
        for (int i = 1; i <= n; i++) { Arrays.fill(b, 1e9); for (int j = Math.max(1, i / 2 - 6); j <= Math.min(m, i * 2 + 18); j++) { double c = 1; for (int k = 0; k < 24; k++) c -= t[i - 1][k] * s[j - 1][k]; b[j] = c + Math.min(a[j - 1], Math.min(a[j], b[j - 1]) + .05); } double[] z = a; a = b; b = z; }
        if (!open) return new double[]{a[m] / n, m}; int at = 1; for (int j = 1; j <= m; j++) if (a[j] < a[at]) at = j; return new double[]{a[at] / n, at};
    }
    /** {distance, end in samples from the start of s}: the middle of the two nearest examples. */
    synchronized double[] match(float[][] s) { double a = 9, b = 9, e = 0; for (float[][] t : own) { double[] r = far(t, s, true); if (r[0] < a) { b = a; a = r[0]; e = r[1]; } else if (r[0] < b) b = r[0]; } return new double[]{(a + b) / 2, e * HOP + WIN}; }
    /** How strict to be: people who say it the same way each time get a stricter rule. */
    synchronized double line() { List<Double> d = new ArrayList<>(); for (int i = 0; i < own.size(); i++) for (int j = i + 1; j < own.size(); j++) d.add(far(own.get(i), own.get(j), false)[0]); if (d.isEmpty()) return .44; java.util.Collections.sort(d); return Math.max(.42, Math.min(.49, d.get(d.size() / 2) + .10)); }
}
