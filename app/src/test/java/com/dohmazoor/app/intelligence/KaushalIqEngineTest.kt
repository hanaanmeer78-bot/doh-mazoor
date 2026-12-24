package com.dohmazoor.app.intelligence

import com.dohmazoor.app.model.Trade
import com.dohmazoor.app.model.WorkerProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KaushalIqEngineTest {

    @Test
    fun parsesHindiAndEnglishMasonProfile() {
        val draft = KaushalIqEngine.parseNaturalProfileInput(
            "Ramesh Kumar, rajmistri mason in Jaipur, 12 years exp, ₹900/day, Hindi, marble tile expert, 9829012345"
        )
        assertEquals("Ramesh Kumar", draft.name)
        assertEquals(Trade.MASON, draft.trade)
        assertEquals("Jaipur", draft.city)
        assertEquals(12, draft.yearsExp)
        assertEquals(900, draft.rate)
        assertEquals("9829012345", draft.phone)
        assertTrue(draft.bio.contains("mason", ignoreCase = true))
    }

    @Test
    fun parsesBarberNaiProfile() {
        val draft = KaushalIqEngine.parseNaturalProfileInput(
            "Imran Ali, nai in Lucknow, 9 yrs exp, ₹350/visit, wedding grooming fade home service, 9415022334"
        )
        assertEquals(Trade.BARBER, draft.trade)
        assertEquals("Lucknow", draft.city)
        assertEquals(9, draft.yearsExp)
        assertEquals(350, draft.rate)
    }

    @Test
    fun ranksMatchingMasonFirstForTileQuery() {
        val fixtures = listOf(
            WorkerProfile(
                id = "t1",
                name = "Test Mason",
                trade = Trade.MASON,
                city = "Jaipur",
                yearsExp = 10,
                rate = 900,
                phone = "9800000001",
                languages = listOf("Hindi"),
                skills = listOf("Bathroom Tiles", "Plaster"),
                bio = "Bathroom tile and brick work specialist.",
                availableNow = true,
                verified = true
            ),
            WorkerProfile(
                id = "t2",
                name = "Test Barber",
                trade = Trade.BARBER,
                city = "Lucknow",
                yearsExp = 8,
                rate = 350,
                phone = "9800000002",
                languages = listOf("Hindi"),
                skills = listOf("Haircut", "Beard"),
                bio = "Home haircut service.",
                availableNow = true,
                verified = true
            )
        )
        val results = KaushalIqEngine.rankWorkers(
            query = "mason for bathroom tiles under ₹1000",
            workers = fixtures,
            tradeFilter = null
        )
        assertTrue(results.isNotEmpty())
        assertEquals(Trade.MASON, results.first().worker.trade)
        assertTrue(results.first().matchPct >= 80)
    }

    @Test
    fun fairRateIncreasesWithExperience() {
        val junior = KaushalIqEngine.estimateFairRate(Trade.MASON, 1)
        val senior = KaushalIqEngine.estimateFairRate(Trade.MASON, 15)
        assertTrue(senior.ideal > junior.ideal)
        assertTrue(senior.min < senior.ideal && senior.ideal < senior.max)
    }

    @Test
    fun shareCardIncludesAppDownloadUrl() {
        val worker = WorkerProfile(
            id = "w1",
            name = "Bilal Ahmad",
            trade = Trade.ELECTRICIAN,
            city = "Srinagar",
            yearsExp = 7,
            rate = 650,
            phone = "9876543210",
            languages = listOf("Urdu", "Hindi"),
            skills = listOf("Home Wiring"),
            bio = "Srinagar electrician.",
            availableNow = true,
            verified = true
        )
        val card = KaushalIqEngine.formatShareCard(worker)
        assertTrue(card.contains(com.dohmazoor.app.share.AppShareHelper.APP_DOWNLOAD_URL))
        assertTrue(card.contains("Bilal Ahmad"))
    }

    @Test
    fun parsesTeacherCyberSecurityAndLabTechnicianProfiles() {
        val teacher = KaushalIqEngine.parseNaturalProfileInput(
            "Sana Mir, home tutor teacher in Srinagar, 6 yrs exp, ₹600/session, English Urdu, maths science, 9419022334"
        )
        assertEquals(Trade.TEACHER, teacher.trade)
        assertEquals(600, teacher.rate)

        val cyber = KaushalIqEngine.parseNaturalProfileInput(
            "Aamir Khan, cyber security specialist in Bengaluru, 5 yrs exp, ₹2000/job, network security pentest firewall, 9880011223"
        )
        assertEquals(Trade.CYBER_SECURITY, cyber.trade)
        assertEquals(2000, cyber.rate)

        val labTech = KaushalIqEngine.parseNaturalProfileInput(
            "Rohit Verma, lab technician in Delhi, 4 yrs exp, ₹700/visit, blood test pathology sample collection, 9811055667"
        )
        assertEquals(Trade.LAB_TECHNICIAN, labTech.trade)
        assertEquals(700, labTech.rate)
    }

    @Test
    fun parsesRanksAndFormatsCustomOtherTrade() {
        val draft = KaushalIqEngine.parseNaturalProfileInput(
            "Faisal Dar, Driver in Srinagar, 8 yrs exp, ₹800/day, Kashmiri Urdu, 9419077889"
        )
        assertEquals(Trade.OTHER, draft.trade)
        assertEquals("Driver", draft.customTrade)
        assertTrue(draft.bio.contains("Driver"))

        val driver = WorkerProfile(
            id = "w_custom_1",
            name = "Faisal Dar",
            trade = Trade.OTHER,
            customTrade = "Driver",
            city = "Srinagar",
            yearsExp = 8,
            rate = 800,
            phone = "9419077889",
            languages = listOf("Kashmiri", "Urdu"),
            skills = listOf("Airport Pickup", "Highway Driving"),
            bio = "Reliable private driver in Srinagar.",
            availableNow = true,
            verified = true
        )
        assertEquals("Driver", driver.tradeLabel())
        assertEquals("DRIVER", driver.tradeUpperLabel())

        val results = KaushalIqEngine.rankWorkers("driver Srinagar", listOf(driver), null)
        assertEquals(1, results.size)
        assertTrue(results.first().reasons.any { it.contains("Driver match") })

        val card = KaushalIqEngine.formatShareCard(driver)
        assertTrue(card.contains("Faisal Dar — Driver"))

        val missingCustomIq = KaushalIqEngine.computeProfileIq(
            name = "Faisal Dar",
            trade = Trade.OTHER,
            city = "Srinagar",
            yearsExp = 8,
            rate = 800,
            phone = "9419077889",
            languages = listOf("Urdu"),
            skills = listOf("Driving"),
            bio = "Experienced driver.",
            hasHelperOrVerified = true,
            customTrade = ""
        )
        assertTrue(missingCustomIq.tips.any { it.contains("custom trade", ignoreCase = true) })
    }
}
