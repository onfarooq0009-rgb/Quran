package com.umarfarooq.quranbook

import android.content.Context
import org.json.JSONObject

data class NameOfAllah(val n: Int, val arabic: String, val translit: String, val meaning: String)

data class Dua(val title: String, val arabic: String, val translit: String, val meaning: String, val source: String)

data class Quote(val text: String, val arabic: String, val source: String)

object Content {
    private var ayat: JSONObject? = null

    private fun ayah(ctx: Context, ref: String): Pair<String, String> {
        if (ayat == null) {
            ayat = JSONObject(ctx.assets.open("ayat.json").bufferedReader(Charsets.UTF_8).use { it.readText() })
        }
        val o = ayat!!.getJSONObject(ref)
        return o.getString("ar") to o.getString("en")
    }

    /** Duas taken word for word from the Quran (text and translation read from the app's Quran data). */
    private fun quranDua(ctx: Context, title: String, refs: List<String>): Dua {
        val parts = refs.map { ayah(ctx, it) }
        val first = refs.first().split(":")
        val last = refs.last().split(":")
        val source = if (refs.size == 1) "Quran ${refs[0]}" else "Quran ${first[0]}:${first[1]}-${last[1]}"
        return Dua(title, parts.joinToString(" ") { it.first }, "", parts.joinToString(" ") { it.second }, source)
    }

    fun duas(ctx: Context): List<Dua> = listOf(
        Dua(
            "When waking up", "الْحَمْدُ لِلَّهِ الَّذِي أَحْيَانَا بَعْدَ مَا أَمَاتَنَا وَإِلَيْهِ النُّشُورُ",
            "Alhamdu lillahil-ladhi ahyana ba'da ma amatana wa ilayhin-nushur",
            "All praise is for Allah who gave us life after having taken it from us, and unto Him is the resurrection.",
            "Sahih al-Bukhari 6312",
        ),
        Dua(
            "Before sleeping", "بِاسْمِكَ اللَّهُمَّ أَمُوتُ وَأَحْيَا", "Bismika Allahumma amutu wa ahya",
            "In Your name, O Allah, I die and I live.", "Sahih al-Bukhari 6324",
        ),
        Dua("Before eating", "بِسْمِ اللَّهِ", "Bismillah", "In the name of Allah.", "Abu Dawud 3767"),
        Dua(
            "After eating", "الْحَمْدُ لِلَّهِ الَّذِي أَطْعَمَنِي هَذَا وَرَزَقَنِيهِ مِنْ غَيْرِ حَوْلٍ مِنِّي وَلَا قُوَّةٍ",
            "Alhamdu lillahil-ladhi at'amani hadha wa razaqanihi min ghayri hawlin minni wa la quwwah",
            "Praise is to Allah who fed me this and provided it for me without any might nor power from me.",
            "Abu Dawud 4023, Tirmidhi 3458",
        ),
        Dua(
            "Leaving the home", "بِسْمِ اللَّهِ تَوَكَّلْتُ عَلَى اللَّهِ وَلَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ",
            "Bismillahi tawakkaltu 'alallahi wa la hawla wa la quwwata illa billah",
            "In the name of Allah, I place my trust in Allah; there is no might and no power except with Allah.",
            "Abu Dawud 5095, Tirmidhi 3426",
        ),
        Dua(
            "Entering the mosque", "اللَّهُمَّ افْتَحْ لِي أَبْوَابَ رَحْمَتِكَ", "Allahumma iftah li abwaba rahmatik",
            "O Allah, open for me the doors of Your mercy.", "Sahih Muslim 713",
        ),
        Dua(
            "Leaving the mosque", "اللَّهُمَّ إِنِّي أَسْأَلُكَ مِنْ فَضْلِكَ", "Allahumma inni as'aluka min fadlik",
            "O Allah, I ask You of Your bounty.", "Sahih Muslim 713",
        ),
        Dua(
            "In times of distress",
            "لَا إِلَهَ إِلَّا اللَّهُ الْعَظِيمُ الْحَلِيمُ، لَا إِلَهَ إِلَّا اللَّهُ رَبُّ الْعَرْشِ الْعَظِيمِ، لَا إِلَهَ إِلَّا اللَّهُ رَبُّ السَّمَاوَاتِ وَرَبُّ الْأَرْضِ وَرَبُّ الْعَرْشِ الْكَرِيمِ",
            "La ilaha illallahul-'Azimul-Halim, la ilaha illallahu Rabbul-'Arshil-'Azim, la ilaha illallahu Rabbus-samawati wa Rabbul-ardi wa Rabbul-'Arshil-Karim",
            "There is no god but Allah, the Mighty, the Forbearing. There is no god but Allah, Lord of the Mighty Throne. There is no god but Allah, Lord of the heavens, Lord of the earth and Lord of the Noble Throne.",
            "Sahih al-Bukhari 6346",
        ),
        Dua(
            "Seeking forgiveness", "أَسْتَغْفِرُ اللَّهَ الْعَظِيمَ الَّذِي لَا إِلَهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ وَأَتُوبُ إِلَيْهِ",
            "Astaghfirullahal-'Azimal-ladhi la ilaha illa huwal-Hayyul-Qayyumu wa atubu ilayh",
            "I seek forgiveness from Allah the Mighty; there is none worthy of worship except Him, the Ever-Living, the Self-Sustaining, and I turn to Him in repentance.",
            "Abu Dawud 1517, Tirmidhi 3577",
        ),
        quranDua(ctx, "Good in this world and the Hereafter", listOf("2:201")),
        quranDua(ctx, "Do not hold us accountable", listOf("2:286")),
        quranDua(ctx, "Keep our hearts firm", listOf("3:8")),
        quranDua(ctx, "Sufficient for us is Allah", listOf("3:173")),
        quranDua(ctx, "Forgiveness (dua of Adam and Hawwa)", listOf("7:23")),
        quranDua(ctx, "Establishing the prayer", listOf("14:40")),
        quranDua(ctx, "For parents", listOf("17:24")),
        quranDua(ctx, "Ease my task (dua of Musa)", listOf("20:25", "20:26", "20:27", "20:28")),
        quranDua(ctx, "Dua of Yunus", listOf("21:87")),
        quranDua(ctx, "Mercy and forgiveness", listOf("23:118")),
        quranDua(ctx, "For family and righteous children", listOf("25:74")),
        quranDua(ctx, "When starting a journey", listOf("43:13", "43:14")),
    )

