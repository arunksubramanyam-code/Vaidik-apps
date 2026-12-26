package com.example.astrology

import com.example.ephemeris.EphemerisEngine.Planet

/**
 * Complete multi-language Jyotisha and UI localization helper for Arunodaya Darpana.
 * Supports English (EN), Kannada (KN), Hindi (HI), Telugu (TE), Tamil (TA), and Sanskrit (SA).
 *
 * Preserves the traditional [Value] [Label] Shadvarga phrasing order starting from Hora onwards
 * after Lagna across Kannada, Hindi, Telugu, Tamil, and Sanskrit horoscope headers.
 */
object JyotishaLocalizer {

    data class MarkerTokens(
        val retro: String,
        val combust: String,
        val retroLabel: String,
        val combustLabel: String
    )

    data class PlanetLabel(val header: String, val symbol: String, val full: String)

    data class PatrikaLabels(
        val topShree: String,
        val title: String,
        val shloka: String,
        val lblName: String,
        val lblNak: String,
        val lblPlace: String,
        val lblDob: String,
        val tableTitle: String,
        val rowNak: String,
        val rowPada: String,
        val rowGraha: String,
        val rashiChart: String,
        val navamshaChart: String,
        val closing: String,
        val brandFooter: String
    )

    fun markersFor(lang: PatrikaLanguage): MarkerTokens = when (lang) {
        PatrikaLanguage.EN -> MarkerTokens("r", "c", "Retrograde", "Combust")
        PatrikaLanguage.KN -> MarkerTokens("ವ", "ಅ", "ವಕ್ರಿ / Retrograde", "ಅಸ್ತ / Combust")
        PatrikaLanguage.HI -> MarkerTokens("व", "अ", "वक्री / Retrograde", "अस्त / Combust")
        PatrikaLanguage.TE -> MarkerTokens("వ", "అ", "వక్రి / Retrograde", "అస్త / Combust")
        PatrikaLanguage.TA -> MarkerTokens("வ", "அ", "வக்ரம் / Retrograde", "அஸ்தம் / Combust")
        PatrikaLanguage.SA -> MarkerTokens("व", "अ", "वक्री / Retrograde", "अस्तः / Combust")
    }

    fun formatMarker(isRetrograde: Boolean, isCombust: Boolean, lang: PatrikaLanguage): String {
        if (!isRetrograde && !isCombust) return ""
        val m = markersFor(lang)
        return when {
            isRetrograde && isCombust -> "(${m.retro},${m.combust})"
            isRetrograde -> "(${m.retro})"
            else -> "(${m.combust})"
        }
    }

    private val RASHIS = mapOf(
        PatrikaLanguage.EN to listOf("Mesha", "Vrishabha", "Mithuna", "Karkataka", "Simha", "Kanya", "Tula", "Vrishchika", "Dhanu", "Makara", "Kumbha", "Meena"),
        PatrikaLanguage.KN to listOf("ಮೇಷ", "ವೃಷಭ", "ಮಿಥುನ", "ಕರ್ಕಾಟಕ", "ಸಿಂಹ", "ಕನ್ಯಾ", "ತುಲಾ", "ವೃಶ್ಚಿಕ", "ಧನು", "ಮಕರ", "ಕುಂಭ", "ಮೀನ"),
        PatrikaLanguage.HI to listOf("मेष", "वृषभ", "मिथुन", "कर्क", "सिंह", "कन्या", "तुला", "वृश्चिक", "धनु", "मकर", "कुम्भ", "मीन"),
        PatrikaLanguage.TE to listOf("మేషం", "వృషభం", "మిథునం", "కర్కాటకం", "సింహం", "కన్య", "తుల", "వృశ్చికం", "ధనుస్సు", "మకరం", "కుంభం", "మీనం"),
        PatrikaLanguage.TA to listOf("மேஷம்", "ரிஷபம்", "மிதுனம்", "கடகம்", "சிம்மம்", "கன்னி", "துலாம்", "விருச்சிகம்", "தனுசு", "மகரம்", "கும்பம்", "மீனம்"),
        PatrikaLanguage.SA to listOf("मेषः", "वृषभः", "मिथुनम्", "कर्कटः", "सिंहः", "कन्या", "तुला", "वृश्चिकः", "धनुः", "मकरः", "कुम्भः", "मीनः")
    )

    private val NAKSHATRAS = mapOf(
        PatrikaLanguage.EN to listOf(
            "Ashwini" to "Ashw", "Bharani" to "Bhar", "Krittika" to "Krit", "Rohini" to "Rohi", "Mrigashira" to "Mrig",
            "Ardra" to "Ardr", "Punarvasu" to "Puna", "Pushya" to "Push", "Ashlesha" to "Ashl", "Magha" to "Magh",
            "Purva Phalguni" to "P.Ph", "Uttara Phalguni" to "U.Ph", "Hasta" to "Hast", "Chitra" to "Chit", "Swati" to "Swat",
            "Vishakha" to "Vish", "Anuradha" to "Anur", "Jyeshtha" to "Jyes", "Mula" to "Mula", "Purva Ashadha" to "P.As",
            "Uttara Ashadha" to "U.As", "Shravana" to "Shra", "Dhanishta" to "Dhan", "Shatabhisha" to "Shat",
            "Purva Bhadrapada" to "P.Bh", "Uttara Bhadrapada" to "U.Bh", "Revati" to "Reva"
        ),
        PatrikaLanguage.KN to listOf(
            "ಅಶ್ವಿನಿ" to "ಅಶ್ವಿ", "ಭರಣಿ" to "ಭರ", "ಕೃತ್ತಿಕಾ" to "ಕೃತ್ತಿ", "ರೋಹಿಣಿ" to "ರೋಹಿ", "ಮೃಗಶಿರಾ" to "ಮೃಗ",
            "ಆರ್ದ್ರಾ" to "ಆರ್ದ್ರಾ", "ಪುನರ್ವಸು" to "ಪುನ", "ಪುಷ್ಯ" to "ಪುಷ್ಯ", "ಆಶ್ಲೇಷಾ" to "ಆಶ್ಲೇ", "ಮಘಾ" to "ಮಘಾ",
            "ಪೂರ್ವ ಫಲ್ಗುಣಿ" to "ಪೂ.ಫ", "ಉತ್ತರ ಫಲ್ಗುಣಿ" to "ಉ.ಫ", "ಹಸ್ತಾ" to "ಹಸ್ತಾ", "ಚಿತ್ರಾ" to "ಚಿತ್ರಾ", "ಸ್ವಾತಿ" to "ಸ್ವಾತಿ",
            "ವಿಶಾಖಾ" to "ವಿಶಾ", "ಅನುರಾಧಾ" to "ಅನು", "ಜ್ಯೇಷ್ಠಾ" to "ಜ್ಯೇಷ್ಠಾ", "ಮೂಲಾ" to "ಮೂಲಾ", "ಪೂರ್ವಾಷಾಢಾ" to "ಪೂ.ಷಾ",
            "ಉತ್ತರಾಷಾಢಾ" to "ಉ.ಷಾ", "ಶ್ರವಣ" to "ಶ್ರವ", "ಧನಿಷ್ಠಾ" to "ಧನಿ", "ಶತಭಿಷಾ" to "ಶತ",
            "ಪೂರ್ವ ಭಾದ್ರಪದ" to "ಪೂ.ಭಾ", "ಉತ್ತರ ಭಾದ್ರಪದ" to "ಉ.ಭಾ", "ರೇವತಿ" to "ರೇವ"
        ),
        PatrikaLanguage.HI to listOf(
            "अश्विनी" to "अश्वि", "भरणी" to "भर", "कृत्तिका" to "कृत्ति", "रोहिणी" to "रोहि", "मृगशिरा" to "मृग",
            "आर्द्रा" to "आर्द्रा", "पुनर्वसु" to "पुन", "पुष्य" to "पुष्य", "आश्लेषा" to "आश्ले", "मघा" to "मघा",
            "पूर्व फाल्गुनी" to "पू.फा", "उत्तर फाल्गुनी" to "उ.फा", "हस्त" to "हस्त", "चित्रा" to "चित्रा", "स्वाती" to "स्वाती",
            "विशाखा" to "विशा", "अनुराधा" to "अनु", "ज्येष्ठा" to "ज्येष्ठा", "मूल" to "मूल", "पूर्वाषाढ़ा" to "पू.षा",
            "उत्तराषाढ़ा" to "उ.षा", "श्रवण" to "श्रव", "धनिष्ठा" to "धनि", "शतभिषा" to "शत",
            "पूर्व भाद्रपद" to "पू.भा", "उत्तर भाद्रपद" to "उ.भा", "रेवती" to "रेव"
        ),
        PatrikaLanguage.TE to listOf(
            "అశ్విని" to "అశ్వి", "భరణి" to "భర", "కృత్తిక" to "కృత్తి", "రోహిణి" to "రోహి", "మృగశిర" to "మృగ",
            "ఆరుద్ర" to "ఆరు", "పునర్వసు" to "పున", "పుష్యమి" to "పుష్య", "ఆశ్లేష" to "ఆశ్లే", "మఘ" to "మఘ",
            "పూర్వ ఫల్గుని" to "పూ.ఫ", "ఉత్తర ఫల్గుని" to "ఉ.ఫ", "హస్త" to "హస్త", "చిత్త" to "చిత్త", "స్వాతి" to "స్వాతి",
            "విశాఖ" to "విశా", "అనురాధ" to "అను", "జ్యేష్ఠ" to "జ్యేష్ఠ", "మూల" to "మూల", "పూర్వాషాఢ" to "పూ.షా",
            "ఉత్తరాషాఢ" to "ఉ.షా", "శ్రవణం" to "శ్రవ", "ధనిష్ఠ" to "ధని", "శతభిషం" to "శత",
            "పూర్వాభాద్ర" to "పూ.భా", "ఉత్తరాభాద్ర" to "ఉ.భా", "రేవతి" to "రేవ"
        ),
        PatrikaLanguage.TA to listOf(
            "அஸ்வினி" to "அஸ்", "பரணி" to "பர", "கார்த்திகை" to "கார்", "ரோகிணி" to "ரோகி", "மிருகசீரிஷம்" to "மிரு",
            "திருவாதிரை" to "திரு", "புனர்பூசம்" to "புன", "பூசம்" to "பூச", "ஆயில்யம்" to "ஆயி", "மகம்" to "மகம்",
            "பூரம்" to "பூரம்", "உத்திரம்" to "உத்தி", "ஹஸ்தம்" to "ஹஸ்", "சித்திரை" to "சித்", "ஸ்வாதி" to "ஸ்வா",
            "விசாகம்" to "விசா", "அனுஷம்" to "அனு", "கேட்டை" to "கேட்", "மூலம்" to "மூல", "பூராடம்" to "பூரா",
            "உத்திராடம்" to "உ.ஆ", "திருவோணம்" to "திருவோ", "அவிட்டம்" to "அவி", "சதயம்" to "சத",
            "பூரட்டாதி" to "பூரட்", "உத்திரட்டாதி" to "உ.ட்", "ரேவதி" to "ரேவ"
        ),
        PatrikaLanguage.SA to listOf(
            "अश्विनी" to "अश्वि", "भरणी" to "भर", "कृत्तिका" to "कृत्ति", "रोहिणी" to "रोहि", "मृगशिरा" to "मृग",
            "आर्द्रा" to "आर्द्रा", "पुनर्वसुः" to "पुन", "पुष्यः" to "पुष्य", "आश्लेषा" to "आश्ले", "मघा" to "मघा",
            "पूर्वफल्गुनी" to "पू.फ", "उत्तरफल्गुनी" to "उ.फ", "हस्तः" to "हस्त", "चित्रा" to "चित्रा", "स्वाती" to "स्वाती",
            "विशाखा" to "विशा", "अनुराधा" to "अनु", "ज्येष्ठा" to "ज्येष्ठा", "मूलम्" to "मूल", "पूर्वाषाढा" to "पू.षा",
            "उत्तराषाढा" to "उ.षा", "श्रवणः" to "श्रव", "धनिष्ठा" to "धनि", "शतभिषक्" to "शत",
            "पूर्वभाद्रपदा" to "पू.भा", "उत्तरभाद्रपदा" to "उ.भा", "रेवती" to "रेव"
        )
    )

    private val TITHIS = mapOf(
        PatrikaLanguage.EN to listOf("Pratipada", "Dwitiya", "Tritiya", "Chaturthi", "Panchami", "Shashti", "Saptami", "Ashtami", "Navami", "Dashami", "Ekadashi", "Dwadashi", "Trayodashi", "Chaturdashi", "Purnima", "Amavasya"),
        PatrikaLanguage.KN to listOf("ಪ್ರತಿಪದ", "ದ್ವಿತೀಯಾ", "ತೃತೀಯಾ", "ಚತುರ್ಥೀ", "ಪಂಚಮೀ", "ಷಷ್ಠೀ", "ಸಪ್ತಮೀ", "ಅಷ್ಟಮೀ", "ನವಮೀ", "ದಶಮೀ", "ಏಕಾದಶೀ", "ದ್ವಾದಶೀ", "ತ್ರಯೋದಶೀ", "ಚತುರ್ದಶೀ", "ಪೂರ್ಣಿಮಾ", "ಅಮಾವಾಸ್ಯೆ"),
        PatrikaLanguage.HI to listOf("प्रतिपदा", "द्वितीया", "तृतीया", "चतुर्थी", "पञ्चमी", "षष्ठी", "सप्तमी", "अष्टमी", "नवमी", "दशमी", "एकादशी", "द्वादशी", "त्रयोदशी", "चतुर्दशी", "पूर्णिमा", "अमावस्या"),
        PatrikaLanguage.TE to listOf("పాడ్యమి", "విదియ", "తదియ", "చవితి", "పంచమి", "షష్ఠి", "సప్తమి", "అష్టమి", "నవమి", "దశమి", "ఏకాదశి", "ద్వాదశి", "త్రయోదశి", "చతుర్దశి", "పౌర్ణమి", "అమావాస్య"),
        PatrikaLanguage.TA to listOf("பிரதமை", "துவிதியை", "திருதியை", "சதுர்த்தி", "பஞ்சமி", "சஷ்டி", "சப்தமி", "அஷ்டமி", "நவமி", "தசமி", "ஏகாதசி", "துவாதசி", "திரயோதசி", "சதுர்த்தசி", "பௌர்ணமி", "அமாவாசை"),
        PatrikaLanguage.SA to listOf("प्रतिपत्", "द्वितीया", "तृतीया", "चतुर्थी", "पञ्चमी", "षष्ठी", "सप्तमी", "अष्टमी", "नवमी", "दशमी", "एकादशी", "द्वादशी", "त्रयोदशी", "चतुर्दशी", "पूर्णिमा", "अमावास्या")
    )

    private val VARAS = mapOf(
        PatrikaLanguage.EN to listOf("Bhanu", "Soma", "Mangala", "Budha", "Guru", "Shukra", "Shani"),
        PatrikaLanguage.KN to listOf("ಭಾನು", "ಸೋಮ", "ಮಂಗಳ", "ಬುಧ", "ಗುರು", "ಶುಕ್ರ", "ಶನಿ"),
        PatrikaLanguage.HI to listOf("रवि", "सोम", "मंगल", "बुध", "गुरु", "शुक्र", "शनि"),
        PatrikaLanguage.TE to listOf("భాను", "సోమ", "మంగళ", "బుధ", "గురు", "శుక్ర", "శని"),
        PatrikaLanguage.TA to listOf("ஞாயிறு", "திங்கள்", "செவ்வாய்", "புதன்", "வியாழன்", "வெள்ளி", "சனி"),
        PatrikaLanguage.SA to listOf("भानु", "सोम", "भौम", "बुध", "गुरु", "शुक्र", "शनि")
    )

    private val YOGAS = mapOf(
        PatrikaLanguage.EN to listOf("Vishkambha", "Priti", "Ayushman", "Saubhagya", "Shobhana", "Atiganda", "Sukarma", "Dhriti", "Shula", "Ganda", "Vriddhi", "Dhruva", "Vyaghata", "Harshana", "Vajra", "Siddhi", "Vyatipata", "Variyana", "Parigha", "Shiva", "Siddha", "Sadhya", "Shubha", "Shukla", "Brahma", "Indra", "Vaidhriti"),
        PatrikaLanguage.KN to listOf("ವಿಷ್ಕಂಭ", "ಪ್ರೀತಿ", "ಆಯುಷ್ಮಾನ್", "ಸೌಭಾಗ್ಯ", "ಶೋಭನ", "ಅತಿಗಂಡ", "ಸುಕರ್ಮ", "ಧೃತಿ", "ಶೂಲ", "ಗಂಡ", "ವೃದ್ಧಿ", "ಧ್ರುವ", "ವ್ಯಾಘಾತ", "ಹರ್ಷಣ", "ವಜ್ರ", "ಸಿದ್ಧಿ", "ವ್ಯತೀಪಾತ", "ವರೀಯಾನ್", "ಪರಿಘ", "ಶಿವ", "ಸಿದ್ಧ", "ಸಾಧ್ಯ", "ಶುಭ", "ಶುಕ್ಲ", "ಬ್ರಹ್ಮ", "ಇಂದ್ರ", "ವೈಧೃತಿ"),
        PatrikaLanguage.HI to listOf("विष्कम्भ", "प्रीति", "आयुष्मान्", "सौभाग्य", "शोभन", "अतिगण्ड", "सुकर्मा", "धृति", "शूल", "गण्ड", "वृद्धि", "ध्रुव", "व्याघात", "हर्षण", "वज्र", "सिद्धि", "व्यतीपात", "वरीयान्", "परिघ", "शिव", "सिद्ध", "साध्य", "शुभ", "शुक्ल", "ब्रह्म", "इन्द्र", "वैधृति"),
        PatrikaLanguage.TE to listOf("విష్కంభ", "ప్రీతి", "ఆయుష్మాన్", "సౌభాగ్య", "శోభన", "అతిగండ", "సుకర్మ", "ధృతి", "శూల", "గండ", "వృద్ధి", "ధ్రువ", "వ్యాఘాత", "హర్షణ", "వజ్ర", "సిద్ధి", "వ్యతీపాత", "వరీయాన్", "పరిఘ", "శివ", "సిద్ధ", "సాధ్య", "శుభ", "శుక్ల", "బ్రహ్మ", "ఇంద్ర", "వైధృతి"),
        PatrikaLanguage.TA to listOf("விஷ்கம்பம்", "ப்ரீதி", "ஆயுஷ்மான்", "சௌபாக்கியம்", "சோபனம்", "அதிகண்டம்", "சுகர்மா", "திருதி", "சூலம்", "கண்டம்", "விருத்தி", "துருவம்", "வியாகாதம்", "ஹர்ஷணம்", "வஜ்ரம்", "சித்தி", "வியதீபாதம்", "வரியான்", "பரிகம்", "சிவம்", "சித்தம்", "சாத்தியம்", "சுபம்", "சுக்லம்", "பிரம்மம்", "இந்திரம்", "வைதிருதி"),
        PatrikaLanguage.SA to listOf("विष्कम्भः", "प्रीतिः", "आयुष्मान्", "सौभाग्यम्", "शोभनम्", "अतिगण्डः", "सुकर्मा", "धृतिः", "शूलः", "गण्डः", "वृद्धिः", "ध्रुवः", "व्याघातः", "हर्षणः", "वज्रम्", "सिद्धिः", "व्यतीपातः", "वरीयान्", "परिघः", "शिवः", "सिद्धः", "साध्यम्", "शुभम्", "शुक्लः", "ब्रह्म", "इन्द्रः", "वैधृतिः")
    )

    private val KARANAS = mapOf(
        PatrikaLanguage.EN to listOf("Bava", "Balava", "Kaulava", "Taitila", "Garaja", "Vanija", "Vishti (Bhadra)", "Shakuni", "Chatushpada", "Naga", "Kimstughna"),
        PatrikaLanguage.KN to listOf("ಬವ", "ಬಾಲವ", "ಕೌಲವ", "ತೈತಿಲ", "ಗರಜ", "ವಣಿಜ", "ವಿಷ್ಟಿ (ಭದ್ರಾ)", "ಶಕುನಿ", "ಚತುಷ್ಪಾದ", "ನಾಗ", "ಕಿಂಸ್ತುಘ್ನ"),
        PatrikaLanguage.HI to listOf("बव", "बालव", "कौलव", "तैतिल", "गरज", "वणिज", "विष्टि (भद्रा)", "शकुनि", "चतुष्पाद", "नाग", "किंस्तुघ्न"),
        PatrikaLanguage.TE to listOf("బవ", "బాలవ", "కౌలవ", "తైతిల", "గరజ", "వణిజ", "విష్టి (భద్ర)", "శకుని", "చతుష్పాద", "నాగ", "కింస్తుఘ్న"),
        PatrikaLanguage.TA to listOf("பவம்", "பாலவம்", "கௌலவம்", "தைதுலை", "கரசை", "வணிசை", "பத்திரை (விஷ்டி)", "சகுனி", "சதுஷ்பாதம்", "நாகவம்", "கிம்ஸ்துக்னம்"),
        PatrikaLanguage.SA to listOf("बवः", "बालवः", "कौलवः", "तैतिलः", "गरजः", "वणिजः", "विष्टिः (भद्रा)", "शकुनिः", "चतुष्पात्", "नागः", "किंस्तुघ्नः")
    )

    private val MASAS = mapOf(
        PatrikaLanguage.EN to listOf("Chaitra", "Vaishakha", "Jyeshtha", "Ashadha", "Shravana", "Bhadrapada", "Ashwina", "Kartika", "Margashirsha", "Pushya", "Magha", "Phalguna"),
        PatrikaLanguage.KN to listOf("ಚೈತ್ರ", "ವೈಶಾಖ", "ಜ್ಯೇಷ್ಠ", "ಆಷಾಢ", "ಶ್ರಾವಣ", "ಭಾದ್ರಪದ", "ಆಶ್ವಯುಜ", "ಕಾರ್ತಿಕ", "ಮಾರ್ಗಶಿರ", "ಪುಷ್ಯ", "ಮಾಘ", "ಫಾಲ್ಗುಣ"),
        PatrikaLanguage.HI to listOf("चैत्र", "वैशाख", "ज्येष्ठ", "आषाढ़", "श्रावण", "भाद्रपद", "आश्विन", "कार्तिक", "मार्गशीर्ष", "पौष", "माघ", "फाल्गुन"),
        PatrikaLanguage.TE to listOf("చైత్రం", "వైశాఖం", "జ్యేష్ఠం", "ఆషాఢం", "శ్రావణం", "భాద్రపదం", "ఆశ్వయుజం", "కార్తీకం", "మార్గశిరం", "పుష్యం", "మాఘం", "ఫాల్గుణం"),
        PatrikaLanguage.TA to listOf("சித்திரை", "வைகாசி", "ஆனி", "ஆடி", "ஆவணி", "புரட்டாசி", "ஐப்பசி", "கார்த்திகை", "மார்கழி", "தை", "மாசி", "பங்குனி"),
        PatrikaLanguage.SA to listOf("चैत्रः", "वैशाखः", "ज्येष्ठः", "आषाढः", "श्रावणः", "भाद्रपदः", "आश्विनः", "कार्तिकः", "मार्गशीर्षः", "पौषः", "माघः", "फाल्गुनः")
    )

    private val RITUS = mapOf(
        PatrikaLanguage.EN to listOf("Vasanta", "Grishma", "Varsha", "Sharad", "Hemanta", "Shishira"),
        PatrikaLanguage.KN to listOf("ವಸಂತ", "ಗ್ರೀಷ್ಮ", "ವರ್ಷಾ", "ಶರದ್", "ಹೇಮಂತ", "ಶಿಶಿರ"),
        PatrikaLanguage.HI to listOf("वसन्त", "ग्रीष्म", "वर्षा", "शरद्", "हेमन्त", "शिशिर"),
        PatrikaLanguage.TE to listOf("వసంత", "గ్రీష్మ", "వర్ష", "శరత్", "హేమంత", "శిశిర"),
        PatrikaLanguage.TA to listOf("வசந்த", "கிரீஷ்ம", "வர்ஷ", "சரத்", "ஹேமந்த", "சிசிர"),
        PatrikaLanguage.SA to listOf("वसन्तः", "ग्रीष्मः", "वर्षा", "शरद्", "हेमन्तः", "शिशिरः")
    )

    fun rashi(idx0: Int, lang: PatrikaLanguage): String =
        (RASHIS[lang] ?: RASHIS.getValue(PatrikaLanguage.EN))[idx0.coerceIn(0, 11)]

    fun rashiByKn(knName: String, lang: PatrikaLanguage): String {
        val idx = RASHIS.getValue(PatrikaLanguage.KN).indexOfFirst { knName.contains(it) }
        return if (idx >= 0) rashi(idx, lang) else knName
    }

    fun nakshatra(idx0: Int, lang: PatrikaLanguage): Pair<String, String> =
        (NAKSHATRAS[lang] ?: NAKSHATRAS.getValue(PatrikaLanguage.EN))[idx0.coerceIn(0, 26)]

    fun nakshatraByKn(knName: String, lang: PatrikaLanguage): String {
        val idx = NAKSHATRAS.getValue(PatrikaLanguage.KN).indexOfFirst { it.first == knName || knName.contains(it.first) }
        return if (idx >= 0) nakshatra(idx, lang).first else knName
    }

    fun tithiByKn(knName: String, lang: PatrikaLanguage): String {
        val idx = TITHIS.getValue(PatrikaLanguage.KN).indexOfFirst { it == knName || knName.contains(it) }
        return if (idx >= 0) (TITHIS[lang] ?: TITHIS.getValue(PatrikaLanguage.EN))[idx] else knName
    }

    fun vara(dow0Sun: Int, lang: PatrikaLanguage): String =
        (VARAS[lang] ?: VARAS.getValue(PatrikaLanguage.EN))[dow0Sun.coerceIn(0, 6)]

    fun varaByKn(knName: String, lang: PatrikaLanguage): String {
        val idx = VARAS.getValue(PatrikaLanguage.KN).indexOfFirst { it == knName || knName.contains(it) }
        return if (idx >= 0) vara(idx, lang) else knName
    }

    fun yoga(idx0: Int, lang: PatrikaLanguage): String =
        (YOGAS[lang] ?: YOGAS.getValue(PatrikaLanguage.EN))[idx0.coerceIn(0, 26)]

    fun karanaByEn(enName: String, lang: PatrikaLanguage): String {
        val idx = KARANAS.getValue(PatrikaLanguage.EN).indexOfFirst {
            enName.startsWith(it.substringBefore(" "), ignoreCase = true)
        }
        return if (idx >= 0) (KARANAS[lang] ?: KARANAS.getValue(PatrikaLanguage.EN))[idx] else enName
    }

    fun masaByEn(enName: String, lang: PatrikaLanguage): String {
        val normalized = if (enName.contains("Pausha", ignoreCase = true)) "Pushya" else enName
        val idx = MASAS.getValue(PatrikaLanguage.EN).indexOfFirst { normalized.contains(it, ignoreCase = true) }
        return if (idx >= 0) (MASAS[lang] ?: MASAS.getValue(PatrikaLanguage.EN))[idx] else enName
    }

    fun masaByKn(knName: String, lang: PatrikaLanguage): String {
        val idx = MASAS.getValue(PatrikaLanguage.KN).indexOfFirst { knName.contains(it) }
        return if (idx >= 0) (MASAS[lang] ?: MASAS.getValue(PatrikaLanguage.EN))[idx] else knName
    }

    fun rituByEn(enName: String, lang: PatrikaLanguage): String {
        val idx = RITUS.getValue(PatrikaLanguage.EN).indexOfFirst { enName.contains(it, ignoreCase = true) }
        return if (idx >= 0) (RITUS[lang] ?: RITUS.getValue(PatrikaLanguage.EN))[idx] else enName
    }

    fun rituByKn(knName: String, lang: PatrikaLanguage): String {
        val idx = RITUS.getValue(PatrikaLanguage.KN).indexOfFirst { knName.contains(it) }
        return if (idx >= 0) (RITUS[lang] ?: RITUS.getValue(PatrikaLanguage.EN))[idx] else knName
    }

    private val SAMVATSARAS_TE = listOf(
        "ప్రభవ", "విభవ", "శుక్ల", "ప్రమోదూత", "ప్రజోత్పత్తి", "ఆంగీరస", "శ్రీముఖ", "భావ", "యువ", "ధాత",
        "ఈశ్వర", "బహుధాన్య", "ప్రమాది", "విక్రమ", "వృష", "చిత్రభాను", "స్వభాను", "తారణ", "పార్థివ", "వ్యయ",
        "సర్వజిత్", "సర్వధారి", "విరోధి", "వికృతి", "ఖర", "నందన", "విజయ", "జయ", "మన్మథ", "దుర్ముఖి",
        "హేవిళంబి", "విళంబి", "వికారి", "శార్వరి", "ప్లవ", "శుభకృత్", "శోభకృత్", "క్రోధి", "విశ్వావసు", "పరాభవ",
        "ప్లవంగ", "కీలక", "సౌమ్య", "సాధారణ", "విరోధికృత్", "పరిధావి", "ప్రమాదీచ", "ఆనంద", "రాక్షస", "నళ",
        "పింగళ", "కాళయుక్తి", "సిద్ధార్థి", "రౌద్రి", "దుర్మతి", "దుందుభి", "రుధిరోద్గారి", "రక్తాక్షి", "క్రోధన", "అక్షయ"
    )

    private val SAMVATSARAS_TA = listOf(
        "பிரபவ", "விபவ", "சுக்ல", "பிரமோதூத", "பிரஜோத்பத்தி", "ஆங்கீரச", "ஸ்ரீமுக", "பவ", "யுவ", "தாது",
        "ஈஸ்வர", "வெகுதானிய", "பிரமாதி", "விக்ரம", "விஷு", "சித்ரபானு", "சுபானு", "தாரண", "பார்த்திவ", "விய",
        "சர்வஜித்", "சர்வதாரி", "விரோதி", "விக்ருதி", "கர", "நந்தன", "விஜய", "ஜய", "மன்மத", "துர்முகி",
        "ஹேவிளம்பி", "விளம்பி", "விகாரி", "சார்வரி", "பிலவ", "சுபகிருது", "சோபகிருது", "குரோதி", "விசுவாவசு", "பராபவ",
        "பிலவங்க", "கீலக", "சௌமிய", "சாதாரண", "விரோதிகிருது", "பரிதாபி", "பிரமாதீச", "ஆனந்த", "ராட்சச", "நள",
        "பிங்கள", "காளயுக்தி", "சித்தார்த்தி", "ரௌத்ரி", "துர்மதி", "துந்துபி", "ருதிரோத்காரி", "ரக்தாட்சி", "குரோதன", "அட்சய"
    )

    fun samvatsara(data: JanmaPatrikaData, lang: PatrikaLanguage): String {
        val idx = ((data.shakaYear + 11) % 60 + 60) % 60
        return when (lang) {
            PatrikaLanguage.KN -> data.samvatsaraKn
            PatrikaLanguage.EN -> data.samvatsaraEn.ifBlank { data.samvatsaraKn }
            PatrikaLanguage.HI, PatrikaLanguage.SA -> data.samvatsaraSa.ifBlank { data.samvatsaraEn.ifBlank { data.samvatsaraKn } }
            PatrikaLanguage.TE -> SAMVATSARAS_TE[idx]
            PatrikaLanguage.TA -> SAMVATSARAS_TA[idx]
        }
    }

    fun ayana(isUttara: Boolean, shortForm: Boolean, lang: PatrikaLanguage): String = when (lang) {
        PatrikaLanguage.EN -> if (isUttara) "Uttarayana" else "Dakshinayana"
        PatrikaLanguage.KN -> if (shortForm) (if (isUttara) "ಉತ್ತರಾ" else "ದಕ್ಷಿಣಾ") else (if (isUttara) "ಉತ್ತರಾಯಣ" else "ದಕ್ಷಿಣಾಯನ")
        PatrikaLanguage.HI -> if (shortForm) (if (isUttara) "उत्तरायणे" else "दक्षिणायने") else (if (isUttara) "उत्तरायण" else "दक्षिणायन")
        PatrikaLanguage.TE -> if (shortForm) (if (isUttara) "ఉత్తరాయణే" else "దక్షిణాయనే") else (if (isUttara) "ఉత్తరాయణం" else "దక్షిణాయనం")
        PatrikaLanguage.TA -> if (isUttara) "உத்தராயணம்" else "தட்சிணாயனம்"
        PatrikaLanguage.SA -> if (shortForm) (if (isUttara) "उत्तरायणे" else "दक्षिणायने") else (if (isUttara) "उत्तरायणम्" else "दक्षिणायनम्")
    }

    fun paksha(isShukla: Boolean, lang: PatrikaLanguage): String = when (lang) {
        PatrikaLanguage.EN -> if (isShukla) "Shukla" else "Krishna"
        PatrikaLanguage.KN -> if (isShukla) "ಶುಕ್ಲ" else "ಕೃಷ್ಣ"
        PatrikaLanguage.HI, PatrikaLanguage.SA -> if (isShukla) "शुक्ल" else "कृष्ण"
        PatrikaLanguage.TE -> if (isShukla) "శుక్ల" else "కృష్ణ"
        PatrikaLanguage.TA -> if (isShukla) "சுக்ல" else "கிருஷ்ண"
    }

    fun lagnaSymbol(lang: PatrikaLanguage): String = when (lang) {
        PatrikaLanguage.EN -> "La"
        PatrikaLanguage.KN -> "ಲ"
        PatrikaLanguage.HI, PatrikaLanguage.SA -> "ल"
        PatrikaLanguage.TE -> "ల"
        PatrikaLanguage.TA -> "ல"
    }

    fun planet(p: Planet, lang: PatrikaLanguage): PlanetLabel = when (lang) {
        PatrikaLanguage.EN -> when (p) {
            Planet.SUN -> PlanetLabel("Sun", "Su", "Surya")
            Planet.MOON -> PlanetLabel("Moon", "Mo", "Chandra")
            Planet.MARS -> PlanetLabel("Mars", "Ma", "Kuja")
            Planet.MERCURY -> PlanetLabel("Merc", "Me", "Budha")
            Planet.JUPITER -> PlanetLabel("Jup", "Ju", "Guru")
            Planet.VENUS -> PlanetLabel("Ven", "Ve", "Shukra")
            Planet.SATURN -> PlanetLabel("Sat", "Sa", "Shani")
            Planet.RAHU -> PlanetLabel("Rahu", "Ra", "Rahu")
            Planet.KETU -> PlanetLabel("Ketu", "Ke", "Ketu")
        }
        PatrikaLanguage.KN -> when (p) {
            Planet.SUN -> PlanetLabel("ರವಿ", "ರ", "ಸೂರ್ಯ")
            Planet.MOON -> PlanetLabel("ಚಂದ್ರ", "ಚಂ", "ಚಂದ್ರ")
            Planet.MARS -> PlanetLabel("ಕುಜ", "ಕು", "ಕುಜ")
            Planet.MERCURY -> PlanetLabel("ಬುಧ", "ಬು", "ಬುಧ")
            Planet.JUPITER -> PlanetLabel("ಗುರು", "ಗು", "ಗುರು")
            Planet.VENUS -> PlanetLabel("ಶುಕ್ರ", "ಶು", "ಶುಕ್ರ")
            Planet.SATURN -> PlanetLabel("ಶನಿ", "ಶ", "ಶನಿ")
            Planet.RAHU -> PlanetLabel("ರಾಹು", "ರಾ", "ರಾಹು")
            Planet.KETU -> PlanetLabel("ಕೇತು", "ಕೇ", "ಕೇತು")
        }
        PatrikaLanguage.HI -> when (p) {
            Planet.SUN -> PlanetLabel("सूर्य", "सू", "सूर्य")
            Planet.MOON -> PlanetLabel("चन्द्र", "चं", "चन्द्र")
            Planet.MARS -> PlanetLabel("मंगल", "मं", "मंगल")
            Planet.MERCURY -> PlanetLabel("बुध", "बु", "बुध")
            Planet.JUPITER -> PlanetLabel("गुरु", "गु", "गुरु")
            Planet.VENUS -> PlanetLabel("शुक्र", "शु", "शुक्र")
            Planet.SATURN -> PlanetLabel("शनि", "श", "शनि")
            Planet.RAHU -> PlanetLabel("राहु", "रा", "राहु")
            Planet.KETU -> PlanetLabel("केतु", "के", "केतु")
        }
        PatrikaLanguage.TE -> when (p) {
            Planet.SUN -> PlanetLabel("రవి", "ర", "సూర్యుడు")
            Planet.MOON -> PlanetLabel("చంద్ర", "చం", "చంద్రుడు")
            Planet.MARS -> PlanetLabel("కుజ", "కు", "కుజుడు")
            Planet.MERCURY -> PlanetLabel("బుధ", "బు", "బుధుడు")
            Planet.JUPITER -> PlanetLabel("గురు", "గు", "గురువు")
            Planet.VENUS -> PlanetLabel("శుక్ర", "శు", "శుక్రుడు")
            Planet.SATURN -> PlanetLabel("శని", "శ", "శని")
            Planet.RAHU -> PlanetLabel("రాహు", "రా", "రాహువు")
            Planet.KETU -> PlanetLabel("కేతు", "కే", "కేతువు")
        }
        PatrikaLanguage.TA -> when (p) {
            Planet.SUN -> PlanetLabel("சூரி", "சூ", "சூரியன்")
            Planet.MOON -> PlanetLabel("சந்", "சந்", "சந்திரன்")
            Planet.MARS -> PlanetLabel("செவ்", "செ", "செவ்வாய்")
            Planet.MERCURY -> PlanetLabel("புத", "பு", "புதன்")
            Planet.JUPITER -> PlanetLabel("குரு", "கு", "குரு")
            Planet.VENUS -> PlanetLabel("சுக்", "சு", "சுக்கிரன்")
            Planet.SATURN -> PlanetLabel("சனி", "ச", "சனி")
            Planet.RAHU -> PlanetLabel("ராகு", "ரா", "ராகு")
            Planet.KETU -> PlanetLabel("கேது", "கே", "கேது")
        }
        PatrikaLanguage.SA -> when (p) {
            Planet.SUN -> PlanetLabel("रविः", "र", "सूर्यः")
            Planet.MOON -> PlanetLabel("चन्द्रः", "चं", "चन्द्रः")
            Planet.MARS -> PlanetLabel("भौमः", "मं", "कुजः")
            Planet.MERCURY -> PlanetLabel("बुधः", "बु", "बुधः")
            Planet.JUPITER -> PlanetLabel("गुरुः", "गु", "गुरुः")
            Planet.VENUS -> PlanetLabel("शुक्रः", "शु", "शुक्रः")
            Planet.SATURN -> PlanetLabel("शनिः", "श", "शनिः")
            Planet.RAHU -> PlanetLabel("राहुः", "रा", "राहुः")
            Planet.KETU -> PlanetLabel("केतुः", "के", "केतुः")
        }
    }

    fun planetByKn(knName: String, lang: PatrikaLanguage): String {
        val p = Planet.entries.firstOrNull {
            val kn = planet(it, PatrikaLanguage.KN)
            knName == kn.full || knName == kn.header || knName == kn.symbol
        } ?: return knName
        return planet(p, lang).full
    }

    fun chartSymbolFor(knSym: String, lang: PatrikaLanguage): String {
        if (knSym == "ಲ") return lagnaSymbol(lang)
        val p = Planet.entries.firstOrNull { planet(it, PatrikaLanguage.KN).symbol == knSym } ?: return knSym
        return planet(p, lang).symbol
    }

    fun profileTitle(profile: MuhurthaProfile, lang: PatrikaLanguage): String = when (lang) {
        PatrikaLanguage.EN -> profile.englishTitle
        PatrikaLanguage.KN -> profile.kannadaTitle
        PatrikaLanguage.SA -> profile.sanskritTitle
        PatrikaLanguage.HI -> when (profile.id) {
            MuhurthaProfileId.VIVAHA -> "विवाह मुहूर्त"
            MuhurthaProfileId.NAMAKARANA -> "नामकरण"
            MuhurthaProfileId.GRUHA_PRAVESHA -> "गृह प्रवेश"
            MuhurthaProfileId.ANNA_PRASHANA -> "अन्नप्राशन"
            MuhurthaProfileId.UPANAYANA -> "उपनयन"
            MuhurthaProfileId.GRUHARAMBHA -> "गृहारम्भ / भूमि पूजन"
            MuhurthaProfileId.SHOP_OPENING -> "व्यापार / दुकान आरम्भ"
            MuhurthaProfileId.NEW_JOB -> "नयी नौकरी / उद्योगारम्भ"
            MuhurthaProfileId.SEEMANTA -> "सीमन्त (सीमन्तोन्नयन)"
            MuhurthaProfileId.BUSINESS_OPENING -> "व्यापार / संस्था प्रारंभ"
        }
        PatrikaLanguage.TE -> when (profile.id) {
            MuhurthaProfileId.VIVAHA -> "వివాహ ముహూర్తం"
            MuhurthaProfileId.NAMAKARANA -> "నామకరణం"
            MuhurthaProfileId.GRUHA_PRAVESHA -> "గృహ ప్రవేశం"
            MuhurthaProfileId.ANNA_PRASHANA -> "అన్నప్రాశన"
            MuhurthaProfileId.UPANAYANA -> "ఉపనయనం"
            MuhurthaProfileId.GRUHARAMBHA -> "గృహారంభం / భూమి పూజ"
            MuhurthaProfileId.SHOP_OPENING -> "వ్యాపార / షాపు ప్రారంభం"
            MuhurthaProfileId.NEW_JOB -> "కొత్త ఉద్యోగం చేరిక"
            MuhurthaProfileId.SEEMANTA -> "సీమంతం (సీమంతోన్నయనం)"
            MuhurthaProfileId.BUSINESS_OPENING -> "వ్యాపార / సంస్థ ప్రారంభం"
        }
        PatrikaLanguage.TA -> when (profile.id) {
            MuhurthaProfileId.VIVAHA -> "திருமண முகூர்த்தம்"
            MuhurthaProfileId.NAMAKARANA -> "பெயர் சூட்டுதல்"
            MuhurthaProfileId.GRUHA_PRAVESHA -> "கிரகப்பிரவேசம்"
            MuhurthaProfileId.ANNA_PRASHANA -> "அன்னப்பிராசனம்"
            MuhurthaProfileId.UPANAYANA -> "உபநயனம்"
            MuhurthaProfileId.GRUHARAMBHA -> "பூமி பூஜை"
            MuhurthaProfileId.SHOP_OPENING -> "தொழில் / கடை தொடக்கம்"
            MuhurthaProfileId.NEW_JOB -> "புதிய வேலை சேர்க்கை"
            MuhurthaProfileId.SEEMANTA -> "சீமந்தம் (வளைகாப்பு)"
            MuhurthaProfileId.BUSINESS_OPENING -> "வணிக / நிறுவன தொடக்கம்"
        }
    }

    fun panchakaName(type: PanchakaType, lang: PatrikaLanguage): String = when (lang) {
        PatrikaLanguage.EN -> type.englishName
        PatrikaLanguage.KN -> type.kannadaName
        PatrikaLanguage.SA -> type.sanskritName
        PatrikaLanguage.HI -> when (type) {
            PanchakaType.SHUBHA -> "शुभ"
            PanchakaType.MRITYU -> "मृत्यु पञ्चक"
            PanchakaType.AGNI -> "अग्नि पञ्चक"
            PanchakaType.RAJA -> "राज पञ्चक"
            PanchakaType.CHORA -> "चोर पञ्चक"
            PanchakaType.ROGA -> "रोग पञ्चक"
        }
        PatrikaLanguage.TE -> when (type) {
            PanchakaType.SHUBHA -> "శుభం"
            PanchakaType.MRITYU -> "మృత్యు పంచకం"
            PanchakaType.AGNI -> "అగ్ని పంచకం"
            PanchakaType.RAJA -> "రాజ పంచకం"
            PanchakaType.CHORA -> "చోర పంచకం"
            PanchakaType.ROGA -> "రోగ పంచకం"
        }
        PatrikaLanguage.TA -> when (type) {
            PanchakaType.SHUBHA -> "சுபம்"
            PanchakaType.MRITYU -> "மிருத்யு பஞ்சகம்"
            PanchakaType.AGNI -> "அக்னி பஞ்சகம்"
            PanchakaType.RAJA -> "ராஜ பஞ்சகம்"
            PanchakaType.CHORA -> "சோர பஞ்சகம்"
            PanchakaType.ROGA -> "ரோக பஞ்சகம்"
        }
    }

    fun translateShield(raw: String, lang: PatrikaLanguage): String = when {
        raw.contains("Guru in Kendra/Kona", ignoreCase = true) || raw.contains("Laksha Dosha Hara", ignoreCase = true) -> when (lang) {
            PatrikaLanguage.EN -> "Protected: Guru in Kendra/Kona (Laksha Dosha Hara)"
            PatrikaLanguage.KN -> "ರಕ್ಷಿತ: ಕೇಂದ್ರ/ಕೋಣದಲ್ಲಿ ಗುರು (ಲಕ್ಷ ದೋಷ ಹರ)"
            PatrikaLanguage.HI -> "सुरक्षित: केन्द्र/त्रिकोण में गुरु (लक्ष दोष हर)"
            PatrikaLanguage.TE -> "రక్షణ: కేంద్ర/కోణంలో గురువు (లక్ష దోష హర)"
            PatrikaLanguage.TA -> "பாதுகாப்பு: கேந்திரம்/கோணத்தில் குரு (லட்ச தோஷ ஹர)"
            PatrikaLanguage.SA -> "रक्षितम्: केन्द्रकोणे गुरुः (लक्षदोषहरः)"
        }
        raw.contains("Surya in 11", ignoreCase = true) -> when (lang) {
            PatrikaLanguage.EN -> "Protected: Surya in 11th"
            PatrikaLanguage.KN -> "ರಕ್ಷಿತ: 11ನೇ ಮನೆಯಲ್ಲಿ ಸೂರ್ಯ"
            PatrikaLanguage.HI -> "सुरक्षित: एकादश भाव में सूर्य"
            PatrikaLanguage.TE -> "రక్షణ: 11వ భావంలో సూర్యుడు"
            PatrikaLanguage.TA -> "பாதுகாப்பு: 11-ஆம் இடத்தில் சூரியன்"
            PatrikaLanguage.SA -> "रक्षितम्: एकादशे सूर्यः"
        }
        else -> raw
    }

    fun patrikaLabels(lang: PatrikaLanguage): PatrikaLabels = when (lang) {
        PatrikaLanguage.HI -> PatrikaLabels(
            "॥ श्रीः ॥", "जन्म पत्रिका",
            "जननी जन्म सौख्यानां वर्धनी कुलसम्पदाम् । पदवी पूर्व पुण्यानां लिख्यते जन्म पत्रिका ॥",
            "जन्म नाम :", "जन्म नक्षत्र :", "जन्म स्थान :", "जन्म दिनांक :",
            "तत्काल ग्रह सम्पत्", "नक्षत्र", "पाद", "ग्रह",
            "राशि कुण्डली", "नवांश कुण्डली", "॥ श्रीरस्तु ॥",
            "अरुणोदय दर्पण · वैदिक मिलान एवं मुहूर्त सूट"
        )
        PatrikaLanguage.TE -> PatrikaLabels(
            "॥ శ్రీః ॥", "జన్మ పత్రిక",
            "జననీ జన్మ సౌఖ్యానాం వర్ధనీ కులసంపదామ్ । పదవీ పూర్వ పుణ్యానాం లిఖ్యతే జన్మ పత్రికా ॥",
            "జన్మ నామం :", "జన్మ నక్షత్రం :", "జన్మ స్థలం :", "జన్మ తేదీ :",
            "తత్కాల గ్రహ సంపత్తిః", "నక్షత్రం", "పాదం", "గ్రహం",
            "రాశి కుండలి", "నవాంశ కుండలి", "॥ శ్రీరస్తు ॥",
            "అరుణోదయ దర్పణం · వైదిక మ్యాచ్‌మేకింగ్ & ముహూర్త సూట్"
        )
        PatrikaLanguage.TA -> PatrikaLabels(
            "॥ ஸ்ரீ: ॥", "ஜன்ம பத்திரிகை",
            "ஜனனீ ஜன்ம சௌக்யானாம் வர்தனீ குலஸம்பதாம் । பதவீ பூர்வ புண்யானாம் லிக்யதே ஜன்ம பத்ரிகா ॥",
            "பெயர் :", "ஜன்ம நட்சத்திரம் :", "பிறந்த இடம் :", "பிறந்த தேதி :",
            "தற்கால கிரக நிலை", "நட்சத்திரம்", "பாதம்", "கிரகம்",
            "ராசி சக்கரம்", "நவாம்ச சக்கரம்", "॥ ஸ்ரீரஸ்து ॥",
            "அருணோதய தர்ப்பணம் · வைதிக பொருத்தம் & முகூர்த்த தொகுப்பு"
        )
        PatrikaLanguage.SA -> PatrikaLabels(
            "॥ श्रीः ॥", "जन्म पत्रिका",
            "जननी जन्म सौख्यानां वर्धनी कुलसम्पदाम् । पदवी पूर्व पुण्यानां लिख्यते जन्म पत्रिका ॥",
            "जन्म नाम :", "जन्म नक्षत्रम् :", "जन्म स्थानम् :", "जन्म तिथिः :",
            "तत्काल ग्रह सम्पत्तिः", "नक्षत्रम्", "पादः", "ग्रहः",
            "राशि कुण्डली", "अंश कुण्डली", "॥ श्रीरस्तु ॥",
            "अरुणोदय दर्पण · वैदिक मुहूर्त यन्त्रम्"
        )
        PatrikaLanguage.EN -> PatrikaLabels(
            "|| Shree ||", "Janma Patrika",
            "Janani Janma Saukhyanam Vardhani Kulasampadam | Padavi Purva Punyanam Likhyate Janma Patrika ||",
            "Name :", "Nakshatra :", "Birth Place :", "Date & Time :",
            "Planetary Positions (Tatkaala Graha Sampatti)", "Nakshatra", "Pada", "Planet",
            "Rashi Chart", "Navamsha Chart", "|| Shreerastu ||",
            "Arunodaya Darpana · Vedic Matchmaking & Muhurtha Suite"
        )
        PatrikaLanguage.KN -> PatrikaLabels(
            "॥ ಶ್ರೀಃ ॥", "ಜನ್ಮ ಪತ್ರಿಕಾ",
            "ಜನನೀ ಜನ್ಮ ಸೌಖ್ಯಾನಾಂ ವರ್ಧನೀ ಕುಲಸಂಪದಾಂ । ಪದವೀ ಪೂರ್ವ ಪುಣ್ಯಾನಾಂ ಲಿಖ್ಯತೇ ಜನ್ಮ ಪತ್ರಿಕಾ ॥",
            "ಜನ್ಮ ನಾಮ :", "ಜನ್ಮ ನಕ್ಷತ್ರ :", "ಜನ್ಮ ಸ್ಥಳ :", "ಜನನ ತಾ. :",
            "ತತ್ಕಾಲ ಗ್ರಹ ಸಂಪತ್ತಿಃ", "ನಕ್ಷತ್ರ", "ಪಾದ", "ಗ್ರಹ",
            "ರಾಶಿ ಕುಂಡಲಿ", "ಅಂಶ ಕುಂಡಲಿ", "॥ ಶ್ರೀರಸ್ತು ॥",
            "Arunodaya Darpana · Vedic Matchmaking & Muhurtha Suite"
        )
    }

    fun dashaFormatted(ymd: DashaYmd, lang: PatrikaLanguage): String = when (lang) {
        PatrikaLanguage.KN -> "${ymd.years} ವ. ${ymd.months} ಮಾ. ${ymd.days} ದಿ."
        PatrikaLanguage.HI, PatrikaLanguage.SA -> "${ymd.years} व. ${ymd.months} मा. ${ymd.days} दि."
        PatrikaLanguage.TE -> "${ymd.years} సం. ${ymd.months} మా. ${ymd.days} రో."
        PatrikaLanguage.TA -> "${ymd.years} வ. ${ymd.months} மா. ${ymd.days} நா."
        PatrikaLanguage.EN -> "${ymd.years}y ${ymd.months}m ${ymd.days}d"
    }

    fun childDisplay(name: String, gender: ChildGender, lang: PatrikaLanguage): String {
        val clean = name.trim()
        val (prefix, fallback) = when (lang) {
            PatrikaLanguage.KN -> gender.kannadaPrefix to gender.fallbackLabel
            PatrikaLanguage.HI -> when (gender) {
                ChildGender.MALE -> "कुमार" to "पुत्ररत्न"
                ChildGender.FEMALE -> "कुमारी" to "पुत्रीरत्न"
                ChildGender.UNSPECIFIED -> "" to "शिशु"
            }
            PatrikaLanguage.TE -> when (gender) {
                ChildGender.MALE -> "కుమార" to "పుత్రరత్నం"
                ChildGender.FEMALE -> "కుమారి" to "పుత్రికారత్నం"
                ChildGender.UNSPECIFIED -> "" to "శిశువు"
            }
            PatrikaLanguage.TA -> when (gender) {
                ChildGender.MALE -> "குமாரன்" to "புத்திரன்"
                ChildGender.FEMALE -> "குமாரி" to "புத்திரி"
                ChildGender.UNSPECIFIED -> "" to "குழந்தை"
            }
            PatrikaLanguage.SA -> when (gender) {
                ChildGender.MALE -> "कुमारः" to "पुत्ररत्नम्"
                ChildGender.FEMALE -> "कुमारी" to "पुत्रीरत्नम्"
                ChildGender.UNSPECIFIED -> "" to "शिशुः"
            }
            PatrikaLanguage.EN -> when (gender) {
                ChildGender.MALE -> "Master" to "Boy"
                ChildGender.FEMALE -> "Miss" to "Girl"
                ChildGender.UNSPECIFIED -> "" to "Child"
            }
        }
        return if (clean.isNotEmpty() && prefix.isNotEmpty()) "$prefix $clean" else clean.ifEmpty { fallback }
    }

    /**
     * Produces the exact traditional [Value] [Label] Shadvarga sequence starting from Hora onwards
     * after Lagna in the requested language.
     */
    fun shadvargaPhrase(data: JanmaPatrikaData, lang: PatrikaLanguage): String {
        val lagna = rashiByKn(data.lagnaKn, lang)
        val hora = planetByKn(data.horaKn, lang)
        val drekkana = rashiByKn(data.drekkanaKn, lang)
        val navamsha = rashiByKn(data.navamshaKn, lang)
        val dwadashamsha = rashiByKn(data.dwadashamshaKn, lang)
        val trimshamsha = planetByKn(data.trimshamshaKn, lang)
        return when (lang) {
            PatrikaLanguage.KN -> "ಲಗ್ನೇ $lagna $hora ಹೋರಾಯಾಂ $drekkana ದ್ರೇಕ್ಕಾಣೇ $navamsha ನವಾಂಶೇ $dwadashamsha ದ್ವಾದಶಾಂಶೇ $trimshamsha ತ್ರಿಂಶಾಂಶೇ"
            PatrikaLanguage.HI, PatrikaLanguage.SA -> "लग्ने $lagna $hora होरायां $drekkana द्रेक्काणे $navamsha नवांशे $dwadashamsha द्वादशांशे $trimshamsha त्रिंशांशे"
            PatrikaLanguage.TE -> "లగ్నే $lagna $hora హోరాయాం $drekkana ద్రేక్కాణే $navamsha నవాంశే $dwadashamsha ద్వాదశాంశే $trimshamsha త్రింశాంశే"
            PatrikaLanguage.TA -> "லக்னம் $lagna $hora ஹோரையில் $drekkana த்ரேக்காணத்தில் $navamsha நவாம்சத்தில் $dwadashamsha த்வாதசாம்சத்தில் $trimshamsha த்ரிம்சாம்சத்தில்"
            PatrikaLanguage.EN -> "Lagna $lagna $hora Hora $drekkana Drekkana $navamsha Navamsha $dwadashamsha Dwadashamsha $trimshamsha Trimshamsha"
        }
    }
}
