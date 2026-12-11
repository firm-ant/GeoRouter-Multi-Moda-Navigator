# GeoRouter Multi-Moda Navigator

Aplikasi web pencari rute antarkota di Pulau Jawa untuk tugas mata kuliah Struktur Data.
Graph berisi 15 kota dan 24 ruas jalan. Setiap algoritma pencarian rute dipasangkan dengan
struktur data yang dibuat sendiri (bukan `java.util`), lalu hasilnya ditampilkan di peta.

## Ringkasan

| Fitur | Algoritma | Struktur data |
|---|---|---|
| Rute terpendek (km) | Dijkstra | `PriorityQueue` (min-heap berbasis array) |
| Rute alternatif (terpendek kedua) | Dijkstra diulang, satu ruas rute terpendek ditutup tiap kali | `PriorityQueue` |
| Rute dengan transit paling sedikit | BFS | `Queue` |
| Rute hasil penelusuran DFS (bukan yang terpendek) | DFS | `Stack` |
| Menyusun rute dari asal ke tujuan | Menelusuri `parent[]` mundur lalu dibalik | `Stack` |
| Menyimpan graph | Adjacency matrix 40 x 40 | `int[][]` dan `boolean[][]` |

Fitur lain: empat moda (motor, mobil, bus, kereta), tutup dan buka ruas jalan, memilih titik dengan
pin di peta, dan panel **langkah demi langkah** yang menampilkan isi heap, antrean, dan stack di
setiap langkah algoritma.

## Cara menjalankan

Butuh JDK 11 atau lebih baru (`java -version`). Semua perintah dijalankan dari folder utama proyek,
yaitu folder yang berisi `datastructure`, `model`, `main`, dan `web`.

**Menjalankan web**

```
javac -encoding UTF-8 -d out datastructure/*.java model/*.java main/*.java
java -cp out main.WebServer
```

Lalu buka http://localhost:8080 di browser. Server harus dijalankan dari folder utama karena
membaca `web/index.html` dengan alamat relatif.

Perhitungan rute tidak butuh internet. Internet hanya dipakai browser untuk ubin peta
OpenStreetMap dan untuk menggambar garis jalan atau rel yang mengikuti jalan sebenarnya (OSRM dan
BRouter). Kalau layanan itu tidak terjangkau, ruasnya digambar sebagai garis lurus; angka jarak dan
rute yang dipilih tidak berubah.

**Menjalankan tes otomatis** (tanpa JUnit, cukup JDK)

```
javac -encoding UTF-8 -d out datastructure/*.java model/*.java main/*.java
java -cp out main.GraphRouterTest
```

Hasil yang diharapkan: `Lolos: 29 dari 29 tes. SEMUA TES LOLOS.`

**Memperbarui jarak dari OSRM** (hanya kalau data jarak ingin diambil ulang)

Jalankan `WebServer`, buka terminal lain di folder utama, lalu:

```
javac -encoding UTF-8 FetchOsrmDistances.java
java FetchOsrmDistances
```

Program membaca kota dan ruas dari server, menanyakan jarak tiap ruas ke OSRM dan BRouter, lalu
menulis `hasil-osrm.txt` berisi tabel, baris `router.addEdge(...)` siap salin, dan data CSV.

## Struktur proyek

```
MapRouterWeb/
├── src/
│   ├── datastructure/               # Struktur data buatan sendiri
│   │   ├── PriorityQueue.java       # Min-heap berbasis array untuk Dijkstra
│   │   ├── Queue.java               # Circular queue (FIFO) untuk BFS
│   │   └── Stack.java               # Stack (LIFO) untuk DFS & rekonstruksi jalur
│   ├── main/
│   │   ├── AlatUji.java             # Pembantu pengujian otomatis
│   │   ├── AlgoTrace.java           # Perekam langkah algoritma untuk panel visualisasi
│   │   ├── GraphRouter.java         # Graph adjacency matrix dan semua algoritma
│   │   ├── GraphRouterTest.java     # 29 skenario tes otomatis
│   │   └── WebServer.java           # Server HTTP dan inisialisasi data kota Pulau Jawa
│   └── model/
│       ├── Edge.java                # Model sisi/ruas penghubung antarkota
│       └── Vertex.java              # Model simpul kota (label, lat, lng, wasVisited)
├── web/
│   └── index.html                   # Antarmuka peta interaktif (Leaflet)
└── README.md                        # Dokumentasi proyek
```

