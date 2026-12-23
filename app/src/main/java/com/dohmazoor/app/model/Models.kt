package com.dohmazoor.app.model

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

data class AdminReviewItem(
    val id: String,
    val authorId: String,
    val author: String,
    val stars: Int,
    val text: String
)

data class UserAccountSummary(
    val uid: String,
    val displayName: String,
    val contact: String,
    val authMethod: String,
    val savedCount: Int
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
    val ownerId: String = "",
    val photoBase64: String = "",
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
    val upiTxnRef: String = "",
    val customerId: String = "",
    val workerOwnerId: String = ""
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
