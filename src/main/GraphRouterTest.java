package main;

import static main.AlatUji.assertEquals;
import static main.AlatUji.assertFalse;
import static main.AlatUji.assertRuteSah;
import static main.AlatUji.assertTrue;
import static main.AlatUji.bisaDilewati;
import static main.AlatUji.buatGraph;
import static main.AlatUji.jarakReferensi;
import static main.AlatUji.panjang;
import static main.AlatUji.terpendekSelainRute;
import static main.AlatUji.untukSetiapKasus;

import java.util.Arrays;
import java.util.List;

/**
 * Tes otomatis untuk Dijkstra, BFS, DFS, dan rute alternatif di GraphRouter.
 * Dijalankan dari terminal, tanpa pustaka tambahan:
 *
 *   javac -encoding UTF-8 -d out datastructure/*.java model/*.java main/*.java test/*.java
 *   java -cp out main.GraphRouterTest
 *
 * Bagian pertama: kasus kecil yang jawabannya bisa dihitung dengan tangan.
 * Bagian kedua: ratusan graph acak yang hasilnya dibandingkan dengan perhitungan pembanding
 * (Floyd-Warshall, penelusuran semua rute, dan pemeriksa rute sah).
 */
public class GraphRouterTest {

    public static void main(String[] args) {
        AlatUji.Pengujian p = new AlatUji.Pengujian();

        System.out.println("== Dijkstra (Min-Heap) ==");
        p.tes("Dijkstra memilih jalur terpendek", GraphRouterTest::dijkstraMemilihJalurTerpendek);
        p.tes("Dijkstra melewati entri lama di heap", GraphRouterTest::dijkstraMengabaikanEntriLamaDiHeap);
        p.tes("Dijkstra: tidak ada jalur kalau graph terputus", GraphRouterTest::dijkstraTidakAdaJalurKalauGraphTerputus);
        p.tes("Dijkstra: ruas ditutup lalu dibuka lagi", GraphRouterTest::dijkstraRuasDitutupLaluDibuka);
        p.tes("Dijkstra memutar kalau ruas tercepat ditutup", GraphRouterTest::dijkstraMemutarKalauRuasTercepatDitutup);
        p.tes("Dijkstra moda kereta hanya lewat ruas berel", GraphRouterTest::dijkstraKeretaHanyaMemakaiRuasBerel);
        p.tes("Dijkstra moda kereta: tidak ada rel berarti tidak ada jalur", GraphRouterTest::dijkstraKeretaTidakAdaJalurKalauTidakAdaRel);
        p.tes("Asal sama dengan tujuan: rute satu kota, jarak 0", GraphRouterTest::asalSamaDenganTujuan);

        System.out.println();
        System.out.println("== BFS (Queue) ==");
        p.tes("BFS memilih transit paling sedikit walau lebih jauh", GraphRouterTest::bfsMemilihTransitPalingSedikit);
        p.tes("BFS memilih dua ruas dibanding tiga ruas", GraphRouterTest::bfsMemilihDuaRuasDibandingTiga);
        p.tes("BFS: tidak ada jalur kalau graph terputus", GraphRouterTest::bfsTidakAdaJalur);
        p.tes("BFS moda kereta hanya lewat ruas berel", GraphRouterTest::bfsKeretaHanyaMemakaiRuasBerel);
        p.tes("BFS dipanggil dua kali memberi hasil sama", GraphRouterTest::bfsDipanggilDuaKali);

        System.out.println();
        System.out.println("== DFS (Stack) ==");
        p.tes("DFS menemukan jalur pada graph bersiklus", GraphRouterTest::dfsMenemukanJalurPadaGraphBersiklus);
        p.tes("DFS: tidak ada jalur kalau graph terputus", GraphRouterTest::dfsTidakAdaJalur);
        p.tes("DFS moda kereta hanya lewat ruas berel", GraphRouterTest::dfsKeretaHanyaMemakaiRuasBerel);
        p.tes("DFS masuk sampai buntu lalu mundur", GraphRouterTest::dfsMasukSampaiBuntuLaluMundur);

        System.out.println();
        System.out.println("== Rute alternatif ==");
        p.tes("Alternatif menghindari ruas rute terpendek", GraphRouterTest::alternatifMenghindariRuasRuteTerpendek);
        p.tes("Alternatif kosong kalau hanya ada satu jalur", GraphRouterTest::alternatifKosongKalauSatuJalur);
        p.tes("Alternatif mengembalikan status ruas seperti semula", GraphRouterTest::alternatifMengembalikanStatusRuas);

        System.out.println();
        System.out.println("== Graph acak dibandingkan dengan perhitungan pembanding ==");
        p.tes("Dijkstra = Floyd-Warshall (400 graph acak, semua pasangan kota, 2 moda)", GraphRouterTest::dijkstraCocokDenganFloydWarshall);
        p.tes("BFS = jumlah ruas paling sedikit (400 graph acak)", GraphRouterTest::bfsMemakaiJumlahRuasTersedikit);
        p.tes("DFS selalu menemukan jalur kalau ada (400 graph acak)", GraphRouterTest::dfsMenemukanJalurSetiapKaliAda);
        p.tes("Rute alternatif = hasil penelusuran semua rute (400 graph acak)", GraphRouterTest::alternatifCocokDenganPenelusuranSemuaRute);
        p.tes("Tidak ada algoritma yang melewati ruas tertutup (200 graph acak)", GraphRouterTest::tidakAdaYangMelewatiRuasTertutup);

        System.out.println();
        System.out.println("== Bobot per moda (mobil/bus, motor, kereta) ==");
        p.tes("addEdge lama: bobot sama untuk semua moda", GraphRouterTest::addEdgeLamaMemberiBobotSama);
        p.tes("addEdge 5 argumen menyimpan tiga bobot", GraphRouterTest::addEdgeLimaArgumenMenyimpanTigaBobot);
        p.tes("Dijkstra dan alternatif memakai bobot sesuai moda", GraphRouterTest::dijkstraMemakaiBobotSesuaiModa);
        p.tes("Dijkstra per moda = Floyd-Warshall (400 graph acak, 3 moda)", GraphRouterTest::dijkstraPerModaCocokDenganFloydWarshall);

        System.exit(p.ringkasan());
    }

