package com.dohmazoor.app.intelligence

import com.dohmazoor.app.model.IqMatchResult
import com.dohmazoor.app.model.ParsedProfileDraft
import com.dohmazoor.app.model.PriceBenchmark
import com.dohmazoor.app.model.ProfileIqResult
import com.dohmazoor.app.model.RateAssessment
import com.dohmazoor.app.model.Trade
import com.dohmazoor.app.model.WorkerProfile
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Offline smart intelligence engine for KaushalIQ.
 * Parses natural-language worker descriptions (English + Hindi transliterated terms),
 * estimates fair local wages, scores profile completeness, and ranks job matches.
 */
object KaushalIqEngine {

    private val knownCities = listOf(
        "Srinagar", "Anantnag", "Baramulla", "Pulwama", "Budgam", "Sopore", "Pampore",
        "Awantipora", "Ganderbal", "Kupwara", "Kashmir",
        "Jaipur", "Pune", "Bengaluru", "Bangalore", "Mumbai", "Delhi", "Lucknow",
        "Hyderabad", "Chennai", "Kolkata", "Indore", "Patna", "Chandigarh",
        "Ahmedabad", "Surat", "Bhopal", "Kochi", "Noida", "Gurugram", "Nagpur",
        "Varanasi", "Kanpur"
    )

    private val knownLanguages = listOf(
        "Kashmiri", "Urdu", "Hindi", "English", "Marathi", "Tamil", "Telugu", "Kannada",
        "Malayalam", "Bengali", "Punjabi", "Gujarati", "Rajasthani", "Bhojpuri"
    )

    private val stopWords = setOf(
        "for", "the", "and", "need", "want", "find", "good", "best",
        "near", "under", "below", "with", "someone", "help"
    )

    private val genericTradeWords = setOf(
        "mason", "rajmistri", "mistri", "barber", "nai", "electrician",
        "plumber", "nal", "carpenter", "badhai", "painter", "tailor", "darzi", "mechanic",
        "teacher", "tutor", "tuition", "shikshak", "ustad",
        "cyber", "cybersecurity", "cyber security",
        "lab", "laboratory", "lab tech", "lab technician",
        "other", "custom"
    )

    fun estimateFairRate(trade: Trade, yearsExp: Int): PriceBenchmark {
        val clampedExp = yearsExp.coerceIn(0, 20)
        val rawIdeal = trade.baseRate + clampedExp * trade.expStep
        val ideal = roundToTen(rawIdeal.toDouble())
        return PriceBenchmark(
            min = roundToTen(ideal * 0.82),
            ideal = ideal,
            max = roundToTen(ideal * 1.24),
            unit = trade.unit
        )
    }

    fun assessRate(trade: Trade, yearsExp: Int, rate: Int): RateAssessment {
        val bench = estimateFairRate(trade, yearsExp)
        return when {
            rate < bench.min -> RateAssessment("Underpriced — boost pay!", false, true, bench)
            rate > bench.max -> RateAssessment("Premium rate", false, false, bench)
            else -> RateAssessment("Fair market rate", true, false, bench)
        }
    }

    fun computeProfileIq(
        name: String,
        trade: Trade,
        city: String,
        yearsExp: Int,
        rate: Int,
        phone: String,
        languages: List<String>,
        skills: List<String>,
        bio: String,
        hasHelperOrVerified: Boolean,
        customTrade: String = ""
    ): ProfileIqResult {
        var score = 20
        val tips = mutableListOf<String>()

        if (name.trim().length >= 3) score += 8 else tips += "Add full worker name"
        if (trade == Trade.OTHER && customTrade.trim().length < 2) {
            tips += "Specify your custom trade or profession"
        }
        if (city.trim().length >= 2) score += 8 else tips += "Add city or locality"
        if (phone.filter(Char::isDigit).length >= 10) score += 12 else tips += "Add 10-digit phone for direct calls"

        when {
            skills.size >= 3 -> score += 16
            skills.isNotEmpty() -> {
                score += 8
                tips += "Add 3+ specific skills"
            }
            else -> tips += "Add key skills (e.g. Tile Work)"
        }

        if (bio.trim().length >= 45) score += 14 else tips += "Use AI auto-bio for higher trust"
        if (languages.isNotEmpty()) score += 6

        val bench = estimateFairRate(trade, yearsExp)
        if (rate in bench.min..bench.max) {
            score += 10
        } else {
            tips += "Fair range is ₹${bench.min}–₹${bench.max}/${bench.unit}"
        }

        if (hasHelperOrVerified) score += 6
        return ProfileIqResult(score = score.coerceIn(0, 100), tips = tips)
    }

