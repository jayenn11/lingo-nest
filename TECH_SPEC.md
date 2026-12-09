# TECH_SPEC.md - Skema Basis Data Multi-Bahasa & Fitur Utama "LingoNest"

## 1. Skema 8 Koleksi Cloud Firestore (Extensible Multi-Language)

1. **`users`**
   - `user_id` (String, UID Firebase Auth)
   - `nama` (String)
   - `email` (String)
   - `active_language_id` (String, default `"lang_en"`)
   - `total_xp` (Long)
   - `streak_days` (Int)
   - `created_at` (Timestamp)

2. **`languages`** (Kunci fleksibilitas multi-bahasa)
   - `language_id` (String, contoh: `"lang_en"`, siap ditambah `"lang_ko"`, `"lang_ja"`)
   - `nama` (String, contoh: `"Bahasa Inggris"`)
   - `native_name` (String, contoh: `"English"`)
   - `locale_code` (String, contoh: `"en-US"`)
   - `flag_emoji` (String, contoh: `"🇺🇸"`)
   - `level_count` (Int)
   - `is_active` (Boolean — aktifkan `"lang_en"`, siapkan `"lang_ja"` & `"lang_ko"` berstatus `is_active = false` sebagai preview *Coming Soon*)

3. **`modules`** (Bab / Topik Pembelajaran)
   - `module_id` (String)
   - `language_id` (String, FK ke `languages`)
   - `judul` (String, contoh: `"Daily Greetings"`, `"Campus & Study"`, `"Food & Ordering"`, `"Travel & Directions"`)
   - `deskripsi` (String)
   - `tingkat` (String: `"Pemula"`, `"Menengah"`, `"Lanjutan"`)
   - `urutan` (Int)
   - `icon_name` (String)

4. **`vocabularies`** (Materi Flashcards & Audio Pengucapan)
   - `vocab_id` (String)
   - `module_id` (String, FK)
   - `language_id` (String, FK)
   - `target_text` (String, contoh: `"Good morning"`)
   - `phonetic_or_romanization` (String, contoh: `"/ɡʊd ˈmɔːr.nɪŋ/"`)
   - `translation` (String, contoh: `"Selamat pagi"`)
   - `example_sentence` (String)
   - `example_translation` (String)
   - `audio_url` (String, opsional — kosong berarti pakai Android TTS)

5. **`quizzes`** (Soal Kuis Interaktif per Modul)
   - `quiz_id` (String)
   - `module_id` (String, FK)
   - `language_id` (String, FK)
   - `pertanyaan` (String)
   - `options` (List<String>, 4 pilihan jawaban)
   - `correct_index` (Int)
   - `explanation` (String, penjelasan singkat setelah menjawab)
   - `xp_reward` (Int, default `15`)

6. **`speaking_prompts`** (Latihan Berbicara / Speech Recognition)
   - `prompt_id` (String)
   - `module_id` (String, FK)
   - `language_id` (String, FK)
   - `target_sentence` (String)
   - `phonetic_or_romanization` (String)
   - `translation` (String)
   - `audio_url` (String, opsional)

7. **`user_progress`** (Pelacakan Kemajuan & Evaluasi Peningkatan)
   - `progress_id` (String, format `"{user_id}_{module_id}"`)
   - `user_id` (String, FK)
   - `language_id` (String, FK)
   - `module_id` (String, FK)
   - `mastered_vocab_ids` (List<String>)
   - `best_quiz_score` (Int, 0–100)
   - `best_speaking_score` (Int, 0–100)
   - `completed_at` (Timestamp?)

8. **`study_groups`** & Sub-koleksi **`messages`** (Fitur Sosial Belajar Kelompok)
   - `group_id` (String), `nama_grup` (String), `deskripsi` (String), `language_id` (String), `member_ids` (List<String>)
   - Sub-koleksi `messages`: `message_id`, `sender_id`, `sender_name`, `text`, `shared_vocab` (opsional), `timestamp`

## 2. Alur 4 Tab Navigasi & Fitur Utama
1. **Tab 1 — Belajar (`HomeFragment`):** Pemilih bahasa aktif (dengan tampilan *Coming Soon* untuk Jepang/Korea agar terlihat kesiapan multi-bahasanya), ringkasan XP & progres keseluruhan, serta daftar kartu Modul Interaktif. Dari tiap modul pengguna bisa memilih 3 mode: **Flashcards**, **Kuis Interaktif**, atau **Latihan Berbicara**.
2. **Tab 2 — Latihan Suara (`SpeakingHubFragment`):** Akses cepat latihan pengucapan (*Speech Recognition* + `TextToSpeech` model suara + evaluasi akurasi per kata).
3. **Tab 3 — Grup Belajar (`GroupFragment`):** Fitur sosial belajar kelompok (*real-time chat* berbagi kosakata + **Leaderboard XP** antar pengguna untuk mengukur keterlibatan).
4. **Tab 4 — Profil & Evaluasi (`ProfileFragment`):** Ringkasan kemajuan belajar (jumlah kosakata dikuasai, rata-rata skor kuis & berbicara), fitur **Evaluasi / Umpan Balik Pengguna**, serta Logout.