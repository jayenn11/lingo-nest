package com.example.lingonest.data.seeder

import android.util.Log
import com.example.lingonest.data.model.GroupMessage
import com.example.lingonest.data.model.Language
import com.example.lingonest.data.model.LearningModule
import com.example.lingonest.data.model.QuizQuestion
import com.example.lingonest.data.model.SpeakingPrompt
import com.example.lingonest.data.model.StudyGroup
import com.example.lingonest.data.model.Vocabulary
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await

object CurriculumSeeder {

    private const val TAG = "Seeder"
    private const val MAX_BATCH_OPERATIONS = 400
    private val seedMutex = Mutex()

    @Volatile
    private var isSeedChecked = false

    const val COLLECTION_LANGUAGES = "languages"
    const val COLLECTION_MODULES = "modules"
    const val COLLECTION_VOCABULARIES = "vocabularies"
    const val COLLECTION_QUIZZES = "quizzes"
    const val COLLECTION_SPEAKING_PROMPTS = "speaking_prompts"
    const val COLLECTION_STUDY_GROUPS = "study_groups"
    const val SUBCOLLECTION_MESSAGES = "messages"

    suspend fun seedIfEmpty(firestore: FirebaseFirestore = FirebaseFirestore.getInstance()) {
        if (isSeedChecked) return

        seedMutex.withLock {
            if (isSeedChecked) return

            val existingLanguages = firestore.collection(COLLECTION_LANGUAGES)
                .limit(1)
                .get()
                .await()

            if (!existingLanguages.isEmpty) {
                isSeedChecked = true
                Log.d(TAG, "Kurikulum sudah tersedia di Firestore, seeding dilewati.")
                return
            }

            val operations = mutableListOf<Pair<DocumentReference, Any>>()

            val languages = getInitialLanguages()
            languages.forEach { lang ->
                operations += firestore.collection(COLLECTION_LANGUAGES).document(lang.language_id) to lang
            }

            val modules = getInitialModules()
            modules.forEach { module ->
                operations += firestore.collection(COLLECTION_MODULES).document(module.module_id) to module
            }

            val vocabularies = getInitialVocabularies()
            vocabularies.forEach { vocab ->
                operations += firestore.collection(COLLECTION_VOCABULARIES).document(vocab.vocab_id) to vocab
            }

            val quizzes = getInitialQuizzes()
            quizzes.forEach { quiz ->
                operations += firestore.collection(COLLECTION_QUIZZES).document(quiz.quiz_id) to quiz
            }

            val speakingPrompts = getInitialSpeakingPrompts()
            speakingPrompts.forEach { prompt ->
                operations += firestore.collection(COLLECTION_SPEAKING_PROMPTS).document(prompt.prompt_id) to prompt
            }

            val studyGroups = getInitialStudyGroups()
            val welcomeMessages = getInitialWelcomeMessages()
            studyGroups.forEach { group ->
                val groupRef = firestore.collection(COLLECTION_STUDY_GROUPS).document(group.group_id)
                operations += groupRef to group
                welcomeMessages[group.group_id]?.let { msg ->
                    operations += groupRef.collection(SUBCOLLECTION_MESSAGES).document(msg.message_id) to msg
                }
            }

            operations.chunked(MAX_BATCH_OPERATIONS).forEach { chunk ->
                val batch = firestore.batch()
                chunk.forEach { (docRef, payload) ->
                    batch.set(docRef, payload)
                }
                batch.commit().await()
            }

            isSeedChecked = true
            Log.d(
                TAG,
                "Seeding kurikulum berhasil: ${languages.size} bahasa, ${modules.size} modul, " +
                    "${vocabularies.size} kosakata, ${quizzes.size} kuis, " +
                    "${speakingPrompts.size} latihan bicara, ${studyGroups.size} grup belajar."
            )
        }
    }

    fun getInitialLanguages(): List<Language> = listOf(
        Language(
            language_id = "lang_en",
            nama = "Bahasa Inggris",
            native_name = "English",
            locale_code = "en-US",
            flag_emoji = "\uD83C\uDDFA\uD83C\uDDF8",
            level_count = 4,
            is_active = true
        ),
        Language(
            language_id = "lang_ja",
            nama = "Bahasa Jepang",
            native_name = "日本語",
            locale_code = "ja-JP",
            flag_emoji = "\uD83C\uDDEF\uD83C\uDDF5",
            level_count = 0,
            is_active = false
        ),
        Language(
            language_id = "lang_ko",
            nama = "Bahasa Korea",
            native_name = "한국어",
            locale_code = "ko-KR",
            flag_emoji = "\uD83C\uDDF0\uD83C\uDDF7",
            level_count = 0,
            is_active = false
        )
    )

