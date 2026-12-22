package com.kaushaliq.app.model

enum class Trade(
    val displayName: String,
    val hindiName: String,
    val emoji: String,
    val accentHex: Long,
    val baseRate: Int,
    val expStep: Int,
    val unit: String,
    val keywords: List<String>
) {
    MASON(
        displayName = "Mason",
        hindiName = "राजमिस्त्री",
        emoji = "🧱",
        accentHex = 0xFFEA580C,
        baseRate = 750,
        expStep = 42,
        unit = "day",
        keywords = listOf(
            "mason", "rajmistri", "mistri", "brick", "wall", "tile", "tiles",
            "plaster", "cement", "marble", "granite", "floor", "construction", "concrete", "bathroom"
        )
    ),
    BARBER(
        displayName = "Barber",
        hindiName = "नाई",
        emoji = "💈",
        accentHex = 0xFFDB2777,
        baseRate = 300,
        expStep = 22,
        unit = "visit",
        keywords = listOf(
            "barber", "nai", "hair", "haircut", "beard", "shave", "trim",
            "grooming", "salon", "wedding", "bridal", "facial", "massage", "fade"
        )
    ),
    ELECTRICIAN(
        displayName = "Electrician",
        hindiName = "बिजली मिस्त्री",
        emoji = "⚡",
        accentHex = 0xFFEAB308,
        baseRate = 500,
        expStep = 35,
        unit = "visit",
        keywords = listOf(
            "electrician", "electric", "bijli", "wiring", "wire", "fan", "switch",
            "mcb", "inverter", "ac", "spark", "short", "light", "socket", "power"
        )
    ),
    PLUMBER(
        displayName = "Plumber",
        hindiName = "प्लंबर",
        emoji = "🔧",
        accentHex = 0xFF0284C7,
        baseRate = 480,
        expStep = 32,
        unit = "visit",
        keywords = listOf(
            "plumber", "nal", "pipe", "leak", "tap", "drain", "toilet",
            "sink", "geyser", "motor", "tank", "water", "flush", "shower", "bathroom"
        )
    ),
    CARPENTER(
        displayName = "Carpenter",
        hindiName = "बढ़ई",
        emoji = "🪚",
        accentHex = 0xFFB45309,
        baseRate = 700,
        expStep = 38,
        unit = "day",
        keywords = listOf(
            "carpenter", "badhai", "wood", "door", "furniture", "bed", "wardrobe",
            "cupboard", "lock", "hinge", "plywood", "table", "window", "kitchen"
        )
    ),
    PAINTER(
        displayName = "Painter",
        hindiName = "पेंटर",
        emoji = "🎨",
        accentHex = 0xFF7C3AED,
        baseRate = 650,
        expStep = 30,
        unit = "day",
        keywords = listOf(
            "painter", "paint", "wall", "putty", "primer", "color", "texture",
            "waterproof", "damp", "seepage", "ceiling", "polish", "exterior"
        )
    ),
    TAILOR(
        displayName = "Tailor",
        hindiName = "दर्जी",
        emoji = "🧵",
        accentHex = 0xFF059669,
        baseRate = 350,
        expStep = 25,
        unit = "job",
        keywords = listOf(
            "tailor", "darzi", "stitch", "stitching", "blouse", "suit", "kurta",
            "alter", "alteration", "shirt", "pant", "dress", "saree", "wedding", "embroidery"
        )
    ),
    MECHANIC(
        displayName = "Mechanic",
        hindiName = "मैकेनिक",
        emoji = "🛠️",
        accentHex = 0xFF475569,
        baseRate = 450,
        expStep = 34,
        unit = "visit",
        keywords = listOf(
            "mechanic", "bike", "car", "scooter", "puncture", "brake", "engine",
            "oil", "battery", "service", "clutch", "tyre", "auto", "vehicle"
        )
    )
}

data class Review(
    val author: String,
    val stars: Int,
    val text: String
)