    // ===================== DIJKSTRA =====================

    static void dijkstraMemilihJalurTerpendek() {
        GraphRouter g = buatGraph(3);
        g.addEdge(0, 1, 10, true);
        g.addEdge(1, 2, 10, true);
        g.addEdge(0, 2, 50, true); // jalan langsung, tetapi lebih jauh

        int[] jarak = new int[1];
        List<Integer> rute = g.getShortestPathIndices(0, 2, false, jarak);

        assertEquals("rute", Arrays.asList(0, 1, 2), rute);
        assertEquals("jarak", 20, jarak[0]);
    }

    static void dijkstraMengabaikanEntriLamaDiHeap() {
        // Kota 1 mula-mula dicapai lewat ruas 100 km, lalu ditemukan jalan yang lebih pendek (10 + 10).
        // Entri lama (1, 100) tetap ada di heap dan harus dilewati.
        GraphRouter g = buatGraph(3);
        g.addEdge(0, 1, 100, true);
        g.addEdge(0, 2, 10, true);
        g.addEdge(2, 1, 10, true);

        int[] jarak = new int[1];
        List<Integer> rute = g.getShortestPathIndices(0, 1, false, jarak);

        assertEquals("rute", Arrays.asList(0, 2, 1), rute);
        assertEquals("jarak", 20, jarak[0]);
    }

    static void dijkstraTidakAdaJalurKalauGraphTerputus() {
        GraphRouter g = buatGraph(3);
        g.addEdge(0, 1, 10, true); // kota 2 tidak tersambung ke mana pun

        int[] jarak = new int[1];
        List<Integer> rute = g.getShortestPathIndices(0, 2, false, jarak);

        assertTrue("rute harus kosong", rute.isEmpty());
        assertEquals("jarak harus -1", -1, jarak[0]);
    }

    static void dijkstraRuasDitutupLaluDibuka() {
        GraphRouter g = buatGraph(3);
        g.addEdge(0, 1, 10, true);
        g.addEdge(1, 2, 10, true);

        g.toggleBlockEdge(1, 2); // tutup
        int[] jarak = new int[1];
        assertTrue("saat ditutup rute harus kosong", g.getShortestPathIndices(0, 2, false, jarak).isEmpty());
        assertEquals("saat ditutup jarak harus -1", -1, jarak[0]);

        g.toggleBlockEdge(1, 2); // buka lagi
        assertEquals("rute setelah dibuka", Arrays.asList(0, 1, 2), g.getShortestPathIndices(0, 2, false, jarak));
        assertEquals("jarak setelah dibuka", 20, jarak[0]);
    }