    fun computeProfileIq(profile: WorkerProfile): ProfileIqResult = computeProfileIq(
        name = profile.name,
        trade = profile.trade,
        city = profile.city,
        yearsExp = profile.yearsExp,
        rate = profile.rate,
        phone = profile.phone,
        languages = profile.languages,
        skills = profile.skills,
        bio = profile.bio,
        hasHelperOrVerified = profile.verified || !profile.helpedBy.isNullOrBlank(),
        customTrade = profile.customTrade
    )

    fun parseNaturalProfileInput(rawText: String): ParsedProfileDraft {
        val text = rawText.trim()
        val lower = text.lowercase()

        // 1. Detect trade from English + Hindi transliterated keywords
        var detectedTrade = Trade.OTHER
        var bestHits = 0
        for (trade in Trade.entries) {
            if (trade == Trade.OTHER) continue
            var hits = 0
            for (kw in trade.keywords) {
                val regex = Regex("\\b${Regex.escape(kw)}\\b", RegexOption.IGNORE_CASE)
                if (regex.containsMatchIn(lower)) {
                    hits += when {
                        kw.contains(' ') -> 4
                        kw.length >= 5 -> 2
                        else -> 1
                    }
                }
            }
            if (hits > bestHits) {
                bestHits = hits
                detectedTrade = trade
            }
        }

        // 2. Extract name
        var name = ""
        val segments = text.split(',', '\n').map { it.trim() }.filter { it.isNotEmpty() }
        val firstSeg = segments.firstOrNull().orEmpty()
        if (firstSeg.isNotEmpty() && firstSeg.length <= 32 && firstSeg.none(Char::isDigit) &&
            firstSeg.split(Regex("\\s+")).size <= 3
        ) {
            name = firstSeg.replace(Regex("\\b(is|a|the|name|my)\\b", RegexOption.IGNORE_CASE), "").trim()
        }
        if (name.isEmpty()) {
            val capMatch = Regex("([A-Z][a-z]+(?:\\s+[A-Z][a-z]+)?)").find(text)
            if (capMatch != null) name = capMatch.groupValues[1]
        }
        name = name.split(Regex("\\s+"))
            .filter { it.isNotEmpty() }
            .joinToString(" ") { word ->
                word.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
            }

        // 2b. Extract customTrade if no preset trade matched
        var customTrade = ""
        if (bestHits == 0) {
            val roleCandidate = segments.getOrNull(1)
                ?.replace(Regex("\\bin\\s+[A-Za-z ]+$", RegexOption.IGNORE_CASE), "")
                ?.trim()
                .orEmpty()
            if (roleCandidate.length in 2..40 &&
                roleCandidate.none(Char::isDigit) &&
                !knownCities.any { roleCandidate.equals(it, ignoreCase = true) }
            ) {
                customTrade = roleCandidate.split(Regex("\\s+"))
                    .take(4)
                    .joinToString(" ") { word ->
                        word.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
                    }
            }
        }

        // 3. Experience years
        val expMatch = Regex("(\\d{1,2})\\s*(?:\\+?\\s*)?(?:yrs?|years?|saal|sal)", RegexOption.IGNORE_CASE).find(text)
        val yearsExp = expMatch?.groupValues?.get(1)?.toIntOrNull()?.coerceIn(0, 45) ?: 5

        // 4. Rate (₹)
        val fair = estimateFairRate(detectedTrade, yearsExp)
        val rateMatch =
            Regex("(?:₹|rs\\.?|inr)\\s*(\\d{2,5})", RegexOption.IGNORE_CASE).find(text)
                ?: Regex("(\\d{3,5})\\s*(?:/|per)?\\s*(?:day|visit|job|din|hr|hour|session|class|test)", RegexOption.IGNORE_CASE).find(text)
        val rate = rateMatch?.groupValues?.get(1)?.toIntOrNull() ?: fair.ideal

        // 5. Phone (10-digit Indian mobile)
        val phone = Regex("\\b([6-9]\\d{9})\\b").find(text)?.groupValues?.get(1).orEmpty()

        // 6. City
        var city = knownCities.firstOrNull { lower.contains(it.lowercase()) }.orEmpty()
        if (city == "Bangalore") city = "Bengaluru"
        if (city.isEmpty()) {
            city = Regex("\\bin\\s+([A-Z][a-zA-Z]+)").find(text)?.groupValues?.get(1).orEmpty()
        }

        // 7. Languages
        val languages = knownLanguages.filter { lower.contains(it.lowercase()) }
            .ifEmpty { listOf("Hindi", "English") }

        // 8. Skills extraction + sensible fallbacks
        val skills = mutableListOf<String>()
        for (kw in detectedTrade.keywords) {
            if (kw in genericTradeWords) continue
            if (lower.contains(kw)) {
                val pretty = kw.split(' ').joinToString(" ") { w -> w.replaceFirstChar { it.titlecase() } }
                if (pretty !in skills) skills += pretty
            }
        }
        if (customTrade.isNotBlank() && customTrade !in skills) {
            skills += customTrade
        }
        if (lower.contains("home service") || lower.contains("home visit")) {
            skills += "Home Visit"
        }
        if (skills.size < 3) {
            for (fb in defaultSkillsFor(detectedTrade)) {
                if (fb !in skills && skills.size < 4) skills += fb
            }
        }

        val roleLabel = if (detectedTrade == Trade.OTHER && customTrade.isNotBlank()) customTrade
        else "${detectedTrade.displayName.lowercase()} (${detectedTrade.hindiName})"
        val cityPhrase = if (city.isNotBlank()) " in $city" else ""
        val bio = "Skilled $roleLabel$cityPhrase " +
            "with $yearsExp years of hands-on experience in ${skills.take(3).joinToString(", ").lowercase()}. " +
            "Honest ₹$rate/${fair.unit} pricing and reliable finish."

        val displaySummaryRole = if (detectedTrade == Trade.OTHER && customTrade.isNotBlank()) customTrade
        else detectedTrade.displayName
        val summaryNote = buildString {
            append("Detected ${detectedTrade.emoji} $displaySummaryRole, ${yearsExp}y exp, ₹$rate/${fair.unit}")
            if (city.isNotBlank()) append(", $city")
            if (phone.isNotBlank()) append(", phone linked")
        }

        return ParsedProfileDraft(
            name = name,
            trade = detectedTrade,
            customTrade = customTrade,
            city = city,
            yearsExp = yearsExp,
            rate = rate,
            phone = phone,
            languages = languages,
            skills = skills.take(5),
            bio = bio,
            summaryNote = summaryNote
        )
    }

