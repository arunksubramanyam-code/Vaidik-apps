package com.example.astrology

/**
 * Canonical Shastric Muhurtha taxonomy mirroring web/muhurtha-taxonomy.js.
 *
 * CRITICAL PRESERVATION GUARANTEE:
 * - Does NOT modify, delete, rename, or weaken any rule in assets/muhurtha_rules_21.json,
 *   MuhurthaProfiles, or ShastricFilterEngine.
 * - Maps ALL 21 events from muhurtha_rules_21.json (+ NEW_JOB, BUSINESS_OPENING, SHOP_OPENING)
 *   as RuleTier.FULL with additive UI metadata only.
 */
enum class MuhurthaCategoryGroup(
    val id: String,
    val label: String,
    val shortLabel: String,
    val subtitle: String,
    val footnote: String? = null
) {
    SANSKARAS(
        id = "sanskaras",
        label = "Ṣoḍaśa Saṁskāras",
        shortLabel = "Saṁskāras",
        subtitle = "Canonical lifecycle rites (#1–#15)",
        footnote = "#16 Antyeṣṭi is intentionally excluded from auspicious Muhūrtha search."
    ),
    PROPERTY(
        id = "property",
        label = "Home, Land & Vehicles",
        shortLabel = "Gṛha & Vāstu",
        subtitle = "Gṛha, land, water, vehicles & agriculture"
    ),
    CAREER(
        id = "career",
        label = "Career, Business & Deals",
        shortLabel = "Vṛtti & Vyāpāra",
        subtitle = "Work, agreements, openings & finance"
    ),
    EVERYDAY(
        id = "everyday",
        label = "Daily & Everyday Needs",
        shortLabel = "Nitya–Naimittika",
        subtitle = "Travel, wellness, grooming & attire"
    ),
    DEVOTION(
        id = "devotion",
        label = "Devotion & Parihāra",
        shortLabel = "Upāsanā",
        subtitle = "Mantra Dīkṣā, Homa, Śānti & remedies"
    )
}

enum class MuhurthaRuleTier(val badgeLabel: String) {
    FULL("Full Engine"),
    STANDARD("Standard Pañca-śuddhi"),
    INFO("Reference")
}

data class MuhurthaInfoSheet(
    val timing: String,
    val keyRites: List<String>,
    val classicalNote: String
)

data class MuhurthaTaxonomyEvent(
    val id: String,
    val categoryGroup: MuhurthaCategoryGroup,
    val sequenceOrder: Double,
    val ruleTier: MuhurthaRuleTier,
    val title: String,
    val shortLabel: String,
    val subtitle: String,
    val ruleNotes: String,
    val jsonRuleKey: String? = null,
    val pairRuleKeys: List<String> = emptyList(),
    val mappedProfileId: MuhurthaProfileId? = null,
    val safetyNotice: String? = null,
    val infoSheet: MuhurthaInfoSheet? = null
) {
    /** All JSON rule keys covered by this taxonomy card (primary + paired). */
    val allJsonRuleKeys: List<String>
        get() = listOfNotNull(jsonRuleKey) + pairRuleKeys
}

enum class TravelDirection(
    val id: String,
    val label: String,
    val blockedDaysOfWeek: Set<Int>, // 0=Sun..6=Sat
    val rule: String
) {
    EAST("EAST", "East (Pūrva)", setOf(1, 6), "Avoid East on Monday & Saturday."),
    WEST("WEST", "West (Paścima)", setOf(0, 5), "Avoid West on Sunday & Friday."),
    NORTH("NORTH", "North (Uttara)", setOf(2, 3), "Avoid North on Tuesday & Wednesday."),
    SOUTH("SOUTH", "South (Dakṣiṇa)", setOf(4), "Avoid South on Thursday.")
}

data class DishaShulaStatus(
    val direction: TravelDirection,
    val isBlocked: Boolean,
    val note: String
)

object MuhurthaTaxonomy {
    val DEFAULT_QUICK_ACCESS_IDS = listOf("vivaha", "gruhapravesha", "namakarana", "prayana_yatre")

