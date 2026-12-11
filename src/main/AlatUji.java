package main;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/**
 * Alat bantu bersama untuk tes: pemeriksa hasil, pelari tes, pembuat graph, serta
 * perhitungan pembanding yang sengaja dibuat dengan cara lain dan sederhana.
 * Tidak memakai pustaka luar apa pun, cukup JDK biasa.
 */
public class AlatUji {
    private AlatUji() {}

    /** Satu tes. Gagal bila melempar AssertionError (atau galat lain). */
    public interface Tes {
        void jalankan() throws Exception;
    }

    /** Satu kasus uji: graph, kota asal, kota tujuan, moda, dan keterangan untuk pesan galat. */
    public interface Kasus {
        void uji(GraphRouter g, int asal, int tujuan, boolean kereta, String info);
    }

    // ===================== PEMERIKSA HASIL =====================

    public static void assertTrue(String pesan, boolean kondisi) {
        if (!kondisi) throw new AssertionError(pesan);
    }

    public static void assertTrue(boolean kondisi) {
        assertTrue("kondisi seharusnya benar", kondisi);
    }

    public static void assertFalse(String pesan, boolean kondisi) {
        assertTrue(pesan, !kondisi);
    }

    public static void assertFalse(boolean kondisi) {
        assertTrue("kondisi seharusnya salah", !kondisi);
    }

    public static void assertEquals(String pesan, long diharapkan, long hasil) {
        if (diharapkan != hasil) {
            throw new AssertionError(pesan + " -> diharapkan " + diharapkan + " tetapi hasilnya " + hasil);
        }
    }

    public static void assertEquals(long diharapkan, long hasil) {
        assertEquals("nilai tidak sama", diharapkan, hasil);
    }

    public static void assertEquals(String pesan, Object diharapkan, Object hasil) {
        if (!Objects.equals(diharapkan, hasil)) {
            throw new AssertionError(pesan + " -> diharapkan " + diharapkan + " tetapi hasilnya " + hasil);
        }
    }

    public static void assertEquals(Object diharapkan, Object hasil) {
        assertEquals("nilai tidak sama", diharapkan, hasil);
    }

    // ===================== PELARI TES =====================

    /** Menjalankan tes satu per satu, mencetak [OK] atau [GAGAL] untuk tiap tes, lalu ringkasannya. */
    public static class Pengujian {
        private int lolos = 0;
        private int gagal = 0;

        public void tes(String nama, Tes isi) {
            long mulai = System.nanoTime();
            try {
                isi.jalankan();
                lolos++;
                System.out.println("[OK]     " + nama + "  (" + (System.nanoTime() - mulai) / 1000000 + " ms)");
            } catch (AssertionError e) {
                gagal++;
                System.out.println("[GAGAL]  " + nama);
                System.out.println("         " + e.getMessage());
            } catch (Throwable e) {
                gagal++;
                System.out.println("[ERROR]  " + nama);
                System.out.println("         " + e);
                StackTraceElement[] jejak = e.getStackTrace();
                for (int i = 0; i < Math.min(4, jejak.length); i++) System.out.println("           di " + jejak[i]);
            }
        }

        /** Mencetak ringkasan dan mengembalikan kode keluar (0 = semua lolos). */
        public int ringkasan() {
            System.out.println();
            System.out.println("Lolos: " + lolos + " dari " + (lolos + gagal) + " tes"
                    + (gagal == 0 ? ". SEMUA TES LOLOS." : ", gagal: " + gagal + "."));
            return gagal == 0 ? 0 : 1;
        }
    }

    // ===================== GRAPH DAN PEMBANDING =====================

    public static GraphRouter buatGraph(int jumlahKota) {
        GraphRouter g = new GraphRouter();
        for (int i = 0; i < jumlahKota; i++) g.addVertex("K" + i, 0, 0);
        return g;
    }

