# Ghost Detector AR — Dokumentasi Teknis Lengkap

---

## 1. DESKRIPSI PROYEK

**Ghost Detector** adalah aplikasi game mobile berbasis **Augmented Reality (AR)** yang dikembangkan secara native untuk platform Android. Genre game ini adalah **AR Collection RPG** — sebuah perpaduan antara:

- **Perburuan berbasis lokasi fisik** (seperti Pokémon GO) menggunakan kamera AR sungguhan
- **Elemen Horror Jumpscare** saat hantu ditemukan
- **Mekanik penangkapan** layaknya lempar Poké Ball di Pokémon GO
- **Sistem pertarungan RPG bergilir** (*turn-based battle*) dengan 10 level

Tema konten yang diusung adalah **hantu-hantu mistis lokal Indonesia** (Pocong, Kuntilanak, Genderuwo, Sundel Bolong, Hantu Rimba, dll) ditambah 5 entitas tambahan dengan format video animasi.

---

## 2. TEKNOLOGI & BAHASA PEMROGRAMAN

### Bahasa Pemrograman
| Komponen | Teknologi |
|---|---|
| Bahasa Utama | **Kotlin 100%** |
| Target Platform | **Android Native** |
| Minimum Android | **Android 9 (API 28 / Pie)** |
| Target Android | **Android 16 (API 36)** |
| Java Version | **Java 17 (JVM Toolchain 17)** |
| Build System | **Gradle KTS (Kotlin DSL)** |

### Framework & Library
| Library | Versi | Fungsi |
|---|---|---|
| **Jetpack Compose** | BOM terbaru | Framework UI deklaratif modern — menggantikan XML Layout sepenuhnya |
| **Compose Material3** | BOM | Komponen UI (Button, Card, dll) bertema Material Design 3 |
| **ARCore (via SceneView)** | `arsceneview` | Engine Augmented Reality utama dari Google |
| **SceneView (ARScene)** | `arsceneview` | Wrapper Compose untuk sesi AR + rendering Filament 3D |
| **Coil Compose** | `2.6.0` | Library *asynchronous image loading* terintegrasi Compose |
| **Coil GIF** | `2.6.0` | Decoder GIF beranimasi untuk menampilkan hantu bergerak |
| **Coil Video** | `2.6.0` | Decoder MP4 (video frame extraction) |
| **Kotlin Coroutines** | Bundled | Manajemen tugas asinkron (animasi, delay, battle logic) |
| **Kotlin Serialization** | Plugin | Serialisasi data (JSON) |
| **SoundPool (Android SDK)** | Built-in | Engine audio untuk efek suara jumpscare dan ambient |

---

## 3. ARSITEKTUR PROYEK

### Struktur Paket (Package Structure)
```
com.example.ghostdetector/
├── MainActivity.kt                  # Entry point & inisialisasi global Coil
├── model/                           # Data classes & business entities
│   ├── Ghost.kt                     # Definisi GhostRarity, GhostType, Ghost, CapturedGhost
│   └── BattleLevel.kt               # Definisi BattleLevel dan semua konfigurasi 10 level
├── domain/                          # Business logic layer (tanpa UI)
│   ├── GhostManager.kt              # Spawn AR, proximity detection, capture logic, radar
│   ├── BattleManager.kt             # Sistem pertarungan turn-based RPG
│   ├── CollectionManager.kt         # Singleton koleksi hantu yang ditangkap (in-memory)
│   └── GhostAudioManager.kt         # Manajemen efek suara (SoundPool wrapper)
├── ui/                              # Semua layer tampilan (Jetpack Compose)
│   ├── GhostDetectorApp.kt          # Root composable & state machine navigasi
│   ├── ar/
│   │   └── ARSceneLayer.kt          # Wrapper Compose untuk ARScene (ARCore)
│   ├── overlay/
│   │   ├── RadarOverlay.kt          # Radar pemindai sci-fi (Canvas custom drawing)
│   │   ├── StatusOverlay.kt         # HUD atas (tombol Ghost Fight, Koleksi, status)
│   │   └── JumpscareOverlay.kt      # Overlay animasi jumpscare saat hantu terdeteksi
│   ├── capture/
│   │   └── CaptureScreen.kt         # Layar penangkapan Ghost Ball
│   ├── battle/
│   │   ├── GhostFightScreen.kt      # Layar pemilihan level pertarungan
│   │   ├── TeamSelectionScreen.kt   # Layar pemilihan tim hantu pemain
│   │   └── BattleScreen.kt          # Layar pertarungan utama (animasi penuh)
│   └── collection/
│       └── CollectionScreen.kt      # Layar galeri koleksi hantu
└── theme/                           # Tema Material3 (warna, tipografi)
```

