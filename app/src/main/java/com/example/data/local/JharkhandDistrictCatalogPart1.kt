package com.example.data.local

import com.example.models.DistrictGkInfo
import com.example.models.JharkhandDivision
import com.example.models.MapPoint

internal fun palamuAndNorthChotanagpurDistricts(): List<DistrictGkInfo> = listOf(
    // ==================== PALAMU DIVISION ====================
    DistrictGkInfo(
        id = "garhwa",
        nameEn = "Garhwa",
        nameHi = "गढ़वा",
        headquartersEn = "Garhwa",
        headquartersHi = "गढ़वा",
        division = JharkhandDivision.PALAMU,
        establishedYear = "1991",
        areaSqKm = 4093,
        taglineEn = "Tri-State Gateway of Jharkhand",
        taglineHi = "तीन राज्यों से सटा झारखंड का प्रवेशद्वार",
        borderingStatesEn = "Uttar Pradesh, Bihar & Chhattisgarh",
        borderingStatesHi = "उत्तर प्रदेश, बिहार एवं छत्तीसगढ़",
        geographyNotesEn = listOf(
            "Only district in Jharkhand that borders three states simultaneously: Uttar Pradesh (Sonbhadra), Bihar, and Chhattisgarh.",
            "Drained by the Son, North Koel, and Kanhar rivers; features Sukhaldari and Gur-Sindhu waterfalls.",
            "Rich in limestone, dolomite, and graphite deposits across the northwestern plateau."
        ),
        geographyNotesHi = listOf(
            "झारखंड का एकमात्र जिला जो एक साथ तीन राज्यों—उत्तर प्रदेश, बिहार और छत्तीसगढ़—की सीमा को छूता है।",
            "सोन, उत्तरी कोयल और कनहर प्रमुख नदियाँ हैं; सुखलदरी और गुर-सिंधु प्रसिद्ध जलप्रपात हैं।",
            "चूना पत्थर, डोलोमाइट और ग्रेफाइट के समृद्ध भंडार यहाँ पाए जाते हैं।"
        ),
        historyNotesEn = listOf(
            "Carved out of Palamu district on 1 April 1991; historically part of the Chero dynasty's Palamu kingdom.",
            "Banshidhar Nagar (Nagar Untari) houses the famous 1885 solid-gold (32-maund) idol of Lord Krishna at Banshidhar Temple.",
            "Played an active role during the 1857 revolt led locally by Nilambar and Pitambar Bhogta."
        ),
        historyNotesHi = listOf(
            "1 अप्रैल 1991 को पलामू से अलग होकर बना; ऐतिहासिक रूप से चेरो राजवंश के पलामू राज्य का भाग रहा।",
            "बंशीधर नगर (नगर उंटारी) में 1885 में स्थापित 32 मन शुद्ध सोने की प्रसिद्ध श्रीकृष्ण प्रतिमा स्थित है।",
            "1857 के संग्राम में नीलांबर और पीतांबर भोगता के नेतृत्व में यहाँ तीव्र संघर्ष हुआ।"
        ),
        examHighlightEn = "Garhwa is the ONLY district of Jharkhand sharing a border with Uttar Pradesh (and touches 3 states total).",
        examHighlightHi = "गढ़वा झारखंड का एकमात्र जिला है जिसकी सीमा उत्तर प्रदेश से लगती है (कुल 3 राज्यों से सटा)।",
        polygon = JharkhandDistrictPolygons.polygonsById.getValue("garhwa"),
        labelPoint = JharkhandDistrictPolygons.labelPointsById.getValue("garhwa")
    ),
    DistrictGkInfo(
        id = "palamu",
        nameEn = "Palamu",
        nameHi = "पलामू",
        headquartersEn = "Medininagar (Daltonganj)",
        headquartersHi = "मेदिनीनगर (डाल्टनगंज)",
        division = JharkhandDivision.PALAMU,
        establishedYear = "1892",
        areaSqKm = 4393,
        taglineEn = "Land of the Chero Dynasty & Palamu Forts",
        taglineHi = "चेरो राजवंश व पलामू किलों की भूमि",
        borderingStatesEn = "Bihar (Aurangabad & Gaya)",
        borderingStatesHi = "बिहार (औरंगाबाद व गया)",
        geographyNotesEn = listOf(
            "Headquarters Medininagar sits along the North Koel River; Amanat and Auranga are major tributaries.",
            "Semi-arid rain-shadow plateau belt with deciduous Sal, Bamboo, and Mahua forests; known for iron ore, coal (Daltonganj coalfield), and dolomite.",
            "Includes the Palamu Tiger Reserve buffer landscape and Mandal Dam project on North Koel."
        ),
        geographyNotesHi = listOf(
            "मुख्यालय मेदिनीनगर उत्तरी कोयल नदी के तट पर स्थित है; अमानत और औरंगा प्रमुख सहायक नदियाँ हैं।",
            "वृष्टि-छाया क्षेत्र होने से शुष्क पर्णपाती वन (साल, बाँस, महुआ) तथा डाल्टनगंज कोयला व डोलोमाइट भंडार प्रमुख हैं।",
            "उत्तरी कोयल नदी पर मंडल डैम परियोजना और पलामू व्याघ्र आरक्षित क्षेत्र का विस्तार यहीं से जुड़ा है।"
        ),
        historyNotesEn = listOf(
            "Seat of the powerful Chero dynasty founded by Bhagwant Rai (1572); King Medini Rai (1658–1674) brought its golden age.",
            "Raksel rulers preceded the Cheros; Shahpur Chandni Fort and the Twin Palamu Forts showcase Mughal-era conflicts.",
            "In 1857, brothers Nilambar and Pitambar led the Bhogta-Chero uprising against the British before being martyred in Lesliganj (1859)."
        ),
        historyNotesHi = listOf(
            "भगवंत राय (1572) द्वारा स्थापित चेरो राजवंश की राजधानी; राजा मेदिनी राय (1658–1674) का काल स्वर्ण युग कहलाता है।",
            "चेरो से पूर्व रक्सेल वंश का शासन था; शाहपुर चाँदनी किला व पलामू के दो ऐतिहासिक किले प्रसिद्ध हैं।",
            "1857 की क्रांति में नीलांबर और पीतांबर ने अंग्रेजों के विरुद्ध विद्रोह किया; 1859 में लेस्लीगंज में उन्हें फाँसी दी गई।"
        ),
        examHighlightEn = "Palamu Tiger Reserve (1973–74) was among India's first 9 Project Tiger reserves; headquarters Daltonganj is renamed Medininagar.",
        examHighlightHi = "पलामू टाइगर रिजर्व (1973–74) भारत के प्रारंभिक 9 प्रोजेक्ट टाइगर अभयारण्यों में शामिल था; मुख्यालय मेदिनीनगर है।",
        polygon = JharkhandDistrictPolygons.polygonsById.getValue("palamu"),
        labelPoint = JharkhandDistrictPolygons.labelPointsById.getValue("palamu")
    ),
    DistrictGkInfo(
        id = "latehar",
        nameEn = "Latehar",
        nameHi = "लातेहार",
        headquartersEn = "Latehar",
        headquartersHi = "लातेहार",
        division = JharkhandDivision.PALAMU,
        establishedYear = "2001",
        areaSqKm = 4291,
        taglineEn = "Queen of Chotanagpur & Betla Wilderness",
        taglineHi = "छोटानागपुर की रानी (नेतरहाट) व बेतला",
        borderingStatesEn = "Chhattisgarh (Balrampur)",
        borderingStatesHi = "छत्तीसगढ़ (बलरामपुर)",
        geographyNotesEn = listOf(
            "Home to Netarhat Plateau (1,128 m), called the 'Queen of Chotanagpur' and the coldest, wettest place in Jharkhand.",
            "Contains Betla National Park (Jharkhand's sole National Park), Mahuadanr Wolf Sanctuary (India's only wolf sanctuary), and Lodh (Burha Ghagh) Falls (143 m — Jharkhand's highest waterfall).",
            "Origin of the Damodar River (Tori / Chulhapani) and Auranga River; rich in bauxite and coal."
        ),
        geographyNotesHi = listOf(
            "नेतरहाट पठार (1,128 मी.) को 'छोटानागपुर की रानी' कहा जाता है; यह झारखंड का सबसे ठंडा व सर्वाधिक वर्षा वाला स्थान है।",
            "बेतला राष्ट्रीय उद्यान (राज्य का एकमात्र नेशनल पार्क), महुआडांड़ भेड़िया अभयारण्य और लोध/बूढ़ाघाघ जलप्रपात (143 मी., राज्य का सबसे ऊँचा) यहीं स्थित हैं।",
            "दामोदर नदी का उद्गम (चूल्हापानी, टोरी) यहीं से होता है; बॉक्साइट और कोयला प्रमुख खनिज हैं।"
        ),
        historyNotesEn = listOf(
            "Created on 4 April 2001 by carving out southern Palamu; houses the historic Old & New Palamu Forts inside Betla forest.",
            "Netarhat Residential School (est. 1954) is a celebrated educational landmark of eastern India.",
            "Chero and Kharwar freedom fighters used the dense forests of Latehar and Barwadih as strongholds during 1831–32 and 1857."
        ),
        historyNotesHi = listOf(
            "4 अप्रैल 2001 को पलामू से अलग होकर बना; बेतला के जंगलों में प्राचीन पुराना व नया पलामू किला स्थित है।",
            "1954 में स्थापित नेतरहाट आवासीय विद्यालय पूर्वी भारत की गौरवशाली शैक्षणिक संस्था है।",
            "1831–32 और 1857 के विद्रोहों में चेरो व खरवार सेनानियों ने लातेहार के घने जंगलों को अपना गढ़ बनाया था।"
        ),
        examHighlightEn = "Lodh (Burha Ghagh) Falls (143 m, on Burha River) is Jharkhand's highest waterfall, and Damodar originates at Tori (Latehar).",
        examHighlightHi = "लोध/बूढ़ाघाघ जलप्रपात (143 मी.) झारखंड का सबसे ऊँचा जलप्रपात है और दामोदर नदी का उद्गम टोरी (लातेहार) से होता है।",
        polygon = JharkhandDistrictPolygons.polygonsById.getValue("latehar"),
        labelPoint = JharkhandDistrictPolygons.labelPointsById.getValue("latehar")
    ),

    // ==================== NORTH CHOTANAGPUR DIVISION ====================
    DistrictGkInfo(
        id = "chatra",
        nameEn = "Chatra",
        nameHi = "चतरा",
        headquartersEn = "Chatra",
        headquartersHi = "चतरा",
        division = JharkhandDivision.NORTH_CHOTANAGPUR,
        establishedYear = "1991",
        areaSqKm = 3718,
        taglineEn = "Gateway of Chotanagpur & Tri-Faith Itkhori",
        taglineHi = "छोटानागपुर का प्रवेशद्वार व त्रिवेणी संगम इटखोरी",
        borderingStatesEn = "Bihar (Gaya)",
        borderingStatesHi = "बिहार (गया)",
        geographyNotesEn = listOf(
            "Known as the 'Gateway of Chotanagpur'; heavily forested with Lawalong Wildlife Sanctuary.",
            "Famous waterfalls include Tamasin, Goaghat, Maludah, and Keridah; drained by Lilajan (Niranjana) and Mohane rivers.",
            "Hosts the giant North Karanpura Coalfield (Tandwa) and NTPC Super Thermal Power Station."
        ),
        geographyNotesHi = listOf(
            "'छोटानागपुर का प्रवेशद्वार' कहलाता है; लावालौंग वन्यजीव अभयारण्य इसकी प्रमुख धरोहर है।",
            "तमासीन, गोवाघाट, मालूदह और केरीदह प्रमुख जलप्रपात हैं; लीलाजन (निरंजना) और मोहाने मुख्य नदियाँ हैं।",
            "टंडवा क्षेत्र में विशाल उत्तरी कर्णपुरा कोयला क्षेत्र और एनटीपीसी सुपर थर्मल पावर प्लांट स्थित है।"
        ),
        historyNotesEn = listOf(
            "Itkhori (Maa Bhadrakali Temple complex) is a rare confluence of Hinduism, Buddhism (Pala-era stupa & sculptures), and Jainism (10th Tirthankara Sheetalnath).",
            "Kauleshwari Hill (Hunterganj) is revered across Hindu, Buddhist, and Jain traditions.",
            "Site of the historic Battle of Chatra (2 October 1857), where martyrs Jay Mangal Pandey and Nadir Ali Khan were hanged at Phansi Talab."
        ),
        historyNotesHi = listOf(
            "इटखोरी (माँ भद्रकाली मंदिर परिसर) सनातन, बौद्ध (पालकालीन स्तूप) और जैन (10वें तीर्थंकर शीतलनाथ) धर्मों का अद्भुत संगम है।",
            "हंटरगंज स्थित कौलेश्वरी पर्वत भी तीनों धर्मों की आस्था का प्रमुख केंद्र है।",
            "2 अक्टूबर 1857 को प्रसिद्ध चतरा युद्ध हुआ था, जहाँ जयमंगल पांडेय व नादिर अली खाँ को फाँसी तालाब पर शहीद किया गया।"
        ),
        examHighlightEn = "Battle of Chatra (2 Oct 1857) & Itkhori's Bhadrakali temple (tri-confluence of Hindu, Buddhist & Jain heritage) are top JPSC topics.",
        examHighlightHi = "चतरा का ऐतिहासिक युद्ध (2 अक्टूबर 1857) और इटखोरी का भद्रकाली मंदिर परिसर परीक्षाओं में सर्वाधिक पूछे जाते हैं।",
        polygon = JharkhandDistrictPolygons.polygonsById.getValue("chatra"),
        labelPoint = JharkhandDistrictPolygons.labelPointsById.getValue("chatra")
    ),
    DistrictGkInfo(
        id = "hazaribagh",
        nameEn = "Hazaribagh",
        nameHi = "हज़ारीबाग",
        headquartersEn = "Hazaribagh",
        headquartersHi = "हज़ारीबाग",
        division = JharkhandDivision.NORTH_CHOTANAGPUR,
        establishedYear = "1833",
        areaSqKm = 3555,
        taglineEn = "Land of a Thousand Gardens & Prehistoric Rock Art",
        taglineHi = "हज़ार बाग़ों का शहर व प्रागैतिहासिक शैलचित्र",
        borderingStatesEn = "Bihar (Gaya & Nawada)",
        borderingStatesHi = "बिहार (गया व नवादा)",
        geographyNotesEn = listOf(
            "Sits on the Hazaribagh Plateau (~615 m) separated from Ranchi Plateau by the Damodar rift valley; features Canary Hill and Hazaribagh Wildlife Sanctuary.",
            "Surajkund (Barhi) is India's hottest geothermal spring (~88°C); Konar Dam (DVC) lies on the Konar River.",
            "Barakar, Damodar, and Konar rivers drain the region; notable for coal reserves and Vinoba Bhave University."
        ),
        geographyNotesHi = listOf(
            "हज़ारीबाग पठार (लगभग 615 मी.) दामोदर भ्रंश घाटी द्वारा रांची पठार से अलग होता है; कैनरी हिल व हज़ारीबाग अभयारण्य प्रमुख हैं।",
            "बरही स्थित सूरजकुंड (लगभग 88°C) भारत का सबसे गर्म जलकुंड है; कोनार बाँध (DVC) कोनार नदी पर है।",
            "बराकर, दामोदर व कोनार प्रमुख नदियाँ हैं; विनोबा भावे विश्वविद्यालय यहीं स्थित है।"
        ),
        historyNotesEn = listOf(
            "Isko (Barkagaon) preserves prehistoric Meso-Chalcolithic rock art paintings; Padma Fort was the seat of the Ramgarh Raj.",
            "During the 1942 Quit India Movement, Loknayak Jayaprakash Narayan famously escaped from Hazaribagh Central Jail on Diwali night (9 Nov 1942).",
            "St. Columba's College (est. 1899) is Jharkhand's oldest degree college; Sohrai and Kohvar mural art of Hazaribagh earned a GI tag (2020)."
        ),
        historyNotesHi = listOf(
            "बड़कागांव के इस्को में प्रागैतिहासिक शैलचित्र मिले हैं; पद्मा किला रामगढ़ राज की रियासत का केंद्र रहा।",
            "1942 के भारत छोड़ो आंदोलन के दौरान लोकनायक जयप्रकाश नारायण दीपावली की रात (9 नवंबर 1942) हज़ारीबाग सेंट्रल जेल से भागे थे।",
            "संत कोलंबा कॉलेज (1899) राज्य का सबसे पुराना महाविद्यालय है; हज़ारीबाग की सोहराई-कोहबर कला को 2020 में GI टैग मिला।"
        ),
        examHighlightEn = "Surajkund (88°C, hottest spring), Isko rock art, Sohrai-Kohvar GI Tag, and J.P. Narayan's 1942 jail escape are all from Hazaribagh.",
        examHighlightHi = "सूरजकुंड (सबसे गर्म जलकुंड), इस्को शैलचित्र, सोहराई-कोहबर GI टैग और जेपी का 1942 जेल पलायन हज़ारीबाग से जुड़े हैं।",
        polygon = JharkhandDistrictPolygons.polygonsById.getValue("hazaribagh"),
        labelPoint = JharkhandDistrictPolygons.labelPointsById.getValue("hazaribagh")
    ),
    DistrictGkInfo(
        id = "koderma",
        nameEn = "Koderma",
        nameHi = "कोडरमा",
        headquartersEn = "Koderma",
        headquartersHi = "कोडरमा",
        division = JharkhandDivision.NORTH_CHOTANAGPUR,
        establishedYear = "1994",
        areaSqKm = 2540,
        taglineEn = "Mica Capital of India",
        taglineHi = "भारत की अभ्रक राजधानी",
        borderingStatesEn = "Bihar (Nawada & Gaya)",
        borderingStatesHi = "बिहार (नवादा व गया)",
        geographyNotesEn = listOf(
            "World-famous for high-grade Ruby Mica (Abhrak) belt centered around Jhumri Telaiya and Domchanch.",
            "Tilaiya Dam (1953) on the Barakar River was the very first dam commissioned by the Damodar Valley Corporation (DVC).",
            "Houses Koderma Wildlife Sanctuary and Gautama Buddha Wildlife Sanctuary along the northern hills."
        ),
        geographyNotesHi = listOf(
            "झुमरी तिलैया और डोमचांच के आसपास उच्च गुणवत्ता वाले रूबी अभ्रक (Mica) के लिए विश्व प्रसिद्ध।",
            "बराकर नदी पर बना तिलैया बाँध (1953) दामोदर घाटी निगम (DVC) का पहला बाँध था।",
            "कोडरमा वन्यजीव अभयारण्य और गौतम बुद्ध अभयारण्य उत्तरी पहाड़ी क्षेत्र में फैले हैं।"
        ),
        historyNotesEn = listOf(
            "Formed on 10 April 1994 out of Hazaribagh district; Jhumri Telaiya gained nationwide fame through Vividh Bharati radio song requests.",
            "Historic mica trade connected Koderma directly to Kolkata and international electrical markets from the late 19th century.",
            "Dhwajadhari Hill and Satgawan Petro Falls are notable cultural-historical sites in the district."
        ),
        historyNotesHi = listOf(
            "10 अप्रैल 1994 को हज़ारीबाग से अलग होकर बना; झुमरी तिलैया विविध भारती रेडियो फरमाइशों के कारण देशभर में प्रसिद्ध हुआ।",
            "19वीं सदी के उत्तरार्ध से यहाँ का अभ्रक व्यापार कोलकाता व अंतर्राष्ट्रीय बाजारों से जुड़ा था।",
            "ध्वजाधारी पहाड़ी और सतगावां का पेट्रो जलप्रपात प्रमुख दर्शनीय व सांस्कृतिक स्थल हैं।"
        ),
        examHighlightEn = "Koderma is the 'Mica Capital of India' and site of DVC's very first dam — Tilaiya Dam (1953) on Barakar River.",
        examHighlightHi = "कोडरमा को 'भारत की अभ्रक राजधानी' कहा जाता है और DVC का प्रथम बाँध तिलैया डैम (1953, बराकर नदी) यहीं है।",
        polygon = JharkhandDistrictPolygons.polygonsById.getValue("koderma"),
        labelPoint = JharkhandDistrictPolygons.labelPointsById.getValue("koderma")
    ),
    DistrictGkInfo(
        id = "giridih",
        nameEn = "Giridih",
        nameHi = "गिरिडीह",
        headquartersEn = "Giridih",
        headquartersHi = "गिरिडीह",
        division = JharkhandDivision.NORTH_CHOTANAGPUR,
        establishedYear = "1972",
        areaSqKm = 4962,
        taglineEn = "Land of Parasnath (Shikharji) & Hills",
        taglineHi = "पारसनाथ (सम्मेद शिखरजी) की पावन भूमि",
        borderingStatesEn = "Bihar (Jamui & Nawada)",
        borderingStatesHi = "बिहार (जमुई व नवादा)",
        geographyNotesEn = listOf(
            "Home to Parasnath Hill (1,365 m / 4,478 ft) — the highest peak in Jharkhand, located in Pirtand block.",
            "Usri Falls on the Usri River (a tributary of Barakar) and Khandoli Dam & Park are major geographical landmarks.",
            "Rich in coking coal (Karharbari coalfield) and mica; drained by the Barakar and Sakri rivers."
        ),
        geographyNotesHi = listOf(
            "पीरटांड़ प्रखंड में स्थित पारसनाथ पहाड़ी (1,365 मीटर) झारखंड की सबसे ऊँची चोटी है।",
            "उसरी नदी (बराकर की सहायक) पर उसरी जलप्रपात तथा खंडोली डैम प्रमुख भौगोलिक स्थल हैं।",
            "करहरबारी कोयला क्षेत्र व अभ्रक के लिए प्रसिद्ध; बराकर व सकरी मुख्य नदियाँ हैं।"
        ),
        historyNotesEn = listOf(
            "Shikharji (Parasnath) is the supreme Jain pilgrimage site where 20 of the 24 Tirthankaras, including 23rd Tirthankara Parshvanatha, attained Nirvana.",
            "Known as 'Marang Buru' (Great Mountain) in Santhal tribal spirituality; Jharkhand Dham (Rajdhanwar) is a revered Shaivite shrine.",
            "Carved out of Hazaribagh on 4 December 1972; famous scientist Sir Jagadish Chandra Bose spent his final years here."
        ),
        historyNotesHi = listOf(
            "सम्मेद शिखरजी (पारसनाथ) जैन धर्म का सर्वोच्च तीर्थ है, जहाँ 24 में से 20 तीर्थंकरों (23वें पार्श्वनाथ सहित) ने निर्वाण प्राप्त किया।",
            "संथाल जनजाति इसे 'मरांग बुरु' के रूप में पूजती है; राजधनवार का झारखंड धाम प्रसिद्ध शिव मंदिर है।",
            "4 दिसंबर 1972 को हज़ारीबाग से अलग बना; महान वैज्ञानिक सर जगदीश चंद्र बोस ने अपने अंतिम वर्ष यहीं बिताए।"
        ),
        examHighlightEn = "Parasnath Hill (1,365 m, Giridih) is Jharkhand's highest peak and the sacred Jain pilgrimage Sammed Shikharji.",
        examHighlightHi = "पारसनाथ पहाड़ी (1,365 मी., गिरिडीह) झारखंड का सर्वोच्च शिखर और जैन धर्म का प्रमुख तीर्थ सम्मेद शिखरजी है।",
        polygon = JharkhandDistrictPolygons.polygonsById.getValue("giridih"),
        labelPoint = JharkhandDistrictPolygons.labelPointsById.getValue("giridih")
    ),
    DistrictGkInfo(
        id = "ramgarh",
        nameEn = "Ramgarh",
        nameHi = "रामगढ़",
        headquartersEn = "Ramgarh Cantonment",
        headquartersHi = "रामगढ़ छावनी",
        division = JharkhandDivision.NORTH_CHOTANAGPUR,
        establishedYear = "2007",
        areaSqKm = 1341,
        taglineEn = "Rajrappa Shakti Peeth & 1940 Congress Session",
        taglineHi = "रजरप्पा शक्तिपीठ व 1940 कांग्रेस अधिवेशन",
        borderingStatesEn = "West Bengal (Purulia)",
        borderingStatesHi = "पश्चिम बंगाल (पुरुलिया)",
        geographyNotesEn = listOf(
            "Smallest district of Jharkhand by area (1,341 sq km), situated in the Damodar River valley.",
            "Rajrappa lies at the scenic confluence of the Damodar and Bhairavi (Bhera) rivers; Patratu Valley & Dam are renowned scenic spots.",
            "Major industrial & coal belt featuring CCL coalfields, Patratu Thermal Power plant, and glass/sponge iron units."
        ),
        geographyNotesHi = listOf(
            "क्षेत्रफल की दृष्टि से झारखंड का सबसे छोटा जिला (1,341 वर्ग किमी.), जो दामोदर नदी घाटी में बसा है।",
            "रजरप्पा दामोदर और भैरवी (भेड़ा) नदियों के संगम पर स्थित है; पतरातू घाटी व डैम प्रसिद्ध पर्यटन स्थल हैं।",
            "कोयला खनन (CCL), पतरातू ताप विद्युत परियोजना और काँच/स्पंज आयरन उद्योग प्रमुख हैं।"
        ),
        historyNotesEn = listOf(
            "Hosted the historic 53rd Session of the Indian National Congress (March 1940) presided over by Maulana Abul Kalam Azad; Mahatma Gandhi visited Ramgarh.",
            "Rajrappa's Maa Chhinnamastika Temple is one of India's revered Shakti Peethas.",
            "Carved from Hazaribagh on 12 September 2007 (along with Khunti); hosts the Sikh Regimental Centre and Punjab Regimental Centre."
        ),
        historyNotesHi = listOf(
            "मार्च 1940 में भारतीय राष्ट्रीय कांग्रेस का 53वाँ अधिवेशन (अध्यक्ष: मौलाना अबुल कलाम आज़ाद) रामगढ़ में हुआ था; महात्मा गांधी ने यहाँ भाग लिया।",
            "रजरप्पा स्थित माँ छिन्नमस्तिका मंदिर भारत के प्रसिद्ध शक्तिपीठों में गिना जाता है।",
            "12 सितंबर 2007 को हज़ारीबाग से अलग होकर 24वें जिलों के साथ बना; यहाँ सिख व पंजाब रेजिमेंटल सेंटर हैं।"
        ),
        examHighlightEn = "Ramgarh is Jharkhand's smallest district by area, site of the 1940 INC Session (53rd), and home to Rajrappa Temple (Damodar-Bhairavi confluence).",
        examHighlightHi = "रामगढ़ क्षेत्रफल में सबसे छोटा जिला है; 1940 का 53वाँ कांग्रेस अधिवेशन व रजरप्पा मंदिर (दामोदर-भैरवी संगम) यहीं स्थित हैं।",
        polygon = JharkhandDistrictPolygons.polygonsById.getValue("ramgarh"),
        labelPoint = JharkhandDistrictPolygons.labelPointsById.getValue("ramgarh")
    ),
    DistrictGkInfo(
        id = "bokaro",
        nameEn = "Bokaro",
        nameHi = "बोकारो",
        headquartersEn = "Bokaro Steel City",
        headquartersHi = "बोकारो स्टील सिटी",
        division = JharkhandDivision.NORTH_CHOTANAGPUR,
        establishedYear = "1991",
        areaSqKm = 2883,
        taglineEn = "Steel City of Eastern India",
        taglineHi = "पूर्वी भारत का इस्पात नगर",
        borderingStatesEn = "West Bengal (Purulia)",
        borderingStatesHi = "पश्चिम बंगाल (पुरुलिया)",
        geographyNotesEn = listOf(
            "Situated along the Damodar and Garga rivers; features Tenughat Dam (one of Asia's largest earthen dams) and Garga Dam.",
            "Lugu Buru Ghantabari (Lalpania, Gomia) is a prominent hill range and ecological landmark.",
            "Rich in prime coking coal (Jharia-Bokaro belt) and hosts Bokaro Thermal Power Station (BTPS) and Chandrapura TPS."
        ),
        geographyNotesHi = listOf(
            "दामोदर और गरगा नदियों के किनारे स्थित; तेनुघाट बाँध (एशिया के सबसे बड़े मिट्टी के बाँधों में एक) व गरगा डैम प्रमुख हैं।",
            "ललपनिया (गोमिया) स्थित लुगु बुरु घंटाबाड़ी प्रमुख पर्वत श्रृंखला है।",
            "कोकिंग कोयला भंडार तथा बोकारो थर्मल (BTPS) व चंद्रपुरा ताप विद्युत केंद्र यहाँ स्थित हैं।"
        ),
        historyNotesEn = listOf(
            "Bokaro Steel Plant (SAIL) was incorporated in 1964 with USSR (Soviet) collaboration during the 3rd Five-Year Plan and began production in 1972.",
            "Lugu Buru Ghantabari Dhoromgarh is the sacred religious-cultural centre of the Santhal community.",
            "Created on 1 April 1991 by combining Chas & Chandankiyari (from Dhanbad) with Bermo subdivision (from Giridih)."
        ),
        historyNotesHi = listOf(
            "बोकारो स्टील प्लांट (SAIL) की स्थापना 1964 में तृतीय पंचवर्षीय योजना के दौरान सोवियत संघ (रूस) के सहयोग से हुई; उत्पादन 1972 में शुरू हुआ।",
            "लुगु बुरु घंटाबाड़ी धोरोमगढ़ संथाल समाज का सर्वोच्च धार्मिक व सांस्कृतिक तीर्थ है।",
            "1 अप्रैल 1991 को धनबाद (चास-चंदनकियारी) व गिरिडीह (बेरमो) के क्षेत्रों को मिलाकर जिला बनाया गया।"
        ),
        examHighlightEn = "Bokaro Steel Plant was established in 1964 with Soviet (USSR) assistance (3rd Five-Year Plan); Lugu Buru is the supreme Santhal pilgrimage.",
        examHighlightHi = "बोकारो स्टील प्लांट (1964) रूस के सहयोग से तृतीय पंचवर्षीय योजना में स्थापित हुआ; लुगु बुरु संथाल समाज का महातीर्थ है।",
        polygon = JharkhandDistrictPolygons.polygonsById.getValue("bokaro"),
        labelPoint = JharkhandDistrictPolygons.labelPointsById.getValue("bokaro")
    ),
    DistrictGkInfo(
        id = "dhanbad",
        nameEn = "Dhanbad",
        nameHi = "धनबाद",
        headquartersEn = "Dhanbad",
        headquartersHi = "धनबाद",
        division = JharkhandDivision.NORTH_CHOTANAGPUR,
        establishedYear = "1956",
        areaSqKm = 2040,
        taglineEn = "Coal Capital of India",
        taglineHi = "भारत की कोयला राजधानी",
        borderingStatesEn = "West Bengal (Paschim Bardhaman & Purulia)",
        borderingStatesHi = "पश्चिम बंगाल (पश्चिम बर्धमान व पुरुलिया)",
        geographyNotesEn = listOf(
            "Home to the Jharia Coalfield — India's richest reserve of prime coking coal; highest population density in Jharkhand (~1,316/sq km).",
            "Maithon Dam (on Barakar River, first underground power station in South-East Asia) and Panchet Dam (on Damodar River) guard its borders.",
            "Topchanchi Lake & Wildlife Sanctuary sits at the base of the Parasnath range."
        ),
        geographyNotesHi = listOf(
            "झरिया कोयला क्षेत्र भारत का सर्वश्रेष्ठ कोकिंग कोयला भंडार है; यह झारखंड का सर्वाधिक जनसंख्या घनत्व (1,316/वर्ग किमी.) वाला जिला है।",
            "बराकर नदी पर मैथन बाँध (दक्षिण-पूर्व एशिया का पहला भूमिगत बिजलीघर) और दामोदर पर पंचेत बाँध यहीं स्थित हैं।",
            "तोपचांची झील व वन्यजीव अभयारण्य पारसनाथ की तलहटी में प्रमुख पर्यटन केंद्र है।"
        ),
        historyNotesEn = listOf(
            "Indian School of Mines (now IIT-ISM Dhanbad) was founded in 1926 by Lord Irwin; Sindri Fertilizer Factory (1951) was India's first public-sector fertilizer plant.",
            "Constituted as a district on 1 November 1956 following the States Reorganisation Act (carved from old Manbhum district).",
            "Shakti Mandir and Kalyaneshwari Temple near Maithon are celebrated heritage landmarks."
        ),
        historyNotesHi = listOf(
            "इंडियन स्कूल ऑफ माइंस (अब IIT-ISM धनबाद) की स्थापना 1926 में लॉर्ड इरविन ने की; सिंदरी उर्वरक कारखाना (1951) देश का पहला सार्वजनिक उर्वरक संयंत्र था।",
            "1 नवंबर 1956 को राज्य पुनर्गठन के समय पुराने मानभूम जिले से अलग होकर धनबाद जिला बना।",
            "शक्ति मंदिर व मैथन के समीप कल्याणेश्वरी मंदिर प्रसिद्ध सांस्कृतिक धरोहर हैं।"
        ),
        examHighlightEn = "Dhanbad has Jharkhand's highest population density, IIT (ISM) (1926), Sindri Fertilizer Plant (1951), and Maithon & Panchet DVC dams.",
        examHighlightHi = "धनबाद में राज्य का सर्वाधिक जनसंख्या घनत्व, IIT (ISM) (1926), सिंदरी खाद कारखाना (1951) और मैथन-पंचेत बाँध स्थित हैं।",
        polygon = JharkhandDistrictPolygons.polygonsById.getValue("dhanbad"),
        labelPoint = JharkhandDistrictPolygons.labelPointsById.getValue("dhanbad")
    )
)
