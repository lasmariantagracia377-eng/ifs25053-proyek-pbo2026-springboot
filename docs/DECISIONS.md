# Catatan Keputusan Teknis & Arsitektur (DECISIONS.md)

Dokumen ini mencatat seluruh keputusan implementasi, deviasi dari proyek referensi, hasil verifikasi API/dependensi, dan alasan desain UI untuk **JajanKu**.

## 1. Penamaan Proyek & Lingkungan
- **Workspace aktif:** Menggunakan `ifs25053-proyek-pbo2026-springboot` dengan base package `org.delcom.ifs25053proyekpbo2026springboot` sesuai `pom.xml` bawaan repo (menggantikan prefix contoh `ifs25014` pada draft awal).
- **Penyesuaian Spring Boot di `pom.xml`:** `pom.xml` awal repo menggunakan `spring-boot-starter-parent` `4.2.0`. Disesuaikan ke `4.1.2` sesuai kunci versi §3.1 PRD dan kompatibilitas Vaadin `25.3.4`.
- **JDK:** Lingkungan lokal memakai JDK 26 (`jdk-26.0.2.1`) dengan target kompilasi `--release 25` (`java.version=25`).

## 2. Verifikasi API & Library
- **JSON (Jackson 3):** Terverifikasi pada classpath melalui Spring Boot 4.1.2 (`tools.jackson.databind.ObjectMapper` dan `tools.jackson.databind.JsonNode`, bukan `com.fasterxml.jackson`).
- **Vaadin 25.3.4:** Terverifikasi di jar cache (`flow-server-25.3.5.jar`, `vaadin-lumo-theme-25.3.4.jar`, `vaadin-upload-flow-25.3.4.jar`):
  - `Lumo.STYLESHEET` untuk `@StyleSheet` di `AppShellConfigurator`.
  - `UploadHandler.inMemory((UploadMetadata meta, byte[] data) -> ...)` untuk unggahan foto di `Upload`.
  - `AppLayout.addToNavbar(boolean, Component...)` dan `addToDrawer(Component...)`.
- **Anthropic Messages API:** Terverifikasi untuk endpoint `https://api.anthropic.com/v1/messages`, header `x-api-key`, `anthropic-version: 2023-06-01`, `content-type: application/json`, dan model default `claude-haiku-4-5` (dapat dioverride lewat `ANTHROPIC_MODEL` dan `ANTHROPIC_BASE_URL`).

## 3. Deviasi Keamanan & Kualitas dari Referensi (§2.2)
1. **Cookie bertanda tangan:** `jajanku_auth` memakai format `v1.<uid>.<expEpoch>.<sig>` (HMAC-SHA256 di `TokenSigner`) dengan secret minimal 32 byte (`APP_COOKIE_SECRET`), `HttpOnly`, `SameSite=Lax`, `Secure` opsional via `COOKIE_SECURE`, serta pengecekan `MessageDigest.isEqual`.
2. **Salted SHA-256:** `PasswordHasher` memakai format `sha256$<saltHex>$<hashHex>` dengan salt 16 byte `SecureRandom` dan perbandingan `MessageDigest.isEqual`.
3. **Upload aman:** `FileStorage` hanya mengizinkan `jpg`, `jpeg`, `png`, `webp` dengan validasi magic bytes, batas 3 MB, penamaan UUID, anti path-traversal pada `resolve()`, dan header `X-Content-Type-Options: nosniff` pada `/uploads/**`.
4. **Pemisahan gaya:** Desain melalui token CSS dan class di `styles.css` (bukan `getStyle().set(...)` berulang di view).
5. **Skala data:** Filter dieksekusi di use case, UI membatasi 12 kartu per halaman ("Muat lebih banyak"), dan batas 500 tempat per user.
6. **Validasi & Password:** Password minimal 4 karakter (kompatibel uji modul) dengan indikator kekuatan non-blocking; ganti password wajib verifikasi password lama; validasi inline memakai Vaadin `Binder`.

