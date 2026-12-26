package com.example.astrology

/**
 * Modular Shastric rule profiles for Arunodaya Studio — Complete Muhurtha Engine.
 */
enum class MasaSystem(val displayName: String, val shortLabel: String) {
    AMANTA("Amanta (South Indian)", "Amanta"),
    PURNIMANTA("Purnimanta (North Indian)", "Purnimanta")
}

enum class ParticipantMode {
    GROOM_BRIDE,
    CHILD,
    YAJAMANA,
    VATU,
    MOTHER,
    BUSINESS
}

enum class PanchakaType(
    val remainderLabel: String,
    val englishName: String,
    val kannadaName: String,
    val sanskritName: String,
    val isShubha: Boolean
) {
    SHUBHA("0/3/5/7", "Shubha (Auspicious)", "ಶುಭ", "शुभम्", true),
    MRITYU("1", "Mrityu Panchaka", "ಮೃತ್ಯು ಪಂಚಕ", "मृत्यु पञ्चकम्", false),
    AGNI("2", "Agni Panchaka", "ಅಗ್ನಿ ಪಂಚಕ", "अग्नि पञ्चकम्", false),
    RAJA("4", "Raja Panchaka", "ರಾಜ ಪಂಚಕ", "राज पञ्चकम्", false),
    CHORA("6", "Chora Panchaka", "ಚೋರ ಪಂಚಕ", "चोर पञ्चकम्", false),
    ROGA("8", "Roga Panchaka", "ರೋಗ ಪಂಚಕ", "रोग पञ्चकम्", false);

    companion object {
        fun fromRemainder(rem: Int): PanchakaType = when (((rem % 9) + 9) % 9) {
            1 -> MRITYU
            2 -> AGNI
            4 -> RAJA
            6 -> CHORA
            8 -> ROGA
            else -> SHUBHA
        }
    }
}

enum class MuhurthaProfileId {
    VIVAHA,
    NAMAKARANA,
    GRUHA_PRAVESHA,
    ANNA_PRASHANA,
    UPANAYANA,
    GRUHARAMBHA,
    SHOP_OPENING,
    BUSINESS_OPENING,
    NEW_JOB,
    SEEMANTA
}

data class MuhurthaProfile(
    val id: MuhurthaProfileId,
    val englishTitle: String,
    val kannadaTitle: String,
    val sanskritTitle: String,
    val shortSummary: String,
    val participantMode: ParticipantMode,
    val participantLabelEn: String,
    val targetKpCusps: List<Int>,
    val requiredKpHouses: Set<Int>,
    val pureMaleficFreeHouses: Set<Int>,
    val completelyEmptyHouses: Set<Int> = emptySet(),
    val allowedVaras: Set<Int>, // 0=Sun..6=Sat
    val optionalSunday: Boolean = false,
    val allowedTithiShukla: Set<Int>,
    val allowedTithiKrishna: Set<Int>,
    val allowedNakshatras: Set<Nakshatra>,
    val avoidRikta: Boolean = true,
    val avoidAmavasya: Boolean = true,
    val avoidVishtiBhadra: Boolean = false,
    val requireShuklaPaksha: Boolean = false,
    val preferUttarayana: Boolean = false,
    val excludeGuruCombustion: Boolean = false,
    val excludeShukraCombustion: Boolean = false,
    val blockedContextualPanchakas: Set<PanchakaType> = emptySet(),
    val ruleKey: String = "",
    val preNoonOnly: Boolean = false,
    val enforceFavorableTaraAndNoAshtama: Boolean = false
)

object MuhurthaProfiles {
    private val CHARA_NAK = setOf(
        Nakshatra.PUNARVASU, Nakshatra.SWATI, Nakshatra.SHRAVANA, Nakshatra.DHANISHTA, Nakshatra.SHATABHISHA
    )
    private val STHIRA_NAK = setOf(
        Nakshatra.ROHINI, Nakshatra.UTTARA_PHALGUNI, Nakshatra.UTTARA_ASHADHA, Nakshatra.UTTARA_BHADRAPADA
    )
    private val MRIDU_NAK = setOf(
        Nakshatra.MRIGASHIRA, Nakshatra.CHITRA, Nakshatra.ANURADHA, Nakshatra.REVATI
    )
    private val KSHIPRA_NAK = setOf(
        Nakshatra.ASHWINI, Nakshatra.PUSHYA, Nakshatra.HASTA
    )

