package com.umarfarooq.quranbook

object AppConfig {
    /** Chapter PDFs (Chapter01.pdf .. Chapter30.pdf) are downloaded from here when they are not bundled in the app. */
    const val PDF_BASE_URL = "https://quran-online.ca/wp-content/uploads/2021/07/"

    fun pdfName(chapter: Int) = "Chapter%02d.pdf".format(chapter)

    /** Set to your hosted privacy policy page. When empty the app shows its built-in policy text instead. */
    const val PRIVACY_URL = ""

    const val CONTACT_EMAIL = "admin@fastvpnn.pp.ua"

    /** Full-surah recitations by Mishary Rashid Alafasy. They are tried in this order until one plays. */
    fun audioUrls(surah: Int): List<String> = listOf(
        "https://api.islamic.app/v1/audio/surah/ar.alafasy/$surah",
        "https://cdn.islamic.network/quran/audio-surah/128/ar.alafasy/$surah.mp3",
        "https://server8.mp3quran.net/afs/%03d.mp3".format(surah),
    )

    const val RECITER = "Mishary Rashid Alafasy"
}
