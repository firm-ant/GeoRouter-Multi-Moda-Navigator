package main;

import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;
import model.Vertex;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class WebServer {
    private static GraphRouter router;
    private static int lastStartIdx = -1;
    private static int lastEndIdx = -1;
    private static String lastMode = "mobil";

    public static void main(String[] args) throws IOException {
        initRealJavaCities();

        int port = 8080;
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);

        server.createContext("/", WebServer::handleIndex);
        server.createContext("/api/cities", WebServer::handleCityList);
        server.createContext("/api/navigate", WebServer::handleNavigate);
        server.createContext("/api/toggle-block", WebServer::handleToggleBlock);
        server.createContext("/api/reset", WebServer::handleReset);
        server.createContext("/api/trace", WebServer::handleTrace);

        server.setExecutor(null);
        server.start();

        System.out.println("====================================================");
        System.out.println("  GEOROUTER MULTI-MODA SERVER AKTIF!");
        System.out.println("  Buka Browser: http://localhost:" + port);
        System.out.println("====================================================");
    }

    private static void initRealJavaCities() {
        router = new GraphRouter();

        // Daftar Kota Nyata di Pulau Jawa (Indeks 0 - 14)
        router.addVertex("Jakarta",     -6.2088, 106.8456); // 0
        router.addVertex("Bogor",       -6.5971, 106.8060); // 1
        router.addVertex("Bandung",     -6.9175, 107.6191); // 2
        router.addVertex("Cirebon",     -6.7320, 108.5523); // 3
        router.addVertex("Purwokerto",  -7.4243, 109.2396); // 4
        router.addVertex("Semarang",    -6.9667, 110.4167); // 5
        router.addVertex("Yogyakarta",  -7.7956, 110.3695); // 6
        router.addVertex("Solo",        -7.5755, 110.8243); // 7
        router.addVertex("Madiun",      -7.6298, 111.5239); // 8
        router.addVertex("Kediri",      -7.8480, 112.0178); // 9
        router.addVertex("Trenggalek",  -8.0500, 111.7167); // 10
        router.addVertex("Surabaya",    -7.2575, 112.7521); // 11
        router.addVertex("Malang",      -7.9666, 112.6326); // 12
        router.addVertex("Probolinggo", -7.7543, 113.2159); // 13
        router.addVertex("Banyuwangi",  -8.2192, 114.3691); // 14

        // Jaringan Jalan & Rel Kereta (start, end, km mobil/bus, km motor, km kereta; 0 = tanpa rel)
        // Jarak dari OSRM (mobil/bus), BRouter moped (motor), dan BRouter rail (kereta)
        router.addEdge(0, 1, 51, 48, 46);    // Jakarta - Bogor
        router.addEdge(0, 2, 163, 153, 167);   // Jakarta - Bandung
        router.addEdge(0, 3, 213, 242, 214);   // Jakarta - Cirebon
        router.addEdge(1, 2, 123, 119, 211);   // Bogor - Bandung
        router.addEdge(2, 3, 128, 135, 228);   // Bandung - Cirebon
        router.addEdge(2, 4, 271, 236, 271);   // Bandung - Purwokerto (Jalur KA Selatan)
        router.addEdge(3, 4, 149, 141, 129);   // Cirebon - Purwokerto
        router.addEdge(3, 5, 228, 231, 224);   // Cirebon - Semarang (Jalur Pantura)
        router.addEdge(4, 6, 176, 159, 167);   // Purwokerto - Yogyakarta
        router.addEdge(5, 6, 124, 119, 0);  // Semarang - Yogyakarta (Jalan Raya non-KA langsung)
        router.addEdge(5, 7, 104, 108, 117);   // Semarang - Solo
        router.addEdge(5, 11, 313, 298, 285);  // Semarang - Surabaya (Jalur Utara)
        router.addEdge(6, 7, 67, 64, 59);    // Yogyakarta - Solo
        router.addEdge(6, 10, 224, 183, 0); // Yogyakarta - Trenggalek (Jalur Lintas Selatan via Pacitan/Wonogiri)
        router.addEdge(7, 8, 116, 95, 103);   // Solo - Madiun
        router.addEdge(8, 9, 94, 85, 101);    // Madiun - Kediri
        router.addEdge(8, 10, 83, 71, 0);  // Madiun - Trenggalek (via Ponorogo - non rel KA)
        router.addEdge(8, 11, 165, 167, 154);  // Madiun - Surabaya
        router.addEdge(9, 10, 64, 60, 0);  // Kediri - Trenggalek (via Tulungagung - non rel KA)
        router.addEdge(9, 12, 106, 101, 137);  // Kediri - Malang
        router.addEdge(11, 12, 88, 87, 93);  // Surabaya - Malang
        router.addEdge(11, 13, 99, 99, 101); // Surabaya - Probolinggo
        router.addEdge(12, 13, 87, 88, 0); // Malang - Probolinggo
        router.addEdge(13, 14, 202, 186, 196); // Probolinggo - Banyuwangi
    }

    // Mobil dan bus memakai bobot jalan raya yang sama
    private static int modaDariNama(String mode) {
        if ("motor".equalsIgnoreCase(mode)) return GraphRouter.MODA_MOTOR;
        if ("kereta".equalsIgnoreCase(mode)) return GraphRouter.MODA_KERETA;
        return GraphRouter.MODA_MOBIL;
    }

    private static void handleIndex(HttpExchange exchange) throws IOException {
        File htmlFile = new File("web/index.html");
        if (!htmlFile.exists()) {
            sendResponse(exchange, 404, "text/plain", "File web/index.html tidak ditemukan.");
            return;
        }
        byte[] bytes = Files.readAllBytes(htmlFile.toPath());
        exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
        exchange.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static void handleCityList(HttpExchange exchange) throws IOException {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < router.getNVerts(); i++) {
            Vertex v = router.getVertex(i);
            sb.append(String.format("{\"id\":%d,\"label\":\"%s\",\"lat\":%s,\"lng\":%s}", i, v.label, v.lat, v.lng));
            if (i < router.getNVerts() - 1) sb.append(",");
        }
        sb.append("]");
        sendResponse(exchange, 200, "application/json; charset=UTF-8", sb.toString());
    }

    private static void handleNavigate(HttpExchange exchange) throws IOException {
        Map<String, String> params = parseQuery(exchange.getRequestURI().getRawQuery());

        String asalNama = params.getOrDefault("asalNama", "").trim();
        String tujuanNama = params.getOrDefault("tujuanNama", "").trim();
        lastMode = params.getOrDefault("mode", "mobil").toLowerCase();

        lastStartIdx = resolveOrCreateVertex(asalNama, params.get("asalLat"), params.get("asalLng"));
        lastEndIdx = resolveOrCreateVertex(tujuanNama, params.get("tujuanLat"), params.get("tujuanLng"));

        if (lastStartIdx == -1 || lastEndIdx == -1) {
            sendResponse(exchange, 400, "application/json; charset=UTF-8",
                    "{\"error\":\"Lokasi tidak ditemukan. Pilih saran kota atau klik titiknya di peta.\"}");
            return;
        }

        sendRouteStateJson(exchange);
    }

    private static void handleToggleBlock(HttpExchange exchange) throws IOException {
        Map<String, String> params = parseQuery(exchange.getRequestURI().getRawQuery());
        int from = Integer.parseInt(params.getOrDefault("from", "-1"));
        int to = Integer.parseInt(params.getOrDefault("to", "-1"));
        if (from != -1 && to != -1) {
            router.toggleBlockEdge(from, to);
        }
        sendRouteStateJson(exchange);
    }

    private static void handleReset(HttpExchange exchange) throws IOException {
        initRealJavaCities();
        lastStartIdx = -1;
        lastEndIdx = -1;
        sendResponse(exchange, 200, "application/json", "{\"reset\":true}");
    }

    // Langkah demi langkah satu algoritma untuk rute yang terakhir dicari (isi heap, antrean, atau stack)
    private static void handleTrace(HttpExchange exchange) throws IOException {
        Map<String, String> params = parseQuery(exchange.getRequestURI().getRawQuery());
        String algo = params.getOrDefault("algo", "").toLowerCase();

        if (lastStartIdx == -1 || lastEndIdx == -1) {
            sendResponse(exchange, 400, "application/json; charset=UTF-8",
                    "{\"error\":\"Cari rute dulu sebelum melihat langkah algoritma.\"}");
            return;
        }

        boolean trainOnly = "kereta".equalsIgnoreCase(lastMode);
        int moda = modaDariNama(lastMode);
        AlgoTrace trace = new AlgoTrace(router.INFINITY);
        if ("dijkstra".equals(algo)) {
            router.getShortestPathIndicesModa(lastStartIdx, lastEndIdx, moda, new int[1], trace);
        } else if ("bfs".equals(algo)) {
            router.getFewestStopsPathBFS(lastStartIdx, lastEndIdx, trainOnly, trace);
        } else if ("dfs".equals(algo)) {
            router.getAlternativePathDFS(lastStartIdx, lastEndIdx, trainOnly, trace);
        } else {
            sendResponse(exchange, 400, "application/json; charset=UTF-8",
                    "{\"error\":\"Algoritma tidak dikenal.\"}");
            return;
        }

        sendResponse(exchange, 200, "application/json; charset=UTF-8", trace.toJson(algo, lastStartIdx, lastEndIdx));
    }

    private static void sendRouteStateJson(HttpExchange exchange) throws IOException {
        boolean trainOnly = "kereta".equalsIgnoreCase(lastMode);
        int moda = modaDariNama(lastMode);

        int[] dijkstraDist = new int[1];
        List<Integer> dijkstraPath = router.getShortestPathIndicesModa(lastStartIdx, lastEndIdx, moda, dijkstraDist, null);
        int[] altDist = new int[1];
        List<Integer> altPath = router.getAlternativeShortestPathModa(lastStartIdx, lastEndIdx, moda, dijkstraPath, altDist);
        List<Integer> bfsPath = router.getFewestStopsPathBFS(lastStartIdx, lastEndIdx, trainOnly);
        List<Integer> dfsPath = router.getAlternativePathDFS(lastStartIdx, lastEndIdx, trainOnly);

        int n = router.getNVerts();
        StringBuilder json = new StringBuilder();
        json.append("{\"mode\":\"").append(lastMode).append("\",");
        json.append("\"vertices\":[");
        for (int i = 0; i < n; i++) {
            Vertex v = router.getVertex(i);
            json.append(String.format("{\"id\":%d,\"label\":\"%s\",\"lat\":%s,\"lng\":%s}", i, v.label, v.lat, v.lng));
            if (i < n - 1) json.append(",");
        }
        json.append("],\"edges\":[");

        boolean firstEdge = true;
        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n; j++) {
                int w = router.getWeight(i, j, moda);
                if (w != router.INFINITY) {
                    if (!firstEdge) json.append(",");
                    json.append(String.format("{\"from\":%d,\"to\":%d,\"fromLabel\":\"%s\",\"toLabel\":\"%s\",\"weight\":%d,\"hasTrain\":%b,\"blocked\":%b}",
                            i, j, router.getVertex(i).label, router.getVertex(j).label, w, router.isTrainRoute(i, j), router.isBlocked(i, j)));
                    firstEdge = false;
                }
            }
        }
        json.append("],\"routes\":{");
        json.append("\"dijkstra\":").append(buildRouteJson(dijkstraPath, dijkstraDist[0], moda)).append(",");
        json.append("\"alt\":").append(buildRouteJson(altPath, altDist[0], moda)).append(",");
        json.append("\"bfs\":").append(buildRouteJson(bfsPath, calculateDistance(bfsPath, moda), moda)).append(",");
        json.append("\"dfs\":").append(buildRouteJson(dfsPath, calculateDistance(dfsPath, moda), moda));
        json.append("}}");

        sendResponse(exchange, 200, "application/json; charset=UTF-8", json.toString());
    }

    private static String buildRouteJson(List<Integer> path, int dist, int moda) {
        boolean found = !path.isEmpty() && dist != -1;
        StringBuilder sb = new StringBuilder();
        sb.append("{\"found\":").append(found)
          .append(",\"distance\":").append(found ? dist : 0)
          .append(",\"transits\":").append(found ? Math.max(0, path.size() - 2) : 0)
          .append(",\"path\":[");
        for (int i = 0; i < path.size(); i++) {
            sb.append(path.get(i));
            if (i < path.size() - 1) sb.append(",");
        }
        sb.append("],\"labels\":[");
        for (int i = 0; i < path.size(); i++) {
            sb.append("\"").append(router.getVertex(path.get(i)).label).append("\"");
            if (i < path.size() - 1) sb.append(",");
        }
        // Rincian segmen jarak antar kota yang dilewati
        sb.append("],\"segments\":[");
        if (found) {
            for (int i = 0; i < path.size() - 1; i++) {
                int u = path.get(i);
                int v = path.get(i + 1);
                int w = router.getWeight(u, v, moda);
                sb.append(String.format("{\"from\":\"%s\",\"to\":\"%s\",\"km\":%d}",
                        router.getVertex(u).label, router.getVertex(v).label, w));
                if (i < path.size() - 2) sb.append(",");
            }
        }
        sb.append("]}");
        return sb.toString();
    }

    private static int resolveOrCreateVertex(String name, String latStr, String lngStr) {
        if (name == null || name.isEmpty()) return -1;

        // Ada koordinat (dari pin peta atau pencarian nama): daftarkan atau perbarui titiknya
        if (latStr != null && !latStr.isEmpty() && lngStr != null && !lngStr.isEmpty()) {
            try {
                double lat = Double.parseDouble(latStr);
                double lng = Double.parseDouble(lngStr);
                return router.addCustomLocationAndConnect(name, lat, lng);
            } catch (NumberFormatException ignored) {}
        }
        return router.findVertexIndex(name);
    }

    private static int calculateDistance(List<Integer> path, int moda) {
        int total = 0;
        for (int i = 0; i < path.size() - 1; i++) {
            total += router.getWeight(path.get(i), path.get(i + 1), moda);
        }
        return total;
    }

    private static Map<String, String> parseQuery(String query) {
        Map<String, String> map = new HashMap<>();
        if (query == null) return map;
        for (String pair : query.split("&")) {
            String[] kv = pair.split("=");
            if (kv.length == 2) {
                map.put(kv[0], URLDecoder.decode(kv[1], StandardCharsets.UTF_8));
            }
        }
        return map;
    }

    private static void sendResponse(HttpExchange exchange, int status, String contentType, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }
}