# JajanKu: Catatan Tempat Makan Favorit & Rekomendasi Berbasis AI

Aplikasi web berbasis Spring Boot 4.1.2, Vaadin 25.3.4, dan JDBC PostgreSQL dengan Clean Architecture untuk mencatat tempat makan favorit dan mendapatkan rekomendasi makan harian.

## Prasyarat

- Java 25 (atau lebih baru dengan target kompilasi 25)
- PostgreSQL (database `pbo2026_jajanku`)
- Maven Wrapper (`mvnw` / `mvnw.cmd`)

## Konfigurasi Awal

1. Buat database PostgreSQL:
   ```sql
   CREATE DATABASE pbo2026_jajanku;
   ```
2. Salin `.env.example` menjadi `.env`, lalu sesuaikan nilai `APP_PORT`, `DB_HOST`, `DB_PORT`, `DB_DATABASE`, `DB_USERNAME`, `DB_PASSWORD`, `ROOT_USERNAME`, `ROOT_PASSWORD`, `UPLOAD_DIR`, dan opsional `OPENAI_ENDPOINT`, `OPENAI_KEY`, `OPENAI_MODEL`:
   ```powershell
   Copy-Item .env.example .env
   ```

## Menjalankan Aplikasi

Pada Windows PowerShell:
```powershell
.\dev.ps1
```
Atau langsung menggunakan Maven Wrapper:
```bash
./mvnw spring-boot:run
```
Aplikasi tersedia pada `http://localhost:8080`. Jika `OPENAI_KEY` (atau `ANTHROPIC_API_KEY`) dikosongkan, rekomendasi otomatis memakai mesin aturan lokal (`RuleBasedRecommendationEngine`).

## Pengujian dan Coverage

```bash
./mvnw clean verify
```
Seluruh unit test, integration test (H2 mode PostgreSQL), Karibu UI test, serta pemeriksaan JaCoCo 100% LINE dan BRANCH (di luar `**/framework/view/**` dan `**/framework/auth/**`) akan dijalankan.