    static void dijkstraMemutarKalauRuasTercepatDitutup() {
        GraphRouter g = buatGraph(4);
        g.addEdge(0, 1, 10, true);
        g.addEdge(1, 3, 10, true);
        g.addEdge(0, 2, 20, true);
        g.addEdge(2, 3, 20, true);
        g.toggleBlockEdge(1, 3);

        int[] jarak = new int[1];
        assertEquals("rute", Arrays.asList(0, 2, 3), g.getShortestPathIndices(0, 3, false, jarak));
        assertEquals("jarak", 40, jarak[0]);
    }

    static void dijkstraKeretaHanyaMemakaiRuasBerel() {
        GraphRouter g = buatGraph(3);
        g.addEdge(0, 2, 10, false); // jalan raya langsung, tanpa rel
        g.addEdge(0, 1, 30, true);
        g.addEdge(1, 2, 30, true);

        int[] jarak = new int[1];
        assertEquals("rute jalan raya", Arrays.asList(0, 2), g.getShortestPathIndices(0, 2, false, jarak));
        assertEquals("jarak jalan raya", 10, jarak[0]);

        assertEquals("rute kereta", Arrays.asList(0, 1, 2), g.getShortestPathIndices(0, 2, true, jarak));
        assertEquals("jarak kereta", 60, jarak[0]);
    }

    static void dijkstraKeretaTidakAdaJalurKalauTidakAdaRel() {
        GraphRouter g = buatGraph(2);
        g.addEdge(0, 1, 10, false);

        int[] jarak = new int[1];
        assertTrue("rute kereta harus kosong", g.getShortestPathIndices(0, 1, true, jarak).isEmpty());
        assertEquals("jarak harus -1", -1, jarak[0]);
    }

    static void asalSamaDenganTujuan() {
        GraphRouter g = buatGraph(2);
        g.addEdge(0, 1, 10, true);

        int[] jarak = new int[1];
        assertEquals("Dijkstra", Arrays.asList(0), g.getShortestPathIndices(0, 0, false, jarak));
        assertEquals("jarak Dijkstra", 0, jarak[0]);
        assertEquals("BFS", Arrays.asList(0), g.getFewestStopsPathBFS(0, 0, false));
        assertEquals("DFS", Arrays.asList(0), g.getAlternativePathDFS(0, 0, false));
    }

    // ===================== BFS =====================

    static void bfsMemilihTransitPalingSedikit() {
        GraphRouter g = buatGraph(3);
        g.addEdge(0, 1, 10, true);
        g.addEdge(1, 2, 10, true);
        g.addEdge(0, 2, 50, true);

        // BFS menghitung jumlah ruas, bukan kilometer: langsung 0 -> 2 (1 ruas) menang atas 0 -> 1 -> 2 (2 ruas)
        assertEquals("BFS", Arrays.asList(0, 2), g.getFewestStopsPathBFS(0, 2, false));
        // Dijkstra menghitung kilometer, jadi hasilnya berbeda
        assertEquals("Dijkstra", Arrays.asList(0, 1, 2), g.getShortestPathIndices(0, 2, false, new int[1]));
    }

    static void bfsMemilihDuaRuasDibandingTiga() {
        GraphRouter g = buatGraph(5);
        g.addEdge(0, 1, 5, true);
        g.addEdge(1, 2, 5, true);
        g.addEdge(2, 4, 5, true);  // 0-1-2-4: tiga ruas
        g.addEdge(0, 3, 40, true);
        g.addEdge(3, 4, 40, true); // 0-3-4: dua ruas

        assertEquals("rute BFS", Arrays.asList(0, 3, 4), g.getFewestStopsPathBFS(0, 4, false));
    }

    static void bfsTidakAdaJalur() {
        GraphRouter g = buatGraph(3);
        g.addEdge(0, 1, 10, true);
        assertTrue("rute BFS harus kosong", g.getFewestStopsPathBFS(0, 2, false).isEmpty());
    }