## Alur data

```
Browser (web/index.html, peta Leaflet)
   |  GET /api/navigate?asalNama=..&tujuanNama=..&mode=..
   v
WebServer  --->  GraphRouter (adjacency matrix + 4 algoritma)
                   |- Dijkstra + PriorityQueue   -> rute terpendek
                   |- Dijkstra diulang           -> rute alternatif
                   |- BFS + Queue                -> transit paling sedikit
                   '- DFS + Stack                -> rute hasil DFS
   |
   v  JSON: vertices, edges, routes { dijkstra, alt, bfs, dfs }
Browser menggambar rute di peta.
Garis jalan asli diambil browser dari OSRM/BRouter, hanya untuk tampilan.
```

## API

| Alamat | Fungsi |
|---|---|
| `GET /api/cities` | Daftar kota (id, nama, koordinat) |
| `GET /api/navigate?asalNama=&tujuanNama=&mode=` | Menghitung empat rute; `mode` = motor, mobil, bus, atau kereta. Boleh menyertakan `asalLat/asalLng` dan `tujuanLat/tujuanLng` untuk titik dari pin peta |
| `GET /api/toggle-block?from=&to=` | Menutup atau membuka satu ruas, lalu menghitung ulang rute |
| `GET /api/reset` | Mengembalikan graph ke data awal |
| `GET /api/trace?algo=dijkstra\|bfs\|dfs` | Langkah demi langkah algoritma untuk pencarian terakhir |

## Struktur data

**Graph: adjacency matrix.** `GraphRouter` menyimpan lima matriks 40 x 40:

- `adjMat[i][j]` berisi jarak km mobil dan bus antara kota i dan j, atau `INFINITY` (1.000.000) kalau tidak ada ruas;
- `adjMotor[i][j]` berisi jarak km motor;
- `adjTrain[i][j]` berisi jarak km kereta (panjang jalur rel);
- `hasTrainMat[i][j]` menandai ruas yang punya rel kereta;
- `blockedMat[i][j]` menandai ruas yang sedang ditutup.

Tiap moda memakai matriks bobotnya sendiri (`GraphRouter.MODA_MOBIL`, `MODA_MOTOR`, `MODA_KERETA`),
sedangkan penanda ruas ada, ruas berel, dan ruas ditutup dipakai bersama.

Graph tidak berarah, jadi tiap ruas diisi dua kali (`[i][j]` dan `[j][i]`). Moda kereta hanya boleh
melewati ruas dengan `hasTrainMat` bernilai benar. Matriks dipilih karena jumlah kota kecil dan
pemeriksaan ada tidaknya ruas hanya satu akses array.

**PriorityQueue (min-heap berbasis array).** Elemen berisi `{simpul, jarak}`. `insert` memakai
`trickleUp`, `removeMin` memakai `trickleDown`, keduanya O(log n). Dijkstra memakai *lazy deletion*:
kalau jarak sebuah simpul membaik, entri baru dimasukkan dan entri lama dibiarkan; saat entri lama
keluar dari heap, simpulnya sudah final dan entri itu dilewati.

**Queue (FIFO)** dipakai BFS agar kota dikunjungi berurutan dari yang paling dekat (menurut jumlah ruas).
**Stack (LIFO)** dipakai DFS untuk jalur yang sedang ditelusuri (mundur saat buntu), dan untuk
menyusun hasil rute: simpul di-`push` dari tujuan mundur ke asal, lalu di-`pop` sehingga urutannya
menjadi asal ke tujuan.

**Cara kerja `Queue` dan `Stack`.** `Queue` adalah array melingkar: `insert` menaikkan `rear`, `remove`
menaikkan `front`, dan keduanya kembali ke indeks 0 setelah ujung array, tanpa memindahkan isi.
`Stack` adalah array dengan penunjuk `top`. Keduanya berkapasitas tetap 50 elemen, cukup untuk
batas 40 kota (`MAX_VERTS`): antrean BFS dan stack DFS tidak pernah berisi lebih banyak kota
daripada jumlah kota di graph, karena tiap kota dimasukkan paling banyak satu kali.

## Algoritma dan kompleksitas

V = jumlah kota (paling banyak 40), E = jumlah ruas.

