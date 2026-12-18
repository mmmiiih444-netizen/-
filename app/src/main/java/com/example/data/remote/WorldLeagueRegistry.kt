package com.example.data.remote

data class WorldLeagueInfo(
    val slug: String,
    val strengthRank: Int,
    val arabicName: String,
    val englishName: String,
    val countryArabic: String,
    val tierArabic: String
)

object WorldLeagueRegistry {
    /**
     * Ordered strictly from the strongest/most prestigious tournaments in the world downward.
     */
    val leagues: List<WorldLeagueInfo> = listOf(
        WorldLeagueInfo("uefa.champions", 1, "دوري أبطال أوروبا", "UEFA Champions League", "أوروبا", "النخبة العالمية"),
        WorldLeagueInfo("eng.1", 2, "الدوري الإنجليزي الممتاز", "Premier League", "إنجلترا", "التصنيف 1 عالمياً"),
        WorldLeagueInfo("esp.1", 3, "الدوري الإسباني", "La Liga", "إسبانيا", "التصنيف 2 عالمياً"),
        WorldLeagueInfo("ita.1", 4, "الدوري الإيطالي", "Serie A", "إيطاليا", "التصنيف 3 عالمياً"),
        WorldLeagueInfo("ger.1", 5, "الدوري الألماني", "Bundesliga", "ألمانيا", "التصنيف 4 عالمياً"),
        WorldLeagueInfo("fra.1", 6, "الدوري الفرنسي", "Ligue 1", "فرنسا", "التصنيف 5 عالمياً"),
        WorldLeagueInfo("uefa.europa", 7, "الدوري الأوروبي", "UEFA Europa League", "أوروبا", "بطولة قارية"),
        WorldLeagueInfo("uefa.europa.conf", 8, "دوري المؤتمر الأوروبي", "Conference League", "أوروبا", "بطولة قارية"),
        WorldLeagueInfo("ksa.1", 9, "دوري روشن السعودي", "Saudi Pro League", "السعودية", "الأقوى آسيوياً"),
        WorldLeagueInfo("egy.1", 10, "الدوري المصري الممتاز", "Egyptian Premier League", "مصر", "الأقوى أفريقياً"),
        WorldLeagueInfo("bra.1", 11, "الدوري البرازيلي", "Brasileirão", "البرازيل", "أمريكا الجنوبية"),
        WorldLeagueInfo("por.1", 12, "الدوري البرتغالي", "Liga Portugal", "البرتغال", "أوروبا"),
        WorldLeagueInfo("ned.1", 13, "الدوري الهولندي", "Eredivisie", "هولندا", "أوروبا"),
        WorldLeagueInfo("arg.1", 14, "الدوري الأرجنتيني", "Liga Profesional", "الأرجنتين", "أمريكا الجنوبية"),
        WorldLeagueInfo("usa.1", 15, "الدوري الأمريكي", "MLS", "أمريكا", "أمريكا الشمالية"),
        WorldLeagueInfo("eng.fa", 16, "كأس الاتحاد الإنجليزي", "FA Cup", "إنجلترا", "بطولة كأس"),
        WorldLeagueInfo("esp.copa_del_rey", 17, "كأس ملك إسبانيا", "Copa del Rey", "إسبانيا", "بطولة كأس")
    )

    val leagueMap: Map<String, WorldLeagueInfo> = leagues.associateBy { it.slug }
}