    static void bfsKeretaHanyaMemakaiRuasBerel() {
        GraphRouter g = buatGraph(3);
        g.addEdge(0, 2, 10, false);
        g.addEdge(0, 1, 30, true);
        g.addEdge(1, 2, 30, true);

        assertEquals("jalan raya", Arrays.asList(0, 2), g.getFewestStopsPathBFS(0, 2, false));
        assertEquals("kereta", Arrays.asList(0, 1, 2), g.getFewestStopsPathBFS(0, 2, true));
    }

    static void bfsDipanggilDuaKali() {
        GraphRouter g = buatGraph(4);
        g.addEdge(0, 1, 10, true);
        g.addEdge(1, 2, 10, true);
        g.addEdge(2, 3, 10, true);

        List<Integer> pertama = g.getFewestStopsPathBFS(0, 3, false);
        List<Integer> kedua = g.getFewestStopsPathBFS(0, 3, false);
        assertEquals("hasil pertama dan kedua", pertama, kedua);
        assertEquals("rute", Arrays.asList(0, 1, 2, 3), kedua);
    }

    // ===================== DFS =====================

    static void dfsMenemukanJalurPadaGraphBersiklus() {
        GraphRouter g = buatGraph(5);
        g.addEdge(0, 1, 10, true);
        g.addEdge(1, 2, 10, true);
        g.addEdge(0, 2, 10, true); // siklus 0-1-2
        g.addEdge(2, 3, 10, true);
        g.addEdge(3, 4, 10, true);

        assertRuteSah(g, g.getAlternativePathDFS(0, 4, false), 0, 4, false, "DFS 0 -> 4");
        assertRuteSah(g, g.getAlternativePathDFS(4, 0, false), 4, 0, false, "DFS 4 -> 0");
    }

    static void dfsTidakAdaJalur() {
        GraphRouter g = buatGraph(3);
        g.addEdge(0, 1, 10, true);
        assertTrue("rute DFS harus kosong", g.getAlternativePathDFS(0, 2, false).isEmpty());
    }

    static void dfsKeretaHanyaMemakaiRuasBerel() {
        GraphRouter g = buatGraph(3);
        g.addEdge(0, 2, 10, false);
        g.addEdge(0, 1, 30, true);
        g.addEdge(1, 2, 30, true);

        assertRuteSah(g, g.getAlternativePathDFS(0, 2, true), 0, 2, true, "DFS kereta");
        assertEquals("rute kereta", Arrays.asList(0, 1, 2), g.getAlternativePathDFS(0, 2, true));
    }

    static void dfsMasukSampaiBuntuLaluMundur() {
        // Dari 0 DFS mengambil tetangga bernomor terkecil dulu (1), buntu di 1, lalu mundur dan lanjut ke 2
        GraphRouter g = buatGraph(4);
        g.addEdge(0, 1, 10, true);
        g.addEdge(0, 2, 10, true);
        g.addEdge(2, 3, 10, true);

        assertEquals("rute DFS", Arrays.asList(0, 2, 3), g.getAlternativePathDFS(0, 3, false));
    }

    // ===================== RUTE ALTERNATIF =====================

    static void alternatifMenghindariRuasRuteTerpendek() {
        GraphRouter g = buatGraph(4);
        g.addEdge(0, 1, 10, true);
        g.addEdge(1, 3, 10, true); // rute terpendek 0-1-3 = 20
        g.addEdge(0, 2, 15, true);
        g.addEdge(2, 3, 15, true); // alternatif 0-2-3 = 30

        List<Integer> utama = g.getShortestPathIndices(0, 3, false, new int[1]);
        int[] jarakAlt = new int[1];
        List<Integer> alt = g.getAlternativeShortestPath(0, 3, false, utama, jarakAlt);

        assertEquals("rute terpendek", Arrays.asList(0, 1, 3), utama);
        assertEquals("rute alternatif", Arrays.asList(0, 2, 3), alt);
        assertEquals("jarak alternatif", 30, jarakAlt[0]);
    }

    static void alternatifKosongKalauSatuJalur() {
        GraphRouter g = buatGraph(3);
        g.addEdge(0, 1, 10, true);
        g.addEdge(1, 2, 10, true);

        List<Integer> utama = g.getShortestPathIndices(0, 2, false, new int[1]);
        int[] jarakAlt = new int[1];
        assertTrue("alternatif harus kosong", g.getAlternativeShortestPath(0, 2, false, utama, jarakAlt).isEmpty());
        assertEquals("jarak harus -1", -1, jarakAlt[0]);
    }