| Algoritma | Waktu | Memori tambahan | Menjamin |
|---|---|---|---|
| Dijkstra + min-heap | O(V^2 + E log V) | O(V + E) | Jarak total terkecil |
| Rute alternatif | O(V x (V^2 + E log V)) | O(V + E) | Rute terpendek kedua |
| BFS + Queue | O(V^2) | O(V) | Jumlah ruas paling sedikit (bukan paling dekat) |
| DFS + Stack | O(V^2) | O(V) | Menemukan rute kalau ada (belum tentu terpendek) |
| Menyusun rute (`buildPath`) | O(V) | O(V) | - |
| Graph (lima matriks) | - | O(V^2) | - |

Alasan singkat:

- **Dijkstra.** Tiap kota diproses satu kali dan satu baris matriks (V sel) diperiksa, jadi O(V^2).
  Tiap perbaikan jarak memasukkan satu entri ke heap dengan biaya O(log V), dengan paling banyak
  2E perbaikan, jadi O(E log V). Karena graph disimpan sebagai matriks, bagian V^2 selalu ada.
- **Rute alternatif.** Rute terpendek kedua pasti tidak memakai salah satu ruas rute terpendek.
  Jadi tiap ruas rute terpendek (paling banyak V - 1) ditutup sementara, Dijkstra dijalankan ulang,
  dan hasil yang paling pendek diambil. Status ruas dikembalikan seperti semula setelahnya.
- **BFS dan DFS.** Fungsi pencari tetangga memindai satu baris matriks dari kolom 0, biayanya O(V).
  Fungsi itu dipanggil paling banyak 2V kali (V kali menemukan kota baru dan V kali gagal), jadi O(V^2).
- **Queue dan Stack:** `insert`, `remove`, `push`, `pop`, `peek` masing-masing O(1), karena hanya
  menggeser satu penunjuk (`front`, `rear`, atau `top`) dan tidak ada perulangan.

## Jarak antarkota

Setiap ruas punya **tiga bobot**, dibulatkan ke km, diambil dengan `FetchOsrmDistances.java` lalu
ditulis tetap di `WebServer.initRealJavaCities` lewat `addEdge(start, end, kmMobil, kmMotor, kmKereta)`.
Jadi aplikasi tidak bergantung pada internet saat menghitung rute.

- **Mobil dan bus:** jarak jalan raya mobil dari OSRM (keduanya memakai bobot yang sama).
- **Motor:** jarak BRouter profil moped.
- **Kereta:** panjang jalur rel dari BRouter profil rail. Moda kereta hanya boleh melewati ruas berel
  (19 dari 24 ruas); angka 0 pada `kmKereta` berarti ruas itu tidak punya rel.

Saat moda diganti di web, rute dihitung ulang dengan bobot moda itu, sehingga label jarak ruas, total
jarak, rincian per segmen, dan panel langkah algoritma ikut berubah. Metode `addEdge(start, end,
weight, hasTrain)` yang lama tetap ada dan memberi bobot yang sama ke semua moda (dipakai tes dan
titik dari pin peta).

Tabel pengukuran lengkap:

| Ruas | Nilai awal | Mobil | Motor | Rel |
|---|---:|---:|---:|---:|
| Jakarta - Bogor | 55 | 51 | 48 | 46 |
| Jakarta - Bandung | 150 | 163 | 153 | 167 |
| Jakarta - Cirebon | 220 | 213 | 242 | 214 |
| Bogor - Bandung | 120 | 123 | 119 | 211 |
| Bandung - Cirebon | 130 | 128 | 135 | 228 |
| Bandung - Purwokerto | 240 | 271 | 236 | 271 |
| Cirebon - Purwokerto | 145 | 149 | 141 | 129 |
| Cirebon - Semarang | 210 | 228 | 231 | 224 |
| Purwokerto - Yogyakarta | 165 | 176 | 159 | 167 |
| Semarang - Yogyakarta | 120 | 124 | 119 | - |
| Semarang - Solo | 105 | 104 | 108 | 117 |
| Semarang - Surabaya | 315 | 313 | 298 | 285 |
| Yogyakarta - Solo | 65 | 67 | 64 | 59 |
| Yogyakarta - Trenggalek | 145 | 224 | 183 | - |
| Solo - Madiun | 115 | 116 | 95 | 103 |
| Madiun - Kediri | 75 | 94 | 85 | 101 |
| Madiun - Trenggalek | 65 | 83 | 71 | - |
| Madiun - Surabaya | 165 | 165 | 167 | 154 |
| Kediri - Trenggalek | 55 | 64 | 60 | - |
| Kediri - Malang | 105 | 106 | 101 | 137 |
| Surabaya - Malang | 95 | 88 | 87 | 93 |
| Surabaya - Probolinggo | 100 | 99 | 99 | 101 |
| Malang - Probolinggo | 95 | 87 | 88 | - |
| Probolinggo - Banyuwangi | 195 | 202 | 186 | 196 |