## 4. Keputusan Desain UI (`antislop` + `ponytail`)
- **Design Read:** Personal culinary log and meal-decision web app for Indonesian students and office workers on mobile and desktop, warm neighborhood food-notebook style, dial `ENERGY 2 / RHYTHM 2 / MOTION 1`.
- **Palet:** Kertas Hangat (`#FAF7F2`), Permukaan Putih (`#FFFFFF`), Sekunder (`#F1EAE0`), Teks Espresso (`#1F1A17`), Teks Sekunder (`#5C5149`), Aksen Terakota Sambal (`#B5451B`).
- **Aset SVG:** Menggunakan ikon geometris sederhana di `META-INF/resources/icons/` sebagai placeholder jujur dan fungsional sesuai antislop R-23.

## 5. Penyelarasan Jenkinsfile, SonarQube, dan Vaadin Production Build
- **`application.yaml` dan pemindaian route Vaadin 25:** Menghapus `vaadin.allowed-packages` karena di Vaadin 25.3.4 dengan multi-package setup pembatasan tersebut menyebabkan `RouteServletContextListener` melaporkan `"No views found"` dan rute gagal terdaftar. Tanpa `vaadin.allowed-packages`, seluruh 8 view `@Route` dan `RouteNotFoundView` terdeteksi otomatis.
- **`Upload` API non-deprecated:** Mengganti `Upload.setAcceptedFileTypes(...)` (deprecated di Vaadin 25) ke `setAcceptedMimeTypes(...)` dan `setAcceptedFileExtensions(...)` di `PlaceFormDialog` dan `ProfileView`.
- **Kesesuaian `Jenkinsfile` (`-Pproduction`) & `sonar-project.properties`:**
  - `pom.xml` menambahkan plugin `spring-boot-maven-plugin` (`excludeDevtools=true`, mengecualikan `vaadin-dev`), `maven-surefire-plugin` eksplisit, goal `report` JaCoCo pada fase `test` agar `target/site/jacoco/jacoco.xml` tersedia tepat setelah test untuk `sonar-scanner`, profil `production` dengan `vaadin-maven-plugin:build-frontend` (`forceProductionBuild=true`, `optimizeBundle=true`, `reactEnable=false`, `eagerServerLoad=true`), dan check 100% pada lima counter (`INSTRUCTION`, `BRANCH`, `LINE`, `METHOD`, `CLASS`) dengan eksklusi tetap `**/framework/view/**` dan `**/framework/auth/**` (selaras dengan `sonar.coverage.exclusions`).
  - `.gitignore` mengecualikan artefak frontend hasil build Vaadin (`src/main/frontend/`, `node_modules/`, `package*.json`, `vite.config.*`, `tsconfig.json`, `types.d.ts`, `.vaadin/`), output CI (`latest-app.zip`, `app.jar`, `trivy-results.sarif`, `.trivy-cache/`, `.scannerwork/`), dan folder unggahan lokal/uji (`uploads/`).
- **Fallback Uji UI (§0.3 PRD):** Koneksi Chrome DevTools remote debugging tidak tersedia di lingkungan host (`DevToolsActivePort` tidak ditemukan), dan `psql` lokal tanpa password interaktif gagal otentikasi (`fe_sendauth`). Sesuai §0.3 PRD, verifikasi UI dijalankan melalui suite Karibu Testing (`AuthAndProfileViewsTest`, `PlacesAndDashboardViewsTest`, `RecommendationAndAdminViewsTest`) serta verifikasi startup server live H2 mode PostgreSQL (`Application running at http://localhost:8080/`), sementara verifikasi PostgreSQL kredensial lokal dan Anthropic API nyata dicatat sebagai lingkup yang perlu diuji saat deployment/kredensial tersedia.
- **Penyelarasan Variabel `.env` dan Dual AI Provider:** `application.yaml` dan `AppConfig` menerima variabel `.env` standar pengguna (`APP_PORT`, `DB_HOST`, `DB_PORT`, `DB_DATABASE`, `DB_USERNAME`, `DB_PASSWORD`, `ROOT_USERNAME`, `ROOT_PASSWORD`, `UPLOAD_DIR`, `OPENAI_ENDPOINT`, `OPENAI_KEY`, `OPENAI_MODEL`) dengan fallback ke nama variabel sebelumnya. `ClaudeRecommendationEngine` dan `AiResponseParser` mendukung endpoint OpenAI-compatible Chat Completions (`POST {OPENAI_ENDPOINT}/chat/completions`, header `Authorization: Bearer`, envelope `choices[0].message.content`) selain Anthropic Messages API (`.../messages`).
