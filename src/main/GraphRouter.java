package main;

import model.Vertex;
import datastructure.Stack;
import datastructure.Queue;
import datastructure.PriorityQueue;
import java.util.ArrayList;
import java.util.List;

public class GraphRouter {
    private final int MAX_VERTS = 40;
    public final int INFINITY = 1000000;
    // Moda: mobil dan bus memakai bobot yang sama (jarak jalan raya)
    public static final int MODA_MOBIL = 0;
    public static final int MODA_MOTOR = 1;
    public static final int MODA_KERETA = 2;
    private Vertex vertexList[];
    private int adjMat[][];      // bobot mobil/bus; juga penanda ada tidaknya ruas
    private int adjMotor[][];    // bobot motor
    private int adjTrain[][];    // bobot kereta (ruas tanpa rel diisi bobot mobil, hanya untuk tampilan)
    private boolean hasTrainMat[][]; // Menandai apakah ruas tersebut memiliki jalur rel kereta api
    private boolean blockedMat[][];
    private int nVerts;

    public GraphRouter() {
        vertexList = new Vertex[MAX_VERTS];
        adjMat = new int[MAX_VERTS][MAX_VERTS];
        adjMotor = new int[MAX_VERTS][MAX_VERTS];
        adjTrain = new int[MAX_VERTS][MAX_VERTS];
        hasTrainMat = new boolean[MAX_VERTS][MAX_VERTS];
        blockedMat = new boolean[MAX_VERTS][MAX_VERTS];
        nVerts = 0;

        for (int j = 0; j < MAX_VERTS; j++) {
            for (int k = 0; k < MAX_VERTS; k++) {
                adjMat[j][k] = INFINITY;
                adjMotor[j][k] = INFINITY;
                adjTrain[j][k] = INFINITY;
                hasTrainMat[j][k] = false;
                blockedMat[j][k] = false;
            }
        }
    }

    public int addVertex(String label, double lat, double lng) {
        if (nVerts >= MAX_VERTS) return -1;
        vertexList[nVerts] = new Vertex(label, lat, lng);
        return nVerts++;
    }

    // Bentuk lama: satu bobot untuk semua moda. Ruas berel memakai bobot yang sama untuk kereta.
    public void addEdge(int start, int end, int weight, boolean hasTrain) {
        addEdge(start, end, weight, weight, hasTrain ? weight : 0);
    }

    // Bobot per moda: jarak mobil/bus, jarak motor, jarak kereta (0 = ruas tanpa rel).
    public void addEdge(int start, int end, int distCar, int distMotor, int distTrain) {
        if (start < 0 || end < 0 || start >= nVerts || end >= nVerts) return;
        boolean hasTrain = distTrain > 0;
        adjMat[start][end] = distCar;
        adjMat[end][start] = distCar;
        adjMotor[start][end] = distMotor;
        adjMotor[end][start] = distMotor;
        // Ruas tanpa rel tidak pernah dipakai moda kereta; bobot mobil disimpan agar tampilan tidak menunjukkan 0 km
        adjTrain[start][end] = hasTrain ? distTrain : distCar;
        adjTrain[end][start] = hasTrain ? distTrain : distCar;
        hasTrainMat[start][end] = hasTrain;
        hasTrainMat[end][start] = hasTrain;
        blockedMat[start][end] = false;
        blockedMat[end][start] = false;
    }

    public void toggleBlockEdge(int start, int end) {
        if (adjMat[start][end] != INFINITY) {
            boolean newState = !blockedMat[start][end];
            blockedMat[start][end] = newState;
            blockedMat[end][start] = newState;
        }
    }

    public boolean isBlocked(int i, int j) { return blockedMat[i][j]; }
    public boolean isTrainRoute(int i, int j) { return hasTrainMat[i][j]; }
    public int getNVerts() { return nVerts; }
    public Vertex getVertex(int index) { return vertexList[index]; }
    public int getWeight(int i, int j) { return adjMat[i][j]; } // bobot mobil/bus
    public int getWeight(int i, int j, int moda) { return matriksBobot(moda)[i][j]; }

    private int[][] matriksBobot(int moda) {
        if (moda == MODA_KERETA) return adjTrain;
        if (moda == MODA_MOTOR) return adjMotor;
        return adjMat;
    }