    fun rankWorkers(
        query: String,
        workers: List<WorkerProfile>,
        tradeFilter: Trade?
    ): List<IqMatchResult> {
        val q = query.trim().lowercase()
        val budgetMatch =
            Regex("(?:under|below|max|<=|₹)\\s*(\\d{2,5})", RegexOption.IGNORE_CASE).find(q)
                ?: Regex("(\\d{3,5})\\s*(?:rs|inr|₹)", RegexOption.IGNORE_CASE).find(q)
        val maxBudget = budgetMatch?.groupValues?.get(1)?.toIntOrNull()

        val tokens = q.replace(Regex("[^a-z0-9\\s]"), " ")
            .split(Regex("\\s+"))
            .filter { it.length >= 2 && it !in stopWords }

        return workers
            .filter { tradeFilter == null || it.trade == tradeFilter }
            .map { worker ->
                val tr = worker.trade
                val iq = computeProfileIq(worker).score
                var raw = 54.0 + worker.rating * 5.0 +
                    (if (worker.availableNow) 6.0 else 0.0) +
                    (if (worker.verified) 4.0 else 0.0) +
                    iq * 0.08
                val reasons = mutableListOf<String>()

                if (q.isNotEmpty()) {
                    val customLower = worker.customTrade.trim().lowercase()
                    val haystack = listOf(
                        worker.name,
                        tr.displayName,
                        tr.hindiName,
                        worker.customTrade,
                        worker.city,
                        worker.area,
                        worker.craftCategory,
                        worker.skills.joinToString(" "),
                        worker.repairTypes.joinToString(" "),
                        worker.serviceModes.joinToString(" "),
                        if (worker.acceptsRepair) "repair fix maintenance mending service" else "",
                        worker.bio,
                        worker.languages.joinToString(" ")
                    ).joinToString(" ").lowercase()

                    val customTradeMatched = tr == Trade.OTHER && customLower.length >= 2 &&
                        (q.contains(customLower) || tokens.any { it.length >= 3 && customLower.contains(it) })
                    val tradeMatched = customTradeMatched || tr.keywords.any { q.contains(it) }
                    if (tradeMatched) {
                        raw += 22.0
                        reasons += "${worker.tradeLabel()} match"
                    }

                    var hits = 0.0
                    for (tok in tokens) {
                        if (haystack.contains(tok)) {
                            hits += 1.0
                            if (worker.city.lowercase().contains(tok)) {
                                reasons += "In ${worker.city}"
                            }
                        } else if (tr.keywords.any { it.contains(tok) }) {
                            hits += 0.6
                        }
                    }

                    if (hits > 0.0) {
                        raw += min(24.0, hits * 8.0)
                        if (reasons.none { it.contains("match") }) {
                            reasons += "${ceil(hits).toInt()} keyword match"
                        }
                    } else if (!tradeMatched && maxBudget == null) {
                        raw -= 28.0
                    }
                }

                if (maxBudget != null) {
                    if (worker.rate <= maxBudget) {
                        raw += 14.0
                        reasons += "Within ₹$maxBudget"
                    } else {
                        raw -= 20.0
                    }
                }

                if (worker.availableNow && reasons.size < 3) reasons += "Available today"
                if (!worker.helpedBy.isNullOrBlank() && reasons.size < 3) reasons += "Community verified"

                val pct = max(42, min(99, raw.roundToInt()))
                IqMatchResult(
                    worker = worker,
                    matchPct = pct,
                    profileIq = iq,
                    reasons = reasons.distinct().take(3)
                )
            }
            .sortedByDescending { it.matchPct }
    }

