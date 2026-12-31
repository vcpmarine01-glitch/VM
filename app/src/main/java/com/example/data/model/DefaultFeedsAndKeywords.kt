package com.example.data.model

data class MonitoredTerritory(
    val id: String,
    val nameFr: String,
    val nameAr: String,
    val statusNoteFr: String,
    val statusNoteAr: String,
    val islets: List<String>
)

object DefaultFeedsAndKeywords {
    // Verified direct RSS feeds + targeted Bing News RSS feeds for Spanish-occupied islands / Moroccan sovereignty
    val defaultSources: List<MonitoredSource> = listOf(
        src("hespress_fr", "Hespress FR", "https://fr.hespress.com", "https://fr.hespress.com/feed", VolumeId.VOL_01, "Maroc", "Maghreb", "FR", ReliabilityGrade.B, PriorityLevel.P1),
        src("hespress_ar", "Hespress AR", "https://www.hespress.com", "https://www.hespress.com/feed", VolumeId.VOL_01, "Maroc", "Maghreb", "AR", ReliabilityGrade.B, PriorityLevel.P1),
        src("le360_fr", "Le360 FR", "https://fr.le360.ma", "https://fr.le360.ma/arc/outboundfeeds/rss/?outputType=xml", VolumeId.VOL_01, "Maroc", "Maghreb", "FR", ReliabilityGrade.B, PriorityLevel.P1),
        src("le360_ar", "Le360 AR", "https://ar.le360.ma", "https://ar.le360.ma/arc/outboundfeeds/rss/?outputType=xml", VolumeId.VOL_01, "Maroc", "Maghreb", "AR", ReliabilityGrade.B, PriorityLevel.P1),
        src("telquel", "TelQuel", "https://telquel.ma", "https://telquel.ma/feed", VolumeId.VOL_01, "Maroc", "Maghreb", "FR", ReliabilityGrade.B, PriorityLevel.P2),
        src("yabiladi", "Yabiladi", "https://www.yabiladi.com", "https://www.yabiladi.com/rss/news.rss", VolumeId.VOL_01, "Maroc", "Maghreb", "FR", ReliabilityGrade.B, PriorityLevel.P2),
        src("challenge", "Challenge.ma", "https://www.challenge.ma", "https://www.challenge.ma/feed/", VolumeId.VOL_01, "Maroc", "Maghreb", "FR", ReliabilityGrade.B, PriorityLevel.P2),
        src("defensa", "Defensa.com", "https://www.defensa.com", "https://www.defensa.com/rss", VolumeId.VOL_04, "Espagne", "Europe", "ES", ReliabilityGrade.B, PriorityLevel.P1),
        src("gcaptain", "gCaptain Maritime Defense", "https://gcaptain.com", "https://gcaptain.com/category/maritime-defense-news/feed/", VolumeId.VOL_04, "International", "Global", "EN", ReliabilityGrade.A, PriorityLevel.P1),
        src("maritime_exec", "Maritime Executive", "https://maritime-executive.com", "https://maritime-executive.com/articles.rss", VolumeId.VOL_03, "International", "Global", "EN", ReliabilityGrade.A, PriorityLevel.P1),
        src("usni_news", "USNI News", "https://news.usni.org", "https://news.usni.org/feed", VolumeId.VOL_04, "États-Unis", "Amériques", "EN", ReliabilityGrade.A, PriorityLevel.P1),
        src("defenceweb", "defenceWeb", "https://www.defenceweb.co.za", "https://www.defenceweb.co.za/feed/", VolumeId.VOL_03, "Afrique du Sud", "Afrique", "EN", ReliabilityGrade.A, PriorityLevel.P1),
        src("naval_news", "Naval News", "https://www.navalnews.com", "https://www.navalnews.com/feed/", VolumeId.VOL_04, "International", "Global", "EN", ReliabilityGrade.A, PriorityLevel.P1),
        src("tsa_algerie", "TSA Algérie", "https://www.tsa-algerie.com", "https://www.tsa-algerie.com/feed/", VolumeId.VOL_02, "Algérie", "Maghreb", "FR", ReliabilityGrade.C, PriorityLevel.P2),
        src("algerie360", "Algérie 360", "https://www.algerie360.com", "https://www.algerie360.com/feed/", VolumeId.VOL_02, "Algérie", "Maghreb", "FR", ReliabilityGrade.C, PriorityLevel.P3),
        src("echorouk", "Echorouk", "https://www.echoroukonline.com", "https://www.echoroukonline.com/feed", VolumeId.VOL_02, "Algérie", "Maghreb", "AR", ReliabilityGrade.C, PriorityLevel.P3),
        src("ennahar", "Ennahar", "https://www.ennaharonline.com", "https://www.ennaharonline.com/feed/", VolumeId.VOL_02, "Algérie", "Maghreb", "AR", ReliabilityGrade.C, PriorityLevel.P3),
        src("el_bilad", "El Bilad", "https://www.elbilad.net", "https://www.elbilad.net/rss", VolumeId.VOL_02, "Algérie", "Maghreb", "AR", ReliabilityGrade.D, PriorityLevel.P3),
        src("el_pais", "El País", "https://elpais.com", "https://feeds.elpais.com/mrss-s/pages/ep/site/elpais.com/portada", VolumeId.VOL_02, "Espagne", "Europe", "ES", ReliabilityGrade.A, PriorityLevel.P2),
        src("allafrica", "AllAfrica", "https://allafrica.com", "https://allafrica.com/tools/headlines/rdf/latest/headlines.rdf", VolumeId.VOL_02, "Afrique", "Afrique", "EN", ReliabilityGrade.B, PriorityLevel.P2),
        src("rfi", "RFI", "https://www.rfi.fr", "https://www.rfi.fr/fr/rss", VolumeId.VOL_03, "France", "Europe", "FR", ReliabilityGrade.A, PriorityLevel.P2),
        src("france24", "France 24", "https://www.france24.com", "https://www.france24.com/fr/rss", VolumeId.VOL_03, "France", "Europe", "FR", ReliabilityGrade.A, PriorityLevel.P2),
        src("bbc_news", "BBC News", "https://www.bbc.com/news", "https://feeds.bbci.co.uk/news/world/rss.xml", VolumeId.VOL_03, "Royaume-Uni", "Europe", "EN", ReliabilityGrade.A, PriorityLevel.P2),
        src("ukrinform", "Ukrinform", "https://www.ukrinform.net", "https://www.ukrinform.net/rss/block-lastnews", VolumeId.VOL_03, "Ukraine", "Europe", "EN", ReliabilityGrade.B, PriorityLevel.P3),
        src("defense_news", "Defense News", "https://www.defensenews.com", "https://www.defensenews.com/arc/outboundfeeds/rss/?outputType=xml", VolumeId.VOL_04, "États-Unis", "Amériques", "EN", ReliabilityGrade.A, PriorityLevel.P1),

        // Targeted island & North African rock outposts sovereignty monitoring (Bing News RSS search feeds)
        bingSrc("el_debate_islands", "El Debate (Îlots/ES)", "https://www.eldebate.com", "site:eldebate.com (Melilla OR Chafarinas OR Alhucemas OR \"Velez de la Gomera\" OR Perejil OR peñones)", VolumeId.VOL_02, "Espagne", "Europe", "ES", ReliabilityGrade.B, PriorityLevel.P1),
        bingSrc("moncloa_islands", "La Moncloa (Peñones/ES)", "https://www.lamoncloa.gob.es", "site:lamoncloa.gob.es (peñones OR Chafarinas OR Alhucemas OR \"Velez de la Gomera\" OR Melilla OR Ceuta)", VolumeId.VOL_02, "Espagne", "Europe", "ES", ReliabilityGrade.A, PriorityLevel.P1),
        bingSrc("aljazeera_islands", "Al Jazeera (North Africa)", "https://www.aljazeera.com", "site:aljazeera.com (Ceuta OR Melilla OR Chafarinas OR Perejil OR \"North Africa\" Spain)", VolumeId.VOL_02, "International", "Global", "EN", ReliabilityGrade.A, PriorityLevel.P1),
        bingSrc("mwn_islands", "Morocco World News (Îlots)", "https://www.moroccoworldnews.com", "site:moroccoworldnews.com (Chafarinas OR Alhucemas OR \"Velez de la Gomera\" OR Perejil OR Leila OR \"Spanish flags\")", VolumeId.VOL_02, "Maroc", "Maghreb", "EN", ReliabilityGrade.B, PriorityLevel.P1),
        bingSrc("yabiladi_islands", "Yabiladi (Îlots/Anti-drone)", "https://www.yabiladi.com", "site:yabiladi.com (Chafarinas OR Alhucemas OR \"Velez de la Gomera\" OR Perejil OR Leila OR anti-drone)", VolumeId.VOL_02, "Maroc", "Maghreb", "FR", ReliabilityGrade.B, PriorityLevel.P1),
        bingSrc("bladi_islands", "Bladi (Chafarinas/Armada)", "https://www.bladi.net", "site:bladi.net (Chafarinas OR Alhucemas OR \"Velez de la Gomera\" OR Perejil OR Leila OR \"marine espagnole\")", VolumeId.VOL_02, "Maroc", "Maghreb", "FR", ReliabilityGrade.B, PriorityLevel.P2),
        bingSrc("maldita_islands", "Maldita.es (Présides/ES)", "https://maldita.es", "site:maldita.es (Chafarinas OR Alhucemas OR \"Velez de la Gomera\" OR Peñón OR Melilla OR Perejil)", VolumeId.VOL_02, "Espagne", "Europe", "ES", ReliabilityGrade.B, PriorityLevel.P2),
        bingSrc("voa_perejil", "VOA News (Perejil/Maroc)", "https://www.voanews.com", "site:voanews.com (Perejil OR \"Morocco\" \"Spain\" islands OR Ceuta OR Melilla)", VolumeId.VOL_02, "États-Unis", "Amériques", "EN", ReliabilityGrade.A, PriorityLevel.P2),
        bingSrc("dawn_perejil", "Dawn (Perejil/Crisis)", "https://www.dawn.com", "site:dawn.com (Perejil OR Morocco Spain troop deployment island)", VolumeId.VOL_02, "International", "Global", "EN", ReliabilityGrade.B, PriorityLevel.P3),
        bingSrc("revueconflits_islands", "Revue Conflits (Géopolitique)", "https://www.revueconflits.com", "site:revueconflits.com (\"Velez de la Gomera\" OR Chafarinas OR Alhucemas OR Perejil OR Maroc Espagne)", VolumeId.VOL_02, "France", "Europe", "FR", ReliabilityGrade.B, PriorityLevel.P2),

        // Extended priority Naval, Military & Maritime Defense feeds (direct RSS + targeted Bing News RSS)
        bingSrc("map_morocco", "MAP (Maghreb Arabe Presse)", "https://www.mapnews.ma", "site:mapnews.ma (\"Mohammed VI\" OR \"Moulay El Hassan\" OR \"Marine Royale\" OR \"Forces Armées Royales\" OR port)", VolumeId.VOL_00, "Maroc", "Maghreb", "FR", ReliabilityGrade.A, PriorityLevel.P1),
        bingSrc("marine_royale_ma", "Veille Marine Royale & FAR", "https://www.mapnews.ma", "\"Marine Royale\" OR \"Forces Armées Royales\" OR \"African Lion\" Maroc OR \"Inspecteur Général des FAR\"", VolumeId.VOL_01, "Maroc", "Maghreb", "FR", ReliabilityGrade.A, PriorityLevel.P1),
        bingSrc("far_ar_ma", "اليقظة: البحرية الملكية وFAR", "https://www.hespress.com", "\"البحرية الملكية\" OR \"القوات المسلحة الملكية\" OR \"الأسد الإفريقي\" OR \"الداخلة الأطلسي\"", VolumeId.VOL_01, "Maroc", "Maghreb", "AR", ReliabilityGrade.A, PriorityLevel.P1),
        src("mer_et_marine", "Mer et Marine", "https://www.meretmarine.com", "https://www.meretmarine.com/fr/rss.xml", VolumeId.VOL_04, "France", "Europe", "FR", ReliabilityGrade.A, PriorityLevel.P1),
        src("opex360", "Opex360", "https://www.opex360.com", "https://www.opex360.com/feed/", VolumeId.VOL_04, "France", "Europe", "FR", ReliabilityGrade.A, PriorityLevel.P1),
        src("breaking_defense", "Breaking Defense (Sea)", "https://breakingdefense.com", "https://breakingdefense.com/category/sea/feed", VolumeId.VOL_04, "États-Unis", "Amériques", "EN", ReliabilityGrade.A, PriorityLevel.P1),
        src("the_war_zone", "The War Zone (Sea)", "https://www.twz.com", "https://www.twz.com/category/sea/feed", VolumeId.VOL_04, "États-Unis", "Amériques", "EN", ReliabilityGrade.A, PriorityLevel.P1),
        src("navy_lookout", "Navy Lookout", "https://www.navylookout.com", "https://www.navylookout.com/feed/", VolumeId.VOL_04, "Royaume-Uni", "Europe", "EN", ReliabilityGrade.A, PriorityLevel.P1),
        src("infodefensa", "Infodefensa", "https://www.infodefensa.com", "https://www.infodefensa.com/rss/noticias.xml", VolumeId.VOL_04, "Espagne", "Europe", "ES", ReliabilityGrade.B, PriorityLevel.P1),
        src("zona_militar", "Zona Militar", "https://www.zona-militar.com", "https://www.zona-militar.com/feed/", VolumeId.VOL_04, "Argentine", "Amériques", "ES", ReliabilityGrade.B, PriorityLevel.P1),
        src("poder_naval", "Poder Naval", "https://www.naval.com.br", "https://www.naval.com.br/blog/feed/", VolumeId.VOL_04, "Brésil", "Amériques", "PT", ReliabilityGrade.B, PriorityLevel.P1),
        src("defence24", "Defence24", "https://defence24.com", "https://defence24.com/rss", VolumeId.VOL_04, "Pologne", "Europe", "EN", ReliabilityGrade.B, PriorityLevel.P1),
        src("marinelog", "MarineLog", "https://www.marinelog.com", "https://www.marinelog.com/feed/", VolumeId.VOL_03, "États-Unis", "Amériques", "EN", ReliabilityGrade.B, PriorityLevel.P1),
        src("menadefense", "MenaDefense", "https://www.menadefense.net", "https://www.menadefense.net/feed/", VolumeId.VOL_04, "Algérie", "Maghreb", "FR", ReliabilityGrade.C, PriorityLevel.P1),
        src("hartpunkt", "Hartpunkt", "https://www.hartpunkt.de", "https://www.hartpunkt.de/feed/", VolumeId.VOL_04, "Allemagne", "Europe", "DE", ReliabilityGrade.B, PriorityLevel.P1),
        src("uk_defence_journal", "UK Defence Journal (Sea)", "https://ukdefencejournal.org.uk", "https://ukdefencejournal.org.uk/news/sea/feed", VolumeId.VOL_04, "Royaume-Uni", "Europe", "EN", ReliabilityGrade.A, PriorityLevel.P1),
        src("naval_technology", "Naval Technology", "https://www.naval-technology.com", "https://www.naval-technology.com/news/feed/", VolumeId.VOL_04, "Royaume-Uni", "Europe", "EN", ReliabilityGrade.A, PriorityLevel.P1),
        src("army_recognition", "Naval / Army Recognition", "https://www.armyrecognition.com", "https://www.armyrecognition.com/rss", VolumeId.VOL_04, "Belgique", "Europe", "EN", ReliabilityGrade.B, PriorityLevel.P1),
        src("war_on_the_rocks", "War on the Rocks", "https://warontherocks.com", "https://warontherocks.com/feed/", VolumeId.VOL_03, "États-Unis", "Amériques", "EN", ReliabilityGrade.A, PriorityLevel.P1),
        src("meta_defense", "Meta-Defense", "https://meta-defense.fr", "https://meta-defense.fr/feed/", VolumeId.VOL_04, "France", "Europe", "FR", ReliabilityGrade.A, PriorityLevel.P1),
        src("splash247", "Splash247 Maritime", "https://splash247.com", "https://splash247.com/feed/", VolumeId.VOL_03, "International", "Global", "EN", ReliabilityGrade.A, PriorityLevel.P1),
        src("seatrade_maritime", "Seatrade Maritime", "https://www.seatrade-maritime.com", "https://www.seatrade-maritime.com/rss.xml", VolumeId.VOL_03, "Royaume-Uni", "Global", "EN", ReliabilityGrade.A, PriorityLevel.P1),
        bingSrc("nato_marcom", "NATO MARCOM", "https://mc.nato.int", "site:mc.nato.int OR \"NATO MARCOM\" OR \"SNMG1\" OR \"SNMG2\" OR \"Standing NATO Maritime\"", VolumeId.VOL_03, "OTAN", "Europe", "EN", ReliabilityGrade.A, PriorityLevel.P1),
        bingSrc("eunavfor_atalanta", "EUNAVFOR Atalanta / Aspides", "https://eunavfor.eu", "site:eunavfor.eu OR \"EUNAVFOR\" OR \"Operation Aspides\" OR \"Operation Atalanta\" naval", VolumeId.VOL_03, "Union Européenne", "Europe", "EN", ReliabilityGrade.A, PriorityLevel.P1),
        bingSrc("ukmto_alerts", "UKMTO Maritime Alerts", "https://www.ukmto.org", "\"UKMTO\" OR \"Red Sea\" vessel attack OR \"Bab el-Mandeb\" maritime alert", VolumeId.VOL_03, "Royaume-Uni", "Global", "EN", ReliabilityGrade.A, PriorityLevel.P1),
        src("janes_naval", "Janes Defence News", "https://www.janes.com", "https://www.janes.com/feeds/news", VolumeId.VOL_04, "Royaume-Uni", "Europe", "EN", ReliabilityGrade.A, PriorityLevel.P1),
        bingSrc("rid_italy", "RID (Rivista Italiana Difesa)", "https://www.rid.it", "site:rid.it (marina OR fregata OR sottomarino OR navale OR mediterraneo)", VolumeId.VOL_04, "Italie", "Europe", "IT", ReliabilityGrade.A, PriorityLevel.P1),
        bingSrc("csis_maritime", "CSIS Maritime Security", "https://www.csis.org", "site:csis.org (navy OR maritime OR submarine OR \"Red Sea\" OR Hormuz OR Gibraltar)", VolumeId.VOL_03, "États-Unis", "Amériques", "EN", ReliabilityGrade.A, PriorityLevel.P1),
        src("us_navy_official", "U.S. Navy Official", "https://www.navy.mil", "https://www.navy.mil/DesktopModules/ArticleCS/RSS.ashx?ContentType=1&Site=1067&max=10", VolumeId.VOL_04, "États-Unis", "Amériques", "EN", ReliabilityGrade.A, PriorityLevel.P1),
        bingSrc("marine_nationale_fr", "Marine Nationale (FR)", "https://www.defense.gouv.fr", "site:defense.gouv.fr/marine OR \"Marine nationale\" (frégate OR sous-marin OR Méditerranée OR Atlantique)", VolumeId.VOL_04, "France", "Europe", "FR", ReliabilityGrade.A, PriorityLevel.P1),
        bingSrc("armada_espana", "Armada Española (ES)", "https://armada.defensa.gob.es", "site:armada.defensa.gob.es OR \"Armada Española\" (Estrecho OR Melilla OR Ceuta OR Chafarinas OR fragata OR submarino)", VolumeId.VOL_02, "Espagne", "Europe", "ES", ReliabilityGrade.A, PriorityLevel.P1),
        bingSrc("icc_imb_piracy", "ICC IMB Piracy Centre", "https://www.icc-ccs.org", "\"ICC IMB\" OR \"Gulf of Guinea\" piracy OR maritime hijacking OR tanker seizure", VolumeId.VOL_03, "International", "Global", "EN", ReliabilityGrade.A, PriorityLevel.P1),
        bingSrc("military_africa", "Military Africa", "https://www.military.africa", "site:military.africa (navy OR naval OR Morocco OR Algeria OR frigate OR submarine OR patrol)", VolumeId.VOL_04, "Afrique", "Afrique", "EN", ReliabilityGrade.B, PriorityLevel.P1),
        bingSrc("turkish_naval", "TurDef / Turkish Naval", "https://www.turdef.com", "site:turdef.com (navy OR frigate OR submarine OR drone OR USV OR Mediterranean)", VolumeId.VOL_04, "Turquie", "Global", "EN", ReliabilityGrade.B, PriorityLevel.P1),
        bingSrc("defense_arabic", "Defense Arabia (الأخبار العسكرية)", "https://www.defensearabia.com", "site:defensearabia.com (البحرية OR فرقاطة OR غواصة OR المغرب OR الجزائر OR البحر الأحمر)", VolumeId.VOL_04, "MENA", "Global", "AR", ReliabilityGrade.B, PriorityLevel.P1),
        bingSrc("jeune_afrique_sec", "Jeune Afrique (Défense)", "https://www.jeuneafrique.com", "site:jeuneafrique.com (\"Marine royale\" OR Maroc OR Algérie OR défense OR port OR Atlantique OR Sahara)", VolumeId.VOL_02, "Panafricain", "Afrique", "FR", ReliabilityGrade.B, PriorityLevel.P2),
        bingSrc("publico_pt_nav", "Público Portugal (Marinha)", "https://www.publico.pt", "site:publico.pt (Marinha OR fragata OR submarino OR Atlântico OR Marrocos OR NATO)", VolumeId.VOL_02, "Portugal", "Europe", "PT", ReliabilityGrade.A, PriorityLevel.P2),
        bingSrc("el_mundo_nav", "El Mundo (Defensa/Mar)", "https://www.elmundo.es", "site:elmundo.es (Armada OR Gibraltar OR Ceuta OR Melilla OR Marruecos OR Chafarinas OR fragata)", VolumeId.VOL_02, "Espagne", "Europe", "ES", ReliabilityGrade.B, PriorityLevel.P2),
        bingSrc("abc_es_nav", "ABC España (Defensa)", "https://www.abc.es", "site:abc.es (Armada OR fragata OR submarino OR Marruecos OR Ceuta OR Melilla OR Gibraltar)", VolumeId.VOL_02, "Espagne", "Europe", "ES", ReliabilityGrade.B, PriorityLevel.P2),

        // User-requested specialized naval & defense RSS feeds
        src("usni_blog", "USNI Blog", "https://blog.usni.org", "https://blog.usni.org/feed", VolumeId.VOL_04, "États-Unis", "Amériques", "EN", ReliabilityGrade.A, PriorityLevel.P1),
        src("naval_today", "Naval Today", "https://www.navaltoday.com", "https://www.navaltoday.com/feed/", VolumeId.VOL_04, "International", "Global", "EN", ReliabilityGrade.A, PriorityLevel.P1),
        src("defence_blog_navy", "Defence Blog (Navy)", "https://defence-blog.com", "https://defence-blog.com/category/news/navy/feed/", VolumeId.VOL_04, "International", "Global", "EN", ReliabilityGrade.B, PriorityLevel.P1),
        src("naval_post", "Naval Post", "https://navalpost.com", "https://navalpost.com/feed/", VolumeId.VOL_04, "International", "Global", "EN", ReliabilityGrade.A, PriorityLevel.P1),
        src("hi_sutton", "H I Sutton (Covert Shores)", "https://www.hisutton.com", "https://www.hisutton.com/feed.xml", VolumeId.VOL_04, "Royaume-Uni", "Europe", "EN", ReliabilityGrade.A, PriorityLevel.P1),
        src("cimsec", "CIMSEC", "https://cimsec.org", "https://cimsec.org/feed/", VolumeId.VOL_03, "États-Unis", "Amériques", "EN", ReliabilityGrade.A, PriorityLevel.P1),
        src("seapower_mag", "Seapower Magazine", "https://seapowermagazine.org", "https://seapowermagazine.org/feed/", VolumeId.VOL_04, "États-Unis", "Amériques", "EN", ReliabilityGrade.A, PriorityLevel.P1),
        src("navy_times", "Navy Times", "https://www.navytimes.com", "https://www.navytimes.com/arc/outboundfeeds/rss/?outputType=xml", VolumeId.VOL_04, "États-Unis", "Amériques", "EN", ReliabilityGrade.A, PriorityLevel.P1),
        src("task_and_purpose_navy", "Task & Purpose (Navy)", "https://taskandpurpose.com", "https://taskandpurpose.com/category/navy/feed/", VolumeId.VOL_04, "États-Unis", "Amériques", "EN", ReliabilityGrade.B, PriorityLevel.P1),
        src("naval_review_ca", "Canadian Naval Review", "https://www.navalreview.ca", "https://www.navalreview.ca/feed/", VolumeId.VOL_04, "Canada", "Amériques", "EN", ReliabilityGrade.A, PriorityLevel.P1),
        src("apdr", "Asia-Pacific Defence Reporter", "https://asiapacificdefencereporter.com", "https://asiapacificdefencereporter.com/feed", VolumeId.VOL_04, "Australie", "Global", "EN", ReliabilityGrade.B, PriorityLevel.P1),
        src("defence_connect_naval", "Defence Connect (Naval)", "https://www.defenceconnect.com.au", "https://www.defenceconnect.com.au/naval?format=feed&type=rss", VolumeId.VOL_04, "Australie", "Global", "EN", ReliabilityGrade.B, PriorityLevel.P1),
        src("idrw", "IDRW (Indian Defence)", "https://idrw.org", "https://idrw.org/feed/", VolumeId.VOL_04, "Inde", "Global", "EN", ReliabilityGrade.B, PriorityLevel.P2),
        src("adu_navy", "Aviation & Defence Universe (Navy)", "https://www.aviation-defence-universe.com", "https://www.aviation-defence-universe.com/navy-news/feed/", VolumeId.VOL_04, "Inde", "Global", "EN", ReliabilityGrade.B, PriorityLevel.P1),
        src("devrim_yaylali", "Turkish Navy (Devrim Yaylalı)", "https://devrimyaylali.com", "https://devrimyaylali.com/feed/", VolumeId.VOL_04, "Turquie", "Europe", "EN", ReliabilityGrade.A, PriorityLevel.P1),

        // Dedicated monitoring for Moroccan migration / immigration on the small islands & présides
        bingSrc("islands_migration_ma", "Veille Migration Îlots (Maroc/ES)", "https://www.yabiladi.com", "(Chafarinas OR Alhucemas OR \"Velez de la Gomera\" OR Perejil OR Leila OR Ceuta OR Melilla) (migrants OR migration OR immigration OR patera OR clandestins OR harraga OR Maroc OR Morocco)", VolumeId.VOL_02, "Maroc", "Maghreb", "FR", ReliabilityGrade.B, PriorityLevel.P1)
    )

    val monitoredIslands: List<MonitoredTerritory> = listOf(
        MonitoredTerritory(
            id = "chafarinas",
            nameFr = "Îles Chafarinas (sous contrôle espagnol depuis 1848)",
            nameAr = "جزر إشفارن / الجعفرية (تحت السيطرة الإسبانية منذ 1848)",
            statusNoteFr = "Suivi ferme aquacole marocaine, systèmes anti-drone et patrouilles Armada Española.",
            statusNoteAr = "متابعة ملف مزرعة الأسماك المغربية، أنظمة مكافحة الطائرات المسيرة ودوريات البحرية الإسبانية.",
            islets = listOf("Isla del Congreso", "Isla de Isabel II", "Isla del Rey")
        ),
        MonitoredTerritory(
            id = "alhucemas",
            nameFr = "Îles d'Alhucemas (depuis 1673)",
            nameAr = "جزر الحسيمة (منذ 1673)",
            statusNoteFr = "Suivi drapeaux, cimetières militaires / transferts de dépouilles et présence navale.",
            statusNoteAr = "متابعة تقارير الأعلام، نقل الرفات من مقابر الجزر والتواجد البحري.",
            islets = listOf("Peñón de Alhucemas", "Isla de Mar", "Isla de Tierra")
        ),
        MonitoredTerritory(
            id = "velez",
            nameFr = "Peñón de Vélez de la Gomera (1508 / repris en 1564)",
            nameAr = "صخرة باديس / فيليث دي لا غوميرا (1508 / 1564)",
            statusNoteFr = "Ancienne île reliée aujourd'hui à la côte marocaine par un isthme étroit (Revue Conflits).",
            statusNoteAr = "جزيرة سابقة متصلة اليوم بالساحل المغربي عبر برزخ ضيق.",
            islets = listOf("Peñón de Vélez de la Gomera", "Isthme marocain")
        ),
        MonitoredTerritory(
            id = "perejil",
            nameFr = "Îlot Perejil / Leila (statut disputé — crise de juillet 2002)",
            nameAr = "جزيرة ليلى / بيريخيل (وضع متنازع عليه — أزمة يوليو 2002)",
            statusNoteFr = "Îlot inhabité près de Ceuta ; théâtre de la confrontation maroco-espagnole de 2002.",
            statusNoteAr = "جزيرة غير مأهولة قرب سبتة؛ مسرح الأزمة المغربية الإسبانية في يوليو 2002.",
            islets = listOf("Perejil / Leila (Layla)")
        )
    )

    private fun src(
        id: String,
        name: String,
        url: String,
        rssUrl: String,
        volume: VolumeId,
        country: String,
        region: String,
        lang: String,
        rel: ReliabilityGrade,
        priority: PriorityLevel
    ) = MonitoredSource(
        id = id,
        name = name,
        url = url,
        rssUrl = rssUrl,
        platform = SourcePlatform.WEB_RSS.name,
        volume = volume.name,
        country = country,
        region = region,
        language = lang,
        reliability = rel.name,
        priority = priority.name,
        enabled = true,
        lastStatus = "VERIFIED"
    )

    private fun bingSrc(
        id: String,
        name: String,
        url: String,
        query: String,
        volume: VolumeId,
        country: String,
        region: String,
        lang: String,
        rel: ReliabilityGrade,
        priority: PriorityLevel
    ): MonitoredSource {
        val encoded = java.net.URLEncoder.encode(query, java.nio.charset.StandardCharsets.UTF_8.name())
        return MonitoredSource(
            id = id,
            name = name,
            url = url,
            rssUrl = "https://www.bing.com/news/search?q=$encoded&format=rss",
            platform = SourcePlatform.WEB_RSS.name,
            volume = volume.name,
            country = country,
            region = region,
            language = lang,
            reliability = rel.name,
            priority = priority.name,
            enabled = true,
            lastStatus = "VERIFIED"
        )
    }

    val keywordsByVolume: Map<VolumeId, List<String>> = mapOf(
        VolumeId.VOL_00 to listOf(
            "Roi Mohammed VI", "SM le Roi", "Prince Héritier Moulay El Hassan",
            "Prince Moulay Rachid", "Princesses royales", "audience royale",
            "discours royal", "inauguration royale", "cérémonie royale",
            "الملك محمد السادس", "الأمير مولاي الحسن", "الأمير مولاي رشيد", "الأنشطة الملكية"
        ),
        VolumeId.VOL_01 to listOf(
            "Marine Royale", "Forces Armées Royales", "FAR Maroc", "Inspecteur de la Marine Royale",
            "Inspecteur Général des FAR", "African Lion", "Forces Royales Air", "Gendarmerie Royale",
            "ADEN", "hôpital de campagne militaire", "maintien de la paix",
            "Tanger Med", "Nador West Med", "Dakhla Atlantique", "Port de Casablanca", "Port d'Agadir",
            "garde-côtes Maroc", "pêche maritime Maroc", "souveraineté maritime",
            "البحرية الملكية", "القوات المسلحة الملكية", "ميناء طنجة المتوسط", "الداخلة الأطلسي"
        ),
        VolumeId.VOL_02 to listOf(
            "Détroit de Gibraltar", "Méditerranée occidentale", "Maghreb marine",
            "Algérie marine", "Espagne marine", "Portugal marine", "Mauritanie pêche",
            "Afrique de l'Ouest maritime", "Sahara marocain", "golfe de Guinée piraterie",
            "Armada Española", "Marine algérienne", "Atlantique africain",
            "Chafarinas", "Isla del Congreso", "Isla de Isabel II", "Isla del Rey",
            "Alhucemas", "Peñón de Alhucemas", "Isla de Mar", "Isla de Tierra",
            "Peñón de Vélez de la Gomera", "Vélez de la Gomera", "Perejil", "îlot Leila", "Layla",
            "peñones", "plazas de soberanía", "Ceuta", "Melilla", "anti-drone Chafarinas",
            "Moroccan fish farm", "island cemeteries", "Spanish flags removed",
            "مضيق جبل طارق", "غرب المتوسط", "الجزائر بحرية", "الصحراء المغربية",
            "جزر إشفارن", "الجزر الجعفرية", "جزر الحسيمة", "صخرة باديس", "جزيرة ليلى"
        ),
        VolumeId.VOL_03 to listOf(
            "NATO MARCOM", "OTAN naval", "Canal de Suez", "Mer Rouge", "Bab el-Mandeb",
            "Détroit d'Ormuz", "Détroit de Malacca", "Houthi shipping", "piracy maritime",
            "shipping disruption", "incident maritime", "US Navy", "Royal Navy", "Marine Nationale",
            "océan Indien", "Afrique de l'Est maritime", "Mer Noire naval"
        ),
        VolumeId.VOL_04 to listOf(
            "frégate", "corvette", "sous-marin", "porte-avions", "patrouilleur",
            "aviation navale", "patrouille maritime", "drone naval", "USV", "UUV",
            "chantier naval", "contrat défense navale", "exercice naval", "FREMM", "SIGMA",
            "warship", "submarine", "frigate", "corvette", "naval procurement", "shipyard"
        )
    )

    val excludedKeywordsByGroup: Map<String, List<String>> = mapOf(
        "Sports & Football" to listOf(
            "football", "botola", "can 2025", "can 2026", "ligue des champions", "champions league",
            "fifa", "caf ", "hakimi", "raja ", "wydad", "psg", "real madrid", "barcelona",
            "match", "buteur", "mercato", "كرة القدم", "البطولة", "المنتخب", "مباراة", "الوداد", "الرجاء"
        ),
        "Divertissement & People" to listOf(
            "cinéma", "concert", "festival musique", "télé-réalité", "actrice", "chanteur",
            "célébrité", "people", "fashion", "mode ", "influenceur", "tiktok", "ramadan serie",
            "مسلسل", "فنان", "مهرجان غنائي", "مشاهير", "أغنية"
        ),
        "Élections & Politique interne hors défense" to listOf(
            "élections municipales", "campagne électorale", "remaniement local", "sondage électoral",
            "bataille parlementaire", "retraite réforme", "prix des tomates", "météo plage",
            "الانتخابات البلدية", "حملة انتخابية", "أسعار الخضر"
        ),
        "VOL. 00 — Actions indirectes exclues" to listOf(
            "sur hautes instructions", "en application des hautes instructions",
            "بتعليمات سامية", "تنفيذا للتعليمات السامية"
        )
    )

    val bingSearchQueriesByVolume: Map<VolumeId, List<String>> = mapOf(
        VolumeId.VOL_04 to listOf(
            "frigate OR submarine OR destroyer OR corvette naval warship",
            "défense navale frégate sous-marin drone naval USV chantier naval",
            "naval procurement shipyard aircraft carrier torpedo ASW exercise",
            "فرقاطة OR غواصة OR مدمرة OR حاملة طائرات OR البحرية",
            "navy warship deployment",
            "coast guard patrol vessel",
            "marine nationale frégate mission",
            "Armada buque de guerra OR fragata OR submarino",
            "naval drill OR naval exercise",
            "navy missile test at sea"
        ),
        VolumeId.VOL_01 to listOf(
            "Marine Royale Maroc OR FAR Maroc OR Inspecteur Marine Royale",
            "Tanger Med OR Dakhla Atlantique OR Nador West Med port",
            "African Lion Morocco OR Moroccan Navy frigate SIGMA FREMM",
            "البحرية الملكية OR القوات المسلحة الملكية OR طنجة المتوسط"
        ),
        VolumeId.VOL_03 to listOf(
            "NATO MARCOM OR SNMG1 OR SNMG2 OR Sixth Fleet naval",
            "UKMTO OR Red Sea OR Bab el-Mandeb OR Houthi ship attack",
            "Hormuz OR Suez Canal OR Malacca maritime security naval incident",
            "EUNAVFOR Aspides OR Atalanta OR Gulf of Guinea piracy tanker"
        ),
        VolumeId.VOL_02 to listOf(
            "Détroit de Gibraltar OR Armada Española OR Marine algérienne naval",
            "Chafarinas OR Alhucemas OR \"Vélez de la Gomera\" OR peñones Spain Morocco",
            "Perejil OR \"Leila island\" OR \"îlot Leila\" Morocco Spain",
            "Chafarinas OR Alhucemas OR \"Velez de la Gomera\" OR Ceuta OR Melilla migrants OR immigration OR patera Morocco",
            "جزر إشفارن OR جزر الحسيمة OR جزيرة ليلى OR صخرة باديس هجرة OR مهاجرين",
            "Sebta OR Ceuta",
            "Melilia OR Melilla",
            "سبتة",
            "مليلية",
            "Maroc immigration clandestine",
            "Maroc migrants",
            "Morocco migration",
            "Marruecos inmigración",
            "المغرب الهجرة غير النظامية"
        ),
        VolumeId.VOL_00 to listOf(
            "Roi Mohammed VI OR Moulay El Hassan OR Prince Moulay Rachid",
            "الملك محمد السادس OR الأمير مولاي الحسن"
        )
    )
}
