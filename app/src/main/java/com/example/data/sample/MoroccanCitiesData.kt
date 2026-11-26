package com.example.data.sample

import com.example.data.model.MoroccanCity

/**
 * Comprehensive, deduplicated catalog of Moroccan cities grouped by the 12 official regions.
 * Each entry has a stable unique ID, Arabic name, French name, and region names.
 * To add a new city in the future, append a MoroccanCity(...) entry to the appropriate region list.
 */
object MoroccanCitiesData {

    private val casablancaSettatCities = listOf(
        MoroccanCity("casablanca", "الدار البيضاء", "Casablanca", "الدار البيضاء-سطات", "Casablanca-Settat"),
        MoroccanCity("mohammedia", "المحمدية", "Mohammédia", "الدار البيضاء-سطات", "Casablanca-Settat"),
        MoroccanCity("el_jadida", "الجديدة", "El Jadida", "الدار البيضاء-سطات", "Casablanca-Settat"),
        MoroccanCity("settat", "سطات", "Settat", "الدار البيضاء-سطات", "Casablanca-Settat"),
        MoroccanCity("berrechid", "برشيد", "Berrechid", "الدار البيضاء-سطات", "Casablanca-Settat"),
        MoroccanCity("benslimane", "بنسليمان", "Benslimane", "الدار البيضاء-سطات", "Casablanca-Settat"),
        MoroccanCity("bouznika", "بوزنيقة", "Bouznika", "الدار البيضاء-سطات", "Casablanca-Settat"),
        MoroccanCity("azemmour", "أزمور", "Azemmour", "الدار البيضاء-سطات", "Casablanca-Settat"),
        MoroccanCity("sidi_bennour", "سيدي بنور", "Sidi Bennour", "الدار البيضاء-سطات", "Casablanca-Settat"),
        MoroccanCity("had_soualem", "حد السوالم", "Had Soualem", "الدار البيضاء-سطات", "Casablanca-Settat"),
        MoroccanCity("dar_bouazza", "دار بوعزة", "Dar Bouazza", "الدار البيضاء-سطات", "Casablanca-Settat"),
        MoroccanCity("nouaceur", "النواصر", "Nouaceur", "الدار البيضاء-سطات", "Casablanca-Settat"),
        MoroccanCity("mediouna", "مديونة", "Médiouna", "الدار البيضاء-سطات", "Casablanca-Settat"),
        MoroccanCity("ben_ahmed", "بن أحمد", "Ben Ahmed", "الدار البيضاء-سطات", "Casablanca-Settat"),
        MoroccanCity("el_borouj", "البروج", "El Borouj", "الدار البيضاء-سطات", "Casablanca-Settat"),
        MoroccanCity("bir_jdid", "البئر الجديد", "Bir Jdid", "الدار البيضاء-سطات", "Casablanca-Settat")
    )

    private val rabatSaleKenitraCities = listOf(
        MoroccanCity("rabat", "الرباط", "Rabat", "الرباط-سلا-القنيطرة", "Rabat-Salé-Kénitra"),
        MoroccanCity("sale", "سلا", "Salé", "الرباط-سلا-القنيطرة", "Rabat-Salé-Kénitra"),
        MoroccanCity("kenitra", "القنيطرة", "Kénitra", "الرباط-سلا-القنيطرة", "Rabat-Salé-Kénitra"),
        MoroccanCity("temara", "تمارة", "Témara", "الرباط-سلا-القنيطرة", "Rabat-Salé-Kénitra"),
        MoroccanCity("skhirat", "الصخيرات", "Skhirat", "الرباط-سلا-القنيطرة", "Rabat-Salé-Kénitra"),
        MoroccanCity("khemisset", "الخميسات", "Khémisset", "الرباط-سلا-القنيطرة", "Rabat-Salé-Kénitra"),
        MoroccanCity("tiflet", "تيفلت", "Tiflet", "الرباط-سلا-القنيطرة", "Rabat-Salé-Kénitra"),
        MoroccanCity("sidi_kacem", "سيدي قاسم", "Sidi Kacem", "الرباط-سلا-القنيطرة", "Rabat-Salé-Kénitra"),
        MoroccanCity("sidi_slimane", "سيدي سليمان", "Sidi Slimane", "الرباط-سلا-القنيطرة", "Rabat-Salé-Kénitra"),
        MoroccanCity("souk_el_arbaa", "سوق الأربعاء الغرب", "Souk El Arbaa", "الرباط-سلا-القنيطرة", "Rabat-Salé-Kénitra"),
        MoroccanCity("rommani", "الرماني", "Rommani", "الرباط-سلا-القنيطرة", "Rabat-Salé-Kénitra"),
        MoroccanCity("ain_el_aouda", "عين العودة", "Aïn El Aouda", "الرباط-سلا-القنيطرة", "Rabat-Salé-Kénitra")
    )