    /**
     * AI Bulk Contact Extractor: parses pasted WhatsApp lists, directory snippets, or
     * voice transcripts containing one or more artisan/worker entries (name, trade/craft,
     * locality, and phone number). Supports Srinagar craft keywords such as pashmina,
     * sozni, kani, carpet, handloom, papier-mache, walnut wood, and copperware.
     */
    fun parseBulkArtisanContacts(
        rawText: String,
        defaultCity: String = "Srinagar",
        helpedBy: String = "AI Artisan Importer"
    ): List<WorkerProfile> {
        val craftHints = mapOf(
            Trade.TAILOR to listOf("pashmina", "sozni", "kani", "shawl", "carpet", "handloom", "embroidery", "aari", "tilla", "weaver", "kashida", "namda", "crewel"),
            Trade.CARPENTER to listOf("walnut", "wood carving", "khatamband", "pinjrakari", "artisan wood", "furniture"),
            Trade.PAINTER to listOf("papier", "paper mache", "mache", "naqashi", "lacquer"),
            Trade.MECHANIC to listOf("copper", "copperware", "trami", "samovar", "metalwork", "brass", "welder")
        )
        val lines = rawText
            .split(Regex("[\\n;]+"))
            .map { it.trim().trimStart('-', '*', '•', '1', '2', '3', '4', '5', '6', '7', '8', '9', '0', '.', ')').trim() }
            .filter { it.length >= 10 }

        val phoneRegex = Regex("(\\+?91[\\s-]?)?(0\\d{3,4}[\\s-]?\\d{6,7}|[6-9]\\d{9})")
        val seenPhones = mutableSetOf<String>()
        val results = mutableListOf<WorkerProfile>()

        lines.forEachIndexed { idx, line ->
            val phoneMatch = phoneRegex.find(line) ?: return@forEachIndexed
            val cleanPhone = phoneMatch.value.filter(Char::isDigit).let { d ->
                when {
                    d.length > 10 && d.startsWith("91") -> d.takeLast(10)
                    else -> d.take(15)
                }
            }
            if (cleanPhone.length < 7 || !seenPhones.add(cleanPhone)) return@forEachIndexed

            val withoutPhone = line.replace(phoneMatch.value, " ").replace(Regex("\\s+"), " ").trim(' ', ',', '-', ':', '|')
            val baseDraft = parseNaturalProfileInput(withoutPhone)
            val lower = withoutPhone.lowercase()

            val craftTrade = craftHints.entries.firstOrNull { (_, kws) ->
                kws.any { lower.contains(it) }
            }?.key
            val trade = craftTrade ?: baseDraft.trade
            val customTrade = if (trade == Trade.OTHER) baseDraft.customTrade.ifBlank { "Local Artisan" } else ""
            val city = baseDraft.city.ifBlank { defaultCity }
            val safeName = baseDraft.name
                .replace(Regex("[^A-Za-z .'-]"), "")
                .trim()
                .take(100)
                .ifBlank {
                    withoutPhone.split(',', '-', '|', ':')
                        .firstOrNull()
                        ?.trim()
                        ?.take(60)
                        ?.ifBlank { "Srinagar Artisan ${idx + 1}" }
                        ?: "Srinagar Artisan ${idx + 1}"
                }

            val craftSkills = craftHints[trade]
                ?.filter { lower.contains(it) }
                ?.map { it.replaceFirstChar { c -> c.titlecase() } }
                .orEmpty()
            val mergedSkills = (craftSkills + baseDraft.skills).distinct().take(5)
            val langs = if (city.equals("Srinagar", true) || lower.contains("kashmir")) {
                (listOf("Kashmiri", "Urdu") + baseDraft.languages).distinct().take(4)
            } else {
                baseDraft.languages
            }
            val area = if (lower.contains("nowshera")) "Nowshera"
            else if (lower.contains("hazratbal")) "Hazratbal"
            else if (lower.contains("lal chowk")) "Lal Chowk"
            else if (lower.contains("rajbagh")) "Rajbagh"
            else if (lower.contains("bemina")) "Bemina"
            else if (lower.contains("dalgate")) "Dalgate"
            else if (lower.contains("solina")) "Solina"
            else "Srinagar Craft Hub"

            results += WorkerProfile(
                id = "w_ai_draft_${idx}_$cleanPhone",
                name = safeName,
                trade = trade,
                customTrade = customTrade,
                city = city,
                area = area,
                yearsExp = baseDraft.yearsExp,
                rate = baseDraft.rate,
                phone = cleanPhone,
                languages = langs,
                skills = mergedSkills,
                bio = "Added via DOH MAZOOR AI from: \"${withoutPhone.take(180)}\". Confirm rate & timing directly by phone.",
                availableNow = true,
                verified = false,
                rating = 0.0,
                jobsDone = 0,
                responseMins = 15,
                helpedBy = helpedBy,
                createdByUser = true
            )
        }
        return results
    }

