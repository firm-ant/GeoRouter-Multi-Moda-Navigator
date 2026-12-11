package main;

import datastructure.PriorityQueue;

import java.util.ArrayList;
import java.util.List;

/**
 * Perekam langkah algoritma untuk fitur "Lihat langkah algoritma" di web.
 *
 * Algoritma di GraphRouter tetap yang menentukan hasil rute. Kelas ini hanya mencatat
 * keadaan tiap langkahnya lalu mengubahnya menjadi JSON untuk digambar di browser:
 *   - Dijkstra : isi Min-Heap dibaca langsung dari array heap (PriorityQueue.snapshot()).
 *   - BFS      : isi Queue, dicatat dari operasi insert/remove yang sama dengan algoritmanya.
 *   - DFS      : isi Stack, dicatat dari operasi push/pop yang sama dengan algoritmanya.
 *   - Semuanya : isi Stack saat rute dirakit dari parent[] (tujuan -> asal, lalu di-pop).
 */
public class AlgoTrace {
    private final int infinity;
    private final StringBuilder steps = new StringBuilder();
    private int stepCount = 0;

    // Isi antrean (depan -> belakang) atau stack (dasar -> puncak) pada langkah yang sedang dicatat
    private final List<Integer> isiList = new ArrayList<>();
    private List<Integer> path = new ArrayList<>();

    public AlgoTrace(int infinity) {
        this.infinity = infinity;
    }

    // ================= DIJKSTRA (Min-Heap) =================

    public void dijkstraMulai(int start, PriorityQueue pq, int[] dist, int[] parent) {
        catatHeap("mulai", start, 0, null, pq, dist, parent);
    }

    /** Simpul u diambil dari heap (jarak d), lalu tetangganya direlaksasi. */
    public void dijkstraAmbil(int u, int d, List<int[]> relaks, PriorityQueue pq, int[] dist, int[] parent) {
        catatHeap("ambil", u, d, relaks, pq, dist, parent);
    }

    /** Entri lama untuk simpul yang sudah final: dibuang tanpa diproses. */
    public void dijkstraLewati(int u, int d, PriorityQueue pq, int[] dist, int[] parent) {
        catatHeap("lewati", u, d, null, pq, dist, parent);
    }

    /** Simpul tujuan diambil dari heap: pencarian selesai. */
    public void dijkstraTujuan(int u, int d, PriorityQueue pq, int[] dist, int[] parent) {
        catatHeap("tujuan", u, d, null, pq, dist, parent);
    }

    private void catatHeap(String tipe, int cur, int d, List<int[]> relaks, PriorityQueue pq, int[] dist, int[] parent) {
        int[][] heap = pq.snapshot();
        int[] isi = new int[heap.length];
        int[] isiD = new int[heap.length];
        for (int i = 0; i < heap.length; i++) {
            isi[i] = heap[i][0];
            isiD[i] = heap[i][1];
        }
        catat(tipe, cur, -1, d, relaks, null, larik(isi), larik(isiD), dist, parent);
    }

    // ================= BFS (Queue) =================

    public void bfsMulai(int start, int[] parent) {
        isiList.clear();
        isiList.add(start);
        List<Integer> baru = new ArrayList<>();
        baru.add(start);
        catatDaftar("mulai", start, -1, baru, parent);
    }

    /** Simpul current keluar dari antrean, tetangga yang belum dikunjungi (baru) masuk. */
    public void bfsKeluar(int current, List<Integer> baru, int[] parent) {
        isiList.remove(0);
        isiList.addAll(baru);
        catatDaftar("keluar", current, -1, baru, parent);
    }

    /** Simpul tujuan keluar dari antrean: pencarian selesai. */
    public void bfsTujuan(int current, int[] parent) {
        isiList.remove(0);
        catatDaftar("tujuan", current, -1, null, parent);
    }

    // ================= DFS (Stack) =================

    public void dfsMulai(int start, int[] parent) {
        isiList.clear();
        isiList.add(start);
        catatDaftar("mulai", start, -1, null, parent);
    }