    public int findVertexIndex(String label) {
        if (label == null) return -1;
        String target = label.trim().toLowerCase();
        for (int i = 0; i < nVerts; i++) {
            if (vertexList[i].label.toLowerCase().equals(target)) return i;
        }
        return -1;
    }

    // Kota tetap terdaftar lebih dulu; titik kustom pengguna dimulai dari indeks ini
    private int firstCustom = -1;

    // Mendaftarkan lokasi kustom pengguna dan menyambungkannya ke 3 titik terdekat.
    // Jika labelnya sudah ada dan itu titik kustom dengan koordinat baru (misalnya
    // "Lokasi Asal Peta" dipilih ulang di peta), titiknya dipindahkan dan ruasnya disusun ulang.
    public int addCustomLocationAndConnect(String label, double lat, double lng) {
        if (firstCustom == -1) firstCustom = nVerts;

        int existing = findVertexIndex(label);
        if (existing != -1) {
            if (existing < firstCustom) return existing; // kota tetap tidak dipindahkan

            Vertex old = vertexList[existing];
            if (Math.abs(old.lat - lat) < 1e-9 && Math.abs(old.lng - lng) < 1e-9) return existing;

            vertexList[existing] = new Vertex(old.label, lat, lng);
            disconnectVertex(existing);
            connectToNearest(existing, old.label, lat, lng);
            return existing;
        }

        int newIdx = addVertex(label, lat, lng);
        if (newIdx == -1) return -1;
        connectToNearest(newIdx, label, lat, lng);
        return newIdx;
    }

    // Hapus semua ruas milik satu titik (termasuk status tutup dan rel)
    private void disconnectVertex(int idx) {
        for (int j = 0; j < nVerts; j++) {
            adjMat[idx][j] = INFINITY;
            adjMat[j][idx] = INFINITY;
            adjMotor[idx][j] = INFINITY;
            adjMotor[j][idx] = INFINITY;
            adjTrain[idx][j] = INFINITY;
            adjTrain[j][idx] = INFINITY;
            hasTrainMat[idx][j] = false;
            hasTrainMat[j][idx] = false;
            blockedMat[idx][j] = false;
            blockedMat[j][idx] = false;
        }
    }

    // Sambungkan titik idx ke 3 titik terdekat lainnya
    private void connectToNearest(int idx, String label, double lat, double lng) {
        int n1 = -1, n2 = -1, n3 = -1;
        double d1 = Double.MAX_VALUE, d2 = Double.MAX_VALUE, d3 = Double.MAX_VALUE;

        for (int i = 0; i < nVerts; i++) {
            if (i == idx) continue;
            double d = haversineKm(lat, lng, vertexList[i].lat, vertexList[i].lng);
            if (d < d1) {
                d3 = d2; n3 = n2;
                d2 = d1; n2 = n1;
                d1 = d;  n1 = i;
            } else if (d < d2) {
                d3 = d2; n3 = n2;
                d2 = d;  n2 = i;
            } else if (d < d3) {
                d3 = d;  n3 = i;
            }
        }

        // Cek apakah lokasi kustom merupakan stasiun kereta api
        boolean isStation = label.toLowerCase().contains("stasiun");

        if (n1 != -1) addEdge(idx, n1, Math.max(2, (int) Math.round(d1 * 1.15)), isStation);
        if (n2 != -1) addEdge(idx, n2, Math.max(2, (int) Math.round(d2 * 1.15)), isStation);
        if (n3 != -1) addEdge(idx, n3, Math.max(2, (int) Math.round(d3 * 1.15)), false);
    }