    fun quotes(ctx: Context): List<Quote> {
        fun q(refs: List<String>): Quote {
            val parts = refs.map { ayah(ctx, it) }
            val first = refs.first().split(":")
            val last = refs.last().split(":")
            val source = if (refs.size == 1) "Quran ${refs[0]}" else "Quran ${first[0]}:${first[1]}-${last[1]}"
            return Quote(parts.joinToString(" ") { it.second }, parts.joinToString(" ") { it.first }, source)
        }
        return listOf(
            q(listOf("94:5", "94:6")), q(listOf("2:152")), q(listOf("2:153")), q(listOf("13:28")),
            q(listOf("39:53")), q(listOf("3:139")), q(listOf("93:5")), q(listOf("65:3")),
            Quote("Actions are judged by intentions, so each person will have what they intended.", "", "Sahih al-Bukhari 1, Sahih Muslim 1907"),
            Quote("The best among you are those who learn the Quran and teach it.", "", "Sahih al-Bukhari 5027"),
            Quote("None of you truly believes until he loves for his brother what he loves for himself.", "", "Sahih al-Bukhari 13, Sahih Muslim 45"),
            Quote(
                "The strong person is not the one who overcomes others by strength; the strong person is the one who controls himself in anger.",
                "", "Sahih al-Bukhari 6114, Sahih Muslim 2609",
            ),
            Quote("Whoever believes in Allah and the Last Day, let him speak good or remain silent.", "", "Sahih al-Bukhari 6018, Sahih Muslim 47"),
            Quote("The most beloved deeds to Allah are those done consistently, even if they are small.", "", "Sahih al-Bukhari 6464, Sahih Muslim 783"),
            Quote("Make things easy and do not make them difficult; give glad tidings and do not drive people away.", "", "Sahih al-Bukhari 69, Sahih Muslim 1734"),
            Quote("Allah does not look at your appearance or your wealth, but He looks at your hearts and your deeds.", "", "Sahih Muslim 2564"),
            Quote("Whoever follows a path in pursuit of knowledge, Allah will make easy for him a path to Paradise.", "", "Sahih Muslim 2699"),
        )
    }