    fun formatShareCard(worker: WorkerProfile): String {
        val iq = computeProfileIq(worker).score
        val tr = worker.trade
        val roleLine = if (tr == Trade.OTHER && worker.customTrade.isNotBlank()) {
            worker.customTrade.trim()
        } else {
            "${tr.displayName} (${tr.hindiName})"
        }
        return buildString {
            appendLine("DOH MAZOOR Digital Worker Card")
            appendLine("${worker.name} — $roleLine")
            if (worker.craftCategory.isNotBlank()) appendLine("Craft: ${worker.craftCategory}")
            val locationLine = if (worker.area.isNotBlank() && worker.area != "Local Area") {
                "${worker.area}, ${worker.city}"
            } else {
                worker.city
            }
            appendLine("$locationLine | ${worker.yearsExp} yrs exp | ₹${worker.rate}/${tr.unit}")
            appendLine("Phone: ${worker.phone}")
            appendLine("Skills: ${worker.skills.joinToString(", ")}")
            if (worker.acceptsRepair) {
                val repairList = worker.repairTypes.joinToString(", ").ifBlank { "General Repair" }
                appendLine("Repairs Accepted: $repairList")
            }
            if (worker.serviceModes.isNotEmpty()) appendLine("Service: ${worker.serviceModes.joinToString(", ")}")
            if (worker.workingHours.isNotBlank()) appendLine("Hours: ${worker.workingHours}")
            if (!worker.helpedBy.isNullOrBlank()) appendLine("Helped by: ${worker.helpedBy}")
            appendLine("Profile IQ: $iq/100")
            appendLine("Get DOH MAZOOR: ${com.dohmazoor.app.share.AppShareHelper.APP_DOWNLOAD_URL}")
            append("Help: hanaanmeer78@gmail.com | +919622470351")
        }
    }