    val EVENTS: List<MuhurthaTaxonomyEvent> = listOf(
        // === GROUP A: Ṣoḍaśa Saṁskāras ===
        MuhurthaTaxonomyEvent(
            id = "garbhadhana",
            jsonRuleKey = "garbhadhana",
            pairRuleKeys = listOf("nisheka"),
            categoryGroup = MuhurthaCategoryGroup.SANSKARAS,
            sequenceOrder = 1.0,
            ruleTier = MuhurthaRuleTier.FULL,
            title = "Garbhādhāna (Niṣeka)",
            shortLabel = "Garbhādhāna",
            subtitle = "Conception & Niṣeka rite (JSON #1 & #2)",
            ruleNotes = "Full 2-tier rules from muhurtha_rules_21.json (garbhadhana & nisheka): Mon/Wed/Thu/Fri; Tithis 2, 3, 5, 7, 10, 13; Rohini, Mrigashira, Uttara trio, Hasta, Swati, Anuradha, Shravana, Dhanishta, Shatabhisha, Revati."
        ),
        MuhurthaTaxonomyEvent(
            id = "pumsavana",
            jsonRuleKey = "pumsavana",
            categoryGroup = MuhurthaCategoryGroup.SANSKARAS,
            sequenceOrder = 2.0,
            ruleTier = MuhurthaRuleTier.FULL,
            title = "Puṁsavana",
            shortLabel = "Puṁsavana",
            subtitle = "Prenatal protection & well-being (JSON #3)",
            ruleNotes = "Mon/Wed/Thu/Fri; Tithis 2, 3, 5, 7, 10; Aries/Sagittarius/Pisces Lagnas; Punarvasu, Pushya, Hasta, Mrigashira, Shravana, Rohini."
        ),
        MuhurthaTaxonomyEvent(
            id = "seemanta",
            jsonRuleKey = "seemanta",
            mappedProfileId = MuhurthaProfileId.SEEMANTA,
            categoryGroup = MuhurthaCategoryGroup.SANSKARAS,
            sequenceOrder = 3.0,
            ruleTier = MuhurthaRuleTier.FULL,
            title = "Sīmantonnayana (Sīmanta)",
            shortLabel = "Sīmanta",
            subtitle = "Hair-parting prenatal rite (JSON #4)",
            ruleNotes = "Full engine (SEEMANTA): Shukla Paksha 2, 3, 5, 7, 10; Mon/Wed/Fri; Aries/Sagittarius/Pisces Lagna; Rohini, Mrigashira, Punarvasu, Pushya, Hasta, Shravana."
        ),
        MuhurthaTaxonomyEvent(
            id = "jatakarma",
            categoryGroup = MuhurthaCategoryGroup.SANSKARAS,
            sequenceOrder = 4.0,
            ruleTier = MuhurthaRuleTier.INFO,
            title = "Jātakarma",
            shortLabel = "Jātakarma",
            subtitle = "Birth-time rite (classical reference)",
            ruleNotes = "Performed immediately after birth before cutting the umbilical cord. No advance Muhūrtha date scan is performed.",
            infoSheet = MuhurthaInfoSheet(
                timing = "Immediately at birth (Prasava-kāla), prior to or alongside Nāla-cchedana.",
                keyRites = listOf(
                    "Medhājanana: touching the newborn’s tongue with a golden spoon dipped in ghee and honey.",
                    "Āyuṣya-karaṇa: whispering Vedic blessings into the child’s right ear for longevity and intellect.",
                    "Recording exact local birth time, place, Tithi, Nakṣatra, Yoga, Karaṇa, and Lagna."
                ),
                classicalNote = "In modern hospital deliveries, families often perform a condensed Saṅkalpa shortly after discharge or combine its prayers alongside Nāmakaraṇa."
            )
        ),
        MuhurthaTaxonomyEvent(
            id = "namakarana",
            jsonRuleKey = "namakarana",
            mappedProfileId = MuhurthaProfileId.NAMAKARANA,
            categoryGroup = MuhurthaCategoryGroup.SANSKARAS,
            sequenceOrder = 5.0,
            ruleTier = MuhurthaRuleTier.FULL,
            title = "Nāmakaraṇa",
            shortLabel = "Nāmakaraṇa",
            subtitle = "Naming ceremony (JSON #5)",
            ruleNotes = "Full engine (NAMAKARANA): Fixed Lagnas (Taurus, Leo, Scorpio, Aquarius); Chara/Sthira/Mridu/Kshipra nakshatras; pure H8."
        ),
        MuhurthaTaxonomyEvent(
            id = "tottilu",
            jsonRuleKey = "tottilu",
            categoryGroup = MuhurthaCategoryGroup.SANSKARAS,
            sequenceOrder = 5.5,
            ruleTier = MuhurthaRuleTier.FULL,
            title = "Toṭṭilu (Cradle Ceremony)",
            shortLabel = "Toṭṭilu",
            subtitle = "Karnataka cradle rite (JSON #7)",
            ruleNotes = "Preserved from muhurtha_rules_21.json (#7 tottilu): Mon/Wed/Thu/Fri; Tithis 2, 3, 5, 7, 10, 13; Fixed Lagnas."
        ),
        MuhurthaTaxonomyEvent(
            id = "nishkramana",
            categoryGroup = MuhurthaCategoryGroup.SANSKARAS,
            sequenceOrder = 6.0,
            ruleTier = MuhurthaRuleTier.STANDARD,
            title = "Niṣkramaṇa",
            shortLabel = "Niṣkramaṇa",
            subtitle = "First outing to see Sun & Moon",
            ruleNotes = "Standard Pañca-śuddhi: classically in the 3rd or 4th month; auspicious soft/movable/swift nakshatras avoiding Rahu Kala."
        ),
        MuhurthaTaxonomyEvent(
            id = "annaprashana",
            jsonRuleKey = "annaprashana",
            mappedProfileId = MuhurthaProfileId.ANNA_PRASHANA,
            categoryGroup = MuhurthaCategoryGroup.SANSKARAS,
            sequenceOrder = 7.0,
            ruleTier = MuhurthaRuleTier.FULL,
            title = "Annaprāśana",
            shortLabel = "Annaprāśana",
            subtitle = "First solid food (JSON #8 · H10 empty)",
            ruleNotes = "Full engine (ANNA_PRASHANA): preserves mandatory planet-free 10th house rule, pure H8, and gentle nakshatras."
        ),
        MuhurthaTaxonomyEvent(
            id = "choodakarma",
            jsonRuleKey = "choodakarma",
            categoryGroup = MuhurthaCategoryGroup.SANSKARAS,
            sequenceOrder = 8.0,
            ruleTier = MuhurthaRuleTier.FULL,
            title = "Cūḍākaraṇa (Caula / Muṇḍana)",
            shortLabel = "Cūḍākaraṇa",
            subtitle = "First tonsure ceremony (JSON #10)",
            ruleNotes = "Preserved from muhurtha_rules_21.json (#10 choodakarma): Mon/Wed/Thu/Fri; Tithis 2, 3, 5, 7, 10, 13; Uttarāyaṇa preferred."
        ),
        MuhurthaTaxonomyEvent(
            id = "karnavedhana",
            jsonRuleKey = "karnavedhana",
            categoryGroup = MuhurthaCategoryGroup.SANSKARAS,
            sequenceOrder = 9.0,
            ruleTier = MuhurthaRuleTier.FULL,
            title = "Karṇavedha",
            shortLabel = "Karṇavedha",
            subtitle = "Ear-piercing rite (JSON #9)",
            ruleNotes = "Regional ordering note: some South Indian traditions perform Karṇavedha before Cūḍākaraṇa. Uses full JSON #9 rules: Mon/Wed/Thu/Fri; Tithis 2, 3, 5, 7, 10, 13."
        ),
        MuhurthaTaxonomyEvent(
            id = "vidyarambha",
            jsonRuleKey = "aksharabhyasa",
            pairRuleKeys = listOf("vidyarambha"),
            categoryGroup = MuhurthaCategoryGroup.SANSKARAS,
            sequenceOrder = 10.0,
            ruleTier = MuhurthaRuleTier.FULL,
            title = "Vidyārambha (Akṣarābhyāsa)",
            shortLabel = "Vidyārambha",
            subtitle = "Initiation into letters (JSON #11 & #12)",
            ruleNotes = "Preserved from muhurtha_rules_21.json (#11 aksharabhyasa & #12 vidyarambha): Mon/Wed/Thu/Fri; Tithis 2, 3, 5, 7, 10, 13."
        ),
        MuhurthaTaxonomyEvent(
            id = "upanayana",
            jsonRuleKey = "upanayana",
            mappedProfileId = MuhurthaProfileId.UPANAYANA,
            categoryGroup = MuhurthaCategoryGroup.SANSKARAS,
            sequenceOrder = 11.0,
            ruleTier = MuhurthaRuleTier.FULL,
            title = "Upanayana (Brahmopadeśa)",
            shortLabel = "Upanayana",
            subtitle = "Sacred thread · pre-noon · Meena/Chaitra OK (JSON #13)",
            ruleNotes = "Full engine (UPANAYANA): strictly pre-noon (<12:00 PM) Lagna check and Meena/Chaitra Shoonya Masa exception preserved untouched."
        ),
        MuhurthaTaxonomyEvent(
            id = "vedarambha",
            categoryGroup = MuhurthaCategoryGroup.SANSKARAS,
            sequenceOrder = 12.0,
            ruleTier = MuhurthaRuleTier.INFO,
            title = "Vedārambha",
            shortLabel = "Vedārambha",
            subtitle = "Beginning of Vedic study (classical reference)",
            ruleNotes = "Traditionally begun immediately after Upanayana or on an auspicious Uttarāyaṇa morning.",
            infoSheet = MuhurthaInfoSheet(
                timing = "Immediately follows Upanayana or on an auspicious Uttarāyaṇa morning (Śukla Pakṣa, Guru/Budha/Śukra vāra).",
                keyRites = listOf(
                    "Śākhā-prārambha: invocation to the student’s Vedic Śākhā, Ṛṣi, and Chandas.",
                    "Offering Samidhs (Samidādhāna) and reciting the first Mantra/Anuvāka after the Ācārya.",
                    "Avoid Anadhyayana days (Pratipadā, Aṣṭamī, Caturdaśī, Pūrṇimā, Amāvāsyā, Saṅkrānti)."
                ),
                classicalNote = "Verify Anadhyayana status in the Daily Pañcāṅga / Calendar tab before starting a new Vedic text or recitational vow."
            )
        ),
        MuhurthaTaxonomyEvent(
            id = "keshanta",
            categoryGroup = MuhurthaCategoryGroup.SANSKARAS,
            sequenceOrder = 13.0,
            ruleTier = MuhurthaRuleTier.INFO,
            title = "Keśānta (Godāna)",
            shortLabel = "Keśānta",
            subtitle = "Coming-of-age vow (classical reference)",
            ruleNotes = "Classical rite observed around age 16 during Brahmacarya.",
            infoSheet = MuhurthaInfoSheet(
                timing = "Observed around the 16th year in Uttarāyaṇa, Śukla Pakṣa, following Cūḍākaraṇa purity canons.",
                keyRites = listOf(
                    "Symbolic trimming/shaving followed by Vrata renewal and Ācārya blessings.",
                    "Godāna (or equivalent gift/charity) honoring the preceptor.",
                    "Silence (Mauna) and disciplined Brahmacarya observance following the rite."
                ),
                classicalNote = "Rarely scheduled independently today; often recalled symbolically before Samāvartana / Vivāha."
            )
        ),
        MuhurthaTaxonomyEvent(
            id = "samavartana",
            categoryGroup = MuhurthaCategoryGroup.SANSKARAS,
            sequenceOrder = 14.0,
            ruleTier = MuhurthaRuleTier.INFO,
            title = "Samāvartana (Snātaka)",
            shortLabel = "Samāvartana",
            subtitle = "Completion of Vedic study (classical reference)",
            ruleNotes = "Graduation from Brahmacarya into the Snātaka stage, commonly preceding Vivāha.",
            infoSheet = MuhurthaInfoSheet(
                timing = "In modern South Indian weddings, commonly performed as the pre-Vivāha Snātaka ritual (Kāśī-yātrā).",
                keyRites = listOf(
                    "Avabhṛtha-snāna (ceremonial bath) marking completion of student vows.",
                    "Guru-dakṣiṇā offered to the Ācārya.",
                    "Receiving staff, umbrella, and sandals signifying readiness for Gṛhastha life."
                ),
                classicalNote = "When combined with marriage, schedule the ceremony using the full Vivāha Muhūrtha search."
            )
        ),
        MuhurthaTaxonomyEvent(
            id = "vivaha",
            jsonRuleKey = "vivaha",
            mappedProfileId = MuhurthaProfileId.VIVAHA,
            categoryGroup = MuhurthaCategoryGroup.SANSKARAS,
            sequenceOrder = 15.0,
            ruleTier = MuhurthaRuleTier.FULL,
            title = "Vivāha (Marriage)",
            shortLabel = "Vivāha",
            subtitle = "Full marriage Muhūrtha & KP 7th CSL (JSON #14)",
            ruleNotes = "Full engine (VIVAHA): Bhrigu Shatka, Kujashtama, Guru/Shukra Asta, Shoonya Masa, Dosha Nullification Shield, and Bride/Groom Tarabala & Chandrabala."
        ),
        MuhurthaTaxonomyEvent(
            id = "vadhoo_pravesha",
            jsonRuleKey = "vadhoo_pravesha",
            categoryGroup = MuhurthaCategoryGroup.SANSKARAS,
            sequenceOrder = 15.5,
            ruleTier = MuhurthaRuleTier.FULL,
            title = "Vadhū Praveśa",
            shortLabel = "Vadhū Praveśa",
            subtitle = "Bride’s ceremonial home entry (JSON #15)",
            ruleNotes = "Preserved from muhurtha_rules_21.json (#15 vadhoo_pravesha): Fixed Lagnas; Mon/Wed/Thu/Fri; Tithis 2, 3, 5, 7, 10, 13."
        ),

        // === GROUP B: Home, Land & Vehicles ===
        MuhurthaTaxonomyEvent(
            id = "gruharambha",
            jsonRuleKey = "gruharambha",
            mappedProfileId = MuhurthaProfileId.GRUHARAMBHA,
            categoryGroup = MuhurthaCategoryGroup.PROPERTY,
            sequenceOrder = 1.0,
            ruleTier = MuhurthaRuleTier.FULL,
            title = "Bhūmi Pūjā / Śilānyāsa",
            shortLabel = "Bhūmi Pūjā",
            subtitle = "Gṛhārambha foundation rite (JSON #19)",
            ruleNotes = "Full engine (GRUHARAMBHA): Wed/Thu/Fri; Tithis 3, 5, 7, 10, 13; blocks Agni Panchaka."
        ),
        MuhurthaTaxonomyEvent(
            id = "kooparambha",
            jsonRuleKey = "kooparambha",
            categoryGroup = MuhurthaCategoryGroup.PROPERTY,
            sequenceOrder = 2.0,
            ruleTier = MuhurthaRuleTier.FULL,
            title = "Kūpa-khanana (Well / Borewell)",
            shortLabel = "Kūpa-khanana",
            subtitle = "Water source / borewell start (JSON #18)",
            ruleNotes = "Preserved from muhurtha_rules_21.json (#18 kooparambha): Water/Earth Lagnas; Mon/Wed/Thu/Fri."
        ),
        MuhurthaTaxonomyEvent(
            id = "dvara_bandha",
            categoryGroup = MuhurthaCategoryGroup.PROPERTY,
            sequenceOrder = 3.0,
            ruleTier = MuhurthaRuleTier.STANDARD,
            title = "Dvāra-bandha (Main Door Frame)",
            shortLabel = "Dvāra-bandha",
            subtitle = "Threshold & frame installation",
            ruleNotes = "Standard Pañca-śuddhi: Sthira & Mridu nakshatras, fixed Lagnas preferred, avoid Rikta/Amavasya/Vishti."
        ),
        MuhurthaTaxonomyEvent(
            id = "gruhapravesha",
            jsonRuleKey = "gruhapravesha",
            mappedProfileId = MuhurthaProfileId.GRUHA_PRAVESHA,
            categoryGroup = MuhurthaCategoryGroup.PROPERTY,
            sequenceOrder = 4.0,
            ruleTier = MuhurthaRuleTier.FULL,
            title = "Gṛhapraveśa",
            shortLabel = "Gṛhapraveśa",
            subtitle = "Apūrva / Sapūrva housewarming (JSON #20)",
            ruleNotes = "Full engine (GRUHA_PRAVESHA): Fixed Lagnas; Sthira & Mridu nakshatras; Kujashtama & Agni Panchaka blocked."
        ),
        MuhurthaTaxonomyEvent(
            id = "property_registration",
            categoryGroup = MuhurthaCategoryGroup.PROPERTY,
            sequenceOrder = 5.0,
            ruleTier = MuhurthaRuleTier.STANDARD,
            title = "Property Purchase / Registration",
            shortLabel = "Property Deed",
            subtitle = "Sale deed, plot or flat registration",
            ruleNotes = "Standard Pañca-śuddhi: Mon/Wed/Thu/Fri; avoids Rikta, Vishti & Ashtama Chandra."
        ),
        MuhurthaTaxonomyEvent(
            id = "vahana_kraya",
            categoryGroup = MuhurthaCategoryGroup.PROPERTY,
            sequenceOrder = 6.0,
            ruleTier = MuhurthaRuleTier.STANDARD,
            title = "Vāhana Kraya / Pūjā",
            shortLabel = "Vehicle Purchase",
            subtitle = "New car/bike delivery & Vāhana Pūjā",
            ruleNotes = "Standard Pañca-śuddhi: Chara/Kshipra/Mridu nakshatras; avoid Tue/Sat, Rikta & Vishti."
        ),
        MuhurthaTaxonomyEvent(
            id = "beejavapana",
            jsonRuleKey = "beejavapana",
            categoryGroup = MuhurthaCategoryGroup.PROPERTY,
            sequenceOrder = 7.0,
            ruleTier = MuhurthaRuleTier.FULL,
            title = "Bījavāpana (Seed Sowing)",
            shortLabel = "Bījavāpana",
            subtitle = "Agricultural planting start (JSON #21)",
            ruleNotes = "Preserved from muhurtha_rules_21.json (#21 beejavapana): Mon/Wed/Thu/Fri; Tithis 2, 3, 5, 7, 10, 13."
        ),

        // === GROUP C: Career, Business & Deals ===
        MuhurthaTaxonomyEvent(
            id = "new_job",
            mappedProfileId = MuhurthaProfileId.NEW_JOB,
            categoryGroup = MuhurthaCategoryGroup.CAREER,
            sequenceOrder = 1.0,
            ruleTier = MuhurthaRuleTier.FULL,
            title = "Accepting Job / Joining Work",
            shortLabel = "New Job",
            subtitle = "Udyogārambha · KP 6th/10th CSL",
            ruleNotes = "Full engine (NEW_JOB): KP 6th/10th CSL (2,6,10,11); pure H8/H12; avoids Vishti & Raja Panchaka."
        ),
        MuhurthaTaxonomyEvent(
            id = "sign_deal",
            categoryGroup = MuhurthaCategoryGroup.CAREER,
            sequenceOrder = 2.0,
            ruleTier = MuhurthaRuleTier.STANDARD,
            title = "Signing Deal / Contract",
            shortLabel = "Sign Contract",
            subtitle = "Agreements, MOUs & major commitments",
            ruleNotes = "Standard Pañca-śuddhi: Wed/Thu/Fri/Mon; avoids Rikta & Vishti."
        ),
        MuhurthaTaxonomyEvent(
            id = "business_opening",
            mappedProfileId = MuhurthaProfileId.BUSINESS_OPENING,
            categoryGroup = MuhurthaCategoryGroup.CAREER,
            sequenceOrder = 3.0,
            ruleTier = MuhurthaRuleTier.FULL,
            title = "Business / Company Opening",
            shortLabel = "Business Launch",
            subtitle = "Proprietor, Partnership or Company (Avakahada)",
            ruleNotes = "Full engine (BUSINESS_OPENING): Avakahada Chakra company Nama Nakshatra derivation, favorable Tarabala, and no Ashtama Chandra."
        ),
        MuhurthaTaxonomyEvent(
            id = "shop_opening",
            mappedProfileId = MuhurthaProfileId.SHOP_OPENING,
            categoryGroup = MuhurthaCategoryGroup.CAREER,
            sequenceOrder = 4.0,
            ruleTier = MuhurthaRuleTier.FULL,
            title = "Shop / Office Inauguration",
            shortLabel = "Shop Opening",
            subtitle = "Vyāpārārambha · blocks Chora Panchaka",
            ruleNotes = "Full engine (SHOP_OPENING): KP 7th/10th CSL (2,7,10,11); pure H7/H8/H10; blocks Chora Panchaka."
        ),
        MuhurthaTaxonomyEvent(
            id = "investment_debt",
            categoryGroup = MuhurthaCategoryGroup.CAREER,
            sequenceOrder = 5.0,
            ruleTier = MuhurthaRuleTier.STANDARD,
            title = "Investment / Debt Repayment",
            shortLabel = "Finance / Ṛṇa",
            subtitle = "Ṛṇa-mocana & capital commitment",
            ruleNotes = "Standard Pañca-śuddhi: Wed/Thu/Fri/Mon; avoids Vishti (Bhadra) & Rikta."
        ),

        // === GROUP D: Daily & Everyday Needs ===
        MuhurthaTaxonomyEvent(
            id = "kshaura",
            categoryGroup = MuhurthaCategoryGroup.EVERYDAY,
            sequenceOrder = 1.0,
            ruleTier = MuhurthaRuleTier.STANDARD,
            title = "Haircut / Shaving (Kṣaura)",
            shortLabel = "Kṣaura",
            subtitle = "Grooming & nails (classical Nitya rule)",
            ruleNotes = "Standard Pañca-śuddhi: Mon/Wed/Fri preferred; avoids Tue/Sat, Rikta, Pūrṇimā/Amāvāsyā & Vishti."
        ),
        MuhurthaTaxonomyEvent(
            id = "prayana_yatre",
            jsonRuleKey = "prayana_yatre",
            categoryGroup = MuhurthaCategoryGroup.EVERYDAY,
            sequenceOrder = 2.0,
            ruleTier = MuhurthaRuleTier.FULL,
            title = "Travel & Journey (Yātrā)",
            shortLabel = "Yātrā (Travel)",
            subtitle = "JSON #17 + Diśā Śūla direction check",
            ruleNotes = "Preserved from muhurtha_rules_21.json (#17 prayana_yatre) plus live weekday Diśā Śūla check."
        ),
        MuhurthaTaxonomyEvent(
            id = "medical_consult",
            categoryGroup = MuhurthaCategoryGroup.EVERYDAY,
            sequenceOrder = 3.0,
            ruleTier = MuhurthaRuleTier.STANDARD,
            title = "Medical Consult / Elective Care",
            shortLabel = "Auṣadha / Health",
            subtitle = "Auṣadha-ārambha (urgent care always first)",
            safetyNotice = "Important: Urgent or emergency medical care always takes absolute priority over Muhūrtha selection.",
            ruleNotes = "Standard Pañca-śuddhi: gentle healing nakshatras; avoids Rikta & Vishti."
        ),
        MuhurthaTaxonomyEvent(
            id = "hosa_batte",
            jsonRuleKey = "hosa_batte",
            pairRuleKeys = listOf("shishu_nava_vastradharane"),
            categoryGroup = MuhurthaCategoryGroup.EVERYDAY,
            sequenceOrder = 4.0,
            ruleTier = MuhurthaRuleTier.FULL,
            title = "New Clothes / Ornaments",
            shortLabel = "New Clothes",
            subtitle = "Hosa Baṭṭe & Śiśu Nava Vastra (JSON #6 & #16)",
            ruleNotes = "Preserved from muhurtha_rules_21.json (#16 hosa_batte & #6 shishu_nava_vastradharane)."
        ),
        MuhurthaTaxonomyEvent(
            id = "shifting_residence",
            categoryGroup = MuhurthaCategoryGroup.EVERYDAY,
            sequenceOrder = 5.0,
            ruleTier = MuhurthaRuleTier.STANDARD,
            title = "Shifting Residence / Renting",
            shortLabel = "Move / Rent",
            subtitle = "Moving into a rented house or apartment",
            ruleNotes = "Standard Pañca-śuddhi: Sthira/Mridu/Chara nakshatras; avoids Rikta, Amavasya, Vishti & Agni Panchaka."
        ),

        // === GROUP E: Devotion & Parihāra ===
        MuhurthaTaxonomyEvent(
            id = "mantra_diksha",
            categoryGroup = MuhurthaCategoryGroup.DEVOTION,
            sequenceOrder = 1.0,
            ruleTier = MuhurthaRuleTier.STANDARD,
            title = "Mantra Dīkṣā / Japa Ārambha",
            shortLabel = "Mantra Dīkṣā",
            subtitle = "Initiation & spiritual practice start",
            ruleNotes = "Standard Pañca-śuddhi: Guru/Budha/Shukra/Soma varas; morning hours preferred; avoids Rikta & Vishti."
        ),
        MuhurthaTaxonomyEvent(
            id = "homa_shanti",
            categoryGroup = MuhurthaCategoryGroup.DEVOTION,
            sequenceOrder = 2.0,
            ruleTier = MuhurthaRuleTier.STANDARD,
            title = "Homa / Śānti / Parihāra",
            shortLabel = "Homa / Śānti",
            subtitle = "Remedial rituals & Śānti karma",
            ruleNotes = "Standard Pañca-śuddhi: avoids Agni Panchaka, Rikta & Vishti."
        )
    )

