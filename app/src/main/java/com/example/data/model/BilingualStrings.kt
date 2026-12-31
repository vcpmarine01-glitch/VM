package com.example.data.model

fun L(fr: String, ar: String, isArabic: Boolean): String = if (isArabic) ar else fr

object MaritimeCopy {
    const val BRAND_LATIN = "VEILLE MARITIME"
    const val BRAND_ARABIC = "اليقظة البحرية"
    const val PDF_TITLE = "POINT DE PRESSE DES ACTUALITÉS MARINES"
    const val TIMEZONE_ID = "Africa/Casablanca"

    val BRIEFING_WINDOWS = listOf(7, 12, 18, 23)

    fun cautiousBanner(isArabic: Boolean): String = L(
        fr = "Note méthodologique : les sources de veille spécifique (médias algériens, plateformes liées au Polisario/RASD, WSRW, agrégateurs et réseaux sociaux) sont classées selon leur statut public ou affiliation déclarée, sans qualification automatique de « propagande ». Chaque information exige recoupement avant intégration.",
        ar = "ملاحظة منهجية: يتم تصنيف مصادر الرصد الخاص (وسائل الإعلام الجزائرية، المنصات المرتبطة بالبوليساريو/الجمهورية الصحراوية، WSRW، المجمّعات والشبكات الاجتماعية) حسب وضعها العمومي أو انتمائها المعلن، دون وسمها تلقائياً بـ«الدعاية». تتطلب كل معلومة تقاطعاً قبل الإدماج.",
        isArabic = isArabic
    )

    fun vol00Rule(isArabic: Boolean): String = L(
        fr = "Règle stricte VOL. 00 : uniquement les activités directes accomplies en personne par S.M. le Roi Mohammed VI, S.A.R. le Prince Héritier Moulay El Hassan, S.A.R. le Prince Moulay Rachid ou LL.AA.RR. les Princesses. Exclusion stricte des actions « sur Hautes Instructions » seules.",
        ar = "قاعدة صارمة للمجلد 00: الأنشطة المباشرة التي يؤديها شخصياً جلالة الملك محمد السادس أو ولي العهد الأمير مولاي الحسن أو الأمير مولاي رشيد أو الأميرات فقط. يُستبعد صراحة كل إجراء نُفّذ «بتعليمات سامية» فقط.",
        isArabic = isArabic
    )
}

enum class AppNavDestination(
    val route: String,
    val labelFr: String,
    val labelAr: String
) {
    DASHBOARD("dashboard", "Tableau", "الرئيسية"),
    VOLUMES("volumes", "Volumes", "المجلدات"),
    ARCHIVES("archives", "Archives", "الأرشيف"),
    MAP("map", "Carte", "الخريطة"),
    REPORTS("reports", "PDF", "التقارير"),
    SOURCES("sources", "Sources", "المصادر"),
    KEYWORDS("keywords", "Mots-clés", "الكلمات"),
    SETTINGS("settings", "Réglages", "الإعدادات")
}
