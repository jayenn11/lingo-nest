# AGENTS.md - Standar Pengembangan "LingoNest" (Aplikasi Belajar Bahasa Asing Fleksibel)

## 1. Visi & Tumpukan Teknologi
- **Nama Aplikasi:** LingoNest (Aplikasi Edukasi Pembelajaran Bahasa Asing Berbasis Android & Firebase — Studi Kasus 4 DPPL, dirancang modular & ekstensibel untuk penggunaan jangka panjang keluarga).
- **Tech Stack:** Android Native (Kotlin, Min SDK 24, Target SDK 34/35), XML Layout + ViewBinding, Material Design 3, Arsitektur MVVM (`ViewModel` + `StateFlow`) + Repository Pattern, Firebase Authentication, Cloud Firestore (dengan *Offline Persistence*), Android `TextToSpeech` (TTS), dan Android `SpeechRecognizer` (STT).
- **Struktur Paket:**
  - `data/model` (Entitas data multi-bahasa)
  - `data/repository` (Akses Firestore & abstraksi data)
  - `data/seeder` (Pengisi kurikulum awal idempoten)
  - `utils/speech` (`TtsManager`, `SpeechRecognitionHelper`, `PronunciationEvaluator`)
  - `ui/auth`, `ui/home`, `ui/flashcard`, `ui/quiz`, `ui/speaking`, `ui/group`, `ui/profile`

## 2. Prinsip Ekstensibilitas (Wajib Diterapkan)
- **Zero Hardcoded Language:** Seluruh kurikulum, kode *locale* TTS/STT (`en-US`, siap untuk `ja-JP`, `ko-KR`, dll.), dan tingkat kesulitan harus dibaca dinamis dari koleksi `languages` & `modules` di Firestore.
- **Dukungan Non-Latin Ready:** Setiap kosakata & kalimat latihan wajib memisahkan `target_text`, `phonetic_or_romanization`, `translation`, dan `locale_code` agar siap mendukung Hangul, Kana/Kanji, atau aksara lain di pembaruan mendatang.
- **Audio Hybrid:** `TtsManager` mendukung pemutaran `audio_url` opsional jika terisi, dengan *fallback* otomatis ke Android `TextToSpeech` berdasarkan `locale_code`.
- **Speech Recognition Aman di Emulator:** Tangani izin `RECORD_AUDIO` secara aman. Sediakan *PronunciationEvaluator* (perbandingan kata berbasis token + skor persentase + sorotan kata benar/salah) serta tombol **Mode Simulasi / Input Teks** sebagai cadangan (*fallback*) apabila mikrofon emulator bermasalah atau lingkungan bising.

## 3. Standar UI/UX (Material Design 3)
- **Palet Warna Resmi (Wajib di Seluruh Tahap):**
  - Background Canvas: `#F9F7F7`
  - Surface / Card: `#FFFFFF` (stroke `#DBE2EF`, `cardElevation = 1dp`, tanpa tint ungu Material 3)
  - Primary Container / Soft Accent / Chip Background: `#DBE2EF`
  - Primary (Tombol Utama, Indikator Aktif, Ikon): `#3F72AF`
  - Deep Navy (Header Branding, Teks Utama, Aksen Gelap): `#112D4E`
  - Secondary Text: `#52657D`
  - Semantic Success (Sudah Hafal / Benar): `#1E7E5A` (container `#E8F5EF`)
  - Semantic XP / Gold: `#C98A1A` (container `#FDF6E7`)
  - Semantic Error: `#C0392B` (container `#FDECEC`)
- **Interaksi Responsif:** Animasi balik kartu (*3D Flip Animation*) pada Flashcards, *progress bar* modul yang jelas, umpan balik instan pada kuis (hijau/merah), serta *BottomNavigationView* 4 tab utama.
- **Bahasa Antarmuka:** Seluruh instruksi dan navigasi menggunakan Bahasa Indonesia yang ramah; konten materi mengikuti bahasa target yang sedang aktif.

## 4. Aturan Safe Area, Edge-to-Edge, & Kontras Status Bar (WAJIB DI SETIAP LAYAR)
- **Safe Area Wajib via `utils/UiInsetsExt.kt`:** Setiap `Activity` dan `Fragment` WAJIB menangani `WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()` menggunakan helper `UiInsetsExt.kt` — **DILARANG** menaruh teks, header konten, atau toolbar menempel langsung di tepi atas layar tanpa inset padding.
- **Kontras Ikon Status Bar:** Layar dengan header gelap (`#112D4E`) wajib mengatur ikon status bar menjadi **PUTIH** (`setStatusBarIconStyle(isLightBackground = false)`); layar dengan header terang (`#F9F7F7` / `#FFFFFF`) wajib mengatur ikon status bar menjadi **GELAP** (`setStatusBarIconStyle(isLightBackground = true)`).
- **Tombol Horizontal Anti-Terpotong:** Seluruh tombol aksi horizontal wajib menggunakan `maxLines = 1` dengan padding dan ukuran teks proporsional agar label tombol tidak pernah terpotong atau pecah menjadi 2 baris.