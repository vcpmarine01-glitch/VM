package com.example.data.model

object InternationalDirectory {
    // Rich searchable international media, naval defense, regional & advocacy directory
    val entries: List<DirectoryEntry> = listOf(
        // ALGÉRIE (22 outlets)
        d("dz_01", "TSA Algérie", "https://www.tsa-algerie.com", "https://www.tsa-algerie.com/feed/", "Algérie", "Algérie", "FR", VolumeId.VOL_02, ReliabilityGrade.C, rssVerified = true),
        d("dz_02", "Algérie 360", "https://www.algerie360.com", "https://www.algerie360.com/feed/", "Algérie", "Algérie", "FR", VolumeId.VOL_02, ReliabilityGrade.C, rssVerified = true),
        d("dz_03", "Echorouk Online", "https://www.echoroukonline.com", "https://www.echoroukonline.com/feed", "Algérie", "Algérie", "AR", VolumeId.VOL_02, ReliabilityGrade.C, rssVerified = true),
        d("dz_04", "Ennahar Online", "https://www.ennaharonline.com", "https://www.ennaharonline.com/feed/", "Algérie", "Algérie", "AR", VolumeId.VOL_02, ReliabilityGrade.C, rssVerified = true),
        d("dz_05", "El Bilad", "https://www.elbilad.net", "https://www.elbilad.net/rss", "Algérie", "Algérie", "AR", VolumeId.VOL_02, ReliabilityGrade.D, rssVerified = true),
        d("dz_06", "APS (Algérie Presse Service)", "https://www.aps.dz", null, "Algérie", "Algérie", "FR/AR", VolumeId.VOL_02, ReliabilityGrade.C, "Agence officielle"),
        d("dz_07", "El Watan", "https://elwatan-dz.com", null, "Algérie", "Algérie", "FR", VolumeId.VOL_02, ReliabilityGrade.C),
        d("dz_08", "El Khabar", "https://www.elkhabar.com", null, "Algérie", "Algérie", "AR", VolumeId.VOL_02, ReliabilityGrade.C),
        d("dz_09", "L'Expression DZ", "https://www.lexpressiondz.com", null, "Algérie", "Algérie", "FR", VolumeId.VOL_02, ReliabilityGrade.C),
        d("dz_10", "Le Soir d'Algérie", "https://www.lesoirdalgerie.com", null, "Algérie", "Algérie", "FR", VolumeId.VOL_02, ReliabilityGrade.C),
        d("dz_11", "Quotidien d'Oran", "https://www.lequotidien-oran.com", null, "Algérie", "Algérie", "FR", VolumeId.VOL_02, ReliabilityGrade.C),
        d("dz_12", "El Moudjahid", "https://www.elmoudjahid.dz", null, "Algérie", "Algérie", "FR", VolumeId.VOL_02, ReliabilityGrade.D, "Presse publique"),
        d("dz_13", "Horizons", "https://www.horizons.dz", null, "Algérie", "Algérie", "FR", VolumeId.VOL_02, ReliabilityGrade.D, "Presse publique"),
        d("dz_14", "La Patrie News", "https://lapatrienews.dz", null, "Algérie", "Algérie", "FR/AR", VolumeId.VOL_02, ReliabilityGrade.D),
        d("dz_15", "Algérie Patriotique", "https://www.algeriepatriotique.com", null, "Algérie", "Algérie", "FR", VolumeId.VOL_02, ReliabilityGrade.D),
        d("dz_16", "Algérie Maintenant", "https://algeriemaintenant.dz", null, "Algérie", "Algérie", "AR/FR", VolumeId.VOL_02, ReliabilityGrade.D),
        d("dz_17", "Sabqpress", "https://www.sabqpress.dz", null, "Algérie", "Algérie", "AR", VolumeId.VOL_02, ReliabilityGrade.D),
        d("dz_18", "Dzair Tube", "https://dzairtube.dz", null, "Algérie", "Algérie", "AR/FR", VolumeId.VOL_02, ReliabilityGrade.D),
        d("dz_19", "Maghreb Emergent", "https://maghrebemergent.net", null, "Algérie", "Algérie", "FR", VolumeId.VOL_02, ReliabilityGrade.C),
        d("dz_20", "Interlignes", "https://www.inter-lignes.com", null, "Algérie", "Algérie", "FR", VolumeId.VOL_02, ReliabilityGrade.C),
        d("dz_21", "Radio Algérienne", "https://news.radioalgerie.dz", null, "Algérie", "Algérie", "FR/AR", VolumeId.VOL_02, ReliabilityGrade.C, "Média public"),
        d("dz_22", "MenaDefense", "https://www.menadefense.net", null, "Algérie", "Algérie", "FR/EN", VolumeId.VOL_04, ReliabilityGrade.C, "Spécialisé défense MENA"),

        // AFRIQUE (30+ countries represented)
        d("af_01", "defenceWeb", "https://www.defenceweb.co.za", "https://www.defenceweb.co.za/feed/", "Afrique", "Afrique du Sud", "EN", VolumeId.VOL_04, ReliabilityGrade.A, "Référence défense africaine", rssVerified = true),
        d("af_02", "AllAfrica", "https://allafrica.com", "https://allafrica.com/tools/headlines/rdf/latest/headlines.rdf", "Afrique", "Panafricain", "EN/FR", VolumeId.VOL_02, ReliabilityGrade.B, rssVerified = true),
        d("af_03", "Jeune Afrique", "https://www.jeuneafrique.com", null, "Afrique", "Panafricain", "FR", VolumeId.VOL_02, ReliabilityGrade.B),
        d("af_04", "Agence Ecofin", "https://www.agenceecofin.com", null, "Afrique", "Panafricain", "FR", VolumeId.VOL_02, ReliabilityGrade.B),
        d("af_05", "AMI (Mauritanie)", "https://ami.mr", null, "Afrique", "Mauritanie", "AR/FR", VolumeId.VOL_02, ReliabilityGrade.C, "Agence officielle"),
        d("af_06", "Alakhbar", "https://alakhbar.info", null, "Afrique", "Mauritanie", "AR", VolumeId.VOL_02, ReliabilityGrade.C),
        d("af_07", "CRIDEM", "https://cridem.org", null, "Afrique", "Mauritanie", "FR", VolumeId.VOL_02, ReliabilityGrade.C),
        d("af_08", "APS Sénégal", "https://aps.sn", null, "Afrique", "Sénégal", "FR", VolumeId.VOL_02, ReliabilityGrade.B),
        d("af_09", "Seneweb", "https://www.seneweb.com", null, "Afrique", "Sénégal", "FR", VolumeId.VOL_02, ReliabilityGrade.C),
        d("af_10", "Fraternité Matin", "https://www.fratmat.info", null, "Afrique", "Côte d'Ivoire", "FR", VolumeId.VOL_02, ReliabilityGrade.B),
        d("af_11", "AIP (Côte d'Ivoire)", "https://www.aip.ci", null, "Afrique", "Côte d'Ivoire", "FR", VolumeId.VOL_02, ReliabilityGrade.B),
        d("af_12", "Punch Nigeria", "https://punchng.com", null, "Afrique", "Nigeria", "EN", VolumeId.VOL_02, ReliabilityGrade.B),
        d("af_13", "Premium Times", "https://www.premiumtimesng.com", null, "Afrique", "Nigeria", "EN", VolumeId.VOL_02, ReliabilityGrade.B),
        d("af_14", "Daily Graphic", "https://www.graphic.com.gh", null, "Afrique", "Ghana", "EN", VolumeId.VOL_02, ReliabilityGrade.B),
        d("af_15", "Cameroon Tribune", "https://www.cameroon-tribune.cm", null, "Afrique", "Cameroun", "FR/EN", VolumeId.VOL_02, ReliabilityGrade.C),
        d("af_16", "L'Union Gabon", "https://www.union.sonapresse.com", null, "Afrique", "Gabon", "FR", VolumeId.VOL_02, ReliabilityGrade.C),
        d("af_17", "ANGOP", "https://www.angop.ao", null, "Afrique", "Angola", "PT", VolumeId.VOL_02, ReliabilityGrade.C),
        d("af_18", "Jornal de Angola", "https://www.jornaldeangola.ao", null, "Afrique", "Angola", "PT", VolumeId.VOL_02, ReliabilityGrade.C),
        d("af_19", "News24", "https://www.news24.com", null, "Afrique", "Afrique du Sud", "EN", VolumeId.VOL_03, ReliabilityGrade.B),
        d("af_20", "TAP (Tunisie)", "https://www.tap.info.tn", null, "Afrique", "Tunisie", "FR/AR", VolumeId.VOL_02, ReliabilityGrade.B),
        d("af_21", "La Presse TN", "https://lapresse.tn", null, "Afrique", "Tunisie", "FR", VolumeId.VOL_02, ReliabilityGrade.B),
        d("af_22", "Libya Herald", "https://libyaherald.com", null, "Afrique", "Libye", "EN", VolumeId.VOL_02, ReliabilityGrade.C),
        d("af_23", "Al-Ahram", "https://english.ahram.org.eg", null, "Afrique", "Égypte", "EN", VolumeId.VOL_03, ReliabilityGrade.B),
        d("af_24", "Mada Masr", "https://www.madamasr.com", null, "Afrique", "Égypte", "EN/AR", VolumeId.VOL_03, ReliabilityGrade.B),
        d("af_25", "Nation Kenya", "https://nation.africa", null, "Afrique", "Kenya", "EN", VolumeId.VOL_03, ReliabilityGrade.B),
        d("af_26", "The Citizen", "https://www.thecitizen.co.tz", null, "Afrique", "Tanzanie", "EN", VolumeId.VOL_03, ReliabilityGrade.B),
        d("af_27", "Addis Standard", "https://addisstandard.com", null, "Afrique", "Éthiopie", "EN", VolumeId.VOL_03, ReliabilityGrade.B),
        d("af_28", "Radio Okapi", "https://www.radiookapi.net", null, "Afrique", "RDC", "FR", VolumeId.VOL_03, ReliabilityGrade.B),
        d("af_29", "A Semana", "https://www.asemana.publ.cv", null, "Afrique", "Cap-Vert", "PT", VolumeId.VOL_02, ReliabilityGrade.C),
        d("af_30", "The Point Gambia", "https://thepoint.gm", null, "Afrique", "Gambie", "EN", VolumeId.VOL_02, ReliabilityGrade.C),
        d("af_31", "Guinéenews", "https://guineenews.org", null, "Afrique", "Guinée", "FR", VolumeId.VOL_02, ReliabilityGrade.C),
        d("af_32", "La Nation Djibouti", "https://www.lanation.dj", null, "Afrique", "Djibouti", "FR", VolumeId.VOL_03, ReliabilityGrade.C),
        d("af_33", "Garowe Online", "https://www.garoweonline.com", null, "Afrique", "Somalie", "EN", VolumeId.VOL_03, ReliabilityGrade.C),
        d("af_34", "The Namibian", "https://www.namibian.com.na", null, "Afrique", "Namibie", "EN", VolumeId.VOL_03, ReliabilityGrade.B),
        d("af_35", "L'Express Maurice", "https://lexpress.mu", null, "Afrique", "Maurice", "FR", VolumeId.VOL_03, ReliabilityGrade.B),
        d("af_36", "Midi Madagasikara", "https://midi-madagasikara.mg", null, "Afrique", "Madagascar", "FR", VolumeId.VOL_03, ReliabilityGrade.C),
        d("af_37", "APAnews", "https://apanews.net", null, "Afrique", "Panafricain", "FR/EN", VolumeId.VOL_02, ReliabilityGrade.B),
        d("af_38", "aBamako", "https://news.abamako.com", null, "Afrique", "Mali", "FR", VolumeId.VOL_02, ReliabilityGrade.C),
        d("af_39", "Sud Quotidien", "https://www.sudquotidien.sn", null, "Afrique", "Sénégal", "FR", VolumeId.VOL_02, ReliabilityGrade.B),
        d("af_40", "Journal de Brazza", "https://www.journaldebrazza.com", null, "Afrique", "Congo", "FR", VolumeId.VOL_03, ReliabilityGrade.C),

        // EUROPE (13+ countries/regions)
        d("eu_01", "El País", "https://elpais.com", "https://feeds.elpais.com/mrss-s/pages/ep/site/elpais.com/portada", "Europe", "Espagne", "ES", VolumeId.VOL_02, ReliabilityGrade.A, rssVerified = true),
        d("eu_02", "Defensa.com", "https://www.defensa.com", "https://www.defensa.com/rss", "Europe", "Espagne", "ES", VolumeId.VOL_04, ReliabilityGrade.B, rssVerified = true),
        d("eu_03", "RFI", "https://www.rfi.fr", "https://www.rfi.fr/fr/rss", "Europe", "France", "FR", VolumeId.VOL_03, ReliabilityGrade.A, rssVerified = true),
        d("eu_04", "France 24", "https://www.france24.com", "https://www.france24.com/fr/rss", "Europe", "France", "FR", VolumeId.VOL_03, ReliabilityGrade.A, rssVerified = true),
        d("eu_05", "BBC News World", "https://www.bbc.com/news", "https://feeds.bbci.co.uk/news/world/rss.xml", "Europe", "Royaume-Uni", "EN", VolumeId.VOL_03, ReliabilityGrade.A, rssVerified = true),
        d("eu_06", "Ukrinform", "https://www.ukrinform.net", "https://www.ukrinform.net/rss/block-lastnews", "Europe", "Ukraine", "EN", VolumeId.VOL_03, ReliabilityGrade.B, rssVerified = true),
        d("eu_07", "Mer et Marine", "https://www.meretmarine.com", null, "Europe", "France", "FR", VolumeId.VOL_04, ReliabilityGrade.A, "Référence navale française"),
        d("eu_08", "Opex360", "https://www.opex360.com", null, "Europe", "France", "FR", VolumeId.VOL_04, ReliabilityGrade.A, "Défense & aéronavale"),
        d("eu_09", "El Mundo", "https://www.elmundo.es", null, "Europe", "Espagne", "ES", VolumeId.VOL_02, ReliabilityGrade.B),
        d("eu_10", "ABC España", "https://www.abc.es", null, "Europe", "Espagne", "ES", VolumeId.VOL_02, ReliabilityGrade.B),
        d("eu_11", "Infodefensa", "https://www.infodefensa.com", null, "Europe", "Espagne", "ES", VolumeId.VOL_04, ReliabilityGrade.B),
        d("eu_12", "Público Portugal", "https://www.publico.pt", null, "Europe", "Portugal", "PT", VolumeId.VOL_02, ReliabilityGrade.A),
        d("eu_13", "Diário de Notícias", "https://www.dn.pt", null, "Europe", "Portugal", "PT", VolumeId.VOL_02, ReliabilityGrade.B),
        d("eu_14", "ANSA", "https://www.ansa.it", null, "Europe", "Italie", "IT", VolumeId.VOL_03, ReliabilityGrade.A),
        d("eu_15", "RID (Rivista Italiana Difesa)", "https://www.rid.it", null, "Europe", "Italie", "IT", VolumeId.VOL_04, ReliabilityGrade.A),
        d("eu_16", "DW (Deutsche Welle)", "https://www.dw.com", null, "Europe", "Allemagne", "EN/FR", VolumeId.VOL_03, ReliabilityGrade.A),
        d("eu_17", "Hartpunkt", "https://www.hartpunkt.de", null, "Europe", "Allemagne", "DE", VolumeId.VOL_04, ReliabilityGrade.B),
        d("eu_18", "Navy Lookout", "https://www.navylookout.com", null, "Europe", "Royaume-Uni", "EN", VolumeId.VOL_04, ReliabilityGrade.A),
        d("eu_19", "Janes Defence", "https://www.janes.com", "https://www.janes.com/feeds/news", "Europe", "Royaume-Uni", "EN", VolumeId.VOL_04, ReliabilityGrade.A, rssVerified = true),
        d("eu_20", "NATO MARCOM", "https://mc.nato.int", null, "Europe", "OTAN", "EN", VolumeId.VOL_03, ReliabilityGrade.A, "Source officielle alliée"),
        d("eu_21", "EUNAVFOR Atalanta", "https://eunavfor.eu", null, "Europe", "Union Européenne", "EN", VolumeId.VOL_03, ReliabilityGrade.A),
        d("eu_22", "Ekathimerini", "https://www.ekathimerini.com", null, "Europe", "Grèce", "EN", VolumeId.VOL_03, ReliabilityGrade.B),
        d("eu_23", "MarineLog Europe", "https://www.marinelog.com", null, "Europe", "Europe", "EN", VolumeId.VOL_03, ReliabilityGrade.B),
        d("eu_24", "Defence24 PL", "https://defence24.com", null, "Europe", "Pologne", "EN", VolumeId.VOL_04, ReliabilityGrade.B),
        d("eu_25", "Le Soir BE", "https://www.lesoir.be", null, "Europe", "Belgique", "FR", VolumeId.VOL_03, ReliabilityGrade.A),
        d("eu_26", "NL Times", "https://nltimes.nl", null, "Europe", "Pays-Bas", "EN", VolumeId.VOL_03, ReliabilityGrade.B),

        // AMÉRIQUES (US, Canada, Brazil, Argentina, Mexico, Chile, Colombia, Peru, Venezuela/Cuba, LatAm/Caribbean)
        d("am_01", "Naval News", "https://www.navalnews.com", "https://www.navalnews.com/feed/", "Amériques", "États-Unis", "EN", VolumeId.VOL_04, ReliabilityGrade.A, rssVerified = true),
        d("am_02", "USNI News", "https://news.usni.org", "https://news.usni.org/feed", "Amériques", "États-Unis", "EN", VolumeId.VOL_04, ReliabilityGrade.A, rssVerified = true),
        d("am_03", "Defense News", "https://www.defensenews.com", "https://www.defensenews.com/arc/outboundfeeds/rss/?outputType=xml", "Amériques", "États-Unis", "EN", VolumeId.VOL_04, ReliabilityGrade.A, rssVerified = true),
        d("am_04", "gCaptain Maritime Defense", "https://gcaptain.com", "https://gcaptain.com/category/maritime-defense-news/feed/", "Amériques", "États-Unis", "EN", VolumeId.VOL_04, ReliabilityGrade.A, rssVerified = true),
        d("am_05", "Maritime Executive", "https://maritime-executive.com", "https://maritime-executive.com/articles.rss", "Amériques", "États-Unis", "EN", VolumeId.VOL_03, ReliabilityGrade.A, rssVerified = true),
        d("am_06", "Breaking Defense (Sea)", "https://breakingdefense.com", "https://breakingdefense.com/category/sea/feed", "Amériques", "États-Unis", "EN", VolumeId.VOL_04, ReliabilityGrade.A, rssVerified = true),
        d("am_07", "The War Zone (Sea)", "https://www.twz.com", "https://www.twz.com/category/sea/feed", "Amériques", "États-Unis", "EN", VolumeId.VOL_04, ReliabilityGrade.A, rssVerified = true),
        d("am_08", "CSIS", "https://www.csis.org", null, "Amériques", "États-Unis", "EN", VolumeId.VOL_03, ReliabilityGrade.A),
        d("am_09", "Ottawa Citizen Defence", "https://ottawacitizen.com", null, "Amériques", "Canada", "EN", VolumeId.VOL_04, ReliabilityGrade.B),
        d("am_10", "Poder Naval", "https://www.naval.com.br", null, "Amériques", "Brésil", "PT", VolumeId.VOL_04, ReliabilityGrade.B),
        d("am_11", "Folha de S.Paulo", "https://www.folha.uol.com.br", null, "Amériques", "Brésil", "PT", VolumeId.VOL_03, ReliabilityGrade.B),
        d("am_12", "Zona Militar", "https://www.zona-militar.com", null, "Amériques", "Argentine", "ES", VolumeId.VOL_04, ReliabilityGrade.B),
        d("am_13", "El Universal MX", "https://www.eluniversal.com.mx", null, "Amériques", "Mexique", "ES", VolumeId.VOL_03, ReliabilityGrade.B),
        d("am_14", "La Tercera CL", "https://www.latercera.com", null, "Amériques", "Chili", "ES", VolumeId.VOL_03, ReliabilityGrade.B),
        d("am_15", "El Tiempo CO", "https://www.eltiempo.com", null, "Amériques", "Colombie", "ES", VolumeId.VOL_03, ReliabilityGrade.B),
        d("am_16", "El Comercio PE", "https://elcomercio.pe", null, "Amériques", "Pérou", "ES", VolumeId.VOL_03, ReliabilityGrade.B),
        d("am_17", "El Nacional VE", "https://www.elnacional.com", null, "Amériques", "Venezuela", "ES", VolumeId.VOL_03, ReliabilityGrade.C),
        d("am_18", "Granma", "https://www.granma.cu", null, "Amériques", "Cuba", "ES", VolumeId.VOL_03, ReliabilityGrade.D, "Organe officiel"),
        d("am_19", "Caribbean News Global", "https://www.caribbeannewsglobal.com", null, "Amériques", "Caraïbes", "EN", VolumeId.VOL_03, ReliabilityGrade.C),
        d("am_20", "MercoPress", "https://en.mercopress.com", null, "Amériques", "Amérique latine", "EN", VolumeId.VOL_03, ReliabilityGrade.B),

        // VEILLE SPÉCIFIQUE (Classification neutre selon statut/affiliation déclarée)
        d("vs_01", "SPS (Sahara Press Service)", "https://www.spsrasd.info", null, "Veille spécifique", "RASD / Polisario", "FR/AR/ES", VolumeId.VOL_02, ReliabilityGrade.E, "Affiliation déclarée : Polisario / RASD"),
        d("vs_02", "WSRW (Western Sahara Resource Watch)", "https://wsrw.org", null, "Veille spécifique", "ONG militante", "EN/FR/ES", VolumeId.VOL_02, ReliabilityGrade.D, "Organisation de plaidoyer dédiée"),
        d("vs_03", "RASD TV", "https://www.rasdtv.info", null, "Veille spécifique", "RASD / Polisario", "AR/ES", VolumeId.VOL_02, ReliabilityGrade.E, "Affiliation déclarée : Polisario / RASD"),
        d("vs_04", "ECSAR / Sahara Futuro", "https://futurosahara.net", null, "Veille spécifique", "Média militant", "ES/AR", VolumeId.VOL_02, ReliabilityGrade.E, "Affiliation déclarée : pro-Polisario"),
        d("vs_05", "Al-Arabiya North Africa", "https://www.alarabiya.net", null, "Veille spécifique", "Régional MENA", "AR", VolumeId.VOL_02, ReliabilityGrade.B, "Chaîne régionale panarabe"),
        d("vs_06", "X / Twitter OSINT Naval", "https://x.com", null, "Veille spécifique", "Réseaux sociaux", "MULTI", VolumeId.VOL_04, ReliabilityGrade.D, "Plateforme sociale — recouper impérativement"),
        d("vs_07", "Telegram Maritime Channels", "https://t.me", null, "Veille spécifique", "Réseaux sociaux", "MULTI", VolumeId.VOL_03, ReliabilityGrade.D, "Flux non vérifié — recouper impérativement"),
        d("vs_08", "MarineTraffic Live", "https://www.marinetraffic.com", null, "Veille spécifique", "Agrégateur AIS", "EN", VolumeId.VOL_03, ReliabilityGrade.A, "Télémétrie AIS publique"),

        // RÉPERTOIRES COMPLÉMENTAIRES & RÉFÉRENCES ACADÉMIQUES / RSF
        d("ref_01", "RSF Classement Mondial", "https://rsf.org", null, "Répertoires", "International", "FR/EN", VolumeId.VOL_03, ReliabilityGrade.A, "Référence liberté de la presse"),
        d("ref_02", "IMO (Organisation Maritime Internationale)", "https://www.imo.org", null, "Répertoires", "ONU", "EN/FR", VolumeId.VOL_03, ReliabilityGrade.A, "Institution onusienne maritime"),
        d("ref_03", "UNCTAD Maritime Transport", "https://unctad.org", null, "Répertoires", "ONU", "EN/FR", VolumeId.VOL_03, ReliabilityGrade.A, "Statistiques transport maritime"),
        d("ref_04", "IISS Military Balance", "https://www.iiss.org", null, "Répertoires", "Royaume-Uni", "EN", VolumeId.VOL_04, ReliabilityGrade.A, "Think tank académique défense"),
        d("ref_05", "SIPRI Arms Transfers", "https://www.sipri.org", null, "Répertoires", "Suède", "EN", VolumeId.VOL_04, ReliabilityGrade.A, "Institut de recherche paix & armement"),
        d("ref_06", "UKMTO Maritime Alerts", "https://www.ukmto.org", null, "Répertoires", "Royaume-Uni", "EN", VolumeId.VOL_03, ReliabilityGrade.A, "Alertes incidents mer Rouge / océan Indien"),
        d("ref_07", "ICC IMB Piracy Reporting", "https://www.icc-ccs.org", null, "Répertoires", "International", "EN", VolumeId.VOL_03, ReliabilityGrade.A, "Centre de signalement piraterie"),
        d("ref_08", "MAP (Maghreb Arabe Presse)", "https://www.mapnews.ma", null, "Répertoires", "Maroc", "FR/AR/EN", VolumeId.VOL_00, ReliabilityGrade.A, "Agence officielle marocaine", rssVerified = true),

        // SOURCES NAVALES, DÉFENSE & ÎLOTS COMPLÉMENTAIRES
        d("nav_01", "UK Defence Journal (Sea)", "https://ukdefencejournal.org.uk", "https://ukdefencejournal.org.uk/news/sea/feed", "Europe", "Royaume-Uni", "EN", VolumeId.VOL_04, ReliabilityGrade.A, "Veille navale & Royal Navy", rssVerified = true),
        d("nav_02", "Naval Technology", "https://www.naval-technology.com", "https://www.naval-technology.com/news/feed/", "Europe", "Royaume-Uni", "EN", VolumeId.VOL_04, ReliabilityGrade.A, "Industrie & programmes navals", rssVerified = true),
        d("nav_03", "Naval / Army Recognition", "https://www.armyrecognition.com", "https://www.armyrecognition.com/rss", "Europe", "Belgique", "EN", VolumeId.VOL_04, ReliabilityGrade.B, "Systèmes d'armes & flottes", rssVerified = true),
        d("nav_04", "War on the Rocks", "https://warontherocks.com", "https://warontherocks.com/feed/", "Amériques", "États-Unis", "EN", VolumeId.VOL_03, ReliabilityGrade.A, "Stratégie & doctrine militaire", rssVerified = true),
        d("nav_05", "Meta-Defense", "https://meta-defense.fr", "https://meta-defense.fr/feed/", "Europe", "France", "FR", VolumeId.VOL_04, ReliabilityGrade.A, "Analyses défense & naval", rssVerified = true),
        d("nav_06", "Splash247 Maritime", "https://splash247.com", "https://splash247.com/feed/", "Répertoires", "International", "EN", VolumeId.VOL_03, ReliabilityGrade.A, "Transport & incidents maritimes", rssVerified = true),
        d("nav_07", "Seatrade Maritime", "https://www.seatrade-maritime.com", "https://www.seatrade-maritime.com/rss.xml", "Europe", "Royaume-Uni", "EN", VolumeId.VOL_03, ReliabilityGrade.A, "Routes maritimes & ports", rssVerified = true),
        d("nav_08", "U.S. Navy Official", "https://www.navy.mil", "https://www.navy.mil/DesktopModules/ArticleCS/RSS.ashx?ContentType=1&Site=1067&max=10", "Amériques", "États-Unis", "EN", VolumeId.VOL_04, ReliabilityGrade.A, "Site officiel US Navy", rssVerified = true),
        d("nav_09", "Marine Nationale (FR)", "https://www.defense.gouv.fr", null, "Europe", "France", "FR", VolumeId.VOL_04, ReliabilityGrade.A, "Site officiel Marine Nationale", rssVerified = true),
        d("nav_10", "Armada Española", "https://armada.defensa.gob.es", null, "Europe", "Espagne", "ES", VolumeId.VOL_02, ReliabilityGrade.A, "Site officiel Armada Española", rssVerified = true),
        d("nav_11", "Military Africa", "https://www.military.africa", null, "Afrique", "Afrique", "EN", VolumeId.VOL_04, ReliabilityGrade.B, "Veille défense africaine", rssVerified = true),
        d("nav_12", "TurDef (Turkish Naval)", "https://www.turdef.com", null, "Europe", "Turquie", "EN", VolumeId.VOL_04, ReliabilityGrade.B, "Défense & drones navals", rssVerified = true),
        d("nav_13", "Defense Arabia (الأخبار العسكرية)", "https://www.defensearabia.com", null, "Veille spécifique", "MENA", "AR", VolumeId.VOL_04, ReliabilityGrade.B, "Actualités militaires MENA", rssVerified = true),
        d("nav_14", "USNI Blog", "https://blog.usni.org", "https://blog.usni.org/feed", "Amériques", "États-Unis", "EN", VolumeId.VOL_04, ReliabilityGrade.A, "Analyses navales USNI", rssVerified = true),
        d("nav_15", "Naval Today", "https://www.navaltoday.com", "https://www.navaltoday.com/feed/", "Répertoires", "International", "EN", VolumeId.VOL_04, ReliabilityGrade.A, "Actualités navales mondiales", rssVerified = true),
        d("nav_16", "Defence Blog (Navy)", "https://defence-blog.com", "https://defence-blog.com/category/news/navy/feed/", "Répertoires", "International", "EN", VolumeId.VOL_04, ReliabilityGrade.B, "Veille flottes & navires", rssVerified = true),
        d("nav_17", "Naval Post", "https://navalpost.com", "https://navalpost.com/feed/", "Répertoires", "International", "EN", VolumeId.VOL_04, ReliabilityGrade.A, "Spécialisé marine de guerre", rssVerified = true),
        d("nav_18", "H I Sutton (Covert Shores)", "https://www.hisutton.com", "https://www.hisutton.com/feed.xml", "Europe", "Royaume-Uni", "EN", VolumeId.VOL_04, ReliabilityGrade.A, "OSINT sous-marins & USV", rssVerified = true),
        d("nav_19", "CIMSEC", "https://cimsec.org", "https://cimsec.org/feed/", "Amériques", "États-Unis", "EN", VolumeId.VOL_03, ReliabilityGrade.A, "Stratégie maritime internationale", rssVerified = true),
        d("nav_20", "Seapower Magazine", "https://seapowermagazine.org", "https://seapowermagazine.org/feed/", "Amériques", "États-Unis", "EN", VolumeId.VOL_04, ReliabilityGrade.A, "Navy League publication", rssVerified = true),
        d("nav_21", "Navy Times", "https://www.navytimes.com", "https://www.navytimes.com/arc/outboundfeeds/rss/?outputType=xml", "Amériques", "États-Unis", "EN", VolumeId.VOL_04, ReliabilityGrade.A, "Opérations US Navy", rssVerified = true),
        d("nav_22", "Task & Purpose (Navy)", "https://taskandpurpose.com", "https://taskandpurpose.com/category/navy/feed/", "Amériques", "États-Unis", "EN", VolumeId.VOL_04, ReliabilityGrade.B, "Actualités militaires navales", rssVerified = true),
        d("nav_23", "Canadian Naval Review", "https://www.navalreview.ca", "https://www.navalreview.ca/feed/", "Amériques", "Canada", "EN", VolumeId.VOL_04, ReliabilityGrade.A, "Revue navale canadienne", rssVerified = true),
        d("nav_24", "Asia-Pacific Defence Reporter", "https://asiapacificdefencereporter.com", "https://asiapacificdefencereporter.com/feed", "Répertoires", "Australie", "EN", VolumeId.VOL_04, ReliabilityGrade.B, "Défense Indo-Pacifique", rssVerified = true),
        d("nav_25", "Defence Connect (Naval)", "https://www.defenceconnect.com.au", "https://www.defenceconnect.com.au/naval?format=feed&type=rss", "Répertoires", "Australie", "EN", VolumeId.VOL_04, ReliabilityGrade.B, "Programmes navals Australie", rssVerified = true),
        d("nav_26", "IDRW (Indian Defence)", "https://idrw.org", "https://idrw.org/feed/", "Répertoires", "Inde", "EN", VolumeId.VOL_04, ReliabilityGrade.B, "Défense océan Indien", rssVerified = true),
        d("nav_27", "Aviation & Defence Universe (Navy)", "https://www.aviation-defence-universe.com", "https://www.aviation-defence-universe.com/navy-news/feed/", "Répertoires", "Inde", "EN", VolumeId.VOL_04, ReliabilityGrade.B, "Actualités navales", rssVerified = true),
        d("nav_28", "Turkish Navy (Devrim Yaylalı)", "https://devrimyaylali.com", "https://devrimyaylali.com/feed/", "Europe", "Turquie", "EN", VolumeId.VOL_04, ReliabilityGrade.A, "Veille Bosphore & marine turque", rssVerified = true),
        d("isl_01", "El Debate (Îlots/ES)", "https://www.eldebate.com", null, "Europe", "Espagne", "ES", VolumeId.VOL_02, ReliabilityGrade.B, "Suivi Melilla, Ceuta & îlots", rssVerified = true),
        d("isl_02", "La Moncloa (Peñones/ES)", "https://www.lamoncloa.gob.es", null, "Europe", "Espagne", "ES", VolumeId.VOL_02, ReliabilityGrade.A, "Communiqués officiels ES", rssVerified = true),
        d("isl_03", "Al Jazeera (North Africa)", "https://www.aljazeera.com", null, "Veille spécifique", "International", "EN", VolumeId.VOL_02, ReliabilityGrade.A, "Géopolitique Afrique du Nord", rssVerified = true),
        d("isl_04", "Morocco World News", "https://www.moroccoworldnews.com", null, "Afrique", "Maroc", "EN", VolumeId.VOL_02, ReliabilityGrade.B, "Suivi Chafarinas, Alhucemas, Perejil", rssVerified = true),
        d("isl_05", "Yabiladi", "https://www.yabiladi.com", "https://www.yabiladi.com/rss/news.rss", "Afrique", "Maroc", "FR", VolumeId.VOL_01, ReliabilityGrade.B, "Veille Maroc & îlots", rssVerified = true),
        d("isl_06", "Bladi.net", "https://www.bladi.net", null, "Afrique", "Maroc", "FR", VolumeId.VOL_02, ReliabilityGrade.B, "Suivi Chafarinas & Armada", rssVerified = true),
        d("isl_07", "Maldita.es", "https://maldita.es", null, "Europe", "Espagne", "ES", VolumeId.VOL_02, ReliabilityGrade.B, "Fact-check présides & îlots", rssVerified = true),
        d("isl_08", "VOA News", "https://www.voanews.com", null, "Amériques", "États-Unis", "EN", VolumeId.VOL_02, ReliabilityGrade.A, "Couverture Perejil / Maghreb", rssVerified = true),
        d("isl_09", "Dawn", "https://www.dawn.com", null, "Répertoires", "International", "EN", VolumeId.VOL_02, ReliabilityGrade.B, "Archives crise Perejil", rssVerified = true),
        d("isl_10", "Revue Conflits", "https://www.revueconflits.com", null, "Europe", "France", "FR", VolumeId.VOL_02, ReliabilityGrade.B, "Géopolitique & Vélez de la Gomera", rssVerified = true),

        // Media monitoring services (reference links)
        d("plat_01", "Meltwater", "https://www.meltwater.com/", null, "Plateformes de veille", "International", "MULTI", VolumeId.VOL_03, ReliabilityGrade.B, "Veille presse et réseaux sociaux (service sans collecte automatique)"),
        d("plat_02", "Talkwalker", "https://www.talkwalker.com/", null, "Plateformes de veille", "International", "MULTI", VolumeId.VOL_03, ReliabilityGrade.B, "Surveillance internationale des médias (service sans collecte automatique)"),
        d("plat_03", "Factiva", "https://www.dowjones.com/professional/factiva/", null, "Plateformes de veille", "International", "MULTI", VolumeId.VOL_03, ReliabilityGrade.B, "Base de presse professionnelle (service sans collecte automatique)"),
        d("plat_04", "Europresse", "https://www.europresse.com/", null, "Plateformes de veille", "International", "FR", VolumeId.VOL_03, ReliabilityGrade.B, "Recherche et archives de presse (service sans collecte automatique)"),
        d("plat_05", "Feedly", "https://feedly.com/", null, "Plateformes de veille", "International", "MULTI", VolumeId.VOL_03, ReliabilityGrade.B, "Agrégateur d'actualités (service sans collecte automatique)"),
        d("plat_06", "Google Alerts", "https://www.google.com/alerts", null, "Plateformes de veille", "International", "MULTI", VolumeId.VOL_03, ReliabilityGrade.B, "Créer un flux RSS par mot-clé (service sans collecte automatique)"),
        d("plat_07", "Monitor.ma", "https://monitor.ma/", null, "Plateformes de veille", "Maroc", "FR/AR", VolumeId.VOL_03, ReliabilityGrade.B, "Veille presse, TV, radio, web (service sans collecte automatique)"),
        d("plat_08", "Tracking Data", "https://www.trackingdata.ma/", null, "Plateformes de veille", "Maroc", "FR/AR", VolumeId.VOL_03, ReliabilityGrade.B, "Veille presse marocaine (service sans collecte automatique)"),
        d("plat_09", "Imperium Media", "https://imperium-media.com/ar/product/press/clipping", null, "Plateformes de veille", "Maroc", "FR/AR", VolumeId.VOL_03, ReliabilityGrade.B, "Retombées presse et audiovisuel (service sans collecte automatique)"),
        d("plat_10", "Matalib", "https://matalib.ma/", null, "Plateformes de veille", "Maroc", "FR/AR", VolumeId.VOL_03, ReliabilityGrade.B, "Veille multimédia marocaine (service sans collecte automatique)"),
        d("plat_11", "Di com", "https://www.dicom.ma/services/veille-media", null, "Plateformes de veille", "Maroc", "FR/AR", VolumeId.VOL_03, ReliabilityGrade.B, "Revue de presse quotidienne (service sans collecte automatique)")
    )

    val regions: List<String> = listOf(
        "Toutes", "Algérie", "Afrique", "Europe", "Amériques", "Veille spécifique", "Répertoires", "Plateformes de veille", "Personnalisées"
    )

    /**
     * Merges the built-in InternationalDirectory with custom user-added archive entries
     * and any active MonitoredSource so every new source is automatically present in the Source Archive.
     */
    fun mergedArchiveEntries(
        customArchiveEntries: List<DirectoryEntry>,
        activeSources: List<MonitoredSource>
    ): List<DirectoryEntry> {
        val seenKeys = mutableSetOf<String>()
        val result = mutableListOf<DirectoryEntry>()

        fun addIfNew(entry: DirectoryEntry) {
            val key = "${com.example.data.network.UrlSafety.normalizeForDedup(entry.url)}|${entry.name.lowercase()}"
            val urlKey = com.example.data.network.UrlSafety.normalizeForDedup(entry.url)
            if (key !in seenKeys && urlKey !in seenKeys) {
                seenKeys.add(key)
                seenKeys.add(urlKey)
                result.add(entry)
            }
        }

        // Put user's custom archive entries right at the top
        customArchiveEntries.forEach { addIfNew(it) }
        entries.forEach { addIfNew(it) }
        activeSources.forEach { src ->
            addIfNew(
                DirectoryEntry(
                    id = "arc_${src.id}",
                    name = src.name,
                    url = src.url,
                    rssUrl = src.rssUrl,
                    regionGroup = "Personnalisées",
                    country = src.country.ifBlank { "Global" },
                    language = src.language.ifBlank { "FR" },
                    volume = src.volumeEnum,
                    reliability = src.reliabilityEnum,
                    affiliationNote = "Archivée depuis les sources actives",
                    rssVerified = !src.rssUrl.isNullOrBlank()
                )
            )
        }
        return result
    }

    private fun d(
        id: String,
        name: String,
        url: String,
        rssUrl: String?,
        regionGroup: String,
        country: String,
        language: String,
        volume: VolumeId,
        reliability: ReliabilityGrade,
        affiliationNote: String? = null,
        rssVerified: Boolean = false
    ) = DirectoryEntry(
        id = id,
        name = name,
        url = url,
        rssUrl = rssUrl,
        regionGroup = regionGroup,
        country = country,
        language = language,
        volume = volume,
        reliability = reliability,
        affiliationNote = affiliationNote,
        rssVerified = rssVerified
    )
}