    val quickCities = listOf(
        "Srinagar", "Anantnag", "Baramulla", "Budgam", "Pulwama",
        "Sopore", "Pampore", "Ganderbal", "Kupwara", "Jammu", "Delhi", "Jaipur"
    )

    val kashmirAreas = listOf(
        "Lal Chowk", "Nowshera", "Hazratbal", "Rajbagh", "Bemina",
        "Dalgate", "Solina", "Nawakadal", "Soura", "Chanapora", "Rainawari"
    )

    val craftCategories = listOf(
        "Pashmina & Sozni",
        "Carpet & Handloom",
        "Walnut Wood Carving",
        "Papier-Mâché",
        "Copperware / Trami",
        "Kani & Shawl Weaving",
        "Aari & Tilla Embroidery",
        "Construction & Masonry",
        "Electrical & Appliances",
        "Plumbing & Sanitary",
        "Furniture & Woodwork",
        "Painting & Waterproofing",
        "Tailoring & Alteration",
        "Auto & Bike Repair",
        "Grooming & Salon"
    )

    val serviceModeOptions = listOf(
        "Home Visit",
        "Workshop / Shop",
        "Emergency 24×7",
        "Site Contract",
        "Custom Order",
        "Pickup & Drop"
    )

    val workingDaysOptions = listOf(
        "All Days",
        "Mon–Sat",
        "Weekdays",
        "Weekends Only"
    )

    val workingHoursOptions = listOf(
        "9 AM – 6 PM",
        "Morning 7–12",
        "Day 10–7",
        "Evening 4–9",
        "24×7 Emergency"
    )

    val serviceRadiusOptions = listOf(
        "Local Area",
        "Within 5 km",
        "Within 15 km",
        "Full City",
        "Across Kashmir"
    )

    val languageOptions = listOf(
        "Kashmiri", "Urdu", "Hindi", "English", "Punjabi",
        "Marathi", "Bengali", "Tamil", "Telugu", "Gujarati"
    )

    val approvalChannelOptions = listOf("WhatsApp", "SMS", "Call")

    val bookingUrgencyOptions = listOf("Normal", "Same Day", "Urgent / Emergency")

    val bookingTypeOptions = listOf("Service", "Repair", "Emergency Repair", "Custom Order")

    val allRepairCategories = listOf(
        "Shawl / Carpet Repair",
        "Garment / Alteration Repair",
        "Electrical / Wiring Fix",
        "Appliance / Inverter Fix",
        "Plumbing / Leak Repair",
        "Geyser / Motor Repair",
        "Furniture / Door / Lock Repair",
        "Wood / Carving Restoration",
        "Wall / Tile / Plaster Repair",
        "Seepage / Paint Touch-up",
        "Copperware / Metal Repair",
        "Bike / Car Breakdown Repair",
        "Emergency Home Repair"
    )