### Pola Arsitektur
Proyek ini menggunakan pola **Layered Architecture** sederhana dengan pemisahan tanggung jawab yang jelas:
- **Model Layer**: Pure data (tidak bergantung pada Android framework)
- **Domain Layer**: Business logic murni, tidak tahu UI sama sekali
- **UI Layer**: Composable functions yang reaktif terhadap state

---

## 4. DATA MODEL DETAIL

### `GhostRarity` (enum class)
Mendefinisikan 3 tingkat kelangkaan dengan statistik berbeda:
```kotlin
COMMON    → catchRate: 70%, HP: 80,  ATK: 15, DEF: 10  (warna: Hijau)
RARE      → catchRate: 38%, HP: 130, ATK: 28, DEF: 20  (warna: Biru)
LEGENDARY → catchRate: 12%, HP: 220, ATK: 50, DEF: 35  (warna: Merah)
```

### `GhostType` (enum class) — 10 Entitas
| Nama | Resource | Format | Kelangkaan |
|---|---|---|---|
| Pocong | `ghost_pocong` | GIF/Image | Common |
| Kuntilanak | `ghost_kuntilanak` | GIF/Image | Common |
| Alien Lingkar Barat | `alien_lingkar_barat` | **Animasi GIF** | Common |
| Vampire Nusa Indah | `vampire_nusa_indah` | **Animasi GIF** | Common |
| Genderuwo | `ghost_genderuwo` | GIF/Image | Rare |
| Sundel Bolong | `ghost_sundel_bolong` | GIF/Image | Rare |
| Bloodline Lempuing | `bloodline_lempuing` | **Animasi GIF** | Rare |
| Genderuwo Lingkar Barat | `genderuwo_lingkar_barat` | **Animasi GIF** | Rare |
| Hantu Rimba | `ghost_hantu_rimba` | GIF/Image | **Legendary** |
| Hantu Rimba (Awakened) | `hantu_rimba_v2` | **Animasi GIF** | **Legendary** |

### `Ghost` (data class) — Instance AR
```kotlin
data class Ghost(
    val id: Int,                      // ID unik per sesi AR
    val anchor: Anchor,               // Titik jangkar 3D ARCore di dunia nyata
    val worldPosition: FloatArray,    // Koordinat XYZ absolut di ruang nyata
    val ghostType: GhostType,         // Jenis hantu (enum)
    var isFound: Boolean = false,     // Sudah ditemukan atau belum
    var isCaptured: Boolean = false   // Sudah ditangkap atau belum
)
```

---

## 5. IMPLEMENTASI AUGMENTED REALITY (DETAIL TEKNIS)

### Library: Google ARCore via ARSceneView
File: `ui/ar/ARSceneLayer.kt`

ARCore diintegrasikan melalui library wrapper **SceneView** (`io.github.sceneview:arsceneview`) yang mengekspose sebuah composable `ARScene` langsung di dalam Jetpack Compose. Konfigurasi sesi AR yang digunakan:

```kotlin
config.planeFindingMode = Config.PlaneFindingMode.DISABLED  // Dinonaktifkan untuk performa
config.lightEstimationMode = Config.LightEstimationMode.DISABLED
config.depthMode = Config.DepthMode.DISABLED
config.updateMode = Config.UpdateMode.LATEST_CAMERA_IMAGE   // Selalu update tiap frame
```

### Cara AR Bekerja — Alur Lengkap

**Langkah 1: Sesi AR Aktif**
Saat aplikasi dibuka, `ARScene` composable menginisialisasi sesi ARCore. ARCore mengakses kamera belakang dan mulai memproses dunia fisik secara real-time frame per frame.

**Langkah 2: Spawn Hantu di Koordinat 3D (GhostManager.spawnGhosts)**
Pada frame pertama saat `TrackingState == TRACKING`, sistem memanggil `ghostManager.spawnGhosts()`. Hantu di-spawn menggunakan perhitungan polar-ke-Kartesian:

```kotlin
val angle = Random.nextFloat() * 2π           // Arah acak (0 hingga 360°)
val distance = 2.5f + Random.nextFloat() * 2.5f  // Jarak 2.5m - 5m dari pemain
val heightOffset = -0.3f + Random.nextFloat() * 0.6f  // Tinggi ±0.3m

val x = cameraPos[0] + distance * cos(angle)
val z = cameraPos[2] + distance * sin(angle)

val anchor = session.createAnchor(Pose(floatArrayOf(x, y, z), quaternion))
```

Setiap hantu mendapat `Anchor` ARCore — sebuah titik permanen di ruang fisik yang akan terus ditracking oleh sistem ARCore selama sesi berlangsung.

**Langkah 3: Deteksi Pandangan (checkLookingAtGhost)**
Setiap frame (dengan cooldown 3 detik), sistem memeriksa apakah kamera **sedang memandang langsung** ke arah salah satu hantu. Algoritma yang digunakan adalah **Dot Product pada vektor arah**:

```kotlin
// Ambil vektor forward kamera (arah pandang)
val cameraForward = rotateVector(cameraPose, floatArrayOf(0f, 0f, -1f))

// Hitung vektor ke arah hantu
val toGhost = normalize(ghostPos - cameraPos)

// Hitung sudut pandang menggunakan dot product
val dot = cameraForward · toGhost

// Jika dot > 0.951 → sudut < 18° → kamera memandang hantu!
if (dot > 0.951f && dist < 6f) → trigger Jumpscare
```

**Langkah 4: Rotasi Quaternion untuk Koordinat Kamera**
Vektor lokal kamera (arah pandang) dikonversi ke ruang dunia menggunakan **quaternion rotation** dari pose ARCore:
```kotlin
// Rumus rotasi vektor dengan quaternion
tx = 2 * (qy*vz - qz*vy)
ty = 2 * (qz*vx - qx*vz)
tz = 2 * (qx*vy - qy*vx)
result = v + qw*t + cross(q.xyz, t)
```

### Radar AR (RadarOverlay.kt)
Radar di pojok kiri bawah adalah representasi 2D top-down dari posisi hantu di sekitar pemain. Posisi hantu dikonversi dari koordinat dunia 3D ke koordinat radar 2D relatif terhadap orientasi kamera:

```kotlin
// Rotasi berdasarkan yaw (putaran horizontal) kamera
val cameraYaw = atan2(cameraForward.x, -cameraForward.z)

// Rotasi posisi hantu ke ruang kamera
val rotX = dx * cos(-cameraYaw) - dz * sin(-cameraYaw)
val rotZ = dx * sin(-cameraYaw) + dz * cos(-cameraYaw)

// Skala ke ukuran radar (1:5 = 1 pixel per 5 meter)
val radarX = rotX * (1f/5f)
```
Hasilnya: **Radar selalu sinkron dengan arah kamera** — saat Anda memutar HP, titik-titik radar ikut berotasi.

---

## 6. SISTEM PENANGKAPAN GHOST BALL (DETAIL)

File: `ui/capture/CaptureScreen.kt`

Saat hantu terdeteksi, layar penangkapan muncul dengan fase-fase animasi berikut:

| Fase (`CapturePhase`) | Deskripsi |
|---|---|
| `ENCOUNTER` | Hantu tampil mengambang, menunggu lemparan |
| `THROWING` | Animasi Ghost Ball terbang ke atas (-900px dalam 550ms) |
| `CATCHING` | Ghost Ball menyentuh hantu → efek getaran (shake) 4x |
| `SUCCESS` | Hantu mengecil dan menghilang → masuk koleksi |
| `ESCAPED` | Ball mental kembali → tampil "GAGAL MENANGKAP" |

**Mekanik Probabilitas Tangkap:**
```kotlin
// Dari GhostRarity
COMMON    → catchRate = 0.70f  (70% berhasil tiap lemparan)
RARE      → catchRate = 0.38f  (38%)
LEGENDARY → catchRate = 0.12f  (12%)

// Cara hitung:
val caught = Random.nextFloat() < ghost.rarity.catchRate
```

Batasan: **5 kali lemparan** — jika gagal semua, layar kembali ke kamera AR.

---

## 7. SISTEM PERTARUNGAN RPG (DETAIL)

File: `domain/BattleManager.kt`

### Sistem Turn-Based
Pertarungan menggunakan sistem giliran PLAYER → ENEMY → PLAYER secara bergantian:
1. Pemain memilih aksi (Attack Normal / Serangan Kuat / Ganti Hantu)
2. Setelah aksi pemain selesai, musuh langsung balas menyerang secara otomatis
3. Berlanjut hingga salah satu tim HP-nya habis

### Formula Kalkulasi Damage
```kotlin
fun calcDamage(attack: Int, defense: Int, multiplier: Float): Int {
    val base = max(1, attack - (defense / 2))     // Damage dasar - setengah pertahanan
    val variance = (base * 0.15f).toInt()          // Variasi ±15%
    val rawDamage = base + Random.nextInt(-variance, variance + 1)
    return max(1, (rawDamage * multiplier).toInt()) // Min damage = 1
}
```
- **Serangan Normal**: multiplier = 1.0x
- **Serangan Kuat**: multiplier = 1.5x (damage 50% lebih besar)

### 10 Level Battle dengan Statistik Musuh
| Level | Nama Arena | Musuh | Total HP Musuh | Background |
|---|---|---|---|---|
| 1 | Hutan Terbengkalai | 2x Pocong | 120 | Hutan gelap |
| 2 | Desa Malam | Kuntilanak + Pocong | 160 | Desa malam |
| 3 | Kuburan Tua | Genderuwo + Kuntilanak | 240 | Kuburan |
| 4 | Pabrik Mati | Sundel + Genderuwo + Kuntilanak | 420 | Pabrik tua |
| 5 | Rimba Terlarang | **Boss** Hantu Rimba | **350** | Hutan terlarang |
| 6 | Invasi Hutan | Alien LB + Pocong | 300 | Hutan gelap |
| 7 | Malam Darah | Vampire NI + Alien LB | 400 | Desa malam |
| 8 | Kutukan Lempuing | Bloodline + Vampire | 500 | Kuburan |
| 9 | Teror Pabrik | Genderuwo LB + Bloodline + Sundel | 650 | Pabrik tua |
| 10 | **Kiamat Rimba** | **Boss** Hantu Rimba Awakened + Genderuwo LB | **900** | Hutan terlarang |

### Sistem Unlock Level
Level terkunci secara berurutan. Hanya Level 1 yang terbuka dari awal. Saat pemain menang, fungsi `unlockNextLevel()` dipanggil otomatis untuk membuka level berikutnya:
```kotlin
private fun unlockNextLevel() {
    _levels[currentLevelIndex].isCompleted = true
    val nextIndex = currentLevelIndex + 1
    if (nextIndex < _levels.size) _levels[nextIndex].isUnlocked = true
}
```

---

## 8. SISTEM ANIMASI & EFEK VISUAL

### Animasi Hantu (Floating & Shake)
Menggunakan `rememberInfiniteTransition` dari Jetpack Compose Animate API:
```kotlin
// Ghost melayang naik-turun terus-menerus
val ghostFloat by infiniteTransition.animateFloat(
    initialValue = -14f, targetValue = 14f,
    animationSpec = infiniteRepeatable(tween(1800), RepeatMode.Reverse)
)
```

### Efek Battle (BattleScreen)
- **Screen Shake**: `Animatable<Float>` bergetar ±25px sebanyak 4 kali dalam 50ms
- **Flash Merah**: Alpha overlay merah naik ke 1f (100%) lalu kembali ke 0f
- **Defeat Shrink**: Ghost yang kalah `.scale` animasi dari 1f → 0f dalam 600ms dengan easing `FastOutSlowInEasing`

### Rendering Animasi GIF
`MainActivity.kt` menginisialisasi global `ImageLoader` dengan decoder GIF sesuai versi Android:
```kotlin
if (Build.VERSION.SDK_INT >= 28) {
    add(ImageDecoderDecoder.Factory())  // Android 9+ (native decoder)
} else {
    add(coil.decode.GifDecoder.Factory()) // Fallback
}
```
`AsyncImage` dari Coil kemudian digunakan di seluruh screen untuk menampilkan GIF beranimasi secara asinkron tanpa memblokir UI thread.

---

## 9. SISTEM AUDIO

File: `domain/GhostAudioManager.kt`

Menggunakan Android `SoundPool` yang dioptimalkan untuk game (latensi rendah):

```kotlin
SoundPool.Builder()
    .setMaxStreams(4)                              // Maksimal 4 suara bersamaan
    .setAudioAttributes(AudioAttributes.USAGE_GAME)
    .build()
```

| Suara | File | Fungsi |
|---|---|---|
| `scare_1.ogg` | Efek jumpscare 1 | Dipilih acak saat hantu ditemukan |
| `scare_2.ogg` | Efek jumpscare 2 | |
| `scare_3.ogg` | Efek jumpscare 3 | |
| `ambient_drone.ogg` | Drone ambient | Loop terus saat AR aktif (volume 0.3) |

---

## 10. ALUR PERMAINAN LENGKAP (GAMEPLAY LOOP)

```
┌─────────────────────────────────┐
│         BUKA APLIKASI           │
│   MainActivity → Coil Init      │
└────────────┬────────────────────┘
             │
             ▼
┌─────────────────────────────────┐
│         MODE AR UTAMA           │
│   ARSceneLayer aktif            │
│   Kamera memindai ruangan       │
│   ARCore tracking ON            │
│   Audio ambient loop mulai      │
└────────────┬────────────────────┘
             │ Frame pertama tracking
             ▼
┌─────────────────────────────────┐
│      SPAWN 4-5 HANTU (sekali)   │
│   GhostManager.spawnGhosts()    │
│   Koordinat 3D acak radius 2-5m │
│   Anchor ARCore ditanam         │
└────────────┬────────────────────┘
             │ Per frame
             ▼
┌─────────────────────────────────┐
│   CEK ARAH PANDANG KAMERA       │
│   checkLookingAtGhost()         │
│   Dot product vektor forward    │
│   dot > 0.951 → TERDETEKSI!     │
└────────────┬────────────────────┘
             │ Hantu terdeteksi
             ▼
┌─────────────────────────────────┐
│       JUMPSCARE OVERLAY         │
│   Animasi hantu muncul tiba2    │
│   Suara scare random dimainkan  │
│   Tombol "Tangkap!" muncul      │
└────────────┬────────────────────┘
             │ Pemain tekan Tangkap
             ▼
┌─────────────────────────────────┐
│       CAPTURE SCREEN            │
│   Ghost Ball bisa dilempar      │
│   Max 5x lemparan               │
│   Probabilitas sesuai rarity    │
├────────────┬────────────────────┤
│  BERHASIL  │     GAGAL (5x)     │
│            │                    │
│ Hantu      │ "GAGAL MENANGKAP"  │
│ masuk      │ Kembali ke kamera  │
│ Koleksi    │                    │
└────────────┴────────────────────┘

PARALEL — bisa diakses kapan saja via tombol HUD:
┌─────────────────┐   ┌──────────────────────────┐
│  KOLEKSI        │   │  GHOST FIGHT              │
│ Lihat semua     │   │ Pilih Level → Pilih Tim   │
│ hantu yg        │   │ → Battle (turn-based)     │
│ ditangkap       │   │ → Menang → Unlock Level   │
│ (animasi GIF)   │   │ berikutnya               │
└─────────────────┘   └──────────────────────────┘
```

---

## 11. SPESIFIKASI FILE APK

| Property | Nilai |
|---|---|
| **Nama Paket** | `com.example.ghostdetector` |
| **Versi** | 1.0 (versionCode: 1) |
| **Min Android** | Android 9.0 Pie (API 28) |
| **Target Android** | Android 16 (API 36) |
| **Ukuran APK** | ~100 MB (debug, unoptimized) |
| **Signed** | Debug keystore (auto) |
| **Lokasi Build** | `app/build/outputs/apk/debug/app-debug.apk` |

> **Catatan:** APK ini versi DEBUG. Untuk produksi (Google Play Store), perlu dibuat keystore sendiri dan di-sign dengan `assembleRelease`.
