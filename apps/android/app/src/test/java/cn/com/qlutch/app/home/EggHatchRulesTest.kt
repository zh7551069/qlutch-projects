package cn.com.qlutch.app.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EggHatchRulesTest {
    @Test
    fun tapAdvancesByThird() {
        assertEquals(1f / 3f, EggHatchRules.afterTap(0f), 1e-5f)
        assertEquals(2f / 3f, EggHatchRules.afterTap(1f / 3f), 1e-5f)
        assertEquals(1f, EggHatchRules.afterTap(2f / 3f), 1e-5f)
        assertEquals(1f, EggHatchRules.afterTap(1f), 1e-5f)
    }

    @Test
    fun tiersFollowProgress() {
        assertEquals(EggHatchRules.CrackTier.Intact, EggHatchRules.tier(0f))
        assertEquals(EggHatchRules.CrackTier.Light, EggHatchRules.tier(0.2f))
        assertEquals(EggHatchRules.CrackTier.Heavy, EggHatchRules.tier(0.5f))
        assertEquals(EggHatchRules.CrackTier.Heaviest, EggHatchRules.tier(0.8f))
        assertEquals(EggHatchRules.CrackTier.Broken, EggHatchRules.tier(1f))
    }

    @Test
    fun advanceSoundSkipsTapWhenCracking() {
        assertEquals(
            "egg-crack-1-light",
            EggHatchRules.advanceSound(EggHatchRules.CrackTier.Intact, EggHatchRules.CrackTier.Light),
        )
        assertEquals(
            "egg-break-100",
            EggHatchRules.advanceSound(EggHatchRules.CrackTier.Heaviest, EggHatchRules.CrackTier.Broken),
        )
        assertEquals(
            "egg-tap",
            EggHatchRules.advanceSound(EggHatchRules.CrackTier.Light, EggHatchRules.CrackTier.Light),
        )
    }

    @Test
    fun catalogHasThirty() {
        assertEquals(30, MonsterCatalog.all().size)
        assertEquals("小狮仔", MonsterCatalog.all().first().nameZh)
        assertEquals("小章鱼", MonsterCatalog.all().last().nameZh)
        assertEquals("xp_bonus", MonsterCatalog.all()[0].bonusKind)
        assertEquals("streak_xp", MonsterCatalog.all()[1].bonusKind)
    }
}