Tanda `-` berarti ruas itu tidak punya rel. Nilai awal Yogyakarta - Trenggalek (145 km) lebih
pendek daripada jarak garis lurus kedua kota (sekitar 151 km), sehingga diganti dengan nilai OSRM.

## Visualisasi langkah algoritma

Setiap kartu hasil (Dijkstra, BFS, DFS) punya tombol untuk membuka panel langkah. Panel menampilkan
isi struktur data di tiap langkah, pohon dan array heap untuk Dijkstra, antrean untuk BFS, stack
untuk DFS, beserta tabel jarak dan induk tiap kota. Langkah bisa dimundurkan, dimajukan, diputar
otomatis dengan tiga kecepatan, atau dikendalikan dengan tombol panah dan spasi.

Data langkah dibuat `AlgoTrace` ketika algoritma yang sama dijalankan dengan perekam aktif; hasil
rutenya tidak berubah. Isi heap dibaca langsung dari `PriorityQueue.snapshot()`, sedangkan isi
antrean dan stack dicatat oleh `AlgoTrace` dari operasi `insert/remove` dan `push/pop` yang sama.

## Pengujian

`GraphRouterTest` berisi 29 tes yang dijalankan dengan program Java biasa:

- 8 tes Dijkstra (jalur terpendek, entri lama di heap, graph terputus, ruas ditutup lalu dibuka,
  moda kereta, asal sama dengan tujuan);
- 5 tes BFS, 4 tes DFS, 3 tes rute alternatif (termasuk status ruas dikembalikan);
- 5 tes acak pada 200 sampai 400 graph acak (2 sampai 8 kota, dua moda, semua pasangan kota),
  dibandingkan dengan cara lain yang berbeda:
  - Dijkstra dengan Floyd-Warshall,
  - BFS dengan jumlah ruas terkecil dari Floyd-Warshall,
  - rute alternatif dengan penelusuran semua rute sederhana,
  - DFS harus menemukan rute setiap kali rute ada,
  - tidak ada algoritma yang boleh melewati ruas tertutup;
- 4 tes bobot per moda: bobot `addEdge` lama dan baru, Dijkstra dan rute alternatif yang memilih
  rute berbeda untuk mobil, motor, dan kereta pada graph kecil, serta 400 graph acak dengan tiga
  bobot berbeda per ruas yang dibandingkan dengan Floyd-Warshall untuk tiap moda.

Tes memakai graph buatan sendiri, bukan data kota asli, jadi salah ketik pada jarak kota tidak
tertangkap oleh tes; itu diperiksa dengan mencoba rute nyata di web.

## Keterbatasan

- Bobot mobil dan bus sama. Bus dianggap menempuh jalan raya yang sama dengan mobil, tanpa data
  trayek atau terminal.
- BFS dan DFS tidak memakai bobot, jadi pilihan rutenya sama untuk semua moda; yang berbeda hanya
  angka total jarak yang dihitung dari bobot moda itu.
- DFS tidak mencari rute terpendek; ia dipakai untuk memeriksa keterhubungan dan memberi rute pembanding.
- Kapasitas graph 40 titik (`MAX_VERTS`). Titik dari pin peta disambungkan ke 3 kota terdekat dengan
  jarak garis lurus dikali 1,15, sebagai perkiraan.
- `Queue` dan `Stack` berkapasitas tetap dan tidak memeriksa penuh. Kapasitas (50) sudah lebih besar
  daripada `MAX_VERTS` (40); kalau `MAX_VERTS` dinaikkan, `SIZE` di kedua kelas harus ikut dinaikkan.
- Server menyimpan satu pencarian terakhir secara global, jadi dirancang untuk satu pengguna.