    // Strictly excludes Tier 1 tithis: 1, 4, 6, 8, 12, 14, 15 (and Rikta 9)
    private val SHUDDHA_TITHIS_ALL = setOf(2, 3, 5, 7, 10, 13)
    private val SHUDDHA_TITHIS_STRICT = setOf(2, 3, 5, 7, 10)
    private val SHUDDHA_TITHIS_GRUHARAMBHA = setOf(3, 5, 7, 10, 13)
    private val SHUDDHA_TITHIS_BUSINESS = setOf(2, 3, 5, 7, 10, 11, 13)

    val VIVAHA = MuhurthaProfile(
        id = MuhurthaProfileId.VIVAHA,
        englishTitle = "Vivaha (Marriage)",
        kannadaTitle = "ವಿವಾಹ ಮುಹೂರ್ತ",
        sanskritTitle = "विवाह मुहूर्तः",
        shortSummary = "KP 7th CSL (2,7,11) · Pure H7, H8 · Avoid Guru/Shukra combustion",
        participantMode = ParticipantMode.GROOM_BRIDE,
        participantLabelEn = "Groom & Bride",
        targetKpCusps = listOf(7),
        requiredKpHouses = setOf(2, 7, 11),
        pureMaleficFreeHouses = setOf(7, 8),
        allowedVaras = setOf(1, 3, 4, 5),
        optionalSunday = true,
        allowedTithiShukla = SHUDDHA_TITHIS_STRICT,
        allowedTithiKrishna = SHUDDHA_TITHIS_STRICT,
        allowedNakshatras = setOf(
            Nakshatra.ROHINI, Nakshatra.MRIGASHIRA, Nakshatra.MAGHA,
            Nakshatra.UTTARA_PHALGUNI, Nakshatra.HASTA, Nakshatra.SWATI,
            Nakshatra.ANURADHA, Nakshatra.MULA, Nakshatra.UTTARA_ASHADHA,
            Nakshatra.UTTARA_BHADRAPADA, Nakshatra.REVATI
        ),
        excludeGuruCombustion = true,
        excludeShukraCombustion = true,
        blockedContextualPanchakas = setOf(PanchakaType.MRITYU, PanchakaType.ROGA),
        ruleKey = "vivaha"
    )

    val NAMAKARANA = MuhurthaProfile(
        id = MuhurthaProfileId.NAMAKARANA,
        englishTitle = "Namakarana (Naming)",
        kannadaTitle = "ನಾಮಕರಣ",
        sanskritTitle = "नामकरणम्",
        shortSummary = "KP 1st/5th CSL (1,5,11) · Pure H8 · Chara/Sthira/Mridu/Kshipra",
        participantMode = ParticipantMode.CHILD,
        participantLabelEn = "Child",
        targetKpCusps = listOf(1, 5),
        requiredKpHouses = setOf(1, 5, 11),
        pureMaleficFreeHouses = setOf(8),
        allowedVaras = setOf(1, 3, 4, 5),
        optionalSunday = true,
        allowedTithiShukla = SHUDDHA_TITHIS_ALL,
        allowedTithiKrishna = SHUDDHA_TITHIS_ALL,
        allowedNakshatras = setOf(
            Nakshatra.ASHWINI, Nakshatra.ROHINI, Nakshatra.MRIGASHIRA, Nakshatra.PUNARVASU,
            Nakshatra.PUSHYA, Nakshatra.UTTARA_PHALGUNI, Nakshatra.HASTA, Nakshatra.CHITRA,
            Nakshatra.SWATI, Nakshatra.ANURADHA, Nakshatra.UTTARA_ASHADHA, Nakshatra.SHRAVANA,
            Nakshatra.DHANISHTA, Nakshatra.SHATABHISHA, Nakshatra.UTTARA_BHADRAPADA, Nakshatra.REVATI
        ),
        avoidRikta = true,
        avoidAmavasya = true,
        blockedContextualPanchakas = setOf(PanchakaType.MRITYU, PanchakaType.ROGA),
        ruleKey = "namakarana"
    )