    public double haversineKm(double lat1, double lon1, double lat2, double lon2) {
        final double R = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                 + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                 * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    private boolean canPass(int u, int v, boolean trainOnly) {
        if (adjMat[u][v] == INFINITY || blockedMat[u][v]) return false;
        if (trainOnly && !hasTrainMat[u][v]) return false;
        return true;
    }

    // 1. DIJKSTRA + MIN-HEAP PRIORITY QUEUE
    public List<Integer> getShortestPathIndices(int startTree, int destination, boolean trainOnly, int[] totalDistOut) {
        return getShortestPathIndices(startTree, destination, trainOnly, totalDistOut, null);
    }

    // trace boleh null. Kalau diisi, tiap langkah dicatat untuk visualisasi (hasil rute tidak berubah).
    public List<Integer> getShortestPathIndices(int startTree, int destination, boolean trainOnly,
                                                int[] totalDistOut, AlgoTrace trace) {
        return getShortestPathIndicesModa(startTree, destination,
                trainOnly ? MODA_KERETA : MODA_MOBIL, totalDistOut, trace);
    }

    // Dijkstra untuk satu moda (MODA_MOBIL, MODA_MOTOR, atau MODA_KERETA = hanya ruas berel).
    // Tiap moda memakai bobotnya sendiri.
    public List<Integer> getShortestPathIndicesModa(int startTree, int destination, int moda,
                                                    int[] totalDistOut, AlgoTrace trace) {
        boolean trainOnly = (moda == MODA_KERETA);
        int[][] bobot = matriksBobot(moda);
        int[] distance = new int[nVerts];
        int[] parent = new int[nVerts];
        boolean[] sPath = new boolean[nVerts];

        for (int j = 0; j < nVerts; j++) {
            distance[j] = INFINITY;
            sPath[j] = false;
            parent[j] = -1;
        }

        distance[startTree] = 0;
        // Tiap ruas berarah paling banyak memasukkan satu elemen, jadi kapasitas ini selalu cukup
        PriorityQueue pq = new PriorityQueue(MAX_VERTS * MAX_VERTS);
        pq.insert(startTree, 0);
        if (trace != null) trace.dijkstraMulai(startTree, pq, distance, parent);

        while (!pq.isEmpty()) {
            int jarakAmbil = (trace != null) ? pq.snapshot()[0][1] : 0;
            int u = pq.removeMin();
            if (sPath[u]) {
                if (trace != null) trace.dijkstraLewati(u, jarakAmbil, pq, distance, parent);
                continue;
            }
            sPath[u] = true;
            if (u == destination) {
                if (trace != null) trace.dijkstraTujuan(u, jarakAmbil, pq, distance, parent);
                break;
            }

            List<int[]> relaks = (trace != null) ? new ArrayList<>() : null;
            for (int v = 0; v < nVerts; v++) {
                if (!sPath[v] && canPass(u, v, trainOnly)) {
                    if (distance[u] + bobot[u][v] < distance[v]) {
                        if (relaks != null) relaks.add(new int[]{v, distance[v], distance[u] + bobot[u][v]});
                        distance[v] = distance[u] + bobot[u][v];
                        parent[v] = u;
                        pq.insert(v, distance[v]);
                    }
                }
            }
            if (trace != null) trace.dijkstraAmbil(u, jarakAmbil, relaks, pq, distance, parent);
        }

        if (distance[destination] == INFINITY) {
            totalDistOut[0] = -1;
            if (trace != null) trace.gagal();
            return new ArrayList<>();
        }

        totalDistOut[0] = distance[destination];
        return buildPath(parent, destination, trace);
    }

    // 1b. RUTE ALTERNATIF = rute terpendek kedua (Dijkstra diulang)
    // Tiap ruas pada rute terpendek ditutup sementara, Dijkstra dijalankan ulang,
    // lalu hasil yang paling pendek diambil. Rute terpendek kedua pasti tidak memakai
    // salah satu ruas rute terpendek, jadi cara ini menemukannya.
    public List<Integer> getAlternativeShortestPath(int start, int destination, boolean trainOnly,
                                                    List<Integer> shortestPath, int[] totalDistOut) {
        return getAlternativeShortestPathModa(start, destination,
                trainOnly ? MODA_KERETA : MODA_MOBIL, shortestPath, totalDistOut);
    }

    // Versi per moda: Dijkstra diulang dengan bobot moda yang dipilih.
    public List<Integer> getAlternativeShortestPathModa(int start, int destination, int moda,
                                                        List<Integer> shortestPath, int[] totalDistOut) {
        List<Integer> best = new ArrayList<>();
        int bestDist = -1;

        for (int i = 0; i < shortestPath.size() - 1; i++) {
            int u = shortestPath.get(i);
            int v = shortestPath.get(i + 1);

            boolean wasBlocked = blockedMat[u][v];
            blockedMat[u][v] = true;
            blockedMat[v][u] = true;
            try {
                int[] dist = new int[1];
                List<Integer> candidate = getShortestPathIndicesModa(start, destination, moda, dist, null);
                if (!candidate.isEmpty() && (bestDist == -1 || dist[0] < bestDist)) {
                    best = candidate;
                    bestDist = dist[0];
                }
            } finally {
                // Kembalikan status ruas seperti semula
                blockedMat[u][v] = wasBlocked;
                blockedMat[v][u] = wasBlocked;
            }
        }

        totalDistOut[0] = bestDist;
        return best;
    }

    // 2. BFS + QUEUE (TRANSIT PALING SEDIKIT)
    public List<Integer> getFewestStopsPathBFS(int start, int destination, boolean trainOnly) {
        return getFewestStopsPathBFS(start, destination, trainOnly, null);
    }

    public List<Integer> getFewestStopsPathBFS(int start, int destination, boolean trainOnly, AlgoTrace trace) {
        resetFlags();
        int[] parent = new int[nVerts];
        for (int i = 0; i < nVerts; i++) parent[i] = -1;

        Queue queue = new Queue();
        vertexList[start].wasVisited = true;
        queue.insert(start);
        if (trace != null) trace.bfsMulai(start, parent);

        boolean found = false;
        while (!queue.isEmpty()) {
            int current = queue.remove();
            if (current == destination) {
                found = true;
                if (trace != null) trace.bfsTujuan(current, parent);
                break;
            }
            List<Integer> baru = (trace != null) ? new ArrayList<>() : null;
            int neighbor;
            while ((neighbor = getAdjUnvisitedVertex(current, trainOnly)) != -1) {
                vertexList[neighbor].wasVisited = true;
                parent[neighbor] = current;
                queue.insert(neighbor);
                if (baru != null) baru.add(neighbor);
            }
            if (trace != null) trace.bfsKeluar(current, baru, parent);
        }
        resetFlags();

        if (!found) {
            if (trace != null) trace.gagal();
            return new ArrayList<>();
        }
        return buildPath(parent, destination, trace);
    }

    // 3. DFS + STACK (RUTE ALTERNATIF & CEK KONEKTIVITAS)
    public List<Integer> getAlternativePathDFS(int start, int destination, boolean trainOnly) {
        return getAlternativePathDFS(start, destination, trainOnly, null);
    }

    public List<Integer> getAlternativePathDFS(int start, int destination, boolean trainOnly, AlgoTrace trace) {
        resetFlags();
        int[] parent = new int[nVerts];
        for (int i = 0; i < nVerts; i++) parent[i] = -1;

        Stack stack = new Stack();
        vertexList[start].wasVisited = true;
        stack.push(start);
        if (trace != null) trace.dfsMulai(start, parent);

        boolean found = false;
        while (!stack.isEmpty()) {
            int current = stack.peek();
            if (current == destination) {
                found = true;
                if (trace != null) trace.dfsTujuan(current, parent);
                break;
            }
            int neighbor = getAdjUnvisitedVertex(current, trainOnly);
            if (neighbor == -1) {
                stack.pop();
                if (trace != null) trace.dfsPop(current, parent);
            } else {
                vertexList[neighbor].wasVisited = true;
                parent[neighbor] = current;
                stack.push(neighbor);
                if (trace != null) trace.dfsPush(current, neighbor, parent);
            }
        }
        resetFlags();

        if (!found) {
            if (trace != null) trace.gagal();
            return new ArrayList<>();
        }
        return buildPath(parent, destination, trace);
    }

    // Merakit rute dari parent[] memakai Stack: simpul di-push dari tujuan mundur ke asal,
    // lalu di-pop sehingga urutannya menjadi asal -> tujuan.
    private List<Integer> buildPath(int[] parent, int destination, AlgoTrace trace) {
        List<Integer> path = new ArrayList<>();
        Stack pathStack = new Stack();
        if (trace != null) trace.rakitMulai();
        int curr = destination;
        while (curr != -1) {
            pathStack.push(curr);
            if (trace != null) trace.rakit(curr, parent);
            curr = parent[curr];
        }
        while (!pathStack.isEmpty()) {
            path.add(pathStack.pop());
        }
        if (trace != null) trace.hasil(path);
        return path;
    }

    private int getAdjUnvisitedVertex(int v, boolean trainOnly) {
        for (int j = 0; j < nVerts; j++) {
            if (canPass(v, j, trainOnly) && !vertexList[j].wasVisited)
                return j;
        }
        return -1;
    }

    private void resetFlags() {
        for (int j = 0; j < nVerts; j++) vertexList[j].wasVisited = false;
    }
}