    fun tradeSkillPresets(trade: Trade): List<String> = when (trade) {
        Trade.MASON -> listOf("Brick Work", "Marble & Tiles", "Plastering", "Bathroom Renovation", "Flooring", "Waterproofing", "Concrete Roof", "Repair & Patching")
        Trade.BARBER -> listOf("Haircut & Fade", "Beard Trim", "Wedding Grooming", "Home Visit", "Facial & Cleanup", "Head Massage", "Kids Cut")
        Trade.ELECTRICIAN -> listOf("House Wiring", "MCB & Short Circuit", "Fan & Light", "Inverter & UPS", "AC Point", "Earthing", "Geyser Wiring", "24×7 Fault Fix")
        Trade.PLUMBER -> listOf("Pipe Leak Fix", "Bathroom Fittings", "Water Tank", "Motor & Pump", "Geyser Fitting", "Drain Unclog", "Sanitary Install", "Emergency Leak")
        Trade.CARPENTER -> listOf("Walnut Wood Carving", "Khatamband", "Door & Locks", "Modular Kitchen", "Wardrobe & Bed", "Furniture Repair", "Hinges & Polish", "Pinjrakari")
        Trade.PAINTER -> listOf("Interior Paint", "Exterior Weatherproof", "Wall Putty", "Seepage Fix", "Papier-Mâché", "Naqashi Work", "Wood Polish", "Texture Wall")
        Trade.TAILOR -> listOf("Pashmina & Sozni", "Kani Shawl", "Aari & Tilla", "Carpet Weaving", "Bridal Blouse", "Suit Fitting", "Alterations", "Shawl Darning/Repair")
        Trade.MECHANIC -> listOf("Copperware / Trami", "Samovar Repair", "Bike Service", "Car Servicing", "Puncture & Tyre", "Engine & Clutch", "Battery Jump", "Breakdown Rescue")
        Trade.TEACHER -> listOf("Home Tuition", "Math & Science", "Board Exam Prep", "NEET / JEE", "English & Spoken", "Urdu / Kashmiri", "Online Classes")
        Trade.CYBER_SECURITY -> listOf("VAPT & Audit", "Wi-Fi Security", "Device Hardening", "Phishing Defense", "Network Firewall", "Incident Response", "Privacy Setup")
        Trade.LAB_TECHNICIAN -> listOf("Blood Sample Home", "CBC & Sugar Test", "Pathology Lab", "Equipment Calibration", "Biochemistry", "ECG / Vitals", "Quick Reports")
        Trade.OTHER -> listOf("Home Visit", "Consultation", "Custom Service", "On-Demand Help", "Maintenance", "Emergency Support")
    }

    fun repairTypeOptions(trade: Trade): List<String> = when (trade) {
        Trade.MASON -> listOf("Wall / Tile / Plaster Repair", "Crack & Seepage Patch", "Floor Relaying", "Emergency Home Repair")
        Trade.BARBER -> listOf("Quick Home Visit", "Grooming Correction", "Trimmer Service")
        Trade.ELECTRICIAN -> listOf("Electrical / Wiring Fix", "Appliance / Inverter Fix", "Short Circuit Rescue", "Emergency Home Repair")
        Trade.PLUMBER -> listOf("Plumbing / Leak Repair", "Geyser / Motor Repair", "Drain & Flush Fix", "Emergency Home Repair")
        Trade.CARPENTER -> listOf("Furniture / Door / Lock Repair", "Wood / Carving Restoration", "Hinge & Drawer Fix", "Window Glass/Frame")
        Trade.PAINTER -> listOf("Seepage / Paint Touch-up", "Crack Putty Fix", "Wood Polish Restore", "Papier-Mâché Restoration")
        Trade.TAILOR -> listOf("Shawl / Carpet Repair", "Garment / Alteration Repair", "Zip & Button Fix", "Tear Darning / Rafu")
        Trade.MECHANIC -> listOf("Bike / Car Breakdown Repair", "Copperware / Metal Repair", "Battery & Brake Fix", "Emergency Home Repair")
        Trade.TEACHER -> listOf("Exam Revision Help", "Doubt Clearing Session", "Assignment Support")
        Trade.CYBER_SECURITY -> listOf("Hacked Account Recovery", "Malware Cleanup", "Network Security Fix", "Emergency Home Repair")
        Trade.LAB_TECHNICIAN -> listOf("Lab Instrument Repair", "Equipment Calibration", "Re-test / Home Collection")
        Trade.OTHER -> listOf("Emergency Home Repair", "General Maintenance", "Custom Fix / Service")
    }