    val GRUHA_PRAVESHA = MuhurthaProfile(
        id = MuhurthaProfileId.GRUHA_PRAVESHA,
        englishTitle = "Gruha Pravesha",
        kannadaTitle = "ಗೃಹ ಪ್ರವೇಶ",
        sanskritTitle = "गृह प्रवेशः",
        shortSummary = "KP 4th CSL (4,11) · Pure H4, H8 · Sthira & Mridu · Block Agni Panchaka",
        participantMode = ParticipantMode.YAJAMANA,
        participantLabelEn = "Yajamana (Karta)",
        targetKpCusps = listOf(4),
        requiredKpHouses = setOf(4, 11),
        pureMaleficFreeHouses = setOf(4, 8),
        allowedVaras = setOf(1, 3, 4, 5),
        optionalSunday = true,
        allowedTithiShukla = SHUDDHA_TITHIS_ALL,
        allowedTithiKrishna = SHUDDHA_TITHIS_ALL,
        allowedNakshatras = STHIRA_NAK + MRIDU_NAK,
        avoidRikta = true,
        avoidAmavasya = true,
        excludeGuruCombustion = true,
        excludeShukraCombustion = true,
        blockedContextualPanchakas = setOf(PanchakaType.AGNI),
        ruleKey = "gruhapravesha"
    )

    val ANNA_PRASHANA = MuhurthaProfile(
        id = MuhurthaProfileId.ANNA_PRASHANA,
        englishTitle = "Anna Prashana",
        kannadaTitle = "ಅನ್ನ ಪ್ರಾಶನ",
        sanskritTitle = "अन्नप्राशनम्",
        shortSummary = "KP 1st/2nd CSL (1,2,11) · Pure H8 · H10 completely planet-free",
        participantMode = ParticipantMode.CHILD,
        participantLabelEn = "Child",
        targetKpCusps = listOf(1, 2),
        requiredKpHouses = setOf(1, 2, 11),
        pureMaleficFreeHouses = setOf(8, 10),
        completelyEmptyHouses = setOf(10),
        allowedVaras = setOf(1, 3, 4, 5),
        optionalSunday = true,
        allowedTithiShukla = SHUDDHA_TITHIS_ALL,
        allowedTithiKrishna = SHUDDHA_TITHIS_ALL,
        allowedNakshatras = setOf(
            Nakshatra.ASHWINI, Nakshatra.ROHINI, Nakshatra.MRIGASHIRA, Nakshatra.PUNARVASU,
            Nakshatra.PUSHYA, Nakshatra.HASTA, Nakshatra.CHITRA, Nakshatra.SWATI,
            Nakshatra.ANURADHA, Nakshatra.SHRAVANA, Nakshatra.DHANISHTA, Nakshatra.SHATABHISHA,
            Nakshatra.REVATI
        ),
        avoidRikta = true,
        avoidAmavasya = true,
        blockedContextualPanchakas = setOf(PanchakaType.ROGA),
        ruleKey = "annaprashana"
    )

    val UPANAYANA = MuhurthaProfile(
        id = MuhurthaProfileId.UPANAYANA,
        englishTitle = "Upanayana",
        kannadaTitle = "ಉಪನಯನ",
        sanskritTitle = "उपनयनम्",
        shortSummary = "KP 5th/9th CSL (5,9,11) · Pre-noon only · Allows Meena/Chaitra",
        participantMode = ParticipantMode.VATU,
        participantLabelEn = "Vatu (Boy)",
        targetKpCusps = listOf(5, 9),
        requiredKpHouses = setOf(5, 9, 11),
        pureMaleficFreeHouses = setOf(8),
        allowedVaras = setOf(1, 3, 4, 5),
        optionalSunday = true,
        allowedTithiShukla = SHUDDHA_TITHIS_ALL,
        allowedTithiKrishna = setOf(2, 3, 5),
        allowedNakshatras = setOf(
            Nakshatra.ASHWINI, Nakshatra.ROHINI, Nakshatra.MRIGASHIRA, Nakshatra.PUNARVASU,
            Nakshatra.PUSHYA, Nakshatra.UTTARA_PHALGUNI, Nakshatra.HASTA, Nakshatra.CHITRA,
            Nakshatra.SWATI, Nakshatra.ANURADHA, Nakshatra.UTTARA_ASHADHA, Nakshatra.SHRAVANA,
            Nakshatra.DHANISHTA, Nakshatra.UTTARA_BHADRAPADA, Nakshatra.REVATI
        ),
        requireShuklaPaksha = true,
        preferUttarayana = true,
        excludeGuruCombustion = true,
        excludeShukraCombustion = true,
        blockedContextualPanchakas = setOf(PanchakaType.MRITYU, PanchakaType.RAJA),
        ruleKey = "upanayana",
        preNoonOnly = true
    )

