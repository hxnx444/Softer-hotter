package com.example.domain

enum class AzkarCategory(val id: String, val label: String) {
    MORNING("MORNING", "Morning Azkar"),
    EVENING("EVENING", "Evening Azkar"),
    AFTER_PRAYER("AFTER_PRAYER", "After-Prayer Azkar")
}

data class ZikrItem(
    val id: String,
    val category: AzkarCategory,
    val arabicText: String,
    val englishTranslation: String,
    val reference: String,
    val targetCount: Int
)

object AzkarCatalog {
    val items: List<ZikrItem> = listOf(
        // MORNING AZKAR
        ZikrItem(
            id = "morning_ayat_kursi",
            category = AzkarCategory.MORNING,
            arabicText = "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ ۚ لَّهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ ۗ مَن ذَا الَّذِي يَشْفَعُ عِندَهُ إِلَّا بِإِذْنِهِ ۚ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ ۖ وَلَا يُحِيطُونَ بِشَيْءٍ مِّنْ عِلْمِهِ إِلَّا بِمَا شَاءَ ۚ وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَالْأَرْضَ ۖ وَلَا يَئُودُهُ حِفْظُهُمَا ۚ وَهُوَ الْعَلِيُّ الْعَظِيمُ",
            englishTranslation = "Allah — there is no deity except Him, the Ever-Living, the Sustainer of existence. Neither drowsiness overtakes Him nor sleep. To Him belongs whatever is in the heavens and whatever is on the earth. Who is it that can intercede with Him except by His permission? He knows what is before them and what will be after them, and they encompass not a thing of His knowledge except for what He wills. His Kursi extends over the heavens and the earth, and their preservation tires Him not. And He is the Most High, the Most Great.",
            reference = "Surah Al-Baqarah 2:255 (An-Nasa'i, Al-Hakim)",
            targetCount = 1
        ),
        ZikrItem(
            id = "morning_qul_three",
            category = AzkarCategory.MORNING,
            arabicText = "قُلْ هُوَ اللَّهُ أَحَدٌ • قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ • قُلْ أَعُوذُ بِرَبِّ النَّاسِ",
            englishTranslation = "Recite Surah Al-Ikhlas (112), Surah Al-Falaq (113), and Surah An-Nas (114) three times for protection and sufficiency in all matters.",
            reference = "Abu Dawud 5082, At-Tirmidhi 3575 (Hasan Sahih)",
            targetCount = 3
        ),
        ZikrItem(
            id = "morning_asbahna",
            category = AzkarCategory.MORNING,
            arabicText = "أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَٰهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَىٰ كُلِّ شَيْءٍ قَدِيرٌ",
            englishTranslation = "We have reached the morning and at this very time all sovereignty belongs to Allah, and all praise is for Allah. None has the right to be worshipped except Allah alone, without partner; to Him belongs all sovereignty and praise, and He is over all things omnipotent.",
            reference = "Sahih Muslim 2723",
            targetCount = 1
        ),
        ZikrItem(
            id = "morning_sayyid_istighfar",
            category = AzkarCategory.MORNING,
            arabicText = "اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَٰهَ إِلَّا أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَىٰ عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ، أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ، وَأَبُوءُ بِذَنْبِي فَاغْفِرْ لِي فَإِنَّهُ لَا يَغْفِرُ الذُّنُوبَ إِلَّا أَنْتَ",
            englishTranslation = "O Allah, You are my Lord, none has the right to be worshipped except You. You created me and I am Your servant, and I abide to Your covenant and promise as best I can. I seek refuge in You from the evil of what I have done. I acknowledge Your favor upon me and I acknowledge my sin, so forgive me, for verily none can forgive sins except You.",
            reference = "Sahih al-Bukhari 6306",
            targetCount = 1
        ),
        ZikrItem(
            id = "morning_hasbi_allah",
            category = AzkarCategory.MORNING,
            arabicText = "حَسْبِيَ اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ ۖ عَلَيْهِ تَوَكَّلْتُ ۖ وَهُوَ رَبُّ الْعَرْشِ الْعَظِيمِ",
            englishTranslation = "Allah is sufficient for me; there is no deity except Him. On Him I have relied, and He is the Lord of the Great Throne.",
            reference = "Abu Dawud 5081",
            targetCount = 7
        ),
        ZikrItem(
            id = "morning_subhanallah",
            category = AzkarCategory.MORNING,
            arabicText = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ",
            englishTranslation = "Glory be to Allah and praise Him.",
            reference = "Sahih Muslim 2692",
            targetCount = 100
        ),

        // EVENING AZKAR
        ZikrItem(
            id = "evening_ayat_kursi",
            category = AzkarCategory.EVENING,
            arabicText = "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ ۚ لَّهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ",
            englishTranslation = "Recite Ayat al-Kursi (Surah Al-Baqarah 2:255) in full for Allah's continuous protection through the night.",
            reference = "Surah Al-Baqarah 2:255 (An-Nasa'i, Al-Hakim)",
            targetCount = 1
        ),
        ZikrItem(
            id = "evening_amsayna",
            category = AzkarCategory.EVENING,
            arabicText = "أَمْسَيْنَا وَأَمْسَى الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَٰهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَىٰ كُلِّ شَيْءٍ قَدِيرٌ",
            englishTranslation = "We have reached the evening and at this very time all sovereignty belongs to Allah, and all praise is for Allah. None has the right to be worshipped except Allah alone, without partner.",
            reference = "Sahih Muslim 2723",
            targetCount = 1
        ),
        ZikrItem(
            id = "evening_bismillah_protection",
            category = AzkarCategory.EVENING,
            arabicText = "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ",
            englishTranslation = "In the name of Allah, with whose name nothing on earth or in the heavens can cause harm, and He is the All-Hearing, the All-Knowing.",
            reference = "Abu Dawud 5088, At-Tirmidhi 3388 (Sahih)",
            targetCount = 3
        ),
        ZikrItem(
            id = "evening_raditu",
            category = AzkarCategory.EVENING,
            arabicText = "رَضِيتُ بِاللَّهِ رَبًّا، وَبِالْإِسْلَامِ دِينًا، وَبِمُحَمَّدٍ صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ نَبِيًّا",
            englishTranslation = "I am pleased with Allah as my Lord, with Islam as my religion, and with Muhammad (peace and blessings be upon him) as my Prophet.",
            reference = "Abu Dawud 5072, Ahmad",
            targetCount = 3
        ),
        ZikrItem(
            id = "evening_ya_hayyu",
            category = AzkarCategory.EVENING,
            arabicText = "يَا حَيُّ يَا قَيُّومُ بِرَحْمَتِكَ أَسْتَغِيثُ أَصْلِحْ لِي شَأْنِي كُلَّهُ وَلَا تَكِلْنِي إِلَىٰ نَفْسِي طَرْفَةَ عَيْنٍ",
            englishTranslation = "O Ever-Living, O Sustainer, in Your mercy I seek relief; set right all my affairs and do not leave me to myself even for the blink of an eye.",
            reference = "An-Nasa'i Al-Kubra 10405, Al-Hakim (Hasan)",
            targetCount = 1
        ),

        // AFTER-PRAYER AZKAR
        ZikrItem(
            id = "after_istighfar",
            category = AzkarCategory.AFTER_PRAYER,
            arabicText = "أَسْتَغْفِرُ اللَّهَ (ثَلَاثًا) • اللَّهُمَّ أَنْتَ السَّلَامُ وَمِنْكَ السَّلَامُ، تَبَارَكْتَ يَا ذَا الْجَلَالِ وَالْإِكْرَامِ",
            englishTranslation = "I seek Allah's forgiveness (3 times). O Allah, You are Peace and from You comes peace; Blessed are You, O Possessor of majesty and honor.",
            reference = "Sahih Muslim 591",
            targetCount = 3
        ),
        ZikrItem(
            id = "after_subhanallah",
            category = AzkarCategory.AFTER_PRAYER,
            arabicText = "سُبْحَانَ اللَّهِ",
            englishTranslation = "Glory be to Allah.",
            reference = "Sahih Muslim 597",
            targetCount = 33
        ),
        ZikrItem(
            id = "after_alhamdulillah",
            category = AzkarCategory.AFTER_PRAYER,
            arabicText = "الْحَمْدُ لِلَّهِ",
            englishTranslation = "All praise is due to Allah.",
            reference = "Sahih Muslim 597",
            targetCount = 33
        ),
        ZikrItem(
            id = "after_allahu_akbar",
            category = AzkarCategory.AFTER_PRAYER,
            arabicText = "اللَّهُ أَكْبَرُ",
            englishTranslation = "Allah is the Greatest.",
            reference = "Sahih Muslim 597",
            targetCount = 33
        ),
        ZikrItem(
            id = "after_tahlil_complete",
            category = AzkarCategory.AFTER_PRAYER,
            arabicText = "لَا إِلَٰهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَىٰ كُلِّ شَيْءٍ قَدِيرٌ",
            englishTranslation = "None has the right to be worshipped except Allah alone, without partner; to Him belongs all sovereignty and praise, and He is over all things omnipotent (completing the 100).",
            reference = "Sahih Muslim 597",
            targetCount = 1
        ),
        ZikrItem(
            id = "after_muawwidhat",
            category = AzkarCategory.AFTER_PRAYER,
            arabicText = "قُلْ هُوَ اللَّهُ أَحَدٌ • قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ • قُلْ أَعُوذُ بِرَبِّ النَّاسِ",
            englishTranslation = "Recite Al-Ikhlas, Al-Falaq, and An-Nas once after every obligatory prayer.",
            reference = "Abu Dawud 1523, At-Tirmidhi 2903",
            targetCount = 1
        )
    )
}