data class WorkerProfile(
    val id: String,
    val name: String,
    val trade: Trade,
    val city: String,
    val area: String = "Local Area",
    val yearsExp: Int,
    val rate: Int,
    val phone: String,
    val languages: List<String>,
    val skills: List<String>,
    val bio: String,
    val availableNow: Boolean = true,
    val verified: Boolean = false,
    val rating: Double = 5.0,
    val jobsDone: Int = 0,
    val responseMins: Int = 15,
    val helpedBy: String? = null,
    val createdByUser: Boolean = false,
    val reviews: List<Review> = emptyList()
)

data class BookingRequest(
    val id: String,
    val workerId: String,
    val workerName: String,
    val trade: Trade,
    val note: String,
    val budget: Int,
    val status: String,
    val createdAt: String,
    val platformFeeInr: Int = 2,
    val feeStatus: String = "Fee Pending",
    val upiTxnRef: String = ""
)

data class PriceBenchmark(
    val min: Int,
    val ideal: Int,
    val max: Int,
    val unit: String
)

data class RateAssessment(
    val label: String,
    val isFair: Boolean,
    val isUnderpriced: Boolean,
    val benchmark: PriceBenchmark
)

data class ProfileIqResult(
    val score: Int,
    val tips: List<String>
)

data class IqMatchResult(
    val worker: WorkerProfile,
    val matchPct: Int,
    val profileIq: Int,
    val reasons: List<String>
)

data class ParsedProfileDraft(
    val name: String,
    val trade: Trade,
    val city: String,
    val yearsExp: Int,
    val rate: Int,
    val phone: String,
    val languages: List<String>,
    val skills: List<String>,
    val bio: String,
    val summaryNote: String
)