    val GRUHARAMBHA = MuhurthaProfile(
        id = MuhurthaProfileId.GRUHARAMBHA,
        englishTitle = "Gruharambha (Bhoomi Puja)",
        kannadaTitle = "ಗೃಹಾರಂಭ (ಭೂಮಿ ಪೂಜೆ)",
        sanskritTitle = "गृहारम्भः (भूमिपूजनम्)",
        shortSummary = "KP 4th CSL (4,10,11) · Pure H4, H8 · Sthira & Mridu · Block Agni",
        participantMode = ParticipantMode.YAJAMANA,
        participantLabelEn = "Yajamana",
        targetKpCusps = listOf(4),
        requiredKpHouses = setOf(4, 10, 11),
        pureMaleficFreeHouses = setOf(4, 8),
        allowedVaras = setOf(3, 4, 5),
        optionalSunday = true,
        allowedTithiShukla = SHUDDHA_TITHIS_GRUHARAMBHA,
        allowedTithiKrishna = SHUDDHA_TITHIS_GRUHARAMBHA,
        allowedNakshatras = STHIRA_NAK + MRIDU_NAK + setOf(Nakshatra.PUSHYA, Nakshatra.HASTA),
        avoidRikta = true,
        avoidAmavasya = true,
        excludeGuruCombustion = true,
        excludeShukraCombustion = true,
        blockedContextualPanchakas = setOf(PanchakaType.AGNI),
        ruleKey = "gruharambha"
    )

    val SHOP_OPENING = MuhurthaProfile(
        id = MuhurthaProfileId.SHOP_OPENING,
        englishTitle = "Shop Opening (Vyapara)",
        kannadaTitle = "ವ್ಯಾಪಾರ ಆರಂಭ",
        sanskritTitle = "व्यापारारम्भः",
        shortSummary = "KP 7th/10th CSL (2,7,10,11) · Pure H7, H8, H10 · Block Chora Panchaka",
        participantMode = ParticipantMode.YAJAMANA,
        participantLabelEn = "Yajamana",
        targetKpCusps = listOf(7, 10),
        requiredKpHouses = setOf(2, 7, 10, 11),
        pureMaleficFreeHouses = setOf(7, 8, 10),
        allowedVaras = setOf(1, 3, 4, 5),
        optionalSunday = true,
        allowedTithiShukla = SHUDDHA_TITHIS_ALL,
        allowedTithiKrishna = SHUDDHA_TITHIS_ALL,
        allowedNakshatras = setOf(
            Nakshatra.ASHWINI, Nakshatra.PUSHYA, Nakshatra.HASTA,
            Nakshatra.MRIGASHIRA, Nakshatra.CHITRA, Nakshatra.ANURADHA, Nakshatra.REVATI
        ) + STHIRA_NAK,
        avoidRikta = true,
        avoidAmavasya = true,
        excludeGuruCombustion = true,
        excludeShukraCombustion = true,
        blockedContextualPanchakas = setOf(PanchakaType.CHORA),
        ruleKey = "shop_opening"
    )

    val BUSINESS_OPENING = MuhurthaProfile(
        id = MuhurthaProfileId.BUSINESS_OPENING,
        englishTitle = "Business Opening",
        kannadaTitle = "ವ್ಯಾಪಾರ / ಸಂಸ್ಥೆ ಪ್ರಾರಂಭ",
        sanskritTitle = "व्यापार / संस्था प्रारंभः",
        shortSummary = "3 modes (Proprietor · Partnership · Company) · Fixed/Dual Lagna · Pure H8 · Tithi 2,3,5,7,10,11,13 · Favorable Tara (2,4,6,8,9)",
        participantMode = ParticipantMode.BUSINESS,
        participantLabelEn = "Proprietor / Partners / Company",
        targetKpCusps = listOf(7, 10),
        requiredKpHouses = setOf(2, 7, 10, 11),
        pureMaleficFreeHouses = setOf(8),
        allowedVaras = setOf(1, 3, 4, 5), // Wed/Thu/Fri (Uttama), Mon (Madhyama); Sun optional if clean
        optionalSunday = true,
        allowedTithiShukla = SHUDDHA_TITHIS_BUSINESS,
        allowedTithiKrishna = SHUDDHA_TITHIS_BUSINESS,
        allowedNakshatras = setOf(
            Nakshatra.ASHWINI, Nakshatra.ROHINI, Nakshatra.MRIGASHIRA, Nakshatra.PUNARVASU,
            Nakshatra.PUSHYA, Nakshatra.UTTARA_PHALGUNI, Nakshatra.HASTA, Nakshatra.CHITRA,
            Nakshatra.SWATI, Nakshatra.ANURADHA, Nakshatra.UTTARA_ASHADHA, Nakshatra.SHRAVANA,
            Nakshatra.DHANISHTA, Nakshatra.SHATABHISHA, Nakshatra.UTTARA_BHADRAPADA, Nakshatra.REVATI
        ),
        avoidRikta = true,
        avoidAmavasya = true,
        excludeGuruCombustion = true,
        excludeShukraCombustion = true,
        blockedContextualPanchakas = setOf(PanchakaType.CHORA),
        ruleKey = "business_opening",
        enforceFavorableTaraAndNoAshtama = true
    )

