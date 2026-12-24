package com.dohmazoor.app.intelligence

import com.dohmazoor.app.model.Trade
import com.dohmazoor.app.model.WorkerProfile
import org.junit.Assert.assertTrue
import org.junit.Test

class ArtisanRepairOptionsTest {

    @Test
    fun rankWorkersFindsRepairAndCraftCategoryMatches() {
        val shawlArtisan = WorkerProfile(
            id = "w_shawl",
            name = "Fayaz Ahmad",
            trade = Trade.TAILOR,
            city = "Srinagar",
            area = "Nowshera",
            yearsExp = 15,
            rate = 900,
            phone = "9419012345",
            languages = listOf("Kashmiri", "Urdu"),
            skills = listOf("Sozni", "Rafu"),
            bio = "Expert shawl artisan.",
            craftCategory = "Pashmina & Sozni",
            acceptsRepair = true,
            repairTypes = listOf("Shawl / Carpet Repair"),
            serviceModes = listOf("Home Visit", "Pickup & Drop"),
            offersWarranty = true
        )
        val nonRepairWorker = WorkerProfile(
            id = "w_other",
            name = "Imran Khan",
            trade = Trade.BARBER,
            city = "Srinagar",
            yearsExp = 4,
            rate = 300,
            phone = "9906099999",
            languages = listOf("Urdu"),
            skills = listOf("Haircut"),
            bio = "Regular salon haircut.",
            acceptsRepair = false
        )

        val repairMatches = KaushalIqEngine.rankWorkers(
            query = "pashmina shawl repair",
            workers = listOf(nonRepairWorker, shawlArtisan),
            tradeFilter = null
        )
        assertTrue(repairMatches.first().worker.id == "w_shawl")

        val shareCard = KaushalIqEngine.formatShareCard(shawlArtisan)
        assertTrue(shareCard.contains("Pashmina & Sozni"))
        assertTrue(shareCard.contains("Repairs Accepted"))
        assertTrue(shareCard.contains("Nowshera, Srinagar"))
    }

    @Test
    fun bioTemplateIncludesCraftRepairAndTrustDetails() {
        val bio = KaushalIqEngine.buildBioTemplate(
            style = "Repair Specialist",
            trade = Trade.ELECTRICIAN,
            city = "Srinagar",
            area = "Rajbagh",
            yearsExp = 8,
            rate = 600,
            craftCategory = "Electrical & Appliances",
            acceptsRepair = true,
            ownTools = true,
            offersWarranty = true
        )
        assertTrue(bio.contains("Rajbagh, Srinagar"))
        assertTrue(bio.contains("Electrical & Appliances"))
        assertTrue(bio.contains("repair"))
        assertTrue(bio.contains("warranty"))
    }
}
