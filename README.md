# LingoNest — Aplikasi Pembelajaran Bahasa Asing Berbasis Android & Firebase

Aplikasi edukasi pembelajaran bahasa asing berbasis Android Native (**Kotlin**) dan **Firebase** yang dikembangkan untuk **Studi Kasus 4 — Tugas 5 Deployment Berbasis Android** pada mata kuliah **Deployment & Pemeliharaan Perangkat Lunak (DPPL)**. Dirancang dengan arsitektur modular (*data-driven* & *multi-language ready*) agar mudah dikembangkan dalam jangka panjang untuk kebutuhan belajar mandiri maupun keluarga.

## Identitas Proyek
- **Mata Kuliah:** Deployment & Pemeliharaan Perangkat Lunak (DPPL)
- **Dosen Pengampu:** Dr. Yiyi Supendi, S.Kom., M.T.
- **Pengembang:** Fajar Try Sutrasno (`41155050210053` — Kelas C, Teknik Informatika, Universitas Langlangbuana)

---

## Teknologi & Arsitektur
- **Platform & Bahasa:** Android Native (Kotlin, Min SDK 24 / Android 7.0, Target SDK 34/35)
- **Arsitektur:** MVVM (`ViewModel` + `StateFlow`) + Repository Pattern
- **UI/UX:** XML Layout + ViewBinding, Material Design 3 (Palet Navy–Steel Blue `#112D4E`, `#3F72AF`, `#DBE2EF`, `#F9F7F7`), dan pengelolaan permanen *Edge-to-Edge WindowInsets* (`UiInsetsExt`)
- **Autentikasi & Basis Data:** Firebase Authentication (Email/Password) & Cloud Firestore (*Offline Persistence*)
- **Audio & Pengenalan Suara:** Android `TextToSpeech` (Audio Hybrid dengan dukungan `audio_url` opsional), Android `SpeechRecognizer` API, dan `PronunciationEvaluator`

---

## Fitur Utama
1. **Autentikasi & Pemilih Bahasa Dinamis:** Login/Registrasi via Firebase Auth dan pemilih bahasa dinamis dari Firestore (Bahasa Inggris aktif penuh; Bahasa Jepang & Korea tersedia sebagai pratinjau *Segera Hadir*).
2. **4 Modul Pembelajaran Terstruktur:** *Daily Greetings*, *Campus & Study*, *Food & Ordering*, dan *Travel & Directions* (total 32 kosakata berfonetik IPA, 20 soal kuis, dan 16 kalimat latihan berbicara).
3. **Mode Flashcards 3D Flip & Audio Pengucapan:** Animasi balik kartu 3D (`rotationY`), pelafalan suara kecepatan normal (0,95x) dan pelan (0,7x), contoh kalimat, serta pelacakan penguasaan kosakata (`+5 XP`).
4. **Mode Kuis Interaktif:** Pilihan ganda dengan umpan balik warna instan, kotak penjelasan materi, dan penyimpanan skor terbaik per modul.
5. **Mode Latihan Berbicara (`SpeechRecognizer`):** Latihan pelafalan dengan evaluasi kecocokan per kata (hijau/merah), persentase akurasi, hub akses cepat skor berbicara, serta **Mode Simulasi (Ketik Ucapan)** sebagai cadangan.
6. **Fitur Sosial Grup Belajar & Papan Peringkat:** Obrolan kelompok *real-time*, fitur berbagi kartu kosakata langsung ke ruang obrolan, dan *Leaderboard* XP antar pengguna.
7. **Analitik Kemajuan & Evaluasi Pengguna:** Grid 2×2 metrik kemajuan belajar (Total XP, Kosakata Dikuasai, Rerata Kuis, Rerata Bicara) serta *Bottom Sheet* Evaluasi Pengalaman Belajar (bintang vektor kustom, *quick feedback chips*, dan komentar) yang tersimpan ke Firestore.

---

## Struktur Database (9 Koleksi Cloud Firestore)
| Koleksi                       | Deskripsi & Fungsi                                                                          |
| :---------------------------- | :------------------------------------------------------------------------------------------ |
| `users`                       | Profil pelajar, bahasa aktif, akumulasi `total_xp`, dan sumber *Leaderboard*                |
| `languages`                   | Daftar bahasa dinamis (`en-US` aktif; `ja-JP` & `ko-KR` pratinjau)                          |
| `modules`                     | Bab pembelajaran terurut per bahasa                                                         |
| `vocabularies`                | Materi *Flashcards* (`target_text`, `phonetic_or_romanization`, `translation`, `audio_url`) |
| `quizzes`                     | Bank soal kuis pilihan ganda beserta kunci jawaban dan penjelasan                           |
| `speaking_prompts`            | Daftar kalimat target latihan berbicara                                                     |
| `user_progress`               | Progres penguasaan kosakata, skor kuis terbaik, dan skor bicara terbaik per modul           |
| `study_groups` (+ `messages`) | Ruang belajar kelompok dan sub-koleksi pesan obrolan *real-time*                            |
| `user_evaluations`            | Hasil evaluasi peningkatan kemampuan bahasa dan keterlibatan pengguna                       |

---

## Cara Menjalankan Proyek
1. **Clone repositori:**
   ```bash
   git clone [https://github.com/jayenn11/lingo-nest.git](https://github.com/jayenn11/lingo-nest.git)
   ```
2. **Konfigurasi Firebase:**
   - Buat proyek pada [Firebase Console](https://console.firebase.google.com/) dan daftarkan aplikasi Android dengan package name `com.jayen.lingonest`.
   - Aktifkan **Authentication (Email/Password)** dan **Cloud Firestore Database**.
   - Unduh berkas `google-services.json` dan letakkan di `app/google-services.json`.
3. **Jalankan di Android Studio & Emulator:**
   - Buka proyek di Android Studio dan tunggu **Gradle Sync** selesai.
   - Untuk menguji fitur *Speech Recognition* di Emulator, buka **Extended Controls (`...`) → Microphone** lalu aktifkan **Virtual microphone uses host audio input**.
   - Jalankan aplikasi (`Run ▶`). `CurriculumSeeder` akan otomatis mengisi kurikulum awal saat koleksi Firestore masih kosong.
4. **Pengujian & Build APK:**
   ```bash
   ./gradlew testDebugUnitTest
   ./gradlew assembleDebug
   ```
   Berkas APK dihasilkan pada `app/build/outputs/apk/debug/app-debug.apk`.