package com.example.data.sample

import com.example.data.model.MoroccanCity

object MoroccanCitiesData {
    val allCities: List<MoroccanCity> = listOf(
        MoroccanCity("casablanca", "الدار البيضاء", "Casablanca", "الدار البيضاء-سطات", "Casablanca-Settat"),
        MoroccanCity("rabat", "الرباط", "Rabat", "الرباط-سلا-القنيطرة", "Rabat-Salé-Kénitra"),
        MoroccanCity("marrakech", "مراكش", "Marrakech", "مراكش-آسفي", "Marrakech-Safi"),
        MoroccanCity("agadir", "أكادير", "Agadir", "سوس-ماسة", "Souss-Massa"),
        MoroccanCity("tangier", "طنجة", "Tanger", "طنجة-تطوان-الحسيمة", "Tanger-Tétouan-Al Hoceïma"),
        MoroccanCity("fes", "فاس", "Fès", "فاس-مكناس", "Fès-Meknès"),
        MoroccanCity("meknes", "مكناس", "Meknès", "فاس-مكناس", "Fès-Meknès"),
        MoroccanCity("oujda", "وجدة", "Oujda", "الشرق", "Oriental"),
        MoroccanCity("kenitra", "القنيطرة", "Kénitra", "الرباط-سلا-القنيطرة", "Rabat-Salé-Kénitra"),
        MoroccanCity("safi", "آسفي", "Safi", "مراكش-آسفي", "Marrakech-Safi"),
        MoroccanCity("el_jadida", "الجديدة", "El Jadida", "الدار البيضاء-سطات", "Casablanca-Settat"),
        MoroccanCity("beni_mellal", "بني ملال", "Béni Mellal", "بني ملال-خنيفرة", "Béni Mellal-Khénifra"),
        MoroccanCity("khouribga", "خريبكة", "Khouribga", "بني ملال-خنيفرة", "Béni Mellal-Khénifra"),
        MoroccanCity("settat", "سطات", "Settat", "الدار البيضاء-سطات", "Casablanca-Settat"),
        MoroccanCity("laayoune", "العيون", "Laâyoune", "العيون-الساقية الحمراء", "Laâyoune-Sakia El Hamra"),
        MoroccanCity("dakhla", "الداخلة", "Dakhla", "الداخلة-وادي الذهب", "Dakhla-Oued Ed-Dahab"),
        MoroccanCity("tetouan", "تطوان", "Tétouan", "طنجة-تطوان-الحسيمة", "Tanger-Tétouan-Al Hoceïma"),
        MoroccanCity("nador", "الناظور", "Nador", "الشرق", "Oriental"),
        MoroccanCity("taza", "تازة", "Taza", "فاس-مكناس", "Fès-Meknès"),
        MoroccanCity("essaouira", "الصويرة", "Essaouira", "مراكش-آسفي", "Marrakech-Safi"),
        MoroccanCity("ouarzazate", "ورزازات", "Ouarzazate", "درعة-تافيلالت", "Drâa-Tafilalet"),
        MoroccanCity("errachidia", "الرشيدية", "Errachidia", "درعة-تافيلالت", "Drâa-Tafilalet"),
        MoroccanCity("mohammedia", "المحمدية", "Mohammédia", "الدار البيضاء-سطات", "Casablanca-Settat"),
        MoroccanCity("berrechid", "برشيد", "Berrechid", "الدار البيضاء-سطات", "Casablanca-Settat"),
        MoroccanCity("sale", "سلا", "Salé", "الرباط-سلا-القنيطرة", "Rabat-Salé-Kénitra"),
        MoroccanCity("larache", "العرائش", "Larache", "طنجة-تطوان-الحسيمة", "Tanger-Tétouan-Al Hoceïma"),
        MoroccanCity("taroudant", "تارودانت", "Taroudant", "سوس-ماسة", "Souss-Massa"),
        MoroccanCity("guelmim", "كلميم", "Guelmim", "كلميم-واد نون", "Guelmim-Oued Noun"),
        MoroccanCity("khenifra", "خنيفرة", "Khénifra", "بني ملال-خنيفرة", "Béni Mellal-Khénifra"),
        MoroccanCity("al_hoceima", "الحسيمة", "Al Hoceïma", "طنجة-تطوان-الحسيمة", "Tanger-Tétouan-Al Hoceïma"),
        MoroccanCity("berkane", "بركان", "Berkane", "الشرق", "Oriental"),
        MoroccanCity("taourirt", "تاوريرت", "Taourirt", "الشرق", "Oriental")
    )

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