    fun getInitialModules(): List<LearningModule> = listOf(
        LearningModule(
            module_id = "mod_en_greetings",
            language_id = "lang_en",
            judul = "Daily Greetings",
            deskripsi = "Pelajari sapaan sehari-hari, perkenalan diri, dan ungkapan sopan santun dasar.",
            tingkat = "Pemula",
            urutan = 1,
            icon_name = "ic_greetings"
        ),
        LearningModule(
            module_id = "mod_en_campus",
            language_id = "lang_en",
            judul = "Campus & Study",
            deskripsi = "Kosakata dan kalimat praktis untuk aktivitas perkuliahan, tugas, dan diskusi kelas.",
            tingkat = "Pemula",
            urutan = 2,
            icon_name = "ic_campus"
        ),
        LearningModule(
            module_id = "mod_en_food",
            language_id = "lang_en",
            judul = "Food & Ordering",
            deskripsi = "Berlatih memesan makanan di kafe atau restoran serta menanyakan rekomendasi menu.",
            tingkat = "Menengah",
            urutan = 3,
            icon_name = "ic_food"
        ),
        LearningModule(
            module_id = "mod_en_travel",
            language_id = "lang_en",
            judul = "Travel & Directions",
            deskripsi = "Ungkapan penting saat bepergian, menanyakan arah, dan menggunakan transportasi umum.",
            tingkat = "Menengah",
            urutan = 4,
            icon_name = "ic_travel"
        )
    )