object SampleData {
    val workers: List<WorkerProfile> = listOf(
        WorkerProfile(
            id = "w1",
            name = "Rajesh Verma",
            trade = Trade.MASON,
            city = "Jaipur",
            area = "Malviya Nagar",
            yearsExp = 14,
            rate = 950,
            phone = "9829112233",
            languages = listOf("Hindi", "Rajasthani"),
            skills = listOf("Tile Work", "Brick Walls", "Waterproof Plaster", "Marble Flooring"),
            bio = "Trusted rajmistri with 14 years completing home renovations, bathroom tile fittings, and durable boundary walls.",
            availableNow = true,
            verified = true,
            rating = 4.9,
            jobsDone = 186,
            responseMins = 12,
            helpedBy = "Ankit Sharma",
            reviews = listOf(
                Review("Meera S.", 5, "Retiled our full bathroom neatly in 3 days. Very punctual!"),
                Review("Vikas K.", 5, "Fair rate and rock-solid plaster work.")
            )
        ),
        WorkerProfile(
            id = "w2",
            name = "Salim Ansari",
            trade = Trade.BARBER,
            city = "Lucknow",
            area = "Gomti Nagar",
            yearsExp = 11,
            rate = 350,
            phone = "9415223344",
            languages = listOf("Hindi", "Urdu", "English"),
            skills = listOf("Fade Haircut", "Beard Styling", "Wedding Grooming", "Home Visit"),
            bio = "Experienced barber offering clean, hygienic home-visit haircuts, classic shaves, and wedding grooming packages.",
            availableNow = true,
            verified = true,
            rating = 4.8,
            jobsDone = 312,
            responseMins = 8,
            helpedBy = "Priya Tiwari",
            reviews = listOf(
                Review("Rohan M.", 5, "Lifesaver before my brother's wedding — super sharp fade!")
            )
        ),
        WorkerProfile(
            id = "w3",
            name = "Sandeep Nair",
            trade = Trade.ELECTRICIAN,
            city = "Bengaluru",
            area = "Indiranagar",
            yearsExp = 8,
            rate = 600,
            phone = "9845334455",
            languages = listOf("English", "Hindi", "Kannada"),
            skills = listOf("MCB & Wiring", "Inverter Setup", "Ceiling Fans", "Short-Circuit Fix"),
            bio = "Certified residential electrician specializing in urgent short-circuit diagnosis, inverters, and modular switches.",
            availableNow = true,
            verified = true,
            rating = 4.9,
            jobsDone = 240,
            responseMins = 10,
            reviews = listOf(
                Review("Deepak R.", 5, "Found our tripping MCB fault in 10 minutes.")
            )
        ),
        WorkerProfile(
            id = "w4",
            name = "Prakash Kulkarni",
            trade = Trade.PLUMBER,
            city = "Pune",
            area = "Kothrud",
            yearsExp = 10,
            rate = 550,
            phone = "9822445566",
            languages = listOf("Marathi", "Hindi"),
            skills = listOf("Pipe Leak Repair", "Geyser Install", "Tank Motor", "Bathroom Fittings"),
            bio = "Quick-response plumber solving hidden pipe leaks, jammed taps, tank motors, and bathroom fixtures.",
            availableNow = true,
            verified = true,
            rating = 4.7,
            jobsDone = 164,
            responseMins = 15,
            helpedBy = "Sneha Joshi",
            reviews = listOf(
                Review("Nikhil P.", 5, "Stopped our kitchen leak cleanly without breaking tiles.")
            )
        ),
        WorkerProfile(
            id = "w5",
            name = "Harpreet Singh",
            trade = Trade.CARPENTER,
            city = "Chandigarh",
            area = "Sector 22",
            yearsExp = 16,
            rate = 980,
            phone = "9814556677",
            languages = listOf("Punjabi", "Hindi", "English"),
            skills = listOf("Modular Kitchen", "Door & Locks", "Wardrobe Repair", "Custom Woodwork"),
            bio = "Master carpenter crafting sturdy doors, custom beds, smart lock installations, and modular cabinets.",
            availableNow = false,
            verified = true,
            rating = 4.9,
            jobsDone = 142,
            responseMins = 22
        ),
        WorkerProfile(
            id = "w6",
            name = "Sunita Devi",
            trade = Trade.TAILOR,
            city = "Patna",
            area = "Boring Road",
            yearsExp = 9,
            rate = 380,
            phone = "9431667788",
            languages = listOf("Hindi", "Bhojpuri"),
            skills = listOf("Bridal Blouse", "Suit Stitching", "Quick Alteration", "Saree Fall"),
            bio = "Detail-focused tailor known for perfect-fit designer blouses, festive kurtas, and same-day alterations.",
            availableNow = true,
            verified = true,
            rating = 4.9,
            jobsDone = 289,
            responseMins = 14,
            helpedBy = "Ankit Sharma"
        ),
        WorkerProfile(
            id = "w7",
            name = "Manoj Yadav",
            trade = Trade.PAINTER,
            city = "Hyderabad",
            area = "Madhapur",
            yearsExp = 7,
            rate = 720,
            phone = "9848778899",
            languages = listOf("Hindi", "Telugu"),
            skills = listOf("Interior Paint", "Damp Waterproofing", "Wall Putty", "Texture Finish"),
            bio = "Neat interior and exterior painter with moisture-proofing expertise and clean masking habits.",
            availableNow = true,
            verified = false,
            rating = 4.6,
            jobsDone = 91,
            responseMins = 25,
            helpedBy = "Karthik M."
        ),
        WorkerProfile(
            id = "w8",
            name = "Arjun Pawar",
            trade = Trade.MECHANIC,
            city = "Mumbai",
            area = "Andheri West",
            yearsExp = 6,
            rate = 480,
            phone = "9820889900",
            languages = listOf("Marathi", "Hindi", "English"),
            skills = listOf("Two-Wheeler Service", "Puncture & Tyre", "Battery Jump", "Brake Fix"),
            bio = "Doorstep bike & scooter mechanic for breakdown rescue, brake tuning, and oil service.",
            availableNow = true,
            verified = true,
            rating = 4.8,
            jobsDone = 205,
            responseMins = 9
        )
    )

    val initialBookings: List<BookingRequest> = listOf(
        BookingRequest(
            id = "b1",
            workerId = "w2",
            workerName = "Salim Ansari",
            trade = Trade.BARBER,
            note = "Home haircut & beard trim — Saturday morning",
            budget = 350,
            status = "Confirmed",
            createdAt = "Today"
        )
    )
}