    fun buildBioTemplate(
        style: String,
        trade: Trade,
        city: String,
        area: String,
        yearsExp: Int,
        rate: Int,
        craftCategory: String,
        acceptsRepair: Boolean,
        ownTools: Boolean,
        offersWarranty: Boolean
    ): String {
        val place = when {
            area.isNotBlank() && area != "Local Area" && city.isNotBlank() -> "$area, $city"
            city.isNotBlank() -> city
            else -> "Kashmir"
        }
        val craftBit = if (craftCategory.isNotBlank()) " specializing in $craftCategory" else ""
        val repairBit = if (acceptsRepair) " Available for repair & maintenance bookings." else ""
        val trustBit = buildList {
            if (ownTools) add("brings own tools")
            if (offersWarranty) add("offers work warranty")
        }.joinToString(" and ").let { if (it.isNotBlank()) " Always $it." else "" }
        return when (style) {
            "Repair Specialist" -> "Dedicated ${trade.displayName.lowercase()} repair specialist in $place$craftBit with $yearsExp yrs experience. Quick diagnostics and honest ₹$rate/${trade.unit} rates.$repairBit$trustBit"
            "Master Artisan" -> "Master ${trade.displayName.lowercase()} artisan from $place$craftBit ($yearsExp+ yrs experience). Known for fine finishing, fair ₹$rate/${trade.unit} pricing, and on-time delivery.$repairBit$trustBit"
            "Fast Home Service" -> "Reliable home-visit ${trade.displayName.lowercase()} serving $place$craftBit. $yearsExp yrs experience, fast booking approval, transparent ₹$rate/${trade.unit} rate.$repairBit$trustBit"
            else -> "Trusted local ${trade.displayName.lowercase()} (${trade.hindiName}) in $place$craftBit with $yearsExp years hands-on experience. Honest ₹$rate/${trade.unit} pricing and dependable finish.$repairBit$trustBit"
        }
    }

    private fun roundToTen(value: Double): Int = ((value / 10.0).roundToInt() * 10).coerceAtLeast(100)

    private fun defaultSkillsFor(trade: Trade): List<String> = when (trade) {
        Trade.MASON -> listOf("Brick Work", "Tile Fitting", "Plaster & Finish")
        Trade.BARBER -> listOf("Haircut & Styling", "Beard Trim", "Sanitized Tools")
        Trade.ELECTRICIAN -> listOf("Home Wiring", "MCB Diagnostics", "Appliance Setup")
        Trade.PLUMBER -> listOf("Leak Repair", "Bathroom Fittings", "Water Tank Fix")
        Trade.CARPENTER -> listOf("Door & Locks", "Furniture Repair", "Custom Woodwork")
        Trade.PAINTER -> listOf("Interior Paint", "Wall Putty", "Clean Finish")
        Trade.TAILOR -> listOf("Custom Fitting", "Alterations", "Festive Wear")
        Trade.MECHANIC -> listOf("Quick Service", "Breakdown Rescue", "Diagnostics")
        Trade.TEACHER -> listOf("Home Tuition", "Concept Clarity", "Exam Prep")
        Trade.CYBER_SECURITY -> listOf("Security Audit", "Network Defense", "Online Safety")
        Trade.LAB_TECHNICIAN -> listOf("Sample Collection", "Pathology Testing", "Accurate Reports")
        Trade.OTHER -> listOf("Reliable Service", "Experienced Specialist", "On-Time Work")
    }
}
