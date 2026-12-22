package com.dohmazoor.app.intelligence

import com.dohmazoor.app.model.SampleData
import com.dohmazoor.app.model.Trade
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
        val results = KaushalIqEngine.rankWorkers(
            query = "mason for bathroom tiles under ₹1000",
            workers = SampleData.workers,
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
}