    static void alternatifMengembalikanStatusRuas() {
        GraphRouter g = buatGraph(4);
        g.addEdge(0, 1, 10, true);
        g.addEdge(1, 3, 10, true);
        g.addEdge(0, 2, 15, true);
        g.addEdge(2, 3, 15, true);
        g.addEdge(1, 2, 5, true);
        g.toggleBlockEdge(1, 2); // satu ruas sudah ditutup sebelum pencarian

        boolean[][] sebelum = salinStatusTutup(g);
        List<Integer> utama = g.getShortestPathIndices(0, 3, false, new int[1]);
        g.getAlternativeShortestPath(0, 3, false, utama, new int[1]);

        assertTrue("status ruas harus kembali seperti semula", Arrays.deepEquals(sebelum, salinStatusTutup(g)));
        assertTrue("ruas 1-2 harus tetap ditutup", g.isBlocked(1, 2));
        assertFalse("ruas 0-1 harus tetap terbuka", g.isBlocked(0, 1));
    }

    private static boolean[][] salinStatusTutup(GraphRouter g) {
        int n = g.getNVerts();
        boolean[][] hasil = new boolean[n][n];
        for (int i = 0; i < n; i++)
            for (int j = 0; j < n; j++) hasil[i][j] = g.isBlocked(i, j);
        return hasil;
    }

    // ===================== BOBOT PER MODA =====================

    static void addEdgeLamaMemberiBobotSama() {
        GraphRouter g = buatGraph(3);
        g.addEdge(0, 1, 10, true);  // berel
        g.addEdge(1, 2, 20, false); // tanpa rel

        int[] semuaModa = { GraphRouter.MODA_MOBIL, GraphRouter.MODA_MOTOR, GraphRouter.MODA_KERETA };
        for (int moda : semuaModa) assertEquals("ruas berel, moda " + moda, 10, g.getWeight(0, 1, moda));
        assertTrue("ruas 0-1 harus berel", g.isTrainRoute(0, 1));
        assertEquals("ruas tanpa rel, mobil", 20, g.getWeight(1, 2, GraphRouter.MODA_MOBIL));
        assertEquals("ruas tanpa rel, motor", 20, g.getWeight(1, 2, GraphRouter.MODA_MOTOR));
        assertFalse("ruas 1-2 tidak boleh berel", g.isTrainRoute(1, 2));
        assertEquals("getWeight lama sama dengan bobot mobil", 20, g.getWeight(1, 2));
    }

    static void addEdgeLimaArgumenMenyimpanTigaBobot() {
        GraphRouter g = buatGraph(3);
        g.addEdge(0, 1, 100, 90, 80); // mobil, motor, kereta
        g.addEdge(1, 2, 50, 40, 0);   // 0 = tanpa rel

        assertEquals("mobil 0-1", 100, g.getWeight(0, 1, GraphRouter.MODA_MOBIL));
        assertEquals("motor 0-1", 90, g.getWeight(0, 1, GraphRouter.MODA_MOTOR));
        assertEquals("kereta 0-1", 80, g.getWeight(0, 1, GraphRouter.MODA_KERETA));
        assertEquals("mobil 1-0 (dua arah)", 100, g.getWeight(1, 0, GraphRouter.MODA_MOBIL));
        assertEquals("motor 1-0 (dua arah)", 90, g.getWeight(1, 0, GraphRouter.MODA_MOTOR));
        assertEquals("kereta 1-0 (dua arah)", 80, g.getWeight(1, 0, GraphRouter.MODA_KERETA));
        assertEquals("getWeight lama sama dengan bobot mobil", 100, g.getWeight(0, 1));
        assertTrue("ruas 0-1 harus berel", g.isTrainRoute(0, 1));
        assertFalse("ruas 1-2 tidak boleh berel", g.isTrainRoute(1, 2));
        assertEquals("motor 2-1", 40, g.getWeight(2, 1, GraphRouter.MODA_MOTOR));
        assertTrue("tanpa rel berarti tidak ada jalur kereta", g.getShortestPathIndices(0, 2, true, new int[1]).isEmpty());
    }