    fun getInitialVocabularies(): List<Vocabulary> = listOf(
        // Module 1: Daily Greetings (8)
        Vocabulary(
            vocab_id = "voc_greet_01",
            module_id = "mod_en_greetings",
            language_id = "lang_en",
            target_text = "Good morning",
            phonetic_or_romanization = "/ɡʊd ˈmɔːr.nɪŋ/",
            translation = "Selamat pagi",
            example_sentence = "Good morning, everyone! Ready to start today?",
            example_translation = "Selamat pagi semuanya! Siap memulai hari ini?",
            audio_url = "",
            locale_code = "en-US"
        ),
        Vocabulary(
            vocab_id = "voc_greet_02",
            module_id = "mod_en_greetings",
            language_id = "lang_en",
            target_text = "Good afternoon",
            phonetic_or_romanization = "/ɡʊd ˌæf.tərˈnuːn/",
            translation = "Selamat siang / sore",
            example_sentence = "Good afternoon, Mr. Arif. How can I help you?",
            example_translation = "Selamat siang, Pak Arif. Ada yang bisa saya bantu?",
            audio_url = "",
            locale_code = "en-US"
        ),
        Vocabulary(
            vocab_id = "voc_greet_03",
            module_id = "mod_en_greetings",
            language_id = "lang_en",
            target_text = "How are you?",
            phonetic_or_romanization = "/haʊ ɑːr juː/",
            translation = "Apa kabar?",
            example_sentence = "Hi Sari, how are you doing this week?",
            example_translation = "Hai Sari, bagaimana kabarmu minggu ini?",
            audio_url = "",
            locale_code = "en-US"
        ),
        Vocabulary(
            vocab_id = "voc_greet_04",
            module_id = "mod_en_greetings",
            language_id = "lang_en",
            target_text = "Nice to meet you",
            phonetic_or_romanization = "/naɪs tuː miːt juː/",
            translation = "Senang bertemu denganmu",
            example_sentence = "My name is Nadia. Nice to meet you!",
            example_translation = "Nama saya Nadia. Senang bertemu denganmu!",
            audio_url = "",
            locale_code = "en-US"
        ),
        Vocabulary(
            vocab_id = "voc_greet_05",
            module_id = "mod_en_greetings",
            language_id = "lang_en",
            target_text = "Thank you very much",
            phonetic_or_romanization = "/θæŋk juː ˈver.i mʌtʃ/",
            translation = "Terima kasih banyak",
            example_sentence = "Thank you very much for your kind help.",
            example_translation = "Terima kasih banyak atas bantuanmu yang ramah.",
            audio_url = "",
            locale_code = "en-US"
        ),
        Vocabulary(
            vocab_id = "voc_greet_06",
            module_id = "mod_en_greetings",
            language_id = "lang_en",
            target_text = "You are welcome",
            phonetic_or_romanization = "/juː ɑːr ˈwel.kəm/",
            translation = "Sama-sama",
            example_sentence = "You are welcome, anytime you need help!",
            example_translation = "Sama-sama, kapan pun kamu butuh bantuan!",
            audio_url = "",
            locale_code = "en-US"
        ),
        Vocabulary(
            vocab_id = "voc_greet_07",
            module_id = "mod_en_greetings",
            language_id = "lang_en",
            target_text = "Excuse me",
            phonetic_or_romanization = "/ɪkˈskjuːz miː/",
            translation = "Permisi / Maaf",
            example_sentence = "Excuse me, may I ask a quick question?",
            example_translation = "Permisi, bolehkah saya bertanya sebentar?",
            audio_url = "",
            locale_code = "en-US"
        ),
        Vocabulary(
            vocab_id = "voc_greet_08",
            module_id = "mod_en_greetings",
            language_id = "lang_en",
            target_text = "See you tomorrow",
            phonetic_or_romanization = "/siː juː təˈmɑːr.oʊ/",
            translation = "Sampai jumpa besok",
            example_sentence = "Have a great evening, and see you tomorrow!",
            example_translation = "Selamat beristirahat malam ini, sampai jumpa besok!",
            audio_url = "",
            locale_code = "en-US"
        ),

        // Module 2: Campus & Study (8)
        Vocabulary(
            vocab_id = "voc_campus_01",
            module_id = "mod_en_campus",
            language_id = "lang_en",
            target_text = "Assignment",
            phonetic_or_romanization = "/əˈsaɪn.mənt/",
            translation = "Tugas kuliah",
            example_sentence = "We need to submit the assignment before Friday.",
            example_translation = "Kita harus mengumpulkan tugas kuliah sebelum hari Jumat.",
            audio_url = "",
            locale_code = "en-US"
        ),
        Vocabulary(
            vocab_id = "voc_campus_02",
            module_id = "mod_en_campus",
            language_id = "lang_en",
            target_text = "Library",
            phonetic_or_romanization = "/ˈlaɪ.brer.i/",
            translation = "Perpustakaan",
            example_sentence = "I usually study in the campus library after class.",
            example_translation = "Saya biasanya belajar di perpustakaan kampus setelah kelas.",
            audio_url = "",
            locale_code = "en-US"
        ),
        Vocabulary(
            vocab_id = "voc_campus_03",
            module_id = "mod_en_campus",
            language_id = "lang_en",
            target_text = "Lecture",
            phonetic_or_romanization = "/ˈlek.tʃər/",
            translation = "Kuliah / Ceramah dosen",
            example_sentence = "The morning lecture starts at eight o'clock.",
            example_translation = "Kuliah pagi dimulai pada pukul delapan tepat.",
            audio_url = "",
            locale_code = "en-US"
        ),
        Vocabulary(
            vocab_id = "voc_campus_04",
            module_id = "mod_en_campus",
            language_id = "lang_en",
            target_text = "Deadline",
            phonetic_or_romanization = "/ˈded.laɪn/",
            translation = "Batas waktu",
            example_sentence = "The project deadline has been extended by two days.",
            example_translation = "Batas waktu proyek telah diperpanjang selama dua hari.",
            audio_url = "",
            locale_code = "en-US"
        ),
        Vocabulary(
            vocab_id = "voc_campus_05",
            module_id = "mod_en_campus",
            language_id = "lang_en",
            target_text = "Presentation",
            phonetic_or_romanization = "/ˌprez.ənˈteɪ.ʃən/",
            translation = "Presentasi",
            example_sentence = "Our group is preparing a short presentation.",
            example_translation = "Kelompok kami sedang menyiapkan presentasi singkat.",
            audio_url = "",
            locale_code = "en-US"
        ),
        Vocabulary(
            vocab_id = "voc_campus_06",
            module_id = "mod_en_campus",
            language_id = "lang_en",
            target_text = "Notebook",
            phonetic_or_romanization = "/ˈnoʊt.bʊk/",
            translation = "Buku catatan",
            example_sentence = "Please write the main formulas in your notebook.",
            example_translation = "Silakan tulis rumus utamanya di buku catatanmu.",
            audio_url = "",
            locale_code = "en-US"
        ),
        Vocabulary(
            vocab_id = "voc_campus_07",
            module_id = "mod_en_campus",
            language_id = "lang_en",
            target_text = "Schedule",
            phonetic_or_romanization = "/ˈskedʒ.uːl/",
            translation = "Jadwal",
            example_sentence = "Let me check my class schedule first.",
            example_translation = "Biarkan saya memeriksa jadwal kelas saya terlebih dahulu.",
            audio_url = "",
            locale_code = "en-US"
        ),
        Vocabulary(
            vocab_id = "voc_campus_08",
            module_id = "mod_en_campus",
            language_id = "lang_en",
            target_text = "Scholarship",
            phonetic_or_romanization = "/ˈskɑː.lər.ʃɪp/",
            translation = "Beasiswa",
            example_sentence = "She applied for an international exchange scholarship.",
            example_translation = "Dia mendaftar untuk beasiswa pertukaran pelajar internasional.",
            audio_url = "",
            locale_code = "en-US"
        ),

        // Module 3: Food & Ordering (8)
        Vocabulary(
            vocab_id = "voc_food_01",
            module_id = "mod_en_food",
            language_id = "lang_en",
            target_text = "Menu",
            phonetic_or_romanization = "/ˈmen.juː/",
            translation = "Daftar menu",
            example_sentence = "Could we see the lunch menu, please?",
            example_translation = "Bisakah kami melihat daftar menu makan siang?",
            audio_url = "",
            locale_code = "en-US"
        ),
        Vocabulary(
            vocab_id = "voc_food_02",
            module_id = "mod_en_food",
            language_id = "lang_en",
            target_text = "Delicious",
            phonetic_or_romanization = "/dɪˈlɪʃ.əs/",
            translation = "Lezat / Enak",
            example_sentence = "This grilled chicken tastes really delicious.",
            example_translation = "Ayam panggang ini rasanya sangat lezat.",
            audio_url = "",
            locale_code = "en-US"
        ),
        Vocabulary(
            vocab_id = "voc_food_03",
            module_id = "mod_en_food",
            language_id = "lang_en",
            target_text = "Beverage",
            phonetic_or_romanization = "/ˈbev.ɚ.ɪdʒ/",
            translation = "Minuman",
            example_sentence = "What kind of beverage would you like with your meal?",
            example_translation = "Minuman apa yang ingin Anda pesan bersama makanan Anda?",
            audio_url = "",
            locale_code = "en-US"
        ),
        Vocabulary(
            vocab_id = "voc_food_04",
            module_id = "mod_en_food",
            language_id = "lang_en",
            target_text = "Receipt",
            phonetic_or_romanization = "/rɪˈsiːt/",
            translation = "Struk / Bukti pembayaran",
            example_sentence = "May I have the receipt after paying?",
            example_translation = "Bolehkah saya meminta struk setelah membayar?",
            audio_url = "",
            locale_code = "en-US"
        ),
        Vocabulary(
            vocab_id = "voc_food_05",
            module_id = "mod_en_food",
            language_id = "lang_en",
            target_text = "Spicy",
            phonetic_or_romanization = "/ˈspaɪ.si/",
            translation = "Pedas",
            example_sentence = "Is the curry very spicy, or is it mild?",
            example_translation = "Apakah karinya sangat pedas, atau tidak terlalu pedas?",
            audio_url = "",
            locale_code = "en-US"
        ),
        Vocabulary(
            vocab_id = "voc_food_06",
            module_id = "mod_en_food",
            language_id = "lang_en",
            target_text = "Takeaway",
            phonetic_or_romanization = "/ˈteɪk.ə.weɪ/",
            translation = "Dibungkus / Bawa pulang",
            example_sentence = "I would like to order two coffees for takeaway.",
            example_translation = "Saya ingin memesan dua kopi untuk dibawa pulang.",
            audio_url = "",
            locale_code = "en-US"
        ),
        Vocabulary(
            vocab_id = "voc_food_07",
            module_id = "mod_en_food",
            language_id = "lang_en",
            target_text = "Reservation",
            phonetic_or_romanization = "/ˌrez.ɚˈveɪ.ʃən/",
            translation = "Pemesanan tempat",
            example_sentence = "We made a dinner reservation for four people.",
            example_translation = "Kami sudah memesan meja makan malam untuk empat orang.",
            audio_url = "",
            locale_code = "en-US"
        ),
        Vocabulary(
            vocab_id = "voc_food_08",
            module_id = "mod_en_food",
            language_id = "lang_en",
            target_text = "Recommend",
            phonetic_or_romanization = "/ˌrek.əˈmend/",
            translation = "Merekomendasikan",
            example_sentence = "Which dessert do you recommend for first-time visitors?",
            example_translation = "Hidangan penutup apa yang Anda rekomendasikan untuk pengunjung baru?",
            audio_url = "",
            locale_code = "en-US"
        ),

        // Module 4: Travel & Directions (8)
        Vocabulary(
            vocab_id = "voc_travel_01",
            module_id = "mod_en_travel",
            language_id = "lang_en",
            target_text = "Departure",
            phonetic_or_romanization = "/dɪˈpɑːr.tʃɚ/",
            translation = "Keberangkatan",
            example_sentence = "Please check the departure gate on the screen.",
            example_translation = "Silakan periksa gerbang keberangkatan di layar.",
            audio_url = "",
            locale_code = "en-US"
        ),
        Vocabulary(
            vocab_id = "voc_travel_02",
            module_id = "mod_en_travel",
            language_id = "lang_en",
            target_text = "Intersection",
            phonetic_or_romanization = "/ˌɪn.tɚˈsek.ʃən/",
            translation = "Persimpangan jalan",
            example_sentence = "Turn left at the next traffic intersection.",
            example_translation = "Belok kiri di persimpangan lampu lalu lintas berikutnya.",
            audio_url = "",
            locale_code = "en-US"
        ),
        Vocabulary(
            vocab_id = "voc_travel_03",
            module_id = "mod_en_travel",
            language_id = "lang_en",
            target_text = "Subway station",
            phonetic_or_romanization = "/ˈsʌb.weɪ ˈsteɪ.ʃən/",
            translation = "Stasiun kereta bawah tanah",
            example_sentence = "The nearest subway station is two blocks away.",
            example_translation = "Stasiun kereta bawah tanah terdekat berjarak dua blok.",
            audio_url = "",
            locale_code = "en-US"
        ),
        Vocabulary(
            vocab_id = "voc_travel_04",
            module_id = "mod_en_travel",
            language_id = "lang_en",
            target_text = "Boarding pass",
            phonetic_or_romanization = "/ˈbɔːr.dɪŋ pæs/",
            translation = "Tiket naik pesawat",
            example_sentence = "Keep your passport and boarding pass ready.",
            example_translation = "Siapkan paspor dan tiket naik pesawat Anda.",
            audio_url = "",
            locale_code = "en-US"
        ),
        Vocabulary(
            vocab_id = "voc_travel_05",
            module_id = "mod_en_travel",
            language_id = "lang_en",
            target_text = "Luggage",
            phonetic_or_romanization = "/ˈlʌɡ.ɪdʒ/",
            translation = "Bagasi / Koper",
            example_sentence = "Where can I collect my luggage after landing?",
            example_translation = "Di mana saya bisa mengambil bagasi setelah mendarat?",
            audio_url = "",
            locale_code = "en-US"
        ),
        Vocabulary(
            vocab_id = "voc_travel_06",
            module_id = "mod_en_travel",
            language_id = "lang_en",
            target_text = "Straight ahead",
            phonetic_or_romanization = "/streɪt əˈhed/",
            translation = "Lurus ke depan",
            example_sentence = "Walk straight ahead until you see the museum.",
            example_translation = "Berjalanlah lurus ke depan sampai Anda melihat museum.",
            audio_url = "",
            locale_code = "en-US"
        ),
        Vocabulary(
            vocab_id = "voc_travel_07",
            module_id = "mod_en_travel",
            language_id = "lang_en",
            target_text = "Round trip",
            phonetic_or_romanization = "/ˌraʊnd ˈtrɪp/",
            translation = "Perjalanan pulang-pergi",
            example_sentence = "I bought a round trip train ticket for the weekend.",
            example_translation = "Saya membeli tiket kereta pulang-pergi untuk akhir pekan.",
            audio_url = "",
            locale_code = "en-US"
        ),
        Vocabulary(
            vocab_id = "voc_travel_08",
            module_id = "mod_en_travel",
            language_id = "lang_en",
            target_text = "Itinerary",
            phonetic_or_romanization = "/aɪˈtɪn.ə.rer.i/",
            translation = "Rencana perjalanan",
            example_sentence = "Our travel itinerary includes three historic landmarks.",
            example_translation = "Rencana perjalanan kami mencakup tiga tempat bersejarah.",
            audio_url = "",
            locale_code = "en-US"
        )
    )