    /** Ruas boleh dilewati: ada, tidak ditutup, dan (untuk kereta) punya rel. */
    public static boolean bisaDilewati(GraphRouter g, int u, int v, boolean kereta) {
        if (g.getWeight(u, v) == g.INFINITY || g.isBlocked(u, v)) return false;
        return !kereta || g.isTrainRoute(u, v);
    }

    public static int panjang(GraphRouter g, List<Integer> rute) {
        int total = 0;
        for (int i = 0; i < rute.size() - 1; i++) total += g.getWeight(rute.get(i), rute.get(i + 1));
        return total;
    }

    /** Rute sah: mulai di asal, berakhir di tujuan, tanpa kota berulang, dan hanya lewat ruas yang boleh dilewati. */
    public static void assertRuteSah(GraphRouter g, List<Integer> rute, int asal, int tujuan, boolean kereta, String info) {
        assertFalse(info + ": rute tidak boleh kosong", rute.isEmpty());
        assertEquals(info + ": rute harus dimulai dari asal", asal, (int) rute.get(0));
        assertEquals(info + ": rute harus berakhir di tujuan", tujuan, (int) rute.get(rute.size() - 1));
        assertEquals(info + ": tidak boleh ada kota yang diulang", rute.size(), new HashSet<>(rute).size());
        for (int i = 0; i < rute.size() - 1; i++) {
            int u = rute.get(i);
            int v = rute.get(i + 1);
            assertTrue(info + ": ruas " + u + "-" + v + " tidak boleh dilewati", bisaDilewati(g, u, v, kereta));
        }
    }

    /** Graph acak (2 sampai 8 kota) dengan beberapa ruas, sebagian berel, dan sebagian ruas ditutup. */
    public static GraphRouter grafAcak(Random r) {
        int n = 2 + r.nextInt(7);
        GraphRouter g = buatGraph(n);
        int jumlahRuas = r.nextInt(n * 2 + 1);
        for (int i = 0; i < jumlahRuas; i++) {
            int a = r.nextInt(n);
            int b = r.nextInt(n);
            if (a != b) g.addEdge(a, b, 1 + r.nextInt(40), r.nextInt(3) > 0);
        }
        int jumlahTutup = r.nextInt(3);
        for (int i = 0; i < jumlahTutup; i++) {
            int a = r.nextInt(n);
            int b = r.nextInt(n);
            if (a != b) g.toggleBlockEdge(a, b);
        }
        return g;
    }