    private val marrakechSafiCities = listOf(
        MoroccanCity("marrakech", "مراكش", "Marrakech", "مراكش-آسفي", "Marrakech-Safi"),
        MoroccanCity("safi", "آسفي", "Safi", "مراكش-آسفي", "Marrakech-Safi"),
        MoroccanCity("essaouira", "الصويرة", "Essaouira", "مراكش-آسفي", "Marrakech-Safi"),
        MoroccanCity("el_kelaa_des_sraghna", "قلعة السراغنة", "El Kelâa des Sraghna", "مراكش-آسفي", "Marrakech-Safi"),
        MoroccanCity("benguerir", "بن جرير", "Benguérir", "مراكش-آسفي", "Marrakech-Safi"),
        MoroccanCity("youssoufia", "اليوسفية", "Youssoufia", "مراكش-آسفي", "Marrakech-Safi"),
        MoroccanCity("chichaoua", "شيشاوة", "Chichaoua", "مراكش-آسفي", "Marrakech-Safi"),
        MoroccanCity("ait_ourir", "أيت أورير", "Aït Ourir", "مراكش-آسفي", "Marrakech-Safi"),
        MoroccanCity("tahannaout", "تحناوت", "Tahannaout", "مراكش-آسفي", "Marrakech-Safi"),
        MoroccanCity("imintanoute", "إمينتانوت", "Imintanoute", "مراكش-آسفي", "Marrakech-Safi"),
        MoroccanCity("chemaia", "الشماعية", "Chemaïa", "مراكش-آسفي", "Marrakech-Safi")
    )

    private val tangierTetouanAlHoceimaCities = listOf(
        MoroccanCity("tangier", "طنجة", "Tanger", "طنجة-تطوان-الحسيمة", "Tanger-Tétouan-Al Hoceïma"),
        MoroccanCity("tetouan", "تطوان", "Tétouan", "طنجة-تطوان-الحسيمة", "Tanger-Tétouan-Al Hoceïma"),
        MoroccanCity("al_hoceima", "الحسيمة", "Al Hoceïma", "طنجة-تطوان-الحسيمة", "Tanger-Tétouan-Al Hoceïma"),
        MoroccanCity("larache", "العرائش", "Larache", "طنجة-تطوان-الحسيمة", "Tanger-Tétouan-Al Hoceïma"),
        MoroccanCity("ksar_el_kebir", "القصر الكبير", "Ksar El Kébir", "طنجة-تطوان-الحسيمة", "Tanger-Tétouan-Al Hoceïma"),
        MoroccanCity("chefchaouen", "شفشاون", "Chefchaouen", "طنجة-تطوان-الحسيمة", "Tanger-Tétouan-Al Hoceïma"),
        MoroccanCity("ouazzane", "وزان", "Ouazzane", "طنجة-تطوان-الحسيمة", "Tanger-Tétouan-Al Hoceïma"),
        MoroccanCity("fnideq", "الفنيدق", "Fnideq", "طنجة-تطوان-الحسيمة", "Tanger-Tétouan-Al Hoceïma"),
        MoroccanCity("mdiq", "المضيق", "M'diq", "طنجة-تطوان-الحسيمة", "Tanger-Tétouan-Al Hoceïma"),
        MoroccanCity("martil", "مرتيل", "Martil", "طنجة-تطوان-الحسيمة", "Tanger-Tétouan-Al Hoceïma"),
        MoroccanCity("asilah", "أصيلة", "Asilah", "طنجة-تطوان-الحسيمة", "Tanger-Tétouan-Al Hoceïma"),
        MoroccanCity("imzouren", "إمزورن", "Imzouren", "طنجة-تطوان-الحسيمة", "Tanger-Tétouan-Al Hoceïma"),
        MoroccanCity("targuist", "تارجيست", "Targuist", "طنجة-تطوان-الحسيمة", "Tanger-Tétouan-Al Hoceïma")
    )

    private val fesMeknesCities = listOf(
        MoroccanCity("fes", "فاس", "Fès", "فاس-مكناس", "Fès-Meknès"),
        MoroccanCity("meknes", "مكناس", "Meknès", "فاس-مكناس", "Fès-Meknès"),
        MoroccanCity("taza", "تازة", "Taza", "فاس-مكناس", "Fès-Meknès"),
        MoroccanCity("sefrou", "صفرو", "Sefrou", "فاس-مكناس", "Fès-Meknès"),
        MoroccanCity("ifrane", "إفران", "Ifrane", "فاس-مكناس", "Fès-Meknès"),
        MoroccanCity("azrou", "أزرو", "Azrou", "فاس-مكناس", "Fès-Meknès"),
        MoroccanCity("el_hajeb", "الحاجب", "El Hajeb", "فاس-مكناس", "Fès-Meknès"),
        MoroccanCity("moulay_yacoub", "مولاي يعقوب", "Moulay Yacoub", "فاس-مكناس", "Fès-Meknès"),
        MoroccanCity("taounate", "تاونات", "Taounate", "فاس-مكناس", "Fès-Meknès"),
        MoroccanCity("missour", "ميسور", "Missour", "فاس-مكناس", "Fès-Meknès"),
        MoroccanCity("boulemane", "بولمان", "Boulemane", "فاس-مكناس", "Fès-Meknès"),
        MoroccanCity("tahla", "تاهلة", "Tahla", "فاس-مكناس", "Fès-Meknès"),
        MoroccanCity("imouzzer_kandar", "إيموزار كندر", "Imouzzer Kandar", "فاس-مكناس", "Fès-Meknès")
    )

    private val soussMassaCities = listOf(
        MoroccanCity("agadir", "أكادير", "Agadir", "سوس-ماسة", "Souss-Massa"),
        MoroccanCity("inezgane", "إنزكان", "Inezgane", "سوس-ماسة", "Souss-Massa"),
        MoroccanCity("ait_melloul", "أيت ملول", "Aït Melloul", "سوس-ماسة", "Souss-Massa"),
        MoroccanCity("taroudant", "تارودانت", "Taroudant", "سوس-ماسة", "Souss-Massa"),
        MoroccanCity("tiznit", "تزنيت", "Tiznit", "سوس-ماسة", "Souss-Massa"),
        MoroccanCity("ouled_teima", "أولاد تايمة", "Ouled Teïma", "سوس-ماسة", "Souss-Massa"),
        MoroccanCity("biougra", "بيوكرى", "Biougra", "سوس-ماسة", "Souss-Massa"),
        MoroccanCity("tata", "طاطا", "Tata", "سوس-ماسة", "Souss-Massa"),
        MoroccanCity("ait_baha", "أيت باها", "Aït Baha", "سوس-ماسة", "Souss-Massa"),
        MoroccanCity("tafraout", "تافراوت", "Tafraout", "سوس-ماسة", "Souss-Massa")
    )

    private val orientalCities = listOf(
        MoroccanCity("oujda", "وجدة", "Oujda", "الشرق", "Oriental"),
        MoroccanCity("nador", "الناظور", "Nador", "الشرق", "Oriental"),
        MoroccanCity("berkane", "بركان", "Berkane", "الشرق", "Oriental"),
        MoroccanCity("taourirt", "تاوريرت", "Taourirt", "الشرق", "Oriental"),
        MoroccanCity("guercif", "جرسيف", "Guercif", "الشرق", "Oriental"),
        MoroccanCity("jerada", "جرادة", "Jerada", "الشرق", "Oriental"),
        MoroccanCity("figuig", "فجيج", "Figuig", "الشرق", "Oriental"),
        MoroccanCity("bouarfa", "بوعرفة", "Bouarfa", "الشرق", "Oriental"),
        MoroccanCity("zaio", "زايو", "Zaïo", "الشرق", "Oriental"),
        MoroccanCity("driouch", "الدريوش", "Driouch", "الشرق", "Oriental"),
        MoroccanCity("ahfir", "أحفير", "Ahfir", "الشرق", "Oriental"),
        MoroccanCity("midar", "ميضار", "Midar", "الشرق", "Oriental"),
        MoroccanCity("saidia", "السعيدية", "Saïdia", "الشرق", "Oriental")
    )

    private val beniMellalKhenifraCities = listOf(
        MoroccanCity("beni_mellal", "بني ملال", "Béni Mellal", "بني ملال-خنيفرة", "Béni Mellal-Khénifra"),
        MoroccanCity("khouribga", "خريبكة", "Khouribga", "بني ملال-خنيفرة", "Béni Mellal-Khénifra"),
        MoroccanCity("khenifra", "خنيفرة", "Khénifra", "بني ملال-خنيفرة", "Béni Mellal-Khénifra"),
        MoroccanCity("fquih_ben_salah", "الفقيه بن صالح", "Fquih Ben Salah", "بني ملال-خنيفرة", "Béni Mellal-Khénifra"),
        MoroccanCity("azilal", "أزيلال", "Azilal", "بني ملال-خنيفرة", "Béni Mellal-Khénifra"),
        MoroccanCity("kasba_tadla", "قصبة تادلة", "Kasba Tadla", "بني ملال-خنيفرة", "Béni Mellal-Khénifra"),
        MoroccanCity("oued_zem", "وادي زم", "Oued Zem", "بني ملال-خنيفرة", "Béni Mellal-Khénifra"),
        MoroccanCity("bejaad", "أبي الجعد", "Bejaâd", "بني ملال-خنيفرة", "Béni Mellal-Khénifra"),
        MoroccanCity("souk_sebt", "سوق السبت أولاد النمة", "Souk Sebt Ouled Nemma", "بني ملال-خنيفرة", "Béni Mellal-Khénifra"),
        MoroccanCity("demnate", "دمنات", "Demnate", "بني ملال-خنيفرة", "Béni Mellal-Khénifra"),
        MoroccanCity("mrirt", "مريرت", "M'rirt", "بني ملال-خنيفرة", "Béni Mellal-Khénifra")
    )

    private val draaTafilaletCities = listOf(
        MoroccanCity("ouarzazate", "ورزازات", "Ouarzazate", "درعة-تافيلالت", "Drâa-Tafilalet"),
        MoroccanCity("errachidia", "الرشيدية", "Errachidia", "درعة-تافيلالت", "Drâa-Tafilalet"),
        MoroccanCity("zagora", "زاكورة", "Zagora", "درعة-تافيلالت", "Drâa-Tafilalet"),
        MoroccanCity("tinghir", "تنغير", "Tinghir", "درعة-تافيلالت", "Drâa-Tafilalet"),
        MoroccanCity("midelt", "ميدلت", "Midelt", "درعة-تافيلالت", "Drâa-Tafilalet"),
        MoroccanCity("erfoud", "أرفود", "Erfoud", "درعة-تافيلالت", "Drâa-Tafilalet"),
        MoroccanCity("rissani", "الريصاني", "Rissani", "درعة-تافيلالت", "Drâa-Tafilalet"),
        MoroccanCity("goulmima", "كلميمة", "Goulmima", "درعة-تافيلالت", "Drâa-Tafilalet"),
        MoroccanCity("kelaat_mgouna", "قلعة مكونة", "Kelâat M'Gouna", "درعة-تافيلالت", "Drâa-Tafilalet")
    )

    private val guelmimOuedNounCities = listOf(
        MoroccanCity("guelmim", "كلميم", "Guelmim", "كلميم-واد نون", "Guelmim-Oued Noun"),
        MoroccanCity("tan_tan", "طانطان", "Tan-Tan", "كلميم-واد نون", "Guelmim-Oued Noun"),
        MoroccanCity("sidi_ifni", "سيدي إفني", "Sidi Ifni", "كلميم-واد نون", "Guelmim-Oued Noun"),
        MoroccanCity("assa", "أسا", "Assa", "كلميم-واد نون", "Guelmim-Oued Noun")
    )

    private val laayouneSakiaElHamraCities = listOf(
        MoroccanCity("laayoune", "العيون", "Laâyoune", "العيون-الساقية الحمراء", "Laâyoune-Sakia El Hamra"),
        MoroccanCity("boujdour", "بوجدور", "Boujdour", "العيون-الساقية الحمراء", "Laâyoune-Sakia El Hamra"),
        MoroccanCity("smara", "السمارة", "Smara", "العيون-الساقية الحمراء", "Laâyoune-Sakia El Hamra"),
        MoroccanCity("tarfaya", "طرفاية", "Tarfaya", "العيون-الساقية الحمراء", "Laâyoune-Sakia El Hamra"),
        MoroccanCity("el_marsa", "المرسى", "El Marsa", "العيون-الساقية الحمراء", "Laâyoune-Sakia El Hamra")
    )

    private val dakhlaOuedEdDahabCities = listOf(
        MoroccanCity("dakhla", "الداخلة", "Dakhla", "الداخلة-وادي الذهب", "Dakhla-Oued Ed-Dahab"),
        MoroccanCity("aousserd", "أوسرد", "Aousserd", "الداخلة-وادي الذهب", "Dakhla-Oued Ed-Dahab")
    )

    val allCities: List<MoroccanCity> = (
        casablancaSettatCities +
            rabatSaleKenitraCities +
            marrakechSafiCities +
            tangierTetouanAlHoceimaCities +
            fesMeknesCities +
            soussMassaCities +
            orientalCities +
            beniMellalKhenifraCities +
            draaTafilaletCities +
            guelmimOuedNounCities +
            laayouneSakiaElHamraCities +
            dakhlaOuedEdDahabCities
        ).distinctBy { it.id }

    fun destinationOptionsFor(
        departureCity: MoroccanCity?,
        cities: List<MoroccanCity> = allCities
    ): List<MoroccanCity> {
        if (departureCity == null) return cities
        return cities.filter { candidate ->
            !isSameCity(candidate, departureCity)
        }
    }

    fun isSameCity(a: MoroccanCity?, b: MoroccanCity?): Boolean {
        if (a == null || b == null) return false
        return a.id == b.id ||
            a.nameFr.equals(b.nameFr, ignoreCase = true) ||
            a.nameAr == b.nameAr
    }

    fun findById(id: String?): MoroccanCity? =
        if (id == null) null else allCities.firstOrNull { it.id == id }

    fun findByIdOrCustom(id: String?, nameAr: String, nameFr: String): MoroccanCity {
        return findById(id) ?: MoroccanCity(
            id = id ?: "custom_${nameFr.lowercase().replace("\\s+".toRegex(), "_")}",
            nameAr = nameAr,
            nameFr = nameFr,
            isCustom = true
        )
    }
}
