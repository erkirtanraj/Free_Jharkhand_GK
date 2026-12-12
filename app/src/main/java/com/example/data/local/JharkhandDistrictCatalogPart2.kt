package com.example.data.local

import com.example.models.DistrictGkInfo
import com.example.models.JharkhandDivision

internal fun santhalSouthChotanagpurAndKolhanDistricts(): List<DistrictGkInfo> = listOf(
    // ==================== SANTHAL PARGANA DIVISION ====================
    DistrictGkInfo(
        id = "deoghar",
        nameEn = "Deoghar",
        nameHi = "देवघर",
        headquartersEn = "Deoghar",
        headquartersHi = "देवघर",
        division = JharkhandDivision.SANTHAL_PARGANA,
        establishedYear = "1983",
        areaSqKm = 2477,
        taglineEn = "Cultural Capital & Baba Baidyanath Dham",
        taglineHi = "सांस्कृतिक राजधानी व बाबा बैद्यनाथ धाम",
        borderingStatesEn = "Bihar (Banka & Jamui)",
        borderingStatesHi = "बिहार (बांका व जमुई)",
        geographyNotesEn = listOf(
            "Trikut Hills (origin of the Mayurakshi River), Nandan Pahar, and Tapovan caves define its scenic terrain.",
            "Drained by the Ajay and Mayurakshi rivers; connected via Deoghar Airport and AIIMS Deoghar.",
            "Undulating eastern plateau with fertile river valleys and moderate tropical climate."
        ),
        geographyNotesHi = listOf(
            "त्रिकुट पर्वत (मयूराक्षी नदी का उद्गम), नंदन पहाड़ और तपोवन गुफाएँ इसकी प्रमुख भौगोलिक विशेषताएँ हैं।",
            "अजय और मयूराक्षी प्रमुख नदियाँ हैं; यहाँ देवघर हवाई अड्डा और एम्स (AIIMS) देवघर स्थित हैं।",
            "पूर्वी पठारी ढाल व उपजाऊ नदी घाटियाँ कृषि के लिए उपयुक्त हैं।"
        ),
        historyNotesEn = listOf(
            "Baba Baidyanath Dham is one of India's 12 Jyotirlingas (Kamna Linga) AND a Shakti Peetha; its main temple was built by Raja Puran Mal of Gidhaur (1596).",
            "Hosts the world-famous month-long Shravani Mela, where millions of Kanwariyas walk ~105 km from Sultanganj (Ganga).",
            "Carved from Santhal Pargana on 1 June 1983; Naulakha Mandir and Satsang Ashram (Thakur Anukulchandra) are iconic landmarks."
        ),
        historyNotesHi = listOf(
            "बाबा बैद्यनाथ धाम देश के 12 ज्योतिर्लिंगों (कामना लिंग) एवं शक्तिपीठों में एक है; मुख्य मंदिर का निर्माण गिद्धौर के राजा पूरणमल (1596) ने कराया।",
            "यहाँ विश्व प्रसिद्ध श्रावणी मेला लगता है जिसमें लाखों काँवरिया सुल्तानगंज से जल लाकर अर्पित करते हैं।",
            "1 जून 1983 को जिला बना; नौलखा मंदिर और सत्संग आश्रम (ठाकुर अनुकूलचंद्र) प्रमुख धरोहर हैं।"
        ),
        examHighlightEn = "Deoghar is Jharkhand's Cultural Capital — home to Baidyanath Jyotirlinga (built by Raja Puran Mal) and Trikut Hills (Mayurakshi origin).",
        examHighlightHi = "देवघर झारखंड की सांस्कृतिक राजधानी है—बैद्यनाथ ज्योतिर्लिंग (राजा पूरणमल निर्मित) और त्रिकुट पर्वत (मयूराक्षी उद्गम) यहीं हैं।",
        polygon = JharkhandDistrictPolygons.polygonsById.getValue("deoghar"),
        labelPoint = JharkhandDistrictPolygons.labelPointsById.getValue("deoghar")
    ),
    DistrictGkInfo(
        id = "jamtara",
        nameEn = "Jamtara",
        nameHi = "जामताड़ा",
        headquartersEn = "Jamtara",
        headquartersHi = "जामताड़ा",
        division = JharkhandDivision.SANTHAL_PARGANA,
        establishedYear = "2001",
        areaSqKm = 1811,
        taglineEn = "Land of Ajay-Barakar Valleys & Community Libraries",
        taglineHi = "अजय-बराकर घाटी व ग्राम पुस्तकालयों का जिला",
        borderingStatesEn = "West Bengal (Paschim Bardhaman & Birbhum)",
        borderingStatesHi = "पश्चिम बंगाल (पश्चिम बर्धमान व बीरभूम)",
        geographyNotesEn = listOf(
            "Located on the lower Chotanagpur–Santhal Pargana transition zone along the Ajay and Barakar rivers.",
            "Has the lowest percentage of forest cover among Jharkhand's 24 districts (FSI reports).",
            "Mihijam (bordering Chittaranjan Locomotive Works) and Kundhit are key railway and agricultural centers."
        ),
        geographyNotesHi = listOf(
            "अजय और बराकर नदियों की घाटी में छोटानागपुर व संथाल परगना के संक्रांति क्षेत्र में स्थित है।",
            "भारतीय वन सर्वेक्षण (FSI) के अनुसार झारखंड में न्यूनतम वन प्रतिशत वाला जिला जामताड़ा है।",
            "मिहिजाम (चितरंजन लोकोमोटिव वर्क्स से सटा) और कुंडहित प्रमुख कृषि व रेल केंद्र हैं।"
        ),
        historyNotesEn = listOf(
            "Formed on 26 April 2001 by separating 4 blocks from Dumka district.",
            "Became the first district in India to establish community libraries in every single Gram Panchayat (118 panchayats).",
            "Karmatanr (Vidyasagar) was the beloved karma-bhoomi of social reformer Ishwar Chandra Vidyasagar, who lived and served the Santhals here for 18 years."
        ),
        historyNotesHi = listOf(
            "26 अप्रैल 2001 को दुमका जिले के 4 प्रखंडों को अलग कर जिला बनाया गया।",
            "भारत का पहला जिला बना जिसके प्रत्येक ग्राम पंचायत (118 पंचायतों) में सामुदायिक पुस्तकालय स्थापित हैं।",
            "करमाटांड़ (विद्यासागर) महान समाज सुधारक ईश्वरचंद्र विद्यासागर की कर्मभूमि रही, जहाँ उन्होंने 18 वर्ष संथालों की सेवा की।"
        ),
        examHighlightEn = "Jamtara is India's first district with a library in every Gram Panchayat and preserves Ishwar Chandra Vidyasagar's Karmatanr home.",
        examHighlightHi = "जामताड़ा प्रत्येक ग्राम पंचायत में पुस्तकालय वाला देश का पहला जिला है; करमाटांड़ ईश्वरचंद्र विद्यासागर की कर्मभूमि रही।",
        polygon = JharkhandDistrictPolygons.polygonsById.getValue("jamtara"),
        labelPoint = JharkhandDistrictPolygons.labelPointsById.getValue("jamtara")
    ),
    DistrictGkInfo(
        id = "dumka",
        nameEn = "Dumka",
        nameHi = "दुमका",
        headquartersEn = "Dumka",
        headquartersHi = "दुमका",
        division = JharkhandDivision.SANTHAL_PARGANA,
        establishedYear = "1855",
        areaSqKm = 3761,
        taglineEn = "Sub-Capital of Jharkhand & Land of Maluti Temples",
        taglineHi = "झारखंड की उपराजधानी व मलूटी मंदिरों की भूमि",
        borderingStatesEn = "Bihar (Banka) & West Bengal (Birbhum)",
        borderingStatesHi = "बिहार (बांका) एवं पश्चिम बंगाल (बीरभूम)",
        isSubCapital = true,
        geographyNotesEn = listOf(
            "Sub-capital of Jharkhand and divisional headquarters of Santhal Pargana.",
            "Massanjore Dam (Canada Dam, 1955) stands on the Mayurakshi River; Tatloi and Jhumka are noted hot water springs.",
            "Drained by the Mayurakshi, Brahmani, and Bansloi rivers with rolling Rajmahal foothills."
        ),
        geographyNotesHi = listOf(
            "झारखंड की उपराजधानी एवं संथाल परगना प्रमंडल का मुख्यालय है।",
            "मयूराक्षी नदी पर मसानजोर बाँध (कनाडा डैम, 1955) तथा ततलोई व झुमका प्रसिद्ध गर्म जलकुंड हैं।",
            "मयूराक्षी, ब्राह्मणी व बांसलोई प्रमुख नदियाँ हैं।"
        ),
        historyNotesEn = listOf(
            "Created in 1855 immediately after the Santhal Hul (Rebellion) as the headquarters of Santhal Pargana district.",
            "Maluti village ('Village of Temples') preserves ~72 surviving terracotta temples built by the Baj Basanta dynasty (17th–19th c.).",
            "Hosts the century-old Hijla Mela (started 1890 by Deputy Commissioner Castairs) on the banks of Mayurakshi, plus Basukinath Dham."
        ),
        historyNotesHi = listOf(
            "1855 के संथाल हूल (विद्रोह) के तत्काल बाद संथाल परगना जिले के मुख्यालय के रूप में दुमका की स्थापना हुई।",
            "मलूटी गाँव ('मंदिरों का गाँव') में बाज बसंत राजवंश द्वारा निर्मित प्रसिद्ध टेराकोटा मंदिर स्थित हैं।",
            "मयूराक्षी तट पर 1890 से आयोजित ऐतिहासिक हिजला मेला तथा बासुकीनाथ धाम विश्व प्रसिद्ध हैं।"
        ),
        examHighlightEn = "Dumka is Jharkhand's Sub-Capital — famous for Maluti terracotta temples, Massanjore (Canada) Dam, Basukinath Dham, and Hijla Mela (1890).",
        examHighlightHi = "दुमका झारखंड की उपराजधानी है—मलूटी के टेराकोटा मंदिर, मसानजोर (कनाडा) बाँध, बासुकीनाथ धाम और हिजला मेला (1890) प्रसिद्ध हैं।",
        polygon = JharkhandDistrictPolygons.polygonsById.getValue("dumka"),
        labelPoint = JharkhandDistrictPolygons.labelPointsById.getValue("dumka")
    ),
    DistrictGkInfo(
        id = "godda",
        nameEn = "Godda",
        nameHi = "गोड्डा",
        headquartersEn = "Godda",
        headquartersHi = "गोड्डा",
        division = JharkhandDivision.SANTHAL_PARGANA,
        establishedYear = "1983",
        areaSqKm = 2266,
        taglineEn = "Rajmahal Coalfield & Maa Yogini Shakti Peeth",
        taglineHi = "राजमहल कोयला क्षेत्र व माँ योगिनी शक्तिपीठ",
        borderingStatesEn = "Bihar (Bhagalpur & Banka)",
        borderingStatesHi = "बिहार (भागलपुर व बांका)",
        geographyNotesEn = listOf(
            "Features fertile northern plains adjoining Bihar's Bhagalpur alongside the western slopes of the Rajmahal Hills.",
            "Lalmatia (Rajmahal Coalfield — ECL) is one of Asia's largest opencast coal mines; Sundar Dam irrigates the plains.",
            "Drained by the Sundar, Kajhia, and Gumani rivers; major producer of paddy and silk (Tussar)."
        ),
        geographyNotesHi = listOf(
            "भागलपुर (बिहार) से सटे उपजाऊ मैदान तथा राजमहल पहाड़ियों की पश्चिमी ढलानें यहाँ की विशेषता हैं।",
            "ललमटिया (राजमहल कोयला क्षेत्र, ECL) एशिया की बड़ी ओपनकास्ट कोयला खदानों में एक है; सुंदर डैम प्रमुख सिंचाई परियोजना है।",
            "सुंदर, कझिया व गुमानी प्रमुख नदियाँ हैं; धान व तसर रेशम का प्रमुख उत्पादक है।"
        ),
        historyNotesEn = listOf(
            "Carved out of old Santhal Pargana on 25 May 1983.",
            "Maa Yogini Temple on Barakopa Hill (Pathargama) is an ancient Gupt-Shakti Peetha linked to the Mahabharata's Pandavas.",
            "Basantrai Pond (50 acres) hosts the historic Vishua Mela; tribal Paharia and Santhal communities preserve deep agrarian traditions."
        ),
        historyNotesHi = listOf(
            "25 मई 1983 को पुराने संथाल परगना से अलग होकर गोड्डा जिला बना।",
            "पथरगामा की बाराकोपा पहाड़ी पर स्थित माँ योगिनी मंदिर को प्राचीन गुप्त शक्तिपीठ व महाभारत काल से जोड़ा जाता है।",
            "बसंतराय तालाब (50 एकड़) में ऐतिहासिक बिशुआ मेला लगता है; पहाड़िया व संथाल संस्कृति यहाँ समृद्ध है।"
        ),
        examHighlightEn = "Godda houses the Lalmatia (Rajmahal) opencast coal mine, Sundar Dam, and the ancient Maa Yogini Temple on Barakopa Hill.",
        examHighlightHi = "गोड्डा में ललमटिया (राजमहल) ओपनकास्ट कोयला खदान, सुंदर डैम और बाराकोपा पहाड़ी पर माँ योगिनी मंदिर स्थित हैं।",
        polygon = JharkhandDistrictPolygons.polygonsById.getValue("godda"),
        labelPoint = JharkhandDistrictPolygons.labelPointsById.getValue("godda")
    ),
    DistrictGkInfo(
        id = "sahibganj",
        nameEn = "Sahibganj",
        nameHi = "साहिबगंज",
        headquartersEn = "Sahibganj",
        headquartersHi = "साहिबगंज",
        division = JharkhandDivision.SANTHAL_PARGANA,
        establishedYear = "1983",
        areaSqKm = 2063,
        taglineEn = "Ganga Gateway, Rajmahal Fossils & Santhal Hul Cradle",
        taglineHi = "गंगा तट, राजमहल जीवाश्म व संथाल हूल की जन्मभूमि",
        borderingStatesEn = "Bihar (Katihar & Bhagalpur) & West Bengal (Malda)",
        borderingStatesHi = "बिहार (कटिहार व भागलपुर) एवं पश्चिम बंगाल (मालदा)",
        geographyNotesEn = listOf(
            "ONLY district in Jharkhand through which the sacred Ganga River flows (~80 km stretch), featuring India's Multi-Modal Inland Waterway Terminal (NW-1).",
            "Home to Udhwa Lake Bird Sanctuary (Jharkhand's only bird sanctuary) and Moti Jharna waterfall in the Rajmahal Hills.",
            "Mandaro Fossil Park preserves Jurassic-era (145–200 million years old) plant fossils of the Rajmahal Traps."
        ),
        geographyNotesHi = listOf(
            "झारखंड का एकमात्र जिला जिससे होकर पवित्र गंगा नदी (लगभग 80 किमी.) बहती है; यहाँ राष्ट्रीय जलमार्ग-1 का मल्टी-मॉडल टर्मिनल है।",
            "उधवा झील पक्षी अभयारण्य (राज्य का एकमात्र पक्षी अभयारण्य) और मोती झरना जलप्रपात यहीं स्थित हैं।",
            "मंडरो फॉसिल पार्क में राजमहल ट्रैप के जुरासिक युग (करोड़ों वर्ष पुराने) पादप जीवाश्म सुरक्षित हैं।"
        ),
        historyNotesEn = listOf(
            "Bhognadih (Barhait) is the birthplace of Sidhu, Kanhu, Chand, and Bhairav Murmu, who launched the historic Santhal Hul on 30 June 1855.",
            "Rajmahal (Akbarnagar) was made the capital of Mughal Bengal Subah by Raja Man Singh in 1595; Teliagarhi Fort was the 'Gateway of Bengal'.",
            "Carved from Santhal Pargana on 17 May 1983; Jami Masjid & Baradari at Rajmahal reflect rich Mughal architecture."
        ),
        historyNotesHi = listOf(
            "बरहेट का भोगनाडीह सिदो, कान्हू, चाँद व भैरव मुर्मू की जन्मभूमि है, जहाँ से 30 जून 1855 को ऐतिहासिक संथाल हूल प्रारंभ हुआ।",
            "राजा मानसिंह ने 1595 में राजमहल (अकबरनगर) को मुगल बंगाल सूबे की राजधानी बनाया; तेलियागढ़ी किला 'बंगाल का प्रवेशद्वार' कहलाता था।",
            "17 मई 1983 को जिला बना; राजमहल की जामी मस्जिद व बारादरी मुगल स्थापत्य के प्रमाण हैं।"
        ),
        examHighlightEn = "Sahibganj is the ONLY Jharkhand district on the Ganga, home to Udhwa Bird Sanctuary, Mandaro Fossil Park, Teliagarhi Fort, and Bhognadih (Santhal Hul, 1855).",
        examHighlightHi = "साहिबगंज गंगा तट वाला एकमात्र जिला है; उधवा पक्षी अभयारण्य, मंडरो फॉसिल पार्क, तेलियागढ़ी किला व भोगनाडीह (संथाल हूल) यहीं हैं।",
        polygon = JharkhandDistrictPolygons.polygonsById.getValue("sahibganj"),
        labelPoint = JharkhandDistrictPolygons.labelPointsById.getValue("sahibganj")
    ),
    DistrictGkInfo(
        id = "pakur",
        nameEn = "Pakur",
        nameHi = "पाकुड़",
        headquartersEn = "Pakur",
        headquartersHi = "पाकुड़",
        division = JharkhandDivision.SANTHAL_PARGANA,
        establishedYear = "1994",
        areaSqKm = 1811,
        taglineEn = "Black Stone Hub & Rajmahal Eastern Frontier",
        taglineHi = "ब्लैक स्टोन खनन व संथाल हूल का साक्षी",
        borderingStatesEn = "West Bengal (Murshidabad & Birbhum)",
        borderingStatesHi = "पश्चिम बंगाल (मुर्शिदाबाद व बीरभूम)",
        geographyNotesEn = listOf(
            "Famous nationwide for premium Black Basalt Stone (black stone chips) extracted from the eastern Rajmahal Traps and Amrapara coal blocks.",
            "Drained by the Bansloi, Brahmani, and Torai rivers; features Shivpur Sota warm spring.",
            "Has the lowest literacy rate in Jharkhand as per Census 2011 (~48.82%), making education initiatives a key policy focus."
        ),
        geographyNotesHi = listOf(
            "राजमहल ट्रैप के उच्च गुणवत्ता वाले ब्लैक स्टोन (काला पत्थर) और आमड़ापाड़ा कोयला क्षेत्र के लिए देशभर में प्रसिद्ध।",
            "बांसलोई, ब्राह्मणी व तोरई प्रमुख नदियाँ हैं; शिवपुर सोता गर्म जलकुंड यहीं स्थित है।",
            "2011 की जनगणना के अनुसार झारखंड में न्यूनतम साक्षरता दर (48.82%) वाला जिला है।"
        ),
        historyNotesEn = listOf(
            "Formed on 28 January 1994 by carving out eastern Sahibganj.",
            "Martello Tower (built in 1856 by Sir Martin) stands as a historic defense watchtower erected by the British immediately after the 1855 Santhal Hul.",
            "Rani Jyotirmayee of Pakur Raj and the Maheshpur royal estate shaped the region's colonial-era heritage."
        ),
        historyNotesHi = listOf(
            "28 जनवरी 1994 को साहिबगंज से अलग होकर पाकुड़ जिला बना।",
            "1855 के संथाल हूल के बाद अंग्रेजों (सर मार्टिन) द्वारा 1856 में निर्मित मार्टेलो टावर आज भी ऐतिहासिक धरोहर है।",
            "पाकुड़ राज व महेशपुर रियासत का इस क्षेत्र के इतिहास में प्रमुख स्थान रहा है।"
        ),
        examHighlightEn = "Pakur features the 1856 Martello Tower (Santhal Hul era), famous black basalt stone quarries, and Jharkhand's lowest Census 2011 literacy rate.",
        examHighlightHi = "पाकुड़ में संथाल हूल काल का मार्टेलो टावर (1856), प्रसिद्ध काला पत्थर खदानें और 2011 की जनगणना के अनुसार न्यूनतम साक्षरता दर है।",
        polygon = JharkhandDistrictPolygons.polygonsById.getValue("pakur"),
        labelPoint = JharkhandDistrictPolygons.labelPointsById.getValue("pakur")
    ),

    // ==================== SOUTH CHOTANAGPUR DIVISION ====================
    DistrictGkInfo(
        id = "lohardaga",
        nameEn = "Lohardaga",
        nameHi = "लोहरदगा",
        headquartersEn = "Lohardaga",
        headquartersHi = "लोहरदगा",
        division = JharkhandDivision.SOUTH_CHOTANAGPUR,
        establishedYear = "1983",
        areaSqKm = 1502,
        taglineEn = "Bauxite Capital of Jharkhand",
        taglineHi = "झारखंड की बॉक्साइट राजधानी",
        borderingStatesEn = "None (Landlocked interior district)",
        borderingStatesHi = "कोई नहीं (आंतरिक भू-आवेष्ठित जिला)",
        geographyNotesEn = listOf(
            "One of only two landlocked (non-border) districts of Jharkhand (along with Khunti); sits on the western Pat plateau.",
            "Richest bauxite mining belt in Jharkhand (Bagru, Bhusar, Hisri, Serengdag hills), supplying Muri Alumina & Hindalco smelters.",
            "Drained by the South Koel and Sankh tributaries; lowest total population among Jharkhand's 24 districts (Census 2011)."
        ),
        geographyNotesHi = listOf(
            "खूंटी के साथ झारखंड के केवल दो भू-आवेष्ठित (किसी अन्य राज्य को न छूने वाले) जिलों में से एक; पाट क्षेत्र में स्थित।",
            "बगरू, भुसार व सेरेंगदाग पहाड़ियों में राज्य का सर्वाधिक समृद्ध बॉक्साइट भंडार है जो मूरी एल्युमिना को आपूर्ति करता है।",
            "2011 की जनगणना के अनुसार झारखंड का सबसे कम जनसंख्या वाला जिला है।"
        ),
        historyNotesEn = listOf(
            "Originally became the first administrative headquarters of the South-West Frontier Agency in 1833 before HQ shifted to Kishunpur (Ranchi) in 1843.",
            "Name derives from Mundari 'Lohra' (iron-smelting) & 'Daga' (centre), reflecting ancient Asur iron-smelting heritage.",
            "Re-established as an independent district from Ranchi on 17 May 1983; Akhileshwar Dham (Bhandra) and Victoria Pond are noted landmarks."
        ),
        historyNotesHi = listOf(
            "1833 में दक्षिण-पश्चिम सीमांत एजेंसी का प्रथम मुख्यालय लोहरदगा ही था, जिसे 1843 में किशनपुर (रांची) स्थानांतरित किया गया।",
            "इसका नाम असुर जनजाति की प्राचीन लौह-गलन परंपरा ('लोहरा' + 'दगा') से जुड़ा माना जाता है।",
            "17 मई 1983 को रांची से अलग होकर पुनः स्वतंत्र जिला बना; अखिलेश्वर धाम (भंडरा) प्रमुख स्थल है।"
        ),
        examHighlightEn = "Lohardaga is landlocked (no interstate border), Jharkhand's Bauxite hub, lowest-population district (Census 2011), and 1833 colonial HQ.",
        examHighlightHi = "लोहरदगा भू-आवेष्ठित जिला, राज्य का बॉक्साइट केंद्र और 2011 जनगणना के अनुसार न्यूनतम जनसंख्या वाला जिला है।",
        polygon = JharkhandDistrictPolygons.polygonsById.getValue("lohardaga"),
        labelPoint = JharkhandDistrictPolygons.labelPointsById.getValue("lohardaga")
    ),
    DistrictGkInfo(
        id = "ranchi",
        nameEn = "Ranchi",
        nameHi = "रांची",
        headquartersEn = "Ranchi",
        headquartersHi = "रांची",
        division = JharkhandDivision.SOUTH_CHOTANAGPUR,
        establishedYear = "1899",
        areaSqKm = 5097,
        taglineEn = "State Capital & City of Waterfalls",
        taglineHi = "झारखंड की राजधानी व जलप्रपातों का शहर",
        borderingStatesEn = "West Bengal (Purulia)",
        borderingStatesHi = "पश्चिम बंगाल (पुरुलिया)",
        isCapital = true,
        geographyNotesEn = listOf(
            "Capital of Jharkhand (~651 m elevation); the Tropic of Cancer (23°30'N) passes directly through Kanke & Ormanjhi.",
            "Called the 'City of Waterfalls' — Hundru (Subarnarekha, 98 m), Dassam (Kanchi), Jonha/Gautamdhara (Raru), and Sita Falls.",
            "Origin of the Subarnarekha River (Nagri / Rani Chuan) and South Koel; hosts Heavy Engineering Corporation (HEC, 1958) & Birsa Biological Park."
        ),
        geographyNotesHi = listOf(
            "झारखंड की राजधानी (ऊँचाई लगभग 651 मी.); कर्क रेखा (23°30' उ.) कांके व ओरमांझी से होकर गुजरती है।",
            "'जलप्रपातों का शहर'—हुंडरू (स्वर्णरेखा, 98 मी.), दशम (कांची), जोन्हा/गौतमधारा (रारू) और सीता जलप्रपात यहीं हैं।",
            "नगड़ी (रानी चुआँ) से स्वर्णरेखा व दक्षिणी कोयल नदियों का उद्गम होता है; HEC (1958) व बिरसा जैविक उद्यान प्रमुख हैं।"
        ),
        historyNotesEn = listOf(
            "Became Jharkhand's capital on 15 November 2000; earlier served as summer capital of Bihar and HQ of Chotanagpur Division.",
            "Jagannathpur Temple (1691) was built by Nagvanshi King Ani Nath Shahdeo; Sun Temple (Bundu) and Pahari Mandir are iconic landmarks.",
            "Thakur Vishwanath Shahdeo and Pandey Ganpat Rai led the 1857 revolt in Ranchi (martyred at Zila School, April 1858); highest literacy rate in Jharkhand (76.06%, Census 2011)."
        ),
        historyNotesHi = listOf(
            "15 नवंबर 2000 को झारखंड राज्य की राजधानी बना; पूर्व में बिहार की ग्रीष्मकालीन राजधानी व छोटानागपुर प्रमंडल मुख्यालय रहा।",
            "जगन्नाथपुर मंदिर (1691) का निर्माण नागवंशी राजा एनीनाथ शाहदेव ने कराया; बुंडू का सूर्य मंदिर व पहाड़ी मंदिर प्रसिद्ध हैं।",
            "1857 में ठाकुर विश्वनाथ शाहदेव व पांडेय गणपत राय ने क्रांति का नेतृत्व किया; 2011 में सर्वाधिक साक्षरता (76.06%) व जनसंख्या रांची में रही।"
        ),
        examHighlightEn = "Tropic of Cancer passes through Kanke/Ormanjhi (Ranchi); Subarnarekha originates at Nagri; highest literacy & population in Jharkhand.",
        examHighlightHi = "कर्क रेखा कांके/ओरमांझी से गुजरती है; स्वर्णरेखा का उद्गम नगड़ी है; रांची सर्वाधिक साक्षरता व जनसंख्या वाला जिला है।",
        polygon = JharkhandDistrictPolygons.polygonsById.getValue("ranchi"),
        labelPoint = JharkhandDistrictPolygons.labelPointsById.getValue("ranchi")
    ),
    DistrictGkInfo(
        id = "khunti",
        nameEn = "Khunti",
        nameHi = "खूंटी",
        headquartersEn = "Khunti",
        headquartersHi = "खूंटी",
        division = JharkhandDivision.SOUTH_CHOTANAGPUR,
        establishedYear = "2007",
        areaSqKm = 2535,
        taglineEn = "Birthplace of Bhagwan Birsa Munda & Ulgulan",
        taglineHi = "भगवान बिरसा मुंडा व उलगुलान की जन्मभूमि",
        borderingStatesEn = "None (Landlocked interior district)",
        borderingStatesHi = "कोई नहीं (आंतरिक भू-आवेष्ठित जिला)",
        geographyNotesEn = listOf(
            "Second landlocked (non-border) district of Jharkhand alongside Lohardaga; situated on the southern Ranchi plateau.",
            "Features Panchghagh Falls (five streams of the Banai River), Perwaghagh Falls, and Birsa Mrig Vihar (Kalamati).",
            "Drained by the Karo, Tajna, and Banai rivers; major Lac (Lakh) production center of India."
        ),
        geographyNotesHi = listOf(
            "लोहरदगा के साथ झारखंड के केवल दो भू-आवेष्ठित जिलों में एक; रांची पठार के दक्षिणी भाग में स्थित।",
            "पंचघाघ जलप्रपात (बनाई नदी की पाँच धाराएँ), पेरवाघाघ जलप्रपात और बिरसा मृग विहार (कालामाटी) प्रमुख हैं।",
            "कारो, तजना व बनाई नदियाँ बहती हैं; यह देश का प्रमुख लाह (Lac) उत्पादक क्षेत्र है।"
        ),
        historyNotesEn = listOf(
            "Ulihatu village (Khunti) is the birthplace of Dharti Aba Bhagwan Birsa Munda (15 Nov 1875), whose birth anniversary is celebrated as Janjatiya Gaurav Diwas & Jharkhand Foundation Day.",
            "Dombari Buru Hill witnessed the historic Ulgulan (Munda Rebellion, 1899–1900) clash on 9 January 1900, leading to the Chotanagpur Tenancy (CNT) Act of 1908.",
            "Carved from Ranchi on 12 September 2007; also birthplace of Olympic gold-medalist hockey captain & Constituent Assembly member Jaipal Singh Munda (Takra village)."
        ),
        historyNotesHi = listOf(
            "उलिहातू (खूंटी) धरती आबा भगवान बिरसा मुंडा (15 नवंबर 1875) की जन्मभूमि है, जिनकी जयंती जनजातीय गौरव दिवस व झारखंड स्थापना दिवस है।",
            "डोम्बारी बुरु पहाड़ी 1899–1900 के बिरसा उलगुलान (9 जनवरी 1900) की साक्षी रही, जिसके परिणामस्वरूप 1908 का CNT एक्ट बना।",
            "12 सितंबर 2007 को रांची से अलग बना; ओलंपिक स्वर्ण विजेता व संविधान सभा सदस्य जयपाल सिंह मुंडा का जन्म टकरा गाँव में हुआ।"
        ),
        examHighlightEn = "Khunti is landlocked, the birthplace of both Bhagwan Birsa Munda (Ulihatu) and Jaipal Singh Munda (Takra), and site of Dombari Buru (Ulgulan).",
        examHighlightHi = "खूंटी भू-आवेष्ठित जिला तथा भगवान बिरसा मुंडा (उलिहातू), जयपाल सिंह मुंडा (टकरा) व डोम्बारी बुरु (उलगुलान) की भूमि है।",
        polygon = JharkhandDistrictPolygons.polygonsById.getValue("khunti"),
        labelPoint = JharkhandDistrictPolygons.labelPointsById.getValue("khunti")
    ),
    DistrictGkInfo(
        id = "gumla",
        nameEn = "Gumla",
        nameHi = "गुमला",
        headquartersEn = "Gumla",
        headquartersHi = "गुमला",
        division = JharkhandDivision.SOUTH_CHOTANAGPUR,
        establishedYear = "1983",
        areaSqKm = 5360,
        taglineEn = "Anjan Dham, Nagvanshi Heritage & Albert Ekka",
        taglineHi = "आंजन धाम, नागवंशी विरासत व अल्बर्ट एक्का",
        borderingStatesEn = "Chhattisgarh (Jashpur)",
        borderingStatesHi = "छत्तीसगढ़ (जशपुर)",
        geographyNotesEn = listOf(
            "Sits on the scenic western Chotanagpur Pat plateau drained by the Sankh (originating at Chainpur) and South Koel rivers.",
            "Features Palkot Wildlife Sanctuary, Sadni Falls (60 m, serpent-shaped on Sankh River), Ghaghra, and Nagpheni Falls.",
            "Rich in bauxite (Bishunpur–Netarhat belt) and dense Sal forests."
        ),
        geographyNotesHi = listOf(
            "पश्चिमी छोटानागपुर पाट क्षेत्र में स्थित; शंख नदी (चैनपुर उद्गम) और दक्षिणी कोयल प्रमुख नदियाँ हैं।",
            "पालकोट वन्यजीव अभयारण्य, सदनी जलप्रपात (60 मी., शंख नदी पर सर्पाकार) और नागफेनी प्रमुख स्थल हैं।",
            "बिशुनपुर पठारी पट्टी में समृद्ध बॉक्साइट भंडार व घने साल वन हैं।"
        ),
        historyNotesEn = listOf(
            "Anjan Dham (Gumla) is revered in tradition as the birthplace of Lord Hanuman (Mata Anjani).",
            "Doisa / Navratangarh Fort (Sisai) was the magnificent 17th-century capital of Nagvanshi King Durjan Sal; Tanginath Dham (Dumri) holds an ancient rust-free iron trident.",
            "Jari village (Gumla) is the birthplace of Param Vir Chakra awardee Lance Naik Albert Ekka (1971 Indo-Pak War); Jatra Bhagat launched the Tana Bhagat Movement (1914) from Chingri Nawada (Bishunpur)."
        ),
        historyNotesHi = listOf(
            "आंजन धाम को परंपरा में भगवान हनुमान (माता अंजनी) की जन्मस्थली माना जाता है।",
            "सिसई स्थित दोइसा (नवरत्नगढ़) किला नागवंशी राजा दुर्जन साल की राजधानी था; टांगीनाथ धाम में प्राचीन जंग-रहित लौह त्रिशूल स्थित है।",
            "परमवीर चक्र विजेता लांस नायक अल्बर्ट एक्का का जन्म जारी गाँव में हुआ; जतरा भगत ने 1914 में टाना भगत आंदोलन बिशुनपुर से शुरू किया।"
        ),
        examHighlightEn = "Gumla is home to Navratangarh Fort (Durjan Sal), Anjan Dham, Tanginath, Tana Bhagat Movement (1914), and PVC hero Albert Ekka.",
        examHighlightHi = "नवरत्नगढ़ किला (दुर्जन साल), आंजन धाम, टांगीनाथ, टाना भगत आंदोलन (1914) और परमवीर चक्र विजेता अल्बर्ट एक्का गुमला से हैं।",
        polygon = JharkhandDistrictPolygons.polygonsById.getValue("gumla"),
        labelPoint = JharkhandDistrictPolygons.labelPointsById.getValue("gumla")
    ),
    DistrictGkInfo(
        id = "simdega",
        nameEn = "Simdega",
        nameHi = "सिमडेगा",
        headquartersEn = "Simdega",
        headquartersHi = "सिमडेगा",
        division = JharkhandDivision.SOUTH_CHOTANAGPUR,
        establishedYear = "2001",
        areaSqKm = 3774,
        taglineEn = "Hockey Nursery of India & Ramrekha Dham",
        taglineHi = "भारत की हॉकी नर्सरी व रामरेखा धाम",
        borderingStatesEn = "Odisha (Sundargarh) & Chhattisgarh (Jashpur)",
        borderingStatesHi = "ओडिशा (सुंदरगढ़) एवं छत्तीसगढ़ (जशपुर)",
        geographyNotesEn = listOf(
            "Southwestern corner of Jharkhand bordering both Odisha and Chhattisgarh; lowest population density in Jharkhand (~159/sq km, Census 2011).",
            "Drained by the Sankh, Deo, and Palamara rivers; Kelaghagh Dam and Sugakata Falls are scenic highlights.",
            "Lush forested plateau with rich tribal biodiversity and agrarian villages."
        ),
        geographyNotesHi = listOf(
            "झारखंड का दक्षिण-पश्चिमी जिला जो ओडिशा व छत्तीसगढ़ दोनों को छूता है; 2011 जनगणना के अनुसार न्यूनतम जनसंख्या घनत्व (159/वर्ग किमी.) वाला जिला।",
            "शंख, देव व पलामारा नदियाँ बहती हैं; केलाघाघ बाँध व सुगाकाटा जलप्रपात प्रसिद्ध स्थल हैं।",
            "घने वनों और समृद्ध जनजातीय संस्कृति से परिपूर्ण पठारी क्षेत्र है।"
        ),
        historyNotesEn = listOf(
            "Created on 30 April 2001 by carving out southern Gumla district; historically part of the Biru Pargana.",
            "Ramrekha Dham (a sacred cave shrine on a hilltop) is linked to Lord Rama's forest exile and hosts a grand Kartik Purnima Mela.",
            "Known as the 'Hockey Nursery of India' — home to Olympians Michael Kindo (1972 medalist), Sylvanus Dungdung (1980 Gold), Asunta Lakra, and Salima Tete."
        ),
        historyNotesHi = listOf(
            "30 अप्रैल 2001 को गुमला से अलग होकर बना; ऐतिहासिक रूप से बीरू परगना का हिस्सा रहा।",
            "रामरेखा धाम (पर्वतीय गुफा मंदिर) भगवान राम के वनवास काल से जुड़ा है जहाँ कार्तिक पूर्णिमा का भव्य मेला लगता है।",
            "'भारत की हॉकी नर्सरी'—माइकल किंडो, सिल्वानुस डुंगडुंग (1980 ओलंपिक स्वर्ण), असुंता लकड़ा और सलीमा टेटे यहीं की देन हैं।"
        ),
        examHighlightEn = "Simdega has Jharkhand's lowest population density (159/sq km), Ramrekha Dham, and is famed as the 'Hockey Nursery of India'.",
        examHighlightHi = "सिमडेगा में झारखंड का न्यूनतम जनसंख्या घनत्व (159/वर्ग किमी.), रामरेखा धाम और 'हॉकी की नर्सरी' की पहचान है।",
        polygon = JharkhandDistrictPolygons.polygonsById.getValue("simdega"),
        labelPoint = JharkhandDistrictPolygons.labelPointsById.getValue("simdega")
    ),

    // ==================== KOLHAN DIVISION ====================
    DistrictGkInfo(
        id = "west_singhbhum",
        nameEn = "West Singhbhum",
        nameHi = "पश्चिमी सिंहभूम",
        headquartersEn = "Chaibasa",
        headquartersHi = "चाईबासा",
        division = JharkhandDivision.KOLHAN,
        establishedYear = "1990",
        areaSqKm = 7224,
        taglineEn = "Largest District, Saranda Forest & Iron Ore Belt",
        taglineHi = "सबसे बड़ा जिला, सारंडा वन व लौह अयस्क भंडार",
        borderingStatesEn = "Odisha (Sundargarh, Kendujhar & Mayurbhanj)",
        borderingStatesHi = "ओडिशा (सुंदरगढ़, क्योंझर व मयूरभंज)",
        geographyNotesEn = listOf(
            "Largest district of Jharkhand by area (7,224 sq km); headquarters Chaibasa is also Kolhan Division HQ.",
            "Home to Saranda Forest ('Land of 700 Hills') — Asia's largest dense Sal forest — plus Hirni and Lupungutu waterfalls.",
            "Contains India's richest hematite iron ore belt: Noamundi, Gua, Kiriburu, Meghahatuburu, and Chiria (Asia's largest iron ore reserve); highest sex ratio in Jharkhand (1,005 females/1,000 males, Census 2011)."
        ),
        geographyNotesHi = listOf(
            "क्षेत्रफल की दृष्टि से झारखंड का सबसे बड़ा जिला (7,224 वर्ग किमी.); मुख्यालय चाईबासा कोल्हान प्रमंडल का भी मुख्यालय है।",
            "एशिया का सबसे बड़ा घना साल वन 'सारंडा जंगल' (700 पहाड़ियों की भूमि) और हिरनी जलप्रपात यहीं स्थित हैं।",
            "नोवामुंडी, गुआ, किरीबुरू व चिड़िया (एशिया का विशालतम लौह अयस्क भंडार) यहीं हैं; 2011 में सर्वाधिक लिंगानुपात (1,005) वाला जिला।"
        ),
        historyNotesEn = listOf(
            "Heartland of the Ho tribe and the unique traditional Munda-Manki self-governance system codified under Wilkinson's Rules (1837).",
            "Poto Ho led the fierce Serengsia Ghati battle (1837) against British forces; Raja Arjun Singh of Porahat led Singhbhum in the 1857 revolt.",
            "Formed on 16 January 1990 when historic Singhbhum was divided; Benisagar preserves 5th–7th century Gupta-era Shaivite ruins."
        ),
        historyNotesHi = listOf(
            "हो जनजाति की प्रमुख भूमि और विलकिंसन रूल (1837) के अंतर्गत मान्यता प्राप्त पारंपरिक मुंडा-मानकी स्वशासन व्यवस्था का केंद्र।",
            "पोटो हो ने 1837 के सेरेंगसिया घाटी युद्ध में अंग्रेजों से लोहा लिया; पोड़ाहाट के राजा अर्जुन सिंह ने 1857 क्रांति का नेतृत्व किया।",
            "16 जनवरी 1990 को सिंहभूम के विभाजन से बना; बेनीसागर में 5वीं–7वीं सदी के गुप्तकालीन शैव अवशेष मिले हैं।"
        ),
        examHighlightEn = "West Singhbhum is Jharkhand's largest district by area, highest sex ratio (1,005), home to Saranda Sal Forest, Chiria iron ore, and Wilkinson's Rules (1837).",
        examHighlightHi = "पश्चिमी सिंहभूम क्षेत्रफल में सबसे बड़ा व सर्वाधिक लिंगानुपात (1,005) वाला जिला है; सारंडा वन, चिड़िया लौह अयस्क व विलकिंसन रूल (1837) प्रसिद्ध हैं।",
        polygon = JharkhandDistrictPolygons.polygonsById.getValue("west_singhbhum"),
        labelPoint = JharkhandDistrictPolygons.labelPointsById.getValue("west_singhbhum")
    ),
    DistrictGkInfo(
        id = "seraikela_kharsawan",
        nameEn = "Seraikela Kharsawan",
        nameHi = "सरायकेला खरसावां",
        headquartersEn = "Seraikela",
        headquartersHi = "सरायकेला",
        division = JharkhandDivision.KOLHAN,
        establishedYear = "2001",
        areaSqKm = 2657,
        taglineEn = "Birthplace of Chhau Dance & Chandil Dam",
        taglineHi = "छऊ नृत्य की जन्मभूमि व चांडिल डैम",
        borderingStatesEn = "Odisha (Mayurbhanj) & West Bengal (Purulia)",
        borderingStatesHi = "ओडिशा (मयूरभंज) एवं पश्चिम बंगाल (पुरुलिया)",
        geographyNotesEn = listOf(
            "Sits in the Subarnarekha–Kharkai basin; Chandil Dam (Subarnarekha Multipurpose Project) and Ichagarh Bird Sanctuary are key landmarks.",
            "Adityapur Industrial Area (near Jamshedpur) is one of Asia's largest auto-ancillary and MSME industrial hubs.",
            "Rich in kyanite (Lapsa Buru — among the world's largest kyanite deposits), quartz, and granite."
        ),
        geographyNotesHi = listOf(
            "स्वर्णरेखा-खरकई बेसिन में स्थित; चांडिल बाँध (स्वर्णरेखा बहुउद्देश्यीय परियोजना) और ईचागढ़ पक्षी विहार प्रमुख स्थल हैं।",
            "आदित्यपुर औद्योगिक क्षेत्र एशिया के बड़े ऑटो-पार्ट्स व लघु उद्योग केंद्रों में गिना जाता है।",
            "लापसा बुरु में विश्व के बड़े कायनाइट (Kyanite) भंडारों में से एक स्थित है।"
        ),
        historyNotesEn = listOf(
            "Birthplace of Seraikela Chhau Dance — a classical masked tribal-martial dance inscribed on UNESCO's Intangible Cultural Heritage list (2010).",
            "Seraikela and Kharsawan were historic princely states merged with Bihar/India in 1948; Kharsawan witnessed the tragic 1 January 1948 firing incident.",
            "Carved from West Singhbhum on 30 April 2001; Subhendu Narayan Singh Deo pioneered Chhau's global debut in Europe in 1938."
        ),
        historyNotesHi = listOf(
            "सरायकेला छऊ नृत्य की जन्मस्थली—जिसे 2010 में यूनेस्को की अमूर्त सांस्कृतिक विरासत सूची में शामिल किया गया; 1938 में सुधेंद्र नारायण सिंहदेव ने इसका यूरोप में प्रदर्शन किया।",
            "सरायकेला व खरसावां ऐतिहासिक देशी रियासतें थीं; 1 जनवरी 1948 को खरसावां का ऐतिहासिक गोलीकांड हुआ था।",
            "30 अप्रैल 2001 को पश्चिमी सिंहभूम से अलग होकर नया जिला बना।"
        ),
        examHighlightEn = "Seraikela is the birthplace of UNESCO-recognized Chhau Dance (1938 European debut), Chandil Dam, Adityapur industrial hub, and Lapsa Buru kyanite.",
        examHighlightHi = "सरायकेला यूनेस्को मान्यता प्राप्त छऊ नृत्य की जन्मभूमि, चांडिल डैम, आदित्यपुर उद्योग क्षेत्र और लापसा बुरु कायनाइट के लिए प्रसिद्ध है।",
        polygon = JharkhandDistrictPolygons.polygonsById.getValue("seraikela_kharsawan"),
        labelPoint = JharkhandDistrictPolygons.labelPointsById.getValue("seraikela_kharsawan")
    ),
    DistrictGkInfo(
        id = "east_singhbhum",
        nameEn = "East Singhbhum",
        nameHi = "पूर्वी सिंहभूम",
        headquartersEn = "Jamshedpur",
        headquartersHi = "जमशेदपुर",
        division = JharkhandDivision.KOLHAN,
        establishedYear = "1990",
        areaSqKm = 3562,
        taglineEn = "Steel City (Tatanagar), Uranium & Copper Belt",
        taglineHi = "इस्पात नगरी (टाटानगर), यूरेनियम व तांबा पट्टी",
        borderingStatesEn = "Odisha (Mayurbhanj) & West Bengal (Jhargram & Purulia)",
        borderingStatesHi = "ओडिशा (मयूरभंज) एवं पश्चिम बंगाल (झाड़ग्राम व पुरुलिया)",
        geographyNotesEn = listOf(
            "Headquarters Jamshedpur sits at the confluence of the Subarnarekha and Kharkai rivers; features Dimna Lake, Jubilee Park, and Dalma Wildlife Sanctuary (famous for Asian elephants).",
            "Mineral powerhouse: Jadugoda (India's first Uranium mine, UCIL 1967) and Ghatshila/Mosabani/Rakha (copper belt, HCL).",
            "Highest urban population share in Jharkhand and major manufacturing corridor (Tata Steel, Tata Motors)."
        ),
        geographyNotesHi = listOf(
            "मुख्यालय जमशेदपुर स्वर्णरेखा और खरकई नदियों के संगम पर बसा है; दलमा वन्यजीव अभयारण्य (हाथियों हेतु प्रसिद्ध), डिमना झील व जुबली पार्क प्रमुख हैं।",
            "खनिज महाशक्ति: जादूगोड़ा (भारत की पहली यूरेनियम खदान, UCIL 1967) और घाटशिला-मुसाबनी-राखा तांबा पट्टी यहीं है।",
            "झारखंड में सर्वाधिक नगरीय जनसंख्या तथा टाटा स्टील व टाटा मोटर्स का प्रमुख औद्योगिक केंद्र है।"
        ),
        historyNotesEn = listOf(
            "Jamsetji Nusserwanji Tata envisioned India's first planned industrial city here; TISCO (Tata Steel) was established at Sakchi in 1907 (first steel ingot rolled in 1912).",
            "Dhalbhum region witnessed the Dhal Rebellion (1767–1777) led by Jagannath Dhal — the first organized revolt against British rule in Jharkhand.",
            "Created on 16 January 1990; Baharagora marks the tri-junction with Odisha and West Bengal, and Galudih/Ghatshila inspired Bengali novelist Bibhutibhushan Bandyopadhyay."
        ),
        historyNotesHi = listOf(
            "जमशेदजी नुसरवानजी टाटा की परिकल्पना से 1907 में साकची में TISCO (टाटा स्टील) की स्थापना हुई (प्रथम इस्पात उत्पादन 1912); यह भारत का पहला नियोजित औद्योगिक नगर है।",
            "धालभूम क्षेत्र में जगन्नाथ ढाल के नेतृत्व में ढाल विद्रोह (1767–1777) हुआ—जो झारखंड में अंग्रेजों के विरुद्ध पहला संगठित विद्रोह था।",
            "16 जनवरी 1990 को सिंहभूम के विभाजन से बना; बहरागोड़ा ओडिशा व पश्चिम बंगाल की त्रिवेणी सीमा पर स्थित है।"
        ),
        examHighlightEn = "East Singhbhum holds TISCO (1907, Subarnarekha-Kharkai confluence), Jadugoda Uranium (1967), Ghatshila Copper, Dalma Sanctuary, and the 1767 Dhal Rebellion.",
        examHighlightHi = "पूर्वी सिंहभूम में TISCO (1907), जादूगोड़ा यूरेनियम (1967), घाटशिला तांबा, दलमा अभयारण्य और 1767 का ढाल विद्रोह स्थित हैं।",
        polygon = JharkhandDistrictPolygons.polygonsById.getValue("east_singhbhum"),
        labelPoint = JharkhandDistrictPolygons.labelPointsById.getValue("east_singhbhum")
    )
)