    fun getInitialQuizzes(): List<QuizQuestion> = listOf(
        // Module 1: Daily Greetings (5)
        QuizQuestion(
            quiz_id = "quiz_greet_01",
            module_id = "mod_en_greetings",
            language_id = "lang_en",
            pertanyaan = "Ungkapan mana yang paling tepat digunakan untuk menyapa guru pada pukul 08.00 pagi?",
            options = listOf("Good night", "Good morning", "See you later", "You are welcome"),
            correct_index = 1,
            explanation = "'Good morning' digunakan untuk menyapa pada pagi hari sebelum tengah hari.",
            xp_reward = 15
        ),
        QuizQuestion(
            quiz_id = "quiz_greet_02",
            module_id = "mod_en_greetings",
            language_id = "lang_en",
            pertanyaan = "Jika seseorang berkata 'Thank you very much', balasan yang paling sopan adalah...",
            options = listOf("Excuse me", "How are you?", "You are welcome", "Good afternoon"),
            correct_index = 2,
            explanation = "'You are welcome' berarti 'Sama-sama' untuk membalas ucapan terima kasih.",
            xp_reward = 15
        ),
        QuizQuestion(
            quiz_id = "quiz_greet_03",
            module_id = "mod_en_greetings",
            language_id = "lang_en",
            pertanyaan = "Apa arti dari ungkapan 'Nice to meet you'?",
            options = listOf("Sampai jumpa besok", "Senang bertemu denganmu", "Apa kabar hari ini?", "Permisi sebentar"),
            correct_index = 1,
            explanation = "'Nice to meet you' diucapkan saat pertama kali berkenalan dengan seseorang.",
            xp_reward = 15
        ),
        QuizQuestion(
            quiz_id = "quiz_greet_04",
            module_id = "mod_en_greetings",
            language_id = "lang_en",
            pertanyaan = "Ungkapan yang dipakai untuk meminta izin lewat atau menyela pembicaraan dengan sopan adalah...",
            options = listOf("Excuse me", "See you tomorrow", "Good morning", "How are you"),
            correct_index = 0,
            explanation = "'Excuse me' digunakan untuk mengatakan 'Permisi' secara sopan.",
            xp_reward = 15
        ),
        QuizQuestion(
            quiz_id = "quiz_greet_05",
            module_id = "mod_en_greetings",
            language_id = "lang_en",
            pertanyaan = "Lengkapi dialog: A: 'Hi, how are you?' B: '...'",
            options = listOf("See you tomorrow.", "I am doing great, thank you!", "Excuse me, please.", "Nice to meet you too."),
            correct_index = 1,
            explanation = "Pertanyaan 'How are you?' dijawab dengan kondisi diri, seperti 'I am doing great, thank you!'.",
            xp_reward = 15
        ),

        // Module 2: Campus & Study (5)
        QuizQuestion(
            quiz_id = "quiz_campus_01",
            module_id = "mod_en_campus",
            language_id = "lang_en",
            pertanyaan = "Kata bahasa Inggris untuk 'Perpustakaan' adalah...",
            options = listOf("Lecture", "Notebook", "Library", "Schedule"),
            correct_index = 2,
            explanation = "'Library' adalah tempat meminjam buku dan belajar dengan tenang.",
            xp_reward = 15
        ),
        QuizQuestion(
            quiz_id = "quiz_campus_02",
            module_id = "mod_en_campus",
            language_id = "lang_en",
            pertanyaan = "Kalimat 'We must submit the assignment before the deadline' berarti kita harus mengumpulkan...",
            options = listOf("Jadwal sebelum ujian", "Tugas sebelum batas waktu", "Beasiswa sebelum kuliah", "Catatan sebelum presentasi"),
            correct_index = 1,
            explanation = "'Assignment' berarti tugas kuliah dan 'deadline' adalah batas waktu pengumpulan.",
            xp_reward = 15
        ),
        QuizQuestion(
            quiz_id = "quiz_campus_03",
            module_id = "mod_en_campus",
            language_id = "lang_en",
            pertanyaan = "Apa arti kata 'Scholarship' dalam konteks pendidikan?",
            options = listOf("Buku catatan", "Batas waktu", "Presentasi kelompok", "Beasiswa"),
            correct_index = 3,
            explanation = "'Scholarship' adalah bantuan biaya pendidikan atau beasiswa.",
            xp_reward = 15
        ),
        QuizQuestion(
            quiz_id = "quiz_campus_04",
            module_id = "mod_en_campus",
            language_id = "lang_en",
            pertanyaan = "Jika kamu ingin mengecek jam masuk mata kuliah, kamu memeriksa...",
            options = listOf("Class schedule", "Class deadline", "Class scholarship", "Class library"),
            correct_index = 0,
            explanation = "'Schedule' berarti jadwal waktu kegiatan atau mata kuliah.",
            xp_reward = 15
        ),
        QuizQuestion(
            quiz_id = "quiz_campus_05",
            module_id = "mod_en_campus",
            language_id = "lang_en",
            pertanyaan = "Kata yang berarti 'Kuliah atau penyampaian materi oleh dosen' adalah...",
            options = listOf("Notebook", "Lecture", "Assignment", "Presentation"),
            correct_index = 1,
            explanation = "'Lecture' merujuk pada sesi perkuliahan atau pemaparan materi oleh dosen.",
            xp_reward = 15
        ),

        // Module 3: Food & Ordering (5)
        QuizQuestion(
            quiz_id = "quiz_food_01",
            module_id = "mod_en_food",
            language_id = "lang_en",
            pertanyaan = "Bagaimana cara sopan meminta daftar menu di restoran?",
            options = listOf(
                "Give me food now.",
                "Could we see the menu, please?",
                "Where is the receipt?",
                "Is it takeaway?"
            ),
            correct_index = 1,
            explanation = "Penggunaan 'Could we...' dan 'please' membuat permintaan terdengar sangat sopan.",
            xp_reward = 15
        ),
        QuizQuestion(
            quiz_id = "quiz_food_02",
            module_id = "mod_en_food",
            language_id = "lang_en",
            pertanyaan = "Jika Anda tidak menyukai makanan pedas, Anda sebaiknya menanyakan apakah hidangannya...",
            options = listOf("Delicious", "Beverage", "Spicy", "Reservation"),
            correct_index = 2,
            explanation = "'Spicy' berarti pedas; Anda bisa bertanya 'Is this dish spicy?'.",
            xp_reward = 15
        ),
        QuizQuestion(
            quiz_id = "quiz_food_03",
            module_id = "mod_en_food",
            language_id = "lang_en",
            pertanyaan = "Istilah untuk pesanan makanan yang dibawa pulang (tidak makan di tempat) adalah...",
            options = listOf("Takeaway", "Receipt", "Reservation", "Recommend"),
            correct_index = 0,
            explanation = "'Takeaway' (atau 'to go') berarti pesanan dibungkus untuk dibawa pulang.",
            xp_reward = 15
        ),
        QuizQuestion(
            quiz_id = "quiz_food_04",
            module_id = "mod_en_food",
            language_id = "lang_en",
            pertanyaan = "Setelah membayar makanan di kasir, kertas bukti pembayaran disebut...",
            options = listOf("Menu", "Beverage", "Receipt", "Reservation"),
            correct_index = 2,
            explanation = "'Receipt' adalah struk atau bukti pembayaran (huruf 'p' tidak dibaca: /rɪˈsiːt/).",
            xp_reward = 15
        ),
        QuizQuestion(
            quiz_id = "quiz_food_05",
            module_id = "mod_en_food",
            language_id = "lang_en",
            pertanyaan = "Apa arti pertanyaan 'What do you recommend?' kepada pelayan?",
            options = listOf(
                "Berapa total tagihannya?",
                "Apa yang Anda rekomendasikan?",
                "Di mana meja pesanan kami?",
                "Apakah minumannya sudah siap?"
            ),
            correct_index = 1,
            explanation = "'Recommend' berarti menyarankan atau merekomendasikan pilihan terbaik.",
            xp_reward = 15
        ),

        // Module 4: Travel & Directions (5)
        QuizQuestion(
            quiz_id = "quiz_travel_01",
            module_id = "mod_en_travel",
            language_id = "lang_en",
            pertanyaan = "Petunjuk arah 'Walk straight ahead' artinya...",
            options = listOf("Belok kanan di persimpangan", "Berjalan lurus ke depan", "Ambil bagasi di bandara", "Naik kereta bawah tanah"),
            correct_index = 1,
            explanation = "'Straight ahead' berarti lurus ke depan tanpa berbelok.",
            xp_reward = 15
        ),
        QuizQuestion(
            quiz_id = "quiz_travel_02",
            module_id = "mod_en_travel",
            language_id = "lang_en",
            pertanyaan = "Dokumen yang menunjukkan nomor kursi dan gerbang naik pesawat disebut...",
            options = listOf("Luggage", "Itinerary", "Boarding pass", "Intersection"),
            correct_index = 2,
            explanation = "'Boarding pass' adalah kartu atau tiket masuk ke dalam pesawat.",
            xp_reward = 15
        ),
        QuizQuestion(
            quiz_id = "quiz_travel_03",
            module_id = "mod_en_travel",
            language_id = "lang_en",
            pertanyaan = "Apa arti istilah 'Round trip ticket'?",
            options = listOf("Tiket sekali jalan", "Tiket pulang-pergi", "Tiket bagasi tambahan", "Tiket kereta terlambat"),
            correct_index = 1,
            explanation = "'Round trip' berarti perjalanan pergi sekaligus kembali ke titik asal.",
            xp_reward = 15
        ),
        QuizQuestion(
            quiz_id = "quiz_travel_04",
            module_id = "mod_en_travel",
            language_id = "lang_en",
            pertanyaan = "Kata 'Departure' di papan informasi bandara atau stasiun menunjukkan...",
            options = listOf("Jadwal keberangkatan", "Area pengambilan koper", "Persimpangan jalan utama", "Daftar rencana wisata"),
            correct_index = 0,
            explanation = "'Departure' berarti keberangkatan, sedangkan kedatangan disebut 'Arrival'.",
            xp_reward = 15
        ),
        QuizQuestion(
            quiz_id = "quiz_travel_05",
            module_id = "mod_en_travel",
            language_id = "lang_en",
            pertanyaan = "Jika kamu ingin membawa koper besar saat berlibur, benda tersebut disebut...",
            options = listOf("Subway", "Itinerary", "Luggage", "Intersection"),
            correct_index = 2,
            explanation = "'Luggage' berarti bagasi atau barang bawaan perjalanan seperti koper dan tas.",
            xp_reward = 15
        )
    )