    val names: List<NameOfAllah> = listOf(
        "الرَّحْمَٰنُ|Ar-Rahman|The Most Gracious", "الرَّحِيمُ|Ar-Rahim|The Most Merciful", "الْمَلِكُ|Al-Malik|The King",
        "الْقُدُّوسُ|Al-Quddus|The Most Holy", "السَّلَامُ|As-Salam|The Source of Peace", "الْمُؤْمِنُ|Al-Mu'min|The Granter of Security",
        "الْمُهَيْمِنُ|Al-Muhaymin|The Guardian", "الْعَزِيزُ|Al-'Aziz|The Almighty", "الْجَبَّارُ|Al-Jabbar|The Compeller",
        "الْمُتَكَبِّرُ|Al-Mutakabbir|The Supreme", "الْخَالِقُ|Al-Khaliq|The Creator", "الْبَارِئُ|Al-Bari'|The Originator",
        "الْمُصَوِّرُ|Al-Musawwir|The Fashioner", "الْغَفَّارُ|Al-Ghaffar|The Ever-Forgiving", "الْقَهَّارُ|Al-Qahhar|The Subduer",
        "الْوَهَّابُ|Al-Wahhab|The Bestower", "الرَّزَّاقُ|Ar-Razzaq|The Provider", "الْفَتَّاحُ|Al-Fattah|The Opener",
        "الْعَلِيمُ|Al-'Alim|The All-Knowing", "الْقَابِضُ|Al-Qabid|The Withholder", "الْبَاسِطُ|Al-Basit|The Expander",
        "الْخَافِضُ|Al-Khafid|The Abaser", "الرَّافِعُ|Ar-Rafi'|The Exalter", "الْمُعِزُّ|Al-Mu'izz|The Giver of Honour",
        "الْمُذِلُّ|Al-Mudhill|The Giver of Dishonour", "السَّمِيعُ|As-Sami'|The All-Hearing", "الْبَصِيرُ|Al-Basir|The All-Seeing",
        "الْحَكَمُ|Al-Hakam|The Judge", "الْعَدْلُ|Al-'Adl|The Utterly Just", "اللَّطِيفُ|Al-Latif|The Subtle One",
        "الْخَبِيرُ|Al-Khabir|The All-Aware", "الْحَلِيمُ|Al-Halim|The Forbearing", "الْعَظِيمُ|Al-'Azim|The Magnificent",
        "الْغَفُورُ|Al-Ghafur|The Forgiving", "الشَّكُورُ|Ash-Shakur|The Appreciative", "الْعَلِيُّ|Al-'Ali|The Most High",
        "الْكَبِيرُ|Al-Kabir|The Most Great", "الْحَفِيظُ|Al-Hafiz|The Preserver", "الْمُقِيتُ|Al-Muqit|The Sustainer",
        "الْحَسِيبُ|Al-Hasib|The Reckoner", "الْجَلِيلُ|Al-Jalil|The Majestic", "الْكَرِيمُ|Al-Karim|The Generous",
        "الرَّقِيبُ|Ar-Raqib|The Watchful", "الْمُجِيبُ|Al-Mujib|The Responsive", "الْوَاسِعُ|Al-Wasi'|The All-Encompassing",
        "الْحَكِيمُ|Al-Hakim|The All-Wise", "الْوَدُودُ|Al-Wadud|The Loving", "الْمَجِيدُ|Al-Majid|The Glorious",
        "الْبَاعِثُ|Al-Ba'ith|The Resurrector", "الشَّهِيدُ|Ash-Shahid|The Witness", "الْحَقُّ|Al-Haqq|The Truth",
        "الْوَكِيلُ|Al-Wakil|The Trustee", "الْقَوِيُّ|Al-Qawi|The Most Strong", "الْمَتِينُ|Al-Matin|The Firm",
        "الْوَلِيُّ|Al-Wali|The Protecting Friend", "الْحَمِيدُ|Al-Hamid|The Praiseworthy", "الْمُحْصِي|Al-Muhsi|The All-Enumerating",
        "الْمُبْدِئُ|Al-Mubdi'|The Originator", "الْمُعِيدُ|Al-Mu'id|The Restorer", "الْمُحْيِي|Al-Muhyi|The Giver of Life",
        "الْمُمِيتُ|Al-Mumit|The Bringer of Death", "الْحَيُّ|Al-Hayy|The Ever-Living", "الْقَيُّومُ|Al-Qayyum|The Self-Sustaining",
        "الْوَاجِدُ|Al-Wajid|The Finder", "الْمَاجِدُ|Al-Majid|The Noble", "الْوَاحِدُ|Al-Wahid|The One",
        "الْأَحَدُ|Al-Ahad|The Unique", "الصَّمَدُ|As-Samad|The Eternal Refuge", "الْقَادِرُ|Al-Qadir|The All-Powerful",
        "الْمُقْتَدِرُ|Al-Muqtadir|The Determiner", "الْمُقَدِّمُ|Al-Muqaddim|The Expediter", "الْمُؤَخِّرُ|Al-Mu'akhkhir|The Delayer",
        "الْأَوَّلُ|Al-Awwal|The First", "الْآخِرُ|Al-Akhir|The Last", "الظَّاهِرُ|Az-Zahir|The Manifest",
        "الْبَاطِنُ|Al-Batin|The Hidden", "الْوَالِي|Al-Wali|The Governor", "الْمُتَعَالِي|Al-Muta'ali|The Supremely Exalted",
        "الْبَرُّ|Al-Barr|The Source of All Goodness", "التَّوَّابُ|At-Tawwab|The Acceptor of Repentance", "الْمُنْتَقِمُ|Al-Muntaqim|The Avenger",
        "الْعَفُوُّ|Al-'Afuww|The Pardoner", "الرَّءُوفُ|Ar-Ra'uf|The Compassionate", "مَالِكُ الْمُلْكِ|Malik-ul-Mulk|The Owner of All Sovereignty",
        "ذُو الْجَلَالِ وَالْإِكْرَامِ|Dhul-Jalali wal-Ikram|The Lord of Majesty and Generosity", "الْمُقْسِطُ|Al-Muqsit|The Equitable",
        "الْجَامِعُ|Al-Jami'|The Gatherer", "الْغَنِيُّ|Al-Ghani|The Self-Sufficient", "الْمُغْنِي|Al-Mughni|The Enricher",
        "الْمَانِعُ|Al-Mani'|The Preventer", "الضَّارُّ|Ad-Darr|The Distresser", "النَّافِعُ|An-Nafi'|The Benefactor",
        "النُّورُ|An-Nur|The Light", "الْهَادِي|Al-Hadi|The Guide", "الْبَدِيعُ|Al-Badi'|The Incomparable Originator",
        "الْبَاقِي|Al-Baqi|The Everlasting", "الْوَارِثُ|Al-Warith|The Inheritor", "الرَّشِيدُ|Ar-Rashid|The Guide to the Right Path",
        "الصَّبُورُ|As-Sabur|The Patient",
    ).mapIndexed { i, s ->
        val p = s.split("|")
        NameOfAllah(i + 1, p[0], p[1], p[2])
    }
}
