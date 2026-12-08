# PRD - JajanKu: Catatan Tempat Makan Favorit & Rekomendasi Berbasis AI

Versi 1.0 · 8 Desember 2026 · Ditujukan untuk AI coding agent · Stack: Java 25, Spring Boot 4.1.2, Vaadin 25.3.4, JDBC + PostgreSQL, Clean Architecture

---

## 0. Baca ini dulu (wajib untuk AI agent)

Tugasmu: membangun aplikasi web JajanKu dari nol sampai berjalan, teruji, dan siap deploy. Dokumen ini adalah satu-satunya sumber kebenaran. Jika ada yang ambigu, pakai asumsi di §2.1 lalu catat di `docs/DECISIONS.md`.

### 0.1 Tentang proyek referensi (Cashflow)

Zip `ifs25014-p5-pbo2026-springboot-cashflow` hanyalah contoh struktur dan pola. Yang boleh ditiru: pembagian layer, `AppConfig` sebagai composition root, `DotEnv`, `SchemaInitializer`, pola `FileStorage`, pola `AuthSession` (dengan perbaikan di §2.2), struktur test, konfigurasi JaCoCo, dan `Jenkinsfile`. Yang dilarang: membawa kata atau konsep Cashflow ke JajanKu (`Transaction`, `Finance`, `INCOME/EXPENSE`, "saldo", warna biru, judul halaman, label, pesan error, nama cookie, nama database). Semua entity, use case, presenter, schema, dan UI harus berbasis domain tempat makan.

### 0.2 Aturan kerja agen

1. **Jangan menebak API atau versi.** Verifikasi lewat dokumentasi resmi atau `./mvnw dependency:tree` sebelum menulis kode yang bergantung padanya. Contoh yang wajib dicek: library JSON yang benar-benar ada di classpath (Spring Boot 4 memakai Jackson 3, paket `tools.jackson`, bukan `com.fasterxml.jackson`), API Vaadin 25 (`@Push`, `UploadHandler`, `AppLayout.addToNavbar`), dan format Anthropic Messages API beserta ID model terbaru.
2. **Bertanya hanya jika benar-benar terblokir.** Selain itu, putuskan sendiri, lalu catat di `docs/DECISIONS.md`.
3. **Jangan klaim selesai sebelum bukti ada:** `./mvnw clean verify` hijau (termasuk JaCoCo 100%) dan aplikasi berjalan lewat `./mvnw spring-boot:run`. Jangan memalsukan hasil test, jangan menurunkan threshold JaCoCo, jangan menambah exclusion selain `**/framework/view/**` dan `**/framework/auth/**`.
4. **Komit kecil per milestone (§12)** di branch `main` dengan pesan gaya Conventional Commits. Working tree harus bersih di akhir.
5. **Rahasia:** `.env`, API key, dan secret tidak pernah di-commit, tidak pernah di-log, tidak pernah tampil di UI.
6. **Jangan menambah dependency** di luar §3.1 tanpa alasan tertulis di `docs/DECISIONS.md`.
7. **Bahasa:** UI dan pesan error dalam Bahasa Indonesia; identifier kode dalam Bahasa Inggris; komentar singkat dalam Bahasa Indonesia (seperti referensi).
8. **Urutan prioritas jika ada konflik:** Keamanan > Prinsip Wajib §3.3 > Acceptance Criteria §13 > UI/UX §8 > preferensi gaya.
9. **Logika bisnis dilarang bersembunyi** di `framework/view` dan `framework/auth` karena keduanya dikecualikan dari JaCoCo. View harus tipis; logika ada di `domain`, `usecase`, dan `adapter`.

### 0.3 Skill, plugin, dan tool yang harus dipakai

Periksa dulu skill, plugin, dan MCP yang terpasang di lingkunganmu. Pakai yang tersedia; jika tidak ada, pakai fallback dan catat di `docs/DECISIONS.md`.

| Kebutuhan | Skill / plugin / tool | Cara memakai | Fallback |
| :--- | :--- | :--- | :--- |
| Kualitas visual dan keputusan desain UI | Skill `frontend-design` (atau skill desain UI setara, termasuk `antislop-ui`) | Baca `SKILL.md` sebelum menulis `styles.css` dan view. Terapkan prinsipnya (hierarki, tipografi, spacing, palet, motion) lewat Lumo tokens, CSS, dan komponen Vaadin Java. Jangan memasukkan React, Tailwind, atau tooling npm kustom: Vaadin Flow adalah UI server-side Java. | Ikuti §8 apa adanya |
| Dokumentasi Spring Boot 4.x, Vaadin 25, JDBC, PostgreSQL | MCP dokumentasi (mis. Context7) atau web fetch ke docs resmi | Cek versi yang sesuai sebelum memakai API | `./mvnw dependency:tree`, javadoc, dan sumber di jar |
| Integrasi Claude API | Skill `product-self-knowledge` jika ada, atau `docs.claude.com` | Konfirmasi endpoint, header, format request/response, dan ID model terbaru | Pakai nilai default di §6.4 dan tandai "perlu verifikasi" |
| Uji UI nyata di browser | Playwright MCP / plugin browser / subagent `browser` | Jalankan skenario §10.4; ambil screenshot di lebar 360, 768, 1280 px; periksa console error | Karibu Testing + inspeksi manual |
| Review kualitas dan keamanan | Skill/plugin code-review dan security-review | Jalankan di akhir milestone M5, M8, M9, M11 | Self-review dengan checklist §13 |
| Build, test, Git | Maven Wrapper, Git CLI | Sesuai §11 | - |

---

## 1. Ringkasan produk

**Visi.** JajanKu membantu orang mencatat tempat makan (warung, kafe, jajanan kaki lima) yang pernah atau ingin dikunjungi, lengkap dengan rating, kisaran harga, catatan, dan foto. AI menjawab pertanyaan "hari ini makan apa?" berdasarkan catatan pengguna sendiri.

**Masalah.** Catatan tempat makan tersebar di chat, Maps, dan aplikasi catatan. Orang lupa tempat mana yang enak dan berapa harganya, lalu bingung memilih saat lapar.

**Persona.**
- **Rani**, mahasiswa, anggaran terbatas, jajan 1 sampai 2 kali sehari, memakai HP.
- **Budi**, pekerja kantoran, butuh keputusan makan siang cepat dan sering mengajak tim.
- **Admin** (dosen atau asisten), memantau pengguna dan catatan mereka secara read-only.

**Tujuan terukur (MVP).**
- Menambah tempat baru <= 30 detik dengan field minimal (nama + kategori).
- Rekomendasi AI muncul <= 15 detik pada p95; jika AI gagal, hasil fallback tetap muncul.
- Coverage JaCoCo 100% di luar `view` dan `auth`.
- Alur inti memenuhi WCAG 2.2 AA.
- Berfungsi baik dari lebar 360 px sampai 1920 px.

**Non-goals (v1).** Peta atau geolokasi di dalam aplikasi, review publik atau fitur sosial, reservasi atau pemesanan, pembayaran, aplikasi native, multi-bahasa, scraping Google Maps atau pencarian venue real-time, login OAuth.

**Prioritas fitur (MoSCoW).**

| Prioritas | Fitur |
| :--- | :--- |
| **Must** | Register, login, logout, sesi bertahan setelah refresh · Role `ADMIN`/`USER` dan seed admin · Profil (nama, password, foto) · CRUD tempat makan · Status "Ingin Dicoba" / "Sudah Dikunjungi" · Rating 1 sampai 5 · Favorit · Cari, filter, urutkan · Dashboard statistik · Upload foto dan zoom · Rekomendasi AI dua mode dengan fallback rule-based · Admin melihat user dan tempat mereka (read-only) |
| **Should** | Filter tersimpan di URL · Tombol cepat "Tandai sudah dikunjungi" · Riwayat rekomendasi · Indikator sisa kuota AI · Peringatan perubahan belum disimpan · "Lihat data yang dikirim ke AI" |
| **Could** | Dark mode · Thumbnail otomatis · Ekspor CSV · PWA |
| **Won't (v1)** | Lihat non-goals |

---

## 2. Keputusan, asumsi, dan deviasi dari referensi

### 2.1 Asumsi penamaan dan konfigurasi

Nilai di bawah disesuaikan dengan `pom.xml` dan struktur paket yang aktif di workspace ini. Ganti jika memakai prefix username lain (misalnya `ifs25014`).