    fun getInitialSpeakingPrompts(): List<SpeakingPrompt> = listOf(
        // Module 1: Daily Greetings (4)
        SpeakingPrompt(
            prompt_id = "spk_greet_01",
            module_id = "mod_en_greetings",
            language_id = "lang_en",
            target_sentence = "Good morning, nice to meet you",
            phonetic_or_romanization = "/ɡʊd ˈmɔːr.nɪŋ, naɪs tuː miːt juː/",
            translation = "Selamat pagi, senang bertemu denganmu",
            audio_url = "",
            locale_code = "en-US"
        ),
        SpeakingPrompt(
            prompt_id = "spk_greet_02",
            module_id = "mod_en_greetings",
            language_id = "lang_en",
            target_sentence = "How are you doing today?",
            phonetic_or_romanization = "/haʊ ɑːr juː ˈduː.ɪŋ təˈdeɪ/",
            translation = "Bagaimana kabarmu hari ini?",
            audio_url = "",
            locale_code = "en-US"
        ),
        SpeakingPrompt(
            prompt_id = "spk_greet_03",
            module_id = "mod_en_greetings",
            language_id = "lang_en",
            target_sentence = "Thank you very much for helping me",
            phonetic_or_romanization = "/θæŋk juː ˈver.i mʌtʃ fɔːr ˈhel.pɪŋ miː/",
            translation = "Terima kasih banyak sudah membantuku",
            audio_url = "",
            locale_code = "en-US"
        ),
        SpeakingPrompt(
            prompt_id = "spk_greet_04",
            module_id = "mod_en_greetings",
            language_id = "lang_en",
            target_sentence = "Excuse me, see you tomorrow",
            phonetic_or_romanization = "/ɪkˈskjuːz miː, siː juː təˈmɑːr.oʊ/",
            translation = "Permisi, sampai jumpa besok",
            audio_url = "",
            locale_code = "en-US"
        ),

        // Module 2: Campus & Study (4)
        SpeakingPrompt(
            prompt_id = "spk_campus_01",
            module_id = "mod_en_campus",
            language_id = "lang_en",
            target_sentence = "I study in the campus library",
            phonetic_or_romanization = "/aɪ ˈstʌd.i ɪn ðə ˈkæm.pəs ˈlaɪ.brer.i/",
            translation = "Saya belajar di perpustakaan kampus",
            audio_url = "",
            locale_code = "en-US"
        ),
        SpeakingPrompt(
            prompt_id = "spk_campus_02",
            module_id = "mod_en_campus",
            language_id = "lang_en",
            target_sentence = "When is the assignment deadline?",
            phonetic_or_romanization = "/wen ɪz ði əˈsaɪn.mənt ˈded.laɪn/",
            translation = "Kapan batas waktu pengumpulan tugasnya?",
            audio_url = "",
            locale_code = "en-US"
        ),
        SpeakingPrompt(
            prompt_id = "spk_campus_03",
            module_id = "mod_en_campus",
            language_id = "lang_en",
            target_sentence = "We are ready for our group presentation",
            phonetic_or_romanization = "/wiː ɑːr ˈred.i fɔːr aʊr ɡruːp ˌprez.ənˈteɪ.ʃən/",
            translation = "Kami siap untuk presentasi kelompok kami",
            audio_url = "",
            locale_code = "en-US"
        ),
        SpeakingPrompt(
            prompt_id = "spk_campus_04",
            module_id = "mod_en_campus",
            language_id = "lang_en",
            target_sentence = "Please check your morning class schedule",
            phonetic_or_romanization = "/pliːz tʃek jʊr ˈmɔːr.nɪŋ klæs ˈskedʒ.uːl/",
            translation = "Silakan periksa jadwal kelas pagimu",
            audio_url = "",
            locale_code = "en-US"
        ),

        // Module 3: Food & Ordering (4)
        SpeakingPrompt(
            prompt_id = "spk_food_01",
            module_id = "mod_en_food",
            language_id = "lang_en",
            target_sentence = "Could I see the menu please?",
            phonetic_or_romanization = "/kʊd aɪ siː ðə ˈmen.juː pliːz/",
            translation = "Bolehkah saya melihat daftar menunya?",
            audio_url = "",
            locale_code = "en-US"
        ),
        SpeakingPrompt(
            prompt_id = "spk_food_02",
            module_id = "mod_en_food",
            language_id = "lang_en",
            target_sentence = "What main dish do you recommend?",
            phonetic_or_romanization = "/wʌt meɪn dɪʃ duː juː ˌrek.əˈmend/",
            translation = "Hidangan utama apa yang Anda rekomendasikan?",
            audio_url = "",
            locale_code = "en-US"
        ),
        SpeakingPrompt(
            prompt_id = "spk_food_03",
            module_id = "mod_en_food",
            language_id = "lang_en",
            target_sentence = "I would like iced tea for takeaway",
            phonetic_or_romanization = "/aɪ wʊd laɪk aɪst tiː fɔːr ˈteɪk.ə.weɪ/",
            translation = "Saya ingin memesan es teh untuk dibawa pulang",
            audio_url = "",
            locale_code = "en-US"
        ),
        SpeakingPrompt(
            prompt_id = "spk_food_04",
            module_id = "mod_en_food",
            language_id = "lang_en",
            target_sentence = "The food is delicious and not too spicy",
            phonetic_or_romanization = "/ðə fuːd ɪz dɪˈlɪʃ.əs ænd nɑːt tuː ˈspaɪ.si/",
            translation = "Makanannya lezat dan tidak terlalu pedas",
            audio_url = "",
            locale_code = "en-US"
        ),

        // Module 4: Travel & Directions (4)
        SpeakingPrompt(
            prompt_id = "spk_travel_01",
            module_id = "mod_en_travel",
            language_id = "lang_en",
            target_sentence = "Where is the nearest subway station?",
            phonetic_or_romanization = "/wer ɪz ðə ˈnɪr.ɪst ˈsʌb.weɪ ˈsteɪ.ʃən/",
            translation = "Di mana stasiun kereta bawah tanah terdekat?",
            audio_url = "",
            locale_code = "en-US"
        ),
        SpeakingPrompt(
            prompt_id = "spk_travel_02",
            module_id = "mod_en_travel",
            language_id = "lang_en",
            target_sentence = "Walk straight ahead and turn left",
            phonetic_or_romanization = "/wɔːk streɪt əˈhed ænd tɜːrn left/",
            translation = "Jalan lurus ke depan lalu belok kiri",
            audio_url = "",
            locale_code = "en-US"
        ),
        SpeakingPrompt(
            prompt_id = "spk_travel_03",
            module_id = "mod_en_travel",
            language_id = "lang_en",
            target_sentence = "Here is my passport and boarding pass",
            phonetic_or_romanization = "/hɪr ɪz maɪ ˈpæs.pɔːrt ænd ˈbɔːr.dɪŋ pæs/",
            translation = "Ini paspor dan tiket naik pesawat saya",
            audio_url = "",
            locale_code = "en-US"
        ),
        SpeakingPrompt(
            prompt_id = "spk_travel_04",
            module_id = "mod_en_travel",
            language_id = "lang_en",
            target_sentence = "I need to pick up my luggage",
            phonetic_or_romanization = "/aɪ niːd tuː pɪk ʌp maɪ ˈlʌɡ.ɪdʒ/",
            translation = "Saya perlu mengambil koper bagasi saya",
            audio_url = "",
            locale_code = "en-US"
        )
    )