    static void dijkstraMemakaiBobotSesuaiModa() {
        GraphRouter g = buatGraph(3);
        g.addEdge(0, 1, 10, 50, 15);
        g.addEdge(1, 2, 10, 50, 15);
        g.addEdge(0, 2, 30, 25, 0); // jalan langsung, tanpa rel

        int[] jarak = new int[1];
        List<Integer> mobil = g.getShortestPathIndicesModa(0, 2, GraphRouter.MODA_MOBIL, jarak, null);
        assertEquals("rute mobil", Arrays.asList(0, 1, 2), mobil);
        assertEquals("jarak mobil", 20, jarak[0]);

        List<Integer> motor = g.getShortestPathIndicesModa(0, 2, GraphRouter.MODA_MOTOR, jarak, null);
        assertEquals("rute motor", Arrays.asList(0, 2), motor);
        assertEquals("jarak motor", 25, jarak[0]);

        List<Integer> kereta = g.getShortestPathIndicesModa(0, 2, GraphRouter.MODA_KERETA, jarak, null);
        assertEquals("rute kereta", Arrays.asList(0, 1, 2), kereta);
        assertEquals("jarak kereta", 30, jarak[0]);

        // Rute alternatif ikut moda: mobil menghindari ruas 0-1 atau 1-2, motor menghindari ruas langsung
        int[] jarakAlt = new int[1];
        assertEquals("alternatif mobil", Arrays.asList(0, 2),
                g.getAlternativeShortestPathModa(0, 2, GraphRouter.MODA_MOBIL, mobil, jarakAlt));
        assertEquals("jarak alternatif mobil", 30, jarakAlt[0]);
        assertEquals("alternatif motor", Arrays.asList(0, 1, 2),
                g.getAlternativeShortestPathModa(0, 2, GraphRouter.MODA_MOTOR, motor, jarakAlt));
        assertEquals("jarak alternatif motor", 100, jarakAlt[0]);
    }

    static void dijkstraPerModaCocokDenganFloydWarshall() {
        int[] semuaModa = { GraphRouter.MODA_MOBIL, GraphRouter.MODA_MOTOR, GraphRouter.MODA_KERETA };
        for (long seed = 0; seed < 400; seed++) {
            GraphRouter g = AlatUji.grafAcakModa(new java.util.Random(seed));
            int n = g.getNVerts();
            for (int moda : semuaModa) {
                boolean kereta = moda == GraphRouter.MODA_KERETA;
                int[][] acuan = AlatUji.jarakReferensiModa(g, moda);
                for (int s = 0; s < n; s++) {
                    for (int t = 0; t < n; t++) {
                        if (s == t) continue;
                        String info = "graph acak #" + seed + ", kota " + s + " -> " + t + ", moda " + moda;
                        int[] jarak = new int[1];
                        List<Integer> rute = g.getShortestPathIndicesModa(s, t, moda, jarak, null);
                        if (acuan[s][t] >= g.INFINITY) {
                            assertTrue(info + ": seharusnya tidak ada jalur", rute.isEmpty());
                            assertEquals(info + ": jarak harus -1", -1, jarak[0]);
                            continue;
                        }
                        assertRuteSah(g, rute, s, t, kereta, info);
                        assertEquals(info + ": jarak harus sama dengan Floyd-Warshall", acuan[s][t], jarak[0]);
                        assertEquals(info + ": jumlah bobot ruas harus sama dengan jarak", acuan[s][t], AlatUji.panjangModa(g, rute, moda));

                        int[] jarakAlt = new int[1];
                        List<Integer> alt = g.getAlternativeShortestPathModa(s, t, moda, rute, jarakAlt);
                        if (!alt.isEmpty()) {
                            assertRuteSah(g, alt, s, t, kereta, info + " (alternatif)");
                            assertEquals(info + ": jarak alternatif harus sama dengan jumlah bobot", jarakAlt[0], AlatUji.panjangModa(g, alt, moda));
                            assertTrue(info + ": alternatif tidak boleh lebih pendek", jarakAlt[0] >= jarak[0]);
                        }
                    }
                }
            }
        }
    }

    // ===================== GRAPH ACAK vs PERHITUNGAN PEMBANDING =====================