    /**
     * Jarak terpendek semua pasang kota dengan Floyd-Warshall (cara pembanding yang berbeda dari Dijkstra).
     * hitungLangkah = true: tiap ruas dihitung 1, jadi hasilnya jumlah ruas terkecil (pembanding BFS).
     * Pasangan yang tidak tersambung bernilai INFINITY.
     */
    public static int[][] jarakReferensi(GraphRouter g, boolean kereta, boolean hitungLangkah) {
        int n = g.getNVerts();
        int[][] d = new int[n][n];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                if (i == j) d[i][j] = 0;
                else if (bisaDilewati(g, i, j, kereta)) d[i][j] = hitungLangkah ? 1 : g.getWeight(i, j);
                else d[i][j] = g.INFINITY;
            }
        }
        for (int k = 0; k < n; k++)
            for (int i = 0; i < n; i++)
                for (int j = 0; j < n; j++)
                    if (d[i][k] + d[k][j] < d[i][j]) d[i][j] = d[i][k] + d[k][j];
        return d;
    }

    /**
     * Panjang rute terpendek di antara semua rute sederhana yang BUKAN rute "terpilih" (semua rute dicoba
     * satu per satu, sebagai pembanding rute alternatif). Mengembalikan -1 kalau tidak ada rute lain.
     */
    public static int terpendekSelainRute(GraphRouter g, int asal, int tujuan, boolean kereta, List<Integer> terpilih) {
        int[] terbaik = { -1 };
        List<Integer> jalan = new ArrayList<>(Arrays.asList(asal));
        telusuri(g, asal, tujuan, kereta, terpilih, jalan, new boolean[g.getNVerts()], 0, terbaik);
        return terbaik[0];
    }

    private static void telusuri(GraphRouter g, int u, int tujuan, boolean kereta, List<Integer> kecuali,
                                 List<Integer> jalan, boolean[] dipakai, int panjang, int[] terbaik) {
        if (u == tujuan) {
            if (!jalan.equals(kecuali) && (terbaik[0] == -1 || panjang < terbaik[0])) terbaik[0] = panjang;
            return;
        }
        dipakai[u] = true;
        for (int v = 0; v < g.getNVerts(); v++) {
            if (!dipakai[v] && bisaDilewati(g, u, v, kereta)) {
                jalan.add(v);
                telusuri(g, v, tujuan, kereta, kecuali, jalan, dipakai, panjang + g.getWeight(u, v), terbaik);
                jalan.remove(jalan.size() - 1);
            }
        }
        dipakai[u] = false;
    }

    // ===================== BOBOT PER MODA =====================

    /** Jumlah bobot ruas sepanjang rute untuk satu moda (GraphRouter.MODA_...). */
    public static int panjangModa(GraphRouter g, List<Integer> rute, int moda) {
        int total = 0;
        for (int i = 0; i < rute.size() - 1; i++) total += g.getWeight(rute.get(i), rute.get(i + 1), moda);
        return total;
    }

    /** Graph acak (2 sampai 8 kota) yang tiap ruasnya punya bobot mobil, motor, dan kereta yang berbeda-beda. */
    public static GraphRouter grafAcakModa(Random r) {
        int n = 2 + r.nextInt(7);
        GraphRouter g = buatGraph(n);
        int jumlahRuas = r.nextInt(n * 2 + 1);
        for (int i = 0; i < jumlahRuas; i++) {
            int a = r.nextInt(n);
            int b = r.nextInt(n);
            if (a != b) {
                int rel = r.nextInt(3) > 0 ? 1 + r.nextInt(40) : 0;
                g.addEdge(a, b, 1 + r.nextInt(40), 1 + r.nextInt(40), rel);
            }
        }
        int jumlahTutup = r.nextInt(3);
        for (int i = 0; i < jumlahTutup; i++) {
            int a = r.nextInt(n);
            int b = r.nextInt(n);
            if (a != b) g.toggleBlockEdge(a, b);
        }
        return g;
    }

    /** Jarak terpendek semua pasang kota untuk satu moda dengan Floyd-Warshall (kereta hanya lewat ruas berel). */
    public static int[][] jarakReferensiModa(GraphRouter g, int moda) {
        boolean kereta = moda == GraphRouter.MODA_KERETA;
        int n = g.getNVerts();
        int[][] d = new int[n][n];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                if (i == j) d[i][j] = 0;
                else if (bisaDilewati(g, i, j, kereta)) d[i][j] = g.getWeight(i, j, moda);
                else d[i][j] = g.INFINITY;
            }
        }
        for (int k = 0; k < n; k++)
            for (int i = 0; i < n; i++)
                for (int j = 0; j < n; j++)
                    if (d[i][k] + d[k][j] < d[i][j]) d[i][j] = d[i][k] + d[k][j];
        return d;
    }

    /** Menjalankan kasus yang sama pada banyak graph acak, untuk semua pasangan kota, di kedua moda. */
    public static void untukSetiapKasus(int jumlahGraph, Kasus kasus) {
        for (long seed = 0; seed < jumlahGraph; seed++) {
            GraphRouter g = grafAcak(new Random(seed));
            int n = g.getNVerts();
            for (int mode = 0; mode < 2; mode++) {
                boolean kereta = mode == 1;
                for (int s = 0; s < n; s++) {
                    for (int t = 0; t < n; t++) {
                        if (s == t) continue;
                        kasus.uji(g, s, t, kereta,
                                "graph acak #" + seed + ", kota " + s + " -> " + t + (kereta ? ", moda kereta" : ", moda jalan raya"));
                    }
                }
            }
        }
    }
}