    fun getInitialStudyGroups(): List<StudyGroup> = listOf(
        StudyGroup(
            group_id = "grp_en_speaking",
            nama_grup = "English Speaking Club",
            deskripsi = "Ruang latihan percakapan bahasa Inggris harian dan berbagi tips pelafalan.",
            language_id = "lang_en",
            member_ids = emptyList()
        ),
        StudyGroup(
            group_id = "grp_en_vocab",
            nama_grup = "Daily Vocabulary Buddies",
            deskripsi = "Kelompok belajar kosakata baru setiap hari dan saling menyemangati progres XP.",
            language_id = "lang_en",
            member_ids = emptyList()
        )
    )

    fun getInitialWelcomeMessages(): Map<String, GroupMessage> = mapOf(
        "grp_en_speaking" to GroupMessage(
            message_id = "msg_welcome_speaking",
            sender_id = "system_lingonest",
            sender_name = "Mentor LingoNest",
            text = "Selamat datang di English Speaking Club! Yuk perkenalkan dirimu atau bagikan kalimat latihan hari ini.",
            shared_vocab = "Nice to meet you!",
            timestamp = Timestamp.now()
        ),
        "grp_en_vocab" to GroupMessage(
            message_id = "msg_welcome_vocab",
            sender_id = "system_lingonest",
            sender_name = "Mentor LingoNest",
            text = "Halo semuanya! Selamat bergabung di Daily Vocabulary Buddies. Bagikan kosakata favoritmu di sini ya!",
            shared_vocab = "Scholarship — Beasiswa",
            timestamp = Timestamp.now()
        )
    )
}