    /** Dari simpul cur, tetangga ke yang belum dikunjungi di-push. */
    public void dfsPush(int cur, int ke, int[] parent) {
        isiList.add(ke);
        catatDaftar("push", cur, ke, null, parent);
    }

    /** Simpul cur tidak punya tetangga baru: di-pop (backtrack). */
    public void dfsPop(int cur, int[] parent) {
        isiList.remove(isiList.size() - 1);
        catatDaftar("pop", cur, -1, null, parent);
    }

    /** Puncak stack adalah simpul tujuan: pencarian selesai. */
    public void dfsTujuan(int cur, int[] parent) {
        catatDaftar("tujuan", cur, -1, null, parent);
    }

    // ================= MERAKIT RUTE (Stack) =================

    public void rakitMulai() {
        isiList.clear();
    }

    /** Simpul v di-push ke stack rute (dari tujuan mundur lewat parent[]). */
    public void rakit(int v, int[] parent) {
        isiList.add(v);
        catatDaftar("rakit", v, -1, null, parent);
    }

    /** Stack di-pop satu per satu, urutannya menjadi rute asal -> tujuan. */
    public void hasil(List<Integer> hasilPath) {
        path = new ArrayList<>(hasilPath);
        isiList.clear();
        catatDaftar("hasil", -1, -1, null, null);
    }

    public void gagal() {
        isiList.clear();
        catatDaftar("gagal", -1, -1, null, null);
    }

    // ================= JSON =================

    public String toJson(String algo, int start, int dest) {
        return "{\"algo\":\"" + algo + "\",\"start\":" + start + ",\"dest\":" + dest
                + ",\"found\":" + !path.isEmpty()
                + ",\"path\":" + larik(path)
                + ",\"steps\":[" + steps + "]}";
    }

    private void catatDaftar(String tipe, int cur, int ke, List<Integer> baru, int[] parent) {
        catat(tipe, cur, ke, 0, null, baru, larik(isiList), "[]", null, parent);
    }

    private void catat(String tipe, int cur, int ke, int d, List<int[]> relaks, List<Integer> baru,
                       String isi, String isiD, int[] dist, int[] parent) {
        if (stepCount > 0) steps.append(',');
        stepCount++;

        steps.append("{\"tipe\":\"").append(tipe).append('"')
             .append(",\"cur\":").append(cur)
             .append(",\"ke\":").append(ke)
             .append(",\"d\":").append(d);

        steps.append(",\"relaks\":[");
        if (relaks != null) {
            for (int i = 0; i < relaks.size(); i++) {
                int[] r = relaks.get(i);   // {simpul, jarak lama, jarak baru}
                if (i > 0) steps.append(',');
                steps.append("{\"v\":").append(r[0])
                     .append(",\"lama\":").append(r[1] >= infinity ? -1 : r[1])
                     .append(",\"baru\":").append(r[2]).append('}');
            }
        }
        steps.append(']');

        steps.append(",\"baru\":").append(baru == null ? "[]" : larik(baru));
        steps.append(",\"isi\":").append(isi);
        steps.append(",\"isiD\":").append(isiD);
        steps.append(",\"dist\":").append(dist == null ? "[]" : larikJarak(dist));
        steps.append(",\"parent\":").append(parent == null ? "[]" : larik(parent));
        steps.append('}');
    }

    private String larikJarak(int[] a) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < a.length; i++) {
            if (i > 0) sb.append(',');
            sb.append(a[i] >= infinity ? -1 : a[i]);   // -1 berarti belum terjangkau (tak hingga)
        }
        return sb.append(']').toString();
    }

    private static String larik(int[] a) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < a.length; i++) {
            if (i > 0) sb.append(',');
            sb.append(a[i]);
        }
        return sb.append(']').toString();
    }

    private static String larik(List<Integer> a) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < a.size(); i++) {
            if (i > 0) sb.append(',');
            sb.append(a.get(i));
        }
        return sb.append(']').toString();
    }
}