| Item | Nilai |
| :--- | :--- |
| Username (prefix) | `ifs25053` |
| Folder, artifactId, name | `ifs25053-proyek-pbo2026-springboot` |
| groupId / base package | `org.delcom` / `org.delcom.ifs25053proyekpbo2026springboot` |
| Database PostgreSQL | `pbo2026_jajanku` |
| Cookie sesi servlet | `JAJANKUSESSION` |
| Cookie "ingat saya" | `jajanku_auth` |
| Zona waktu bisnis | `Asia/Jakarta` (bean `Clock`) |
| Mata uang | Rupiah, tanpa desimal |
| Model data | Satu pengguna memiliki banyak tempat; tidak ada berbagi data antar pengguna |

### 2.2 Deviasi yang disengaja dari referensi

Referensi memiliki beberapa kelemahan. JajanKu memperbaikinya; catat semuanya di `docs/DECISIONS.md`.

| Referensi | Masalah | Keputusan JajanKu |
| :--- | :--- | :--- |
| Cookie `cashflow_uid` berisi user-id mentah | Siapa pun bisa memalsukan cookie lalu menjadi user lain, termasuk admin | Cookie bertanda tangan HMAC-SHA256 berformat `v1.<uid>.<expEpoch>.<sig>`, secret `APP_COOKIE_SECRET` (>= 32 byte), `HttpOnly`, `SameSite=Lax`, `Secure` bila `COOKIE_SECURE=true`, verifikasi constant-time. Logikanya di `adapter/security/TokenSigner` agar tercakup JaCoCo |
| SHA-256 tanpa salt | Rentan rainbow table | Tetap SHA-256 (sesuai modul) tetapi bersalt: `sha256$<saltHex>$<hashHex>`, salt 16 byte dari `SecureRandom`, perbandingan `MessageDigest.isEqual`. Method `PasswordHasher.hash` dan `matches` tetap ada |
| `FileStorage` menerima ekstensi apa pun | Upload `.html` atau `.svg` menjadi stored XSS di origin yang sama | Allowlist `jpg`, `jpeg`, `png`, `webp`; cek magic bytes; maks 3 MB; nama UUID; tolak SVG; `resolve()` menolak path traversal; `/uploads/**` dilayani dengan `X-Content-Type-Options: nosniff` |
| `getStyle().set(...)` berulang di setiap view | Sulit dirawat, tidak bisa ditema | Semua gaya lewat design tokens dan class CSS di `styles.css`; inline style hanya untuk nilai dinamis |
| Semua data dimuat sekaligus | Tidak skala | Filter tetap di use case, UI memakai "Muat lebih banyak" (12 kartu per halaman); maksimum 500 tempat per user |
| Password minimal 4 karakter | Lemah | Tetap minimal 4 (kompatibel dengan referensi dan alat uji), ditambah indikator kekuatan non-blocking; ganti password mewajibkan password lama |
| Error validasi hanya lewat `Notification` | Kurang jelas | Validasi inline per field lewat `Binder`; use case tetap menjadi sumber kebenaran |

---

## 3. Arsitektur dan stack

### 3.1 Stack dan versi (kunci versi ini)

| Komponen | Versi / catatan |
| :--- | :--- |
| Java | 25 |
| Spring Boot | 4.1.2 (parent POM, bukan SNAPSHOT/RC) |
| Vaadin | 25.3.4 via `vaadin-bom`; `vaadin-spring-boot-starter`; `vaadin-dev` optional |
| Persistensi | `spring-boot-starter-jdbc` + `postgresql` (runtime); tanpa JPA |
| Test | `spring-boot-starter-test`, `h2` (scope test), `karibu-testing-v24` 2.7.3 |
| Coverage | JaCoCo 0.8.14 (aturan di §10) |
| HTTP ke AI | `java.net.http.HttpClient` bawaan JDK (tanpa SDK atau library tambahan) |
| JSON | Library yang sudah ada di classpath; verifikasi dengan `dependency:tree` (paket Jackson 3 `tools.jackson`) |
| Dev | `spring-boot-devtools` (optional), Maven Wrapper (`mvnw`, `mvnw.cmd`), `dev.ps1` |

> **Catatan `pom.xml` awal repo:** `pom.xml` bawaan di workspace ini masih memakai `spring-boot-starter-parent` versi `4.2.0` dan hanya menyertakan `spring-boot-starter`. Pada Milestone 1 (M1), sesuaikan parent POM ke `4.1.2` agar cocok dengan kunci versi dan kompatibilitas Vaadin `25.3.4`, verifikasi dependensi memakai `./mvnw dependency:tree`, lalu catat perubahan tersebut di `docs/DECISIONS.md`.

**Dilarang:** JPA/Hibernate, Spring Security, Lombok, Flyway/Liquibase, `RestTemplate`/`WebClient`/Feign, SDK AI pihak ketiga, React/Tailwind, aset dari CDN eksternal.

### 3.2 Struktur proyek (target)

```text
ifs25053-proyek-pbo2026-springboot/
├── pom.xml  Jenkinsfile  dev.ps1  mvnw  mvnw.cmd  README.md
├── .env (lokal, diabaikan git)  .env.example  .gitignore  .gitattributes
├── docs/
│   ├── PRD.md
│   └── DECISIONS.md
└── src/
    ├── main/java/org/delcom/ifs25053proyekpbo2026springboot/
    │   ├── App.java                # @StyleSheet(Lumo.STYLESHEET), @StyleSheet("styles.css"), @Push, @PageTitle, @Meta; DotEnv.load()
    │   ├── DotEnv.java
    │   ├── config/AppConfig.java   # composition root (@Bean)
    │   ├── domain/
    │   │   ├── PasswordHasher.java
    │   │   ├── entity/      # Place, User, Recommendation, Role, PlaceCategory, PlaceStatus,
    │   │   │                # PriceTier, SortOption, RecommendationMode, RecommendationSource, Occasion
    │   │   ├── model/       # PlaceDraft, PlaceFilter, PlaceStats, UserSummary, RecommendationRequest,
    │   │   │                # RecommendationContext, RecommendationItem, RecommendationResult,
    │   │   │                # TasteProfile, CategoryStat   (semuanya record)
    │   │   ├── exception/   # DomainException, EntityNotFoundException, ValidationException,
    │   │   │                # ForbiddenException, AiUnavailableException, QuotaExceededException
    │   │   ├── port/        # IRecommendationEngine
    │   │   └── repository/  # IRepository<T,ID>, IPlaceRepository, IUserRepository, IRecommendationRepository
    │   ├── usecase/         # AuthUseCase, PlaceUseCase, UserUseCase, RecommendationUseCase
    │   ├── adapter/
    │   │   ├── ai/          # ClaudeRecommendationEngine, RuleBasedRecommendationEngine, PromptBuilder,
    │   │   │                # AiResponseParser, AiHttpTransport (interface), JdkAiHttpTransport
    │   │   ├── presenter/   # PlacePresenter
    │   │   ├── repository/  # InMemoryRepository, PlaceRepository, UserRepository, RecommendationRepository (in-memory),
    │   │   │                # JdbcPlaceRepository, JdbcUserRepository, JdbcRecommendationRepository, SchemaInitializer
    │   │   ├── security/    # TokenSigner
    │   │   └── storage/     # FileStorage
    │   └── framework/
    │       ├── auth/        # AuthSession
    │       └── view/        # MainLayout, LoginView, RegisterView, DashboardView, PlaceListView, PlaceFormDialog,
    │                        # PlaceDetailDialog, RecommendationView, ProfileView, UsersView, UserPlacesView,
    │                        # RouteNotFoundView, PageCard, GridStyles, ImagePreviewDialog,
    │                        # LoadingIndicatorInitListener, component/ (RatingStars, PlaceCard, StatCard, EmptyState, ...)
    ├── main/resources/
    │   ├── application.yaml
    │   └── META-INF/resources/{styles.css, robots.txt, icons/(favicon.svg, icon.png, empty-*.svg)}
    └── test/  (cermin struktur main) + resources/application-test.yaml
```

> **Catatan transisi M1:** Hapus kelas bawaan Spring Initializr (`Ifs25053ProyekPbo2026SpringbootApplication.java`, `application.properties`, dan test bawaannya) setelah digantikan oleh `App.java`, `application.yaml`, dan test target.

### 3.3 Prinsip wajib (dari modul praktikum)

1. **Dependency Rule:** dependency mengarah ke dalam (`domain` <- `usecase` <- `adapter` / `framework`). `domain` dan `usecase` tidak boleh meng-import Vaadin, Spring UI, `javax.sql`, atau `java.net.http`.
2. **Generic abstraction:** `IRepository<T, ID>`; implementasi in-memory untuk unit test, JDBC untuk runtime.
3. **Structured domain exceptions:** semua turunan `DomainException`; view menangkapnya dan menampilkan pesan jelas.
4. **Use case tanpa I/O UI.**
5. **Presenter terpisah:** format uang, tanggal, dan teks bukan tanggung jawab entity.
6. **Port & Adapter:** interface di `domain` (termasuk `IRecommendationEngine`), implementasi di `adapter`.
7. **Composition root:** seluruh wiring di `AppConfig` (`@Bean`), bukan `@Component` tersebar. Pengecualian: `LoadingIndicatorInitListener` (`@Component`) seperti referensi.
8. **Auth dan role:** register/login, `AuthSession` (cookie + `LOGGED_OUT_KEY`), `PasswordHasher` SHA-256, role `ADMIN`/`USER`, seed admin dari `ROOT_*`.
9. **Persistensi PostgreSQL:** data bertahan setelah restart.
10. **File upload:** `FileStorage` + mapping `/uploads/**` untuk foto tempat dan foto profil.

---

## 4. Domain dan data

### 4.1 Entity dan value object

**Place (entity utama)**

| Field | Tipe | Aturan |
| :--- | :--- | :--- |
| `id` | `int` | Dibuat database |
| `userId` | `int` | Pemilik; tidak bisa diubah |
| `name` | `String` | Wajib, di-trim, 1 sampai 100 karakter |
| `category` | `PlaceCategory` | Wajib |
| `area` | `String?` | Opsional, <= 100 (contoh: "Balige", "Dago, Bandung") |
| `address` | `String?` | Opsional, <= 200 |
| `avgPrice` | `Long?` | Opsional; jika ada, 1 sampai 10.000.000 (rupiah per orang) |
| `signatureDish` | `String?` | Opsional, <= 80 ("menu andalan") |
| `notes` | `String` | Default `""`, <= 1000 |
| `status` | `PlaceStatus` | Wajib |
| `rating` | `Integer?` | 1 sampai 5. Wajib jika `VISITED`; harus `null` jika `WISHLIST` |
| `favorite` | `boolean` | Default `false` |
| `photoPath` | `String?` | Path relatif di bawah `/uploads/` |
| `visitedAt` | `LocalDate?` | Wajib jika `VISITED` (default hari ini), tidak boleh di masa depan; `null` jika `WISHLIST` |
| `createdAt`, `updatedAt` | `LocalDateTime` | Diisi sistem (via `Clock`) |

Mengubah status ke `WISHLIST` menghapus `rating` dan `visitedAt` (normalisasi di domain). Gunakan method perubahan seperti referensi (`changeName`, `applyDraft`, `markVisited`, `toggleFavorite`), bukan setter bebas.

**Enum**

| Enum | Nilai (label Indonesia) |
| :--- | :--- |
| `PlaceCategory` | `WARUNG` (Warung & Rumah Makan), `RESTORAN` (Restoran), `KAFE` (Kafe & Kopi), `KAKI_LIMA` (Jajanan Kaki Lima), `BAKERY` (Roti & Kue), `DESSERT` (Dessert & Es), `MINUMAN` (Minuman), `FAST_FOOD` (Cepat Saji), `LAINNYA` (Lainnya) |
| `PlaceStatus` | `WISHLIST` (Ingin Dicoba), `VISITED` (Sudah Dikunjungi) |
| `PriceTier` | `HEMAT` (<= 25.000), `MENENGAH` (<= 75.000), `PREMIUM` (> 75.000), `UNKNOWN`; factory `PriceTier.of(Long)` |
| `Occasion` | `SARAPAN`, `MAKAN_SIANG`, `MAKAN_MALAM`, `NGEMIL`, `NONGKRONG`, `KENCAN`, `KELUARGA`, `BEBAS`; masing-masing punya label dan kategori yang relevan untuk fallback |
| `SortOption` | Minimal 7, masing-masing membawa `Comparator<Place>` dan label: `NEWEST`, `OLDEST`, `NAME_ASC`, `RATING_DESC`, `PRICE_ASC`, `PRICE_DESC`, `FAVORITE_FIRST`. Nilai `null` selalu di akhir |
| `RecommendationMode` | `FROM_COLLECTION` (Dari Catatanku), `EXPLORE` (Ide Baru) |
| `RecommendationSource` | `AI`, `RULE_BASED` |
| `Role` | `ADMIN`, `USER` |

**Record (`domain/model`).** `PlaceDraft` (semua field input `Place` + `newPhotoPath`, `clearPhoto`), `PlaceFilter` (`keyword`, `status`, `category`, `tier`, `minRating`, `favoriteOnly`; semua opsional), `PlaceStats` (`total`, `visited`, `wishlist`, `favorites`, `avgRating`, `avgPrice`, `topCategory`, `categoryCounts`), `UserSummary` (`user` + `placeCount`), `RecommendationRequest` (`mode`, `occasion`, `maxBudget`, `area`, `extraNote` <= 200), `RecommendationContext` (`mode`, `request`, `candidates`, `profile`, `maxResults`), `RecommendationItem` (`placeId?`, `title`, `reason`, `searchQuery?`), `RecommendationResult` (`generationId`, `source`, `items`, `remainingQuota`, `notice?`), `TasteProfile` (`totalVisited`, `topCategories`, `avgSpend`, `avgRating`, `highlyRatedNames` <= 5, `lowRatedCategories`), `CategoryStat`.

**Recommendation (entity tersimpan):** `id`, `userId`, `generationId`, `mode`, `source`, `placeId?`, `title`, `reason`, `searchQuery?`, `createdAt`.

**User dan Role:** sama polanya dengan referensi (`id`, `username`, `passwordHash`, `fullName`, `role`, `photoPath`).

### 4.2 Schema database

Dijalankan oleh `SchemaInitializer.initialize(DataSource)` dengan urutan `users` -> `places` -> `recommendations`. SQL harus jalan di PostgreSQL dan H2 (`MODE=PostgreSQL`, `DATABASE_TO_LOWER=TRUE`).

```sql
CREATE TABLE IF NOT EXISTS users (
    id INTEGER GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    username VARCHAR(100) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(200) NOT NULL,
    role VARCHAR(20) NOT NULL,
    photo_path VARCHAR(500)
);

CREATE TABLE IF NOT EXISTS places (
    id INTEGER GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    user_id INTEGER NOT NULL,
    name VARCHAR(100) NOT NULL,
    category VARCHAR(30) NOT NULL,
    area VARCHAR(100),
    address VARCHAR(200),
    avg_price BIGINT,
    signature_dish VARCHAR(80),
    notes TEXT NOT NULL DEFAULT '',
    status VARCHAR(20) NOT NULL,
    rating INTEGER,
    favorite BOOLEAN NOT NULL DEFAULT FALSE,
    photo_path VARCHAR(500),
    visited_at DATE,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    CONSTRAINT fk_places_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT ck_places_rating CHECK (rating IS NULL OR (rating BETWEEN 1 AND 5)),
    CONSTRAINT ck_places_price CHECK (avg_price IS NULL OR avg_price > 0)
);
CREATE INDEX IF NOT EXISTS idx_places_user_status ON places(user_id, status);

CREATE TABLE IF NOT EXISTS recommendations (
    id INTEGER GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    user_id INTEGER NOT NULL,
    generation_id VARCHAR(36) NOT NULL,
    mode VARCHAR(20) NOT NULL,
    source VARCHAR(20) NOT NULL,
    place_id INTEGER,
    title VARCHAR(100) NOT NULL,
    reason VARCHAR(300) NOT NULL,
    search_query VARCHAR(100),
    created_at TIMESTAMP NOT NULL,
    CONSTRAINT fk_reco_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT fk_reco_place FOREIGN KEY (place_id) REFERENCES places(id) ON DELETE SET NULL
);
CREATE INDEX IF NOT EXISTS idx_reco_user_time ON recommendations(user_id, created_at);
```

**Aturan data.** Semua SQL memakai `PreparedStatement` berparameter (tidak ada konkatenasi string). Konsistensi `rating`/`visitedAt` terhadap `status` dijaga di domain, bukan di DB. Sumber daya JDBC ditutup dengan `try-with-resources`. Kegagalan SQL dibungkus `IllegalStateException` dengan pesan Indonesia, seperti referensi.

---

## 5. Use Case, Aturan Bisnis, dan Otorisasi

Seluruh logika bisnis hidup di layer `usecase` dan `domain`, menggunakan `Clock` (zona `Asia/Jakarta`) yang di-inject lewat `AppConfig`.

### 5.1 `AuthUseCase`

- `register(username, fullName, password)`:
  - Normalisasi `username`: trim dan lowercase, panjang 3 sampai 50 karakter, hanya `[a-z0-9_.-]`. Jika gagal, lempar `ValidationException`.
  - Tolak username duplikat dengan `ValidationException` ("Username sudah digunakan").
  - `fullName`: wajib, trim, 1 sampai 200 karakter.
  - `password`: wajib, minimal 4 karakter; hash dengan `PasswordHasher.hash`.
  - Role akun baru selalu `Role.USER`.
- `login(username, password)`:
  - Cari berdasarkan username yang sudah di-trim dan lowercase.
  - Jika user tidak ditemukan atau `PasswordHasher.matches` gagal, lempar `ValidationException("Username atau password salah")` tanpa membocorkan apakah username terdaftar.
- `seedAdminIfConfigured(username, password, fullName)`:
  - Dipanggil saat startup bila `ROOT_USERNAME` dan `ROOT_PASSWORD` tidak kosong. Idempotent: jika username sudah ada, tidak membuat duplikat.

### 5.2 `PlaceUseCase`

- `create(actorId, draft)`:
  - Cek jumlah tempat milik `actorId`; jika sudah >= 500, lempar `ValidationException("Batas maksimum 500 tempat makan telah tercapai")`.
  - Validasi semua field `PlaceDraft` via domain. Jika `status == VISITED`, `rating` (1 sampai 5) wajib ada dan `visitedAt` default ke `LocalDate.now(clock)` bila null serta tidak boleh > hari ini. Jika `status == WISHLIST`, `rating` dan `visitedAt` dinormalisasi ke `null`.
- `update(actorId, placeId, draft)`:
  - Cari tempat; jika tidak ada, lempar `EntityNotFoundException`.
  - Jika `place.userId() != actorId`, lempar `ForbiddenException`.
  - Terapkan perubahan via method domain; jika ada `newPhotoPath` atau `clearPhoto = true` dan foto lama berbeda, hapus foto lama melalui `FileStorage`.
- `delete(actorId, placeId)`:
  - Verifikasi kepemilikan (`ForbiddenException` jika bukan pemilik). Hapus data dari repository lalu hapus file fotonya jika ada.
- `markVisited(actorId, placeId, rating, visitedAt)`:
  - Aksi cepat dari daftar/detail untuk mengubah `WISHLIST` menjadi `VISITED` sekaligus mengisi `rating` (1 sampai 5) dan `visitedAt` (default hari ini).
- `toggleFavorite(actorId, placeId)`:
  - Membalik status `favorite` setelah verifikasi kepemilikan.
- `listFiltered(actorId, filter, sort, offset, limit)`:
  - Mengambil koleksi milik `actorId`, menerapkan `PlaceFilter` (keyword case-insensitive pada `name`, `area`, `signatureDish`, `notes`; status; kategori; `PriceTier`; `minRating`; `favoriteOnly`), mengurutkan sesuai `SortOption` (default `NEWEST`), lalu memotong sesuai `offset` dan `limit` (default UI: 12 item per muatan).
- `getStats(actorId)`:
  - Menghitung `PlaceStats` secara nyata dari koleksi user: `total`, `visited`, `wishlist`, `favorites`, `avgRating` (rata-rata tempat `VISITED`), `avgPrice` (rata-rata tempat yang memiliki harga), `topCategory`, dan `categoryCounts`.
- **Akses Read-Only Admin:**
  - `listPlacesByUserForAdmin(adminId, targetUserId, filter, sort)`: memverifikasi aktor memiliki role `ADMIN` (jika bukan, lempar `ForbiddenException`), lalu mengembalikan data read-only tanpa mengubah apa pun. `ADMIN` tetap dilarang memanggil `create`, `update`, `delete`, `markVisited`, atau `toggleFavorite` atas tempat milik user lain.

### 5.3 `UserUseCase`

- `updateProfile(actorId, fullName, newPhotoPath, clearPhoto)`: ubah nama lengkap (1 sampai 200 karakter) dan foto profil; hapus foto profil lama jika diganti atau dihapus.
- `changePassword(actorId, currentPassword, newPassword)`: wajib memverifikasi `currentPassword` dengan `PasswordHasher.matches`; jika salah, lempar `ValidationException("Password lama tidak sesuai")`; `newPassword` minimal 4 karakter.
- `listAllUsersWithPlaceCount(adminId)`: khusus `Role.ADMIN` (`ForbiddenException` untuk non-admin), mengembalikan daftar `UserSummary` terurut rapi.

### 5.4 `RecommendationUseCase`

- `generate(actorId, request)`:
  1. Validasi `RecommendationRequest` (`mode` dan `occasion` wajib; `maxBudget` bila ada > 0; `extraNote` <= 200 karakter).
  2. Bangun `TasteProfile` dari koleksi user (kategori teratas, rata-rata pengeluaran, rata-rata rating, maks 5 nama tempat dengan rating >= 4, kategori dengan rating <= 2).
  3. Jika `mode == FROM_COLLECTION`, saring kandidat terbaik dari tempat milik user (hingga batas ringkas untuk prompt, mis. 25 tempat relevan). Jika koleksi user kosong total, langsung kembalikan `RecommendationResult` kosong dengan `source = RULE_BASED` dan `notice` ajakan mencatat tempat pertama tanpa memakai kuota AI.
  4. Hitung sisa kuota harian AI user berdasarkan awal hari `LocalDate.now(clock)` di zona `Asia/Jakarta` (hanya request dengan `source == AI` yang mengurangi kuota).
  5. Jika sisa kuota > 0, panggil `IRecommendationEngine`. Jika melempar `AiUnavailableException`, atau jika kuota AI hari ini habis (`remainingQuota == 0`), jalankan `RuleBasedRecommendationEngine` sebagai fallback otomatis dengan `notice` yang menjelaskan penyebabnya.
  6. Simpan setiap `RecommendationItem` ke `IRecommendationRepository` dengan satu `generationId` UUID agar bisa ditinjau di riwayat.
- `previewAiPayload(actorId, request)`: menghasilkan ringkasan teks/JSON payload `PromptBuilder` secara deterministik tanpa memanggil API eksternal dan tanpa mengurangi kuota, untuk mendukung tombol "Lihat data yang dikirim ke AI".
- `getHistory(actorId, limitGenerations)`: mengembalikan riwayat rekomendasi tersimpan terbaru milik `actorId`.
- `getRemainingQuota(actorId)`: mengembalikan sisa kuota AI hari ini.

### 5.5 `PlacePresenter`

Menyediakan pemformatan domain ke tampilan di `adapter/presenter/PlacePresenter`:
- `formatPrice(Long avgPrice)`: `Rp 25.000` (format ribuan dengan titik, tanpa desimal), atau `"-"` jika null.
- `formatDate(LocalDate date)`: tanggal Indonesia singkat (`8 Des 2026`), atau `"-"` jika null.
- `formatDateTime(LocalDateTime dateTime)`: tanggal dan jam WIB (`8 Des 2026, 12:30`), untuk riwayat rekomendasi.
- `formatRating(Integer rating)`: misalnya `4 / 5`, atau `"Belum dinilai"` jika null.

---

## 6. Rekomendasi AI dan Fallback

### 6.1 Dua mode dan TasteProfile

- **`FROM_COLLECTION` (Dari Catatanku):** Memilih 1 sampai 3 tempat terbaik dari koleksi pengguna sendiri. Setiap item hasil wajib merujuk `placeId` yang benar-benar ada di koleksi user tersebut.
- **`EXPLORE` (Ide Baru):** Menyarankan 3 ide jenis hidangan atau tempat makan baru berdasarkan `TasteProfile` user (menyesuaikan anggaran rata-rata, kesukaan kategori, dan menghindari kategori ber-rating rendah). `placeId` bernilai `null`, sedangkan `searchQuery` berisi kata kunci ringkas (maks 100 karakter) agar user mudah menyalinnya untuk mencari di luar aplikasi.

### 6.2 Kuota harian dan transparansi data

- Kuota default `AI_DAILY_QUOTA` adalah `10` generasi AI per user per hari (reset pukul `00:00` `Asia/Jakarta`).
- Jika kuota AI harian habis, aplikasi tidak menampilkan error buntu: `RecommendationUseCase` menandai `remainingQuota = 0`, tidak menghubungi API eksternal, menjalankan `RuleBasedRecommendationEngine`, dan menyertakan `notice` jelas ("Kuota rekomendasi AI hari ini sudah habis. Menampilkan hasil berdasarkan aturan lokal."). `QuotaExceededException` disediakan di domain untuk pemanggilan AI langsung yang secara eksplisit melarang fallback atau melebihi batas keras.
- **Privasi prompt:** `PromptBuilder` hanya mengirim field kuliner (`name`, `category`, `area`, `avgPrice`, `signatureDish`, `status`, `rating`, `favorite`, `notes` ringkas) serta `TasteProfile` dan `RecommendationRequest`. Data sensitif (`userId`, `username`, `passwordHash`, `address` lengkap, `photoPath`) dilarang masuk ke payload AI.

### 6.3 Fallback rule-based (`RuleBasedRecommendationEngine`)

Berjalan lokal tanpa jaringan dan selalu deterministik. Aturan skoring kandidat pada `FROM_COLLECTION`:
- Kategori cocok dengan `Occasion`: `+3`
- Harga (`avgPrice`) <= `maxBudget` yang diminta: `+2` (jika > `maxBudget`: `-3`)
- `area` mengandung kata kunci area permintaan (case-insensitive): `+2`
- Ditandai `favorite`: `+2`
- `rating` 4 atau 5: `+2`; status `WISHLIST`: `+1`; `rating` <= 2: `-3`
- Tie-breaker: `updatedAt` terbaru, lalu urutan `name` menaik.

Pada mode `EXPLORE`, `RuleBasedRecommendationEngine` memetakan `Occasion`, `maxBudget`, dan `TasteProfile` ke 3 ide hidangan/kategori relevan beserta `searchQuery` yang menggabungkan nama jenis makanan dan `area` (jika diisi).

### 6.4 Kontrak Anthropic Messages API (default, perlu verifikasi sebelum M6)

> **Status verifikasi:** Endpoint, header, dan ID model di bawah adalah nilai default. Sebelum menulis `ClaudeRecommendationEngine` pada M6, agen wajib memverifikasi dokumentasi resmi `docs.claude.com` (atau `docs.anthropic.com`) dan mencatat hasilnya di `docs/DECISIONS.md`.

- **Endpoint default:** `https://api.anthropic.com/v1/messages` (dapat dioverride lewat `ANTHROPIC_BASE_URL` untuk pengujian lokal/mock server).
- **Header wajib:**
  - `x-api-key`: nilai `ANTHROPIC_API_KEY`
  - `anthropic-version`: `2023-06-01`
  - `content-type`: `application/json`
- **Model default (perlu verifikasi):** `claude-haiku-4-5` (dapat dioverride lewat `ANTHROPIC_MODEL`).
- **Timeout HTTP (`JdkAiHttpTransport`):** `connectTimeout` 5 detik, `requestTimeout` 12 detik agar total waktu tunggu p95 tetap <= 15 detik.
- **Format JSON respons yang diminta:** Objek JSON dengan array `items` berisi maksimal 3 objek `{ "placeId": number|null, "title": string, "reason": string, "searchQuery": string|null }`.
- **Ketahanan parsing (`AiResponseParser`):** Menggunakan Jackson 3 (`tools.jackson`), membersihkan pembungkus kode markdown bila ada, memvalidasi panjang `title` (<= 100), `reason` (<= 300), `searchQuery` (<= 100), dan memastikan setiap `placeId` pada mode `FROM_COLLECTION` berasal dari daftar kandidat user. Kegagalan jaringan, timeout, HTTP status non-2xx, atau JSON tidak valid melempar `AiUnavailableException` sehingga fallback langsung bekerja. Jika `ANTHROPIC_API_KEY` kosong, gunakan fallback tanpa menghubungi API.

---

## 7. Keamanan, Autentikasi, dan Penyimpanan File

- **`TokenSigner` (`adapter/security`):**
  - Format token cookie: `v1.<uid>.<expEpoch>.<sig>` menggunakan HMAC-SHA256 dan encoding Base64URL tanpa padding.
  - Kunci diambil dari `APP_COOKIE_SECRET` minimal 32 byte. Aplikasi gagal start (fail-fast) pada runtime produksi jika secret kosong atau < 32 byte.
  - Verifikasi tanda tangan menggunakan `MessageDigest.isEqual` (constant-time) dan mengecek kedaluwarsa terhadap `Clock`.
- **`PasswordHasher` (`domain`):**
  - Format hash: `sha256$<saltHex>$<hashHex>` dengan salt acak 16 byte dari `SecureRandom`.
  - Method `hash(String rawPassword)` dan `matches(String rawPassword, String storedHash)` membandingkan byte hash dengan `MessageDigest.isEqual`.
- **`AuthSession` (`framework/auth`):**
  - Menyimpan user login aktif di servlet session (`JAJANKUSESSION`).
  - Cookie "ingat saya" (`jajanku_auth`) bertipe `HttpOnly`, `SameSite=Lax`, `Secure` bila `COOKIE_SECURE=true`, masa berlaku 7 hari.
  - Saat logout, set atribut `LOGGED_OUT_KEY` di sesi dan hapus cookie `jajanku_auth` (`Max-Age=0`) agar refresh halaman tidak otomatis login ulang.
- **Otorisasi route:**
  - Publik: `/login`, `/register`.
  - Khusus `ADMIN`: `/users`, `/users/:id/places`. User `USER` yang mengakses route admin ditolak atau diarahkan ke halaman aman tanpa membocorkan data.
  - Route aplikasi lain mewajibkan sesi login valid.
- **`FileStorage` (`adapter/storage`):**
  - Direktori penyimpanan diambil dari `APP_UPLOAD_DIR` (default `./uploads`).
  - Allowlist ekstensi: `jpg`, `jpeg`, `png`, `webp`. Tolak `.svg`, `.html`, atau ekstensi lain.
  - Validasi magic bytes sebelum menulis ke disk: JPEG (`FF D8 FF`), PNG (`89 50 4E 47`), WebP (`RIFF` ... `WEBP`).
  - Batas ukuran file maksimum `3 MB` (`3 * 1024 * 1024` byte).
  - Nama file disimpan sebagai `<uuid>.<ext>`.
  - `resolve(relativePath)` menormalisasi path dan menolak `..` atau path yang keluar dari direktori root upload.
  - Endpoint statis `/uploads/**` dikonfigurasi dengan header `X-Content-Type-Options: nosniff`.
- **Kerahasiaan:** `.env` diabaikan Git. `ANTHROPIC_API_KEY`, `APP_COOKIE_SECRET`, dan `DB_PASS` tidak pernah ditulis ke log, stack trace UI, atau DOM browser.

---

## 8. UI/UX, Sistem Desain, dan Aksesibilitas

### 8.1 Design Read dan 3 Dials (`antislop`)

> Reading this as: personal culinary log and meal-decision web app for Indonesian students and office workers on mobile and desktop, in a warm neighborhood food-notebook visual language, dial `ENERGY 2 / RHYTHM 2 / MOTION 1`.

- **ENERGY 2 (Balanced):** Cukup hangat dan tegas agar terasa seperti catatan kuliner pribadi, bukan formulir administrasi abu-abu, namun tetap cepat dipindai saat lapar.
- **RHYTHM 2 (Consistent with breaks):** Daftar kartu catatan terstruktur rapi, diselingi blok aksi utama di beranda dan panel hasil rekomendasi yang menonjol.
- **MOTION 1 (Hover states only):** Transisi mikro saat hover, fokus keyboard, dan pembukaan dialog saja. Tidak ada animasi melayang atau loop berkelanjutan; berhenti total saat `prefers-reduced-motion: reduce`.

### 8.2 Keputusan Visual dan Alasan Satu Baris (R-31)

| Aspek | Keputusan | Alasan (R-31) |
| :--- | :--- | :--- |
| **Palet warna** | 2 warna inti netral hangat (`#FAF7F2` latar kertas hangat, `#1F1A17` teks espresso) + 1 aksen (`#B5451B` terakota sambal), serta status semantik terbatas | Menghindari warna biru Cashflow dan gradien generik; nuansa kertas hangat + terakota memberi kesan buku catatan makan sambil menjaga kontras teks > 4.5:1 |
| **Tipografi** | Sans-serif sistem bawaan OS (`system-ui, -apple-system, "Segoe UI", sans-serif`) via Lumo tokens, ditambah `tabular-nums` pada angka harga/rating | Memuat instan tanpa CDN eksternal dan menjaga kolom harga Rupiah sejajar saat dipindai |
| **Tata letak** | `AppLayout` Vaadin dengan navigasi atas + drawer mobile; setiap layar dibangun di sekitar keputusan utama pengguna (bukan 4 stat card + chart generik) | Memungkinkan pengguna HP (360 px) mencapai "Catat Tempat" dan "Rekomendasi" dalam 1 ketukan |
| **Spasi** | Skala spasi 8 px (`8px`, `16px`, `24px`, `32px`) lewat CSS custom properties di `styles.css` | Memberi ruang napas terstruktur antara filter, kartu tempat, dan dialog |
| **Kartu & Radius** | Kartu putih (`#FFFFFF`) dengan batas `1px solid #E4DACD`, bayangan minimal hanya pada dialog/overlay, radius terukur (`8px` input/tombol, `12px` kartu) | Membedakan elemen interaktif dari wadah kartu tanpa tampilan serba-pill atau kartu melayang berlebihan |
| **Ikon & Aset** | Ikon Vaadin (`VaadinIcon`) yang relevan secara fungsional (pencarian, bintang rating, hati favorit, kamera, buku menu); tanpa emoji dekoratif | Konsisten dengan Vaadin 25 dan tidak memakai ikon AI generik (sparkle, robot, orb) |
| **Motion** | Transisi warna/border `150ms ease` pada hover dan fokus | Memberi umpan balik taktil tanpa mengganggu keterbacaan pada HP kelas menengah |

### 8.3 Token Warna dan Kontras (WCAG 2.2 AA)

| Token CSS | Nilai | Peran | Kontras target |
| :--- | :--- | :--- | :--- |
| `--jj-bg-page` | `#FAF7F2` | Latar utama halaman | Dasar terang hangat |
| `--jj-bg-surface` | `#FFFFFF` | Latar kartu dan dialog | Dasar permukaan |
| `--jj-bg-subtle` | `#F1EAE0` | Latar ringkasan dan filter chip pasif | Pemisah halus |
| `--jj-border` | `#E4DACD` | Garis tepi kartu dan input | Non-teks |
| `--jj-text-primary` | `#1F1A17` | Judul, nama tempat, teks isi | >= 14:1 di atas `#FAF7F2` / `#FFFFFF` |
| `--jj-text-secondary` | `#5C5149` | Area, label, metadata sekunder | >= 6.5:1 di atas `#FAF7F2` / `#FFFFFF` |
| `--jj-accent` | `#B5451B` | CTA utama, indikator aktif, sorotan utama (dipakai hemat) | >= 5.2:1 untuk teks `#FFFFFF` di atasnya |
| `--jj-accent-hover` | `#963612` | State hover/active CTA utama | >= 6.8:1 untuk teks `#FFFFFF` di atasnya |
| `--jj-success` | `#1F6B43` | Status "Sudah Dikunjungi" | >= 6.0:1 |
| `--jj-warning` | `#9A5B00` | Status "Ingin Dicoba" / notice fallback | >= 5.0:1 |
| `--jj-danger` | `#B42318` | Pesan validasi error dan aksi hapus | >= 5.8:1 |

### 8.4 Daftar Halaman dan Komponen Utama

1. **`LoginView` (`/login`) & `RegisterView` (`/register`):**
   - Form terpusat maks lebar `420px`, label terlihat di setiap field, validasi inline `Binder`, checkbox "Ingat saya".
   - Di `RegisterView`, tampilkan indikator kekuatan password non-blocking (Lemah / Cukup / Kuat) dan tautan ke `/login`.
2. **`DashboardView` (`/`):**
   - Fokus keputusan: 2 aksi cepat langsung di bagian atas ("Catat Tempat Baru" dan "Tanya Rekomendasi Hari Ini").
   - Ringkasan nyata koleksi pengguna (`PlaceStats`: total tempat, sudah dikunjungi, ingin dicoba, favorit, rata-rata rating, rata-rata harga) dan sebaran per kategori (hanya tampil bila total > 0).
   - Bagian "Baru Dicatat" berisi maksimal 4 tempat terbaru. Jika koleksi masih kosong, tampilkan empty state dengan alasan jelas dan CTA "Tambah Tempat Pertama".
3. **`PlaceListView` (`/places`):**
   - Baris pencarian & filter (`keyword`, `status`, `category`, `PriceTier`, `minRating`, `favoriteOnly`, `SortOption`) yang tersinkronisasi dengan parameter query URL agar link bisa dibagikan atau di-refresh tanpa kehilangan filter.
   - Grid responsif (1 kolom di 360 px, 2 kolom di 768 px, 3 kolom di 1280+ px) memuat 12 `PlaceCard` per tahap dengan tombol "Muat lebih banyak" bila masih ada sisa data.
   - Setiap `PlaceCard` menampilkan foto berasio tetap `16/10` (`aspect-ratio: 16/10`, `object-fit: cover`, atau placeholder bersih bila belum ada foto), nama, kategori, area, harga format Rupiah, status, rating, tombol toggle favorit, dan tombol cepat "Tandai sudah dikunjungi" pada item `WISHLIST`.
4. **`PlaceFormDialog`:**
   - Dibagi jelas antara **Field Cepat (<= 30 detik)**: `name` dan `category` (plus pilihan status default `WISHLIST` atau `VISITED`), dan **Detail Tambahan (opsional)**: `area`, `address`, `avgPrice`, `signatureDish`, `notes`, `rating` (muncul/aktif saat `VISITED`), `visitedAt`, serta upload foto (`UploadHandler` Vaadin 25, maks 3 MB).
   - Validasi inline lewat `Binder`. Jika pengguna menutup dialog saat ada perubahan yang belum disimpan, tampilkan dialog konfirmasi ("Buang perubahan?").
5. **`PlaceDetailDialog` & `ImagePreviewDialog`:**
   - Menampilkan seluruh informasi tempat dengan rapi, tombol "Edit", "Hapus" (dengan konfirmasi), dan "Tandai sudah dikunjungi". Klik foto membuka `ImagePreviewDialog` (zoom penuh, tutup dengan tombol atau `Escape`).
6. **`RecommendationView` (`/recommendations`):**
   - Pemilih mode (`Dari Catatanku` / `Ide Baru`), pilihan `Occasion`, batas anggaran opsional (`maxBudget`), area opsional, catatan tambahan (<= 200 karakter), dan indikator sisa kuota AI hari ini (`X / 10 tersisa hari ini`).
   - Tombol sekunder "Lihat data yang dikirim ke AI" membuka dialog pratinjau payload bersih agar pengguna tahu data apa yang dikirim.
   - Panel hasil menampilkan badge sumber nyata (`AI` atau `Aturan Lokal`), notice bila terjadi fallback/kuota habis, daftar item rekomendasi (klik item `FROM_COLLECTION` membuka detail tempat; item `EXPLORE` punya tombol salin `searchQuery`).
   - Bagian bawah menampilkan riwayat generasi rekomendasi tersimpan, dikelompokkan berdasarkan `generationId`.
7. **`ProfileView` (`/profile`):**
   - Ubah `fullName`, upload atau hapus foto profil, dan form ganti password terpisah yang mewajibkan `currentPassword`.
8. **`UsersView` (`/users`) & `UserPlacesView` (`/users/:id/places`):**
   - Khusus `ADMIN`, read-only. Menampilkan tabel pengguna beserta jumlah tempat mereka dan akses baca daftar tempat milik masing-masing pengguna tanpa tombol edit/hapus.
9. **`RouteNotFoundView`:**
   - Halaman 404 ramah pengguna dalam Bahasa Indonesia dengan tautan kembali ke `/`.

### 8.5 State UI, Aksesibilitas (WCAG 2.2 AA), dan Aturan Aset

- **3 State Wajib:** Setiap tampilan data wajib memiliki **Empty state** (menjelaskan sebab kosong dan 1 aksi lanjut, membedakan kondisi "belum punya data" vs "filter tidak cocok"), **Loading state** (teks/indikator pemuatan Vaadin yang jelas), dan **Error state** (pesan Bahasa Indonesia yang mudah dipahami beserta tombol coba lagi).
- **Keyboard & Fokus:** Seluruh alur bisa dioperasikan dengan `Tab`, `Shift+Tab`, `Enter`, `Space`, dan `Escape` untuk menutup dialog. Terapkan `:focus-visible` yang kontras dan jangan pernah menghapus outline fokus tanpa pengganti yang lebih jelas.
- **Target Sentuh & Pointer:** Semua tombol, tautan navigasi, dan kontrol kartu memiliki area klik minimal `44x44px` di layar sentuh dan `cursor: pointer` pada elemen aktif.
- **Semantik & Media:** Setiap gambar punya atribut `alt` deskriptif (atau `alt=""` jika dekoratif) serta dimensi/rasio eksplisit agar tidak memicu layout shift (CLS). Semua input memiliki label terlihat, dan tombol ikon wajib memiliki `aria-label`.
- **Aturan Aset (`antislop` R-23):** Aset di `META-INF/resources/icons/` (`favicon.svg`, `icon.png`, `empty-*.svg`) harus menggunakan placeholder geometris sederhana bertanda jelas atau mendapat persetujuan desain pengguna sebelum dibuat sebagai aset final. Dilarang memakai emoji dekoratif atau buzzword AI ("AI Powered", "Revolutionary", "Seamless", "Next Generation").

---

## 9. Konfigurasi, Environment Variables, dan Deployment

### 9.1 Environment Variables (`.env.example`)

| Variabel | Wajib | Default / Contoh | Keterangan |
| :--- | :--- | :--- | :--- |
| `DB_URL` | Ya | `jdbc:postgresql://localhost:5432/pbo2026_jajanku` | URL koneksi PostgreSQL |
| `DB_USER` | Ya | `postgres` | Username PostgreSQL |
| `DB_PASS` | Ya | `(kosong di .env.example)` | Password PostgreSQL |
| `APP_COOKIE_SECRET` | Ya | `(string acak >= 32 karakter)` | Secret penanda tangan cookie `jajanku_auth` |
| `COOKIE_SECURE` | Tidak | `false` (lokal HTTP), `true` (HTTPS prod) | Atribut `Secure` pada cookie |
| `APP_UPLOAD_DIR` | Tidak | `./uploads` | Direktori penyimpanan foto unggahan |
| `ANTHROPIC_API_KEY` | Tidak | `(kosong)` | Jika kosong, otomatis memakai fallback rule-based |
| `ANTHROPIC_MODEL` | Tidak | `claude-haiku-4-5` | ID model Anthropic (verifikasi sebelum M6) |
| `ANTHROPIC_BASE_URL` | Tidak | `https://api.anthropic.com/v1/messages` | Endpoint Anthropic Messages API |
| `AI_DAILY_QUOTA` | Tidak | `10` | Batas harian permintaan AI per user |
| `ROOT_USERNAME` | Tidak | `admin` | Seed user `ADMIN` saat startup |
| `ROOT_PASSWORD` | Tidak | `(isi di .env lokal)` | Password seed admin |
| `ROOT_FULLNAME` | Tidak | `Administrator JajanKu` | Nama lengkap seed admin |
| `SERVER_PORT` | Tidak | `8080` | Port HTTP aplikasi |

### 9.2 Konfigurasi Spring (`application.yaml` dan `application-test.yaml`)

- **`application.yaml`:**
  - Mengikat `spring.datasource` ke `${DB_URL}`, `${DB_USER}`, `${DB_PASS}`.
  - `server.servlet.session.cookie.name: JAJANKUSESSION` dan `http-only: true`, `same-site: lax`.
  - `spring.servlet.multipart.max-file-size: 4MB` dan `max-request-size: 5MB` (sedikit di atas batas 3 MB agar `FileStorage` dapat mengembalikan pesan validasi domain yang jelas sebelum ditolak container).
  - Mapping resource statis `/uploads/**` diarahkan ke `APP_UPLOAD_DIR`.
- **`application-test.yaml`:**
  - `jdbc:h2:mem:jajanku_test;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1` dengan driver `org.h2.Driver`.
  - `APP_COOKIE_SECRET` test tetap minimal 32 byte untuk unit/integration test.

### 9.3 Skrip Operasional dan Pipeline

- **`dev.ps1`:** Skrip PowerShell untuk pengembangan lokal Windows (memeriksa `.env`, menyiapkan folder upload, menjalankan `./mvnw spring-boot:run`).
- **`Jenkinsfile`:** Pipeline CI yang menjalankan `./mvnw clean verify` dengan Java 25 dan mengarsipkan laporan test serta JaCoCo.
- **`README.md`:** Panduan ringkas persiapan database `pbo2026_jajanku`, penyalinan `.env.example` ke `.env`, cara menjalankan aplikasi, dan cara menjalankan test.

---

## 10. Strategi Pengujian dan Kualitas

### 10.1 Unit Test

Mencerminkan struktur `main`, berjalan tanpa database eksternal atau browser:
- `domain`: seluruh invarian `Place` (trim, panjang nama/catatan, status `WISHLIST` menghapus `rating` & `visitedAt`, `VISITED` mewajibkan rating & tanggal <= hari ini), `PriceTier.of`, `Occasion`, `SortOption` (nilai `null` selalu di akhir), `PasswordHasher` (salt berbeda menghasilkan hash berbeda, `matches` valid/tidak valid).
- `usecase`: `AuthUseCase`, `PlaceUseCase` (batas 500 tempat, filter, sort, ownership, read-only admin), `UserUseCase` (ganti password wajib password lama), `RecommendationUseCase` (kuota harian, preview payload, fallback saat `AiUnavailableException` atau kuota habis). Gunakan repository in-memory dan `Clock` tetap.
- `adapter`: `TokenSigner` (tanda tangan valid, tamper ditolak, kadaluarsa ditolak), `FileStorage` (allowlist, magic bytes JPEG/PNG/WebP, tolak SVG/HTML, batas 3 MB, tolak path traversal `..`), `PlacePresenter`, `PromptBuilder` (memastikan field sensitif tidak ikut terkirim), `AiResponseParser` (JSON valid, markdown-wrapped JSON, JSON rusak/placeId palsu melempar `AiUnavailableException`), `RuleBasedRecommendationEngine`, `ClaudeRecommendationEngine` (dengan stub `AiHttpTransport`).

### 10.2 Integration Test

- `SchemaInitializer` dan seluruh `Jdbc*Repository` diuji terhadap H2 `MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE`:
  - Urutan tabel dan constraint (`CHECK`, `UNIQUE`, `FOREIGN KEY`).
  - `ON DELETE SET NULL` pada `recommendations.place_id` saat tempat makan dihapus.
  - Verifikasi query filter, urutan, dan persistensi data lintas instance repository.

### 10.3 UI Test (`karibu-testing-v24` 2.7.3)

- Menguji rendering dan interaksi view utama di level server-side Vaadin tanpa browser: guard login, redirect route admin untuk non-admin, tambah/edit/hapus tempat, filter list, mode rekomendasi, dan profil.

### 10.4 Uji UI Nyata di Browser

Jalankan pada aplikasi aktif (`./mvnw spring-boot:run`) menggunakan browser subagent atau Playwright MCP:
1. **Autentikasi & sesi:** Register user baru, logout, pastikan refresh tidak otomatis login, login ulang dengan "Ingat saya", refresh halaman dan pastikan sesi tetap aktif.
2. **Input cepat <= 30 detik:** Dari Dashboard klik "Catat Tempat Baru", isi hanya nama + kategori, simpan, pastikan langsung tampil di daftar.
3. **Edit, foto, dan zoom:** Edit tempat, unggah foto `.jpg`/`.png`, buka detail, klik foto untuk zoom, tekan `Escape` untuk menutup.
4. **Tandai dikunjungi & favorit:** Klik "Tandai sudah dikunjungi", isi rating, klik toggle favorit, pastikan angka di `DashboardView` ikut berubah.
5. **Filter URL, urutkan, & pagination:** Terapkan filter dan urutan di `/places`, refresh browser dan pastikan filter dari URL tetap aktif; jika data > 12, klik "Muat lebih banyak".
6. **Rekomendasi AI & fallback:** Jalankan mode `Dari Catatanku` dan `Ide Baru`, buka dialog "Lihat data yang dikirim ke AI" (pastikan tidak ada password/API key/username), simulasikan API key kosong atau gagal agar fallback rule-based tampil mulus dengan notice jelas, dan cek riwayat tersimpan.
7. **Admin read-only:** Login sebagai admin, buka `/users` dan `/users/:id/places`, pastikan daftar terbaca tanpa kontrol ubah/hapus.
8. **Responsif & konsol:** Ambil screenshot pada lebar `360 px`, `768 px`, dan `1280 px`; pastikan 0 error di console browser, 0 horizontal overflow, dan alur inti bisa diakses dengan keyboard (`Tab`, `Enter`, `Escape`).

### 10.5 Aturan JaCoCo (0.8.14)

- Scope wajib 100% (line/instruction dan branch coverage): seluruh paket di luar `**/framework/view/**` dan `**/framework/auth/**`.
- Dilarang menurunkan threshold JaCoCo atau menambah exclusion baru selain dua pola di atas.

---

## 11. Alur Kerja Build, Run, dan Git