    static void dijkstraCocokDenganFloydWarshall() {
        untukSetiapKasus(400, (g, s, t, kereta, info) -> {
            int[][] acuan = jarakReferensi(g, kereta, false);
            int[] jarak = new int[1];
            List<Integer> rute = g.getShortestPathIndices(s, t, kereta, jarak);

            if (acuan[s][t] >= g.INFINITY) {
                assertTrue(info + ": seharusnya tidak ada jalur", rute.isEmpty());
                assertEquals(info + ": jarak harus -1", -1, jarak[0]);
            } else {
                assertRuteSah(g, rute, s, t, kereta, info);
                assertEquals(info + ": jarak harus sama dengan Floyd-Warshall", acuan[s][t], jarak[0]);
                assertEquals(info + ": jumlah bobot ruas harus sama dengan jarak", acuan[s][t], panjang(g, rute));
            }
        });
    }

    static void bfsMemakaiJumlahRuasTersedikit() {
        untukSetiapKasus(400, (g, s, t, kereta, info) -> {
            int[][] acuan = jarakReferensi(g, kereta, true);
            List<Integer> rute = g.getFewestStopsPathBFS(s, t, kereta);

            if (acuan[s][t] >= g.INFINITY) {
                assertTrue(info + ": seharusnya tidak ada jalur", rute.isEmpty());
            } else {
                assertRuteSah(g, rute, s, t, kereta, info);
                assertEquals(info + ": jumlah ruas harus yang paling sedikit", acuan[s][t], rute.size() - 1);
            }
        });
    }

    static void dfsMenemukanJalurSetiapKaliAda() {
        untukSetiapKasus(400, (g, s, t, kereta, info) -> {
            boolean ada = jarakReferensi(g, kereta, true)[s][t] < g.INFINITY;
            List<Integer> rute = g.getAlternativePathDFS(s, t, kereta);

            if (ada) assertRuteSah(g, rute, s, t, kereta, info);
            else assertTrue(info + ": seharusnya tidak ada jalur", rute.isEmpty());
        });
    }

    static void alternatifCocokDenganPenelusuranSemuaRute() {
        untukSetiapKasus(400, (g, s, t, kereta, info) -> {
            boolean[][] sebelum = salinStatusTutup(g);
            int[] jarakUtama = new int[1];
            List<Integer> utama = g.getShortestPathIndices(s, t, kereta, jarakUtama);
            int[] jarakAlt = new int[1];
            List<Integer> alt = g.getAlternativeShortestPath(s, t, kereta, utama, jarakAlt);

            if (utama.isEmpty()) {
                assertTrue(info + ": tanpa rute utama, alternatif harus kosong", alt.isEmpty());
                assertEquals(info + ": jarak harus -1", -1, jarakAlt[0]);
            } else {
                int acuan = terpendekSelainRute(g, s, t, kereta, utama);
                assertEquals(info + ": jarak alternatif harus sama dengan hasil penelusuran semua rute", acuan, jarakAlt[0]);
                if (acuan == -1) {
                    assertTrue(info + ": alternatif harus kosong", alt.isEmpty());
                } else {
                    assertRuteSah(g, alt, s, t, kereta, info);
                    assertEquals(info + ": jumlah bobot rute alternatif", acuan, panjang(g, alt));
                    assertTrue(info + ": alternatif tidak boleh lebih pendek dari rute terpendek", jarakAlt[0] >= jarakUtama[0]);
                    assertFalse(info + ": alternatif tidak boleh sama dengan rute terpendek", alt.equals(utama));
                }
            }
            assertTrue(info + ": status ruas ditutup harus kembali seperti semula", Arrays.deepEquals(sebelum, salinStatusTutup(g)));
        });
    }

    static void tidakAdaYangMelewatiRuasTertutup() {
        untukSetiapKasus(200, (g, s, t, kereta, info) -> {
            for (List<Integer> rute : Arrays.asList(
                    g.getShortestPathIndices(s, t, kereta, new int[1]),
                    g.getFewestStopsPathBFS(s, t, kereta),
                    g.getAlternativePathDFS(s, t, kereta))) {
                for (int i = 0; i < rute.size() - 1; i++) {
                    assertTrue(info + ": rute melewati ruas yang tidak boleh",
                            bisaDilewati(g, rute.get(i), rute.get(i + 1), kereta));
                }
            }
        });
    }
}