    val NEW_JOB = MuhurthaProfile(
        id = MuhurthaProfileId.NEW_JOB,
        englishTitle = "Joining New Job (Udyoga)",
        kannadaTitle = "ಉದ್ಯೋಗ ಆರಂಭ",
        sanskritTitle = "उद्योगारम्भः",
        shortSummary = "KP 6th/10th CSL (2,6,10,11) · Pure H8, H12 · Avoid Vishti · Block Raja",
        participantMode = ParticipantMode.YAJAMANA,
        participantLabelEn = "Yajamana",
        targetKpCusps = listOf(6, 10),
        requiredKpHouses = setOf(2, 6, 10, 11),
        pureMaleficFreeHouses = setOf(8, 12),
        allowedVaras = setOf(1, 3, 4, 5),
        optionalSunday = true,
        allowedTithiShukla = SHUDDHA_TITHIS_ALL,
        allowedTithiKrishna = SHUDDHA_TITHIS_ALL,
        allowedNakshatras = setOf(
            Nakshatra.ASHWINI, Nakshatra.PUSHYA, Nakshatra.HASTA
        ) + CHARA_NAK + STHIRA_NAK,
        avoidRikta = true,
        avoidAmavasya = true,
        avoidVishtiBhadra = true,
        excludeGuruCombustion = true,
        excludeShukraCombustion = true,
        blockedContextualPanchakas = setOf(PanchakaType.RAJA),
        ruleKey = "new_job"
    )

    val SEEMANTA = MuhurthaProfile(
        id = MuhurthaProfileId.SEEMANTA,
        englishTitle = "Seemanta (Simantonnayana)",
        kannadaTitle = "ಸೀಮಂತ",
        sanskritTitle = "सीमन्तोन्नयनम्",
        shortSummary = "KP 5th CSL (5,11) · Pure H5, H8 · Shukla Paksha · Avoid Tue & Sat",
        participantMode = ParticipantMode.MOTHER,
        participantLabelEn = "Expectant Mother",
        targetKpCusps = listOf(5),
        requiredKpHouses = setOf(5, 11),
        pureMaleficFreeHouses = setOf(5, 8),
        allowedVaras = setOf(1, 3, 5), // Avoid Tue (2) & Sat (6)
        optionalSunday = true,
        allowedTithiShukla = SHUDDHA_TITHIS_STRICT,
        allowedTithiKrishna = emptySet(),
        allowedNakshatras = setOf(
            Nakshatra.ROHINI, Nakshatra.MRIGASHIRA, Nakshatra.PUNARVASU,
            Nakshatra.PUSHYA, Nakshatra.HASTA, Nakshatra.SHRAVANA
        ),
        avoidRikta = true,
        avoidAmavasya = true,
        requireShuklaPaksha = true,
        excludeGuruCombustion = true,
        excludeShukraCombustion = true,
        blockedContextualPanchakas = setOf(PanchakaType.ROGA, PanchakaType.MRITYU),
        ruleKey = "seemanta"
    )

    val ALL: List<MuhurthaProfile> = listOf(
        VIVAHA,
        NAMAKARANA,
        GRUHA_PRAVESHA,
        ANNA_PRASHANA,
        UPANAYANA,
        GRUHARAMBHA,
        SHOP_OPENING,
        BUSINESS_OPENING,
        NEW_JOB,
        SEEMANTA
    )

    fun byId(id: MuhurthaProfileId): MuhurthaProfile =
        ALL.firstOrNull { it.id == id } ?: VIVAHA
}