- **Cek dependensi awal:** `./mvnw dependency:tree` (pastikan versi Spring Boot `4.1.2`, Vaadin `25.3.4`, Jackson 3 `tools.jackson`, H2, Karibu `2.7.3`, JaCoCo `0.8.14`).
- **Build dan verifikasi penuh:** `./mvnw clean verify` (kompilasi, seluruh unit + integration + Karibu test, serta cek JaCoCo 100%).
- **Jalankan lokal:** `./mvnw spring-boot:run` atau `./dev.ps1`.
- **Git workflow:** Kerjakan bertahap di branch `main` dengan commit kecil per milestone memakai format Conventional Commits (`chore:`, `feat:`, `test:`, `fix:`, `docs:`). Pastikan `git status` bersih di akhir dan semua deviasi/verifikasi tercatat di `docs/DECISIONS.md`.

---

## 12. Milestone Implementasi (M1 sampai M12)

| Milestone | Ruang lingkup | Bukti selesai & catatan |
| :--- | :--- | :--- |
| **M1** | Setup `pom.xml` (Spring Boot `4.1.2`, Vaadin `25.3.4`, JDBC, H2, Karibu, JaCoCo 100%), `.gitignore`, `.env.example`, `DotEnv`, `docs/DECISIONS.md` | `./mvnw dependency:tree` sesuai §3.1; keputusan penyesuaian `pom.xml` tercatat |
| **M2** | Layer `domain`: entity, enum, record model, exception, `PasswordHasher` (SHA-256 bersalt), interface repository & `IRecommendationEngine` | Unit test domain & `PasswordHasher` hijau 100% |
| **M3** | Layer `usecase`: `AuthUseCase`, `PlaceUseCase`, `UserUseCase`, `RecommendationUseCase` + `InMemory*Repository` | Unit test seluruh skenario bisnis & batas edge-case hijau 100% |
| **M4** | Keamanan & penyimpanan: `TokenSigner` (HMAC-SHA256), `FileStorage` (allowlist, magic bytes, 3 MB, anti-traversal), `PlacePresenter` | Unit test keamanan & formatting hijau 100% |
| **M5** | Persistensi JDBC: `SchemaInitializer`, `JdbcUserRepository`, `JdbcPlaceRepository`, `JdbcRecommendationRepository`, `application.yaml`, `application-test.yaml` | Integration test H2 mode PostgreSQL hijau 100%; **jalankan review kualitas & keamanan #1** |
| **M6** | Adapter AI: verifikasi docs Anthropic Messages API, lalu bangun `PromptBuilder`, `AiResponseParser`, `JdkAiHttpTransport`, `RuleBasedRecommendationEngine`, `ClaudeRecommendationEngine` | Unit test AI & fallback hijau 100%; verifikasi kontrak API dicatat di `docs/DECISIONS.md` |
| **M7** | Composition root & auth framework: `App.java`, `AppConfig.java`, `AuthSession.java`, `LoadingIndicatorInitListener`, mapping `/uploads/**` dengan `nosniff` | `./mvnw test-compile` & test auth/session hijau |
| **M8** | Design system & auth/layout UI: `styles.css` (Lumo tokens + palet terakota/kertas hangat), `MainLayout`, `LoginView`, `RegisterView`, `ProfileView`, `RouteNotFoundView`, `EmptyState`, `PageCard` | Test Karibu auth & profil hijau; **jalankan review kualitas & keamanan #2** |
| **M9** | UI utama tempat makan: `DashboardView`, `PlaceListView` (filter URL, sort, pagination 12/halaman), `PlaceCard`, `RatingStars`, `PlaceFormDialog` (dirty guard), `PlaceDetailDialog`, `ImagePreviewDialog` | Test Karibu CRUD & filter hijau; **jalankan review kualitas & keamanan #3** |
| **M10** | UI rekomendasi & admin: `RecommendationView` (2 mode, kuota, preview data ke AI, riwayat), `UsersView`, `UserPlacesView` (read-only) | Test Karibu rekomendasi & admin guard hijau |
| **M11** | Hardening & uji browser nyata: jalankan seluruh skenario §10.4, screenshot 360/768/1280 px, audit WCAG 2.2 AA & antislop Delivery Gate | 0 console error, 0 overflow, seluruh checklist §10.4 lulus; **jalankan review kualitas & keamanan #4** |
| **M12** | Finalisasi operasional & rilis: `dev.ps1`, `Jenkinsfile`, `README.md`, cek akhir `./mvnw clean verify` & `./mvnw spring-boot:run` dengan PostgreSQL nyata, verifikasi working tree bersih | `./mvnw clean verify` hijau (JaCoCo 100%), aplikasi berjalan normal, `git status` bersih |

---

## 13. Acceptance Criteria dan Checklist Rilis

Aplikasi dinyatakan selesai dan siap serah terima hanya jika **seluruh** poin berikut berstatus **Lulus**:

### Fungsional & Domain
- [ ] Register, login, logout, dan "ingat saya" bekerja; sesi tetap aktif saat halaman di-refresh dan tidak otomatis login ulang setelah logout.
- [ ] Seed akun `ADMIN` dari `ROOT_*` berjalan idempotent saat startup.
- [ ] Pengguna dapat menambah tempat baru dengan hanya nama + kategori dalam <= 30 detik.
- [ ] Perubahan status ke `WISHLIST` otomatis menghapus `rating` dan `visitedAt`; status `VISITED` mewajibkan rating 1 sampai 5 dan tanggal kunjungan <= hari ini.
- [ ] Filter, pencarian keyword, pengurutan (`SortOption`), tombol cepat "Tandai sudah dikunjungi", toggle favorit, dan pagination "Muat lebih banyak" (12 kartu) berfungsi dan filter tersimpan di URL.
- [ ] Batas maksimum 500 tempat per pengguna ditegakkan di use case.
- [ ] Profil pengguna dapat mengubah nama, foto profil, dan password (wajib verifikasi password lama).
- [ ] `ADMIN` dapat melihat daftar pengguna dan tempat mereka secara read-only; non-admin ditolak.

### Rekomendasi AI & Fallback
- [ ] Mode `FROM_COLLECTION` dan `EXPLORE` menghasilkan saran relevan dan tersimpan ke riwayat rekomendasi.
- [ ] Jika `ANTHROPIC_API_KEY` kosong, API error/timeout, atau kuota harian habis, fallback `RuleBasedRecommendationEngine` tetap mengembalikan hasil beserta notice yang jelas.
- [ ] Indikator sisa kuota AI harian dan fitur "Lihat data yang dikirim ke AI" tersedia dan akurat.

### Keamanan
- [ ] Cookie `jajanku_auth` memakai HMAC-SHA256 (`TokenSigner`), `HttpOnly`, `SameSite=Lax`, verifikasi constant-time, dan secret minimal 32 byte.
- [ ] `PasswordHasher` memakai SHA-256 bersalt acak 16 byte dan perbandingan constant-time.
- [ ] `FileStorage` memvalidasi ekstensi + magic bytes (JPG/PNG/WebP), menolak SVG/HTML, batas 3 MB, nama UUID, anti path-traversal, dan `/uploads/**` mengirim `X-Content-Type-Options: nosniff`.
- [ ] Pengguna tidak dapat melihat, mengubah, atau menghapus tempat milik pengguna lain (`ForbiddenException`).
- [ ] Tidak ada secret (`.env`, API key, cookie secret, password) yang ter-commit, tercatat di log, atau tampil di UI/payload prompt AI.

### Arsitektur & Pengujian
- [ ] Dependency rule terpenuhi (`domain` dan `usecase` bebas import Vaadin, Spring UI, `javax.sql`, `java.net.http`); seluruh wiring terpusat di `AppConfig`.
- [ ] `./mvnw clean verify` hijau dengan **JaCoCo 100%** di luar `**/framework/view/**` dan `**/framework/auth/**` tanpa penurunan threshold atau exclusion tambahan.
- [ ] Uji integrasi H2 mode PostgreSQL dan Karibu Testing hijau.

### UI/UX & Aksesibilitas
- [ ] Seluruh teks UI dan pesan error berbahasa Indonesia yang alami, bebas dari istilah domain Cashflow, bebas emoji dekoratif, dan bebas karakter em dash (`\u2014`).
- [ ] Empty state, loading state, dan error state tersedia pada setiap layar data.
- [ ] Tampilan diuji pada lebar `360 px`, `768 px`, dan `1280 px` (berlaku sampai `1920 px`) dengan 0 horizontal overflow, 0 console error, kontras WCAG 2.2 AA, target klik >= 44 px, dan navigasi keyboard penuh.

### Build & Git
- [ ] Aplikasi berhasil dijalankan dengan `./mvnw spring-boot:run` dan data bertahan setelah restart PostgreSQL.
- [ ] Seluruh deviasi dan verifikasi tercatat di `docs/DECISIONS.md`; commit rapi di `main`; working tree bersih.