    fun eventById(id: String): MuhurthaTaxonomyEvent =
        EVENTS.firstOrNull { it.id == id } ?: EVENTS.first { it.id == "vivaha" }

    fun eventForProfile(profileId: MuhurthaProfileId): MuhurthaTaxonomyEvent? =
        EVENTS.firstOrNull { it.mappedProfileId == profileId }

    fun eventsInCategory(category: MuhurthaCategoryGroup): List<MuhurthaTaxonomyEvent> =
        EVENTS.filter { it.categoryGroup == category }.sortedBy { it.sequenceOrder }

    fun quickAccessEvents(recentIds: List<String> = emptyList()): List<MuhurthaTaxonomyEvent> {
        val merged = LinkedHashSet<String>()
        recentIds.filter { id -> EVENTS.any { it.id == id && it.ruleTier != MuhurthaRuleTier.INFO } }
            .take(3)
            .forEach { merged.add(it) }
        for (defId in DEFAULT_QUICK_ACCESS_IDS) {
            if (merged.size >= 4) break
            merged.add(defId)
        }
        return merged.take(4).map { eventById(it) }
    }

    fun checkDishaShula(direction: TravelDirection, dayOfWeek: Int): DishaShulaStatus {
        val blocked = dayOfWeek in direction.blockedDaysOfWeek
        return DishaShulaStatus(
            direction = direction,
            isBlocked = blocked,
            note = if (blocked) "Diśā Śūla: ${direction.rule}" else "Clear for ${direction.label}"
        )
    }

    /** Maps a taxonomy event without a direct MuhurthaProfileId to the closest underlying profile. */
    fun closestProfileId(event: MuhurthaTaxonomyEvent): MuhurthaProfileId? =
        event.mappedProfileId ?: when (event.categoryGroup) {
            MuhurthaCategoryGroup.SANSKARAS -> if (event.ruleTier == MuhurthaRuleTier.INFO) null else MuhurthaProfileId.NAMAKARANA
            MuhurthaCategoryGroup.PROPERTY -> MuhurthaProfileId.GRUHA_PRAVESHA
            MuhurthaCategoryGroup.CAREER -> MuhurthaProfileId.SHOP_OPENING
            MuhurthaCategoryGroup.EVERYDAY -> MuhurthaProfileId.NAMAKARANA
            MuhurthaCategoryGroup.DEVOTION -> MuhurthaProfileId.NAMAKARANA
        }
}
