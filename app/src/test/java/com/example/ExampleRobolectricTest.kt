package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.billing.BlexyonBillingManager
import com.example.localization.AppLanguage
import com.example.localization.BlexyonStrings
import com.example.localization.BlexyonTemplates
import com.example.model.RadarCategory
import com.example.model.SubscriptionTier
import com.example.model.ThemeMode
import com.example.widget.BlexyonWidgetProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read app name and database id from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Blexyon", appName)
        assertEquals(
            "ai-studio-android-blexyon-f10f0894-5a8f-449c-807a-e2ddf3f627ff",
            context.getString(R.string.firestore_database_id)
        )
    }

    @Test
    fun `all 7 languages have complete non-blank strings and proper RTL flag`() {
        AppLanguage.entries.forEach { lang ->
            val s = BlexyonStrings.forLanguage(lang)
            assertTrue("${lang.code} appName", s.appName.isNotBlank())
            assertTrue("${lang.code} subscribePlanCta", s.subscribePlanCta.isNotBlank())
            assertTrue("${lang.code} restorePurchasesCta", s.restorePurchasesCta.isNotBlank())
            assertTrue("${lang.code} billingUnavailableMsg", s.billingUnavailableMsg.isNotBlank())
            assertTrue("${lang.code} purchaseVerifiedMsg", s.purchaseVerifiedMsg.isNotBlank())
            assertTrue("${lang.code} widgetEmptyTitle", s.widgetEmptyTitle.isNotBlank())
            assertTrue("${lang.code} widgetEmptySubtitle", s.widgetEmptySubtitle.isNotBlank())
            assertTrue("${lang.code} widgetUnreadSuffix", s.widgetUnreadSuffix.isNotBlank())
            assertTrue("${lang.code} actionFailedMsg", s.actionFailedMsg.isNotBlank())
            assertEquals("${lang.code} freeFeatures count", 4, s.freeFeatures.size)
            assertEquals("${lang.code} proFeatures count", 5, s.proFeatures.size)
            assertEquals("${lang.code} maxFeatures count", 5, s.maxFeatures.size)
        }
        assertTrue(AppLanguage.AR.isRtl)
        AppLanguage.entries.filter { it != AppLanguage.AR }.forEach { lang ->
            assertFalse("${lang.code} should be LTR", lang.isRtl)
        }
    }

    @Test
    fun `all 7 languages have 12 natively translated templates`() {
        val enPrompts = BlexyonTemplates.forLanguage(AppLanguage.EN).map { it.prompt }
        AppLanguage.entries.forEach { lang ->
            val items = BlexyonTemplates.forLanguage(lang)
            assertEquals("${lang.code} templates count", 12, items.size)
            items.forEach { item ->
                assertTrue("${lang.code}/${item.id} title", item.title.isNotBlank())
                assertTrue("${lang.code}/${item.id} prompt", item.prompt.isNotBlank())
                assertTrue("${lang.code}/${item.id} include", item.includeCriteria.isNotBlank())
                assertTrue("${lang.code}/${item.id} exclude", item.excludeCriteria.isNotBlank())
            }
            if (lang != AppLanguage.EN) {
                assertNotEquals(
                    "${lang.code} prompts must not stay untranslated English",
                    enPrompts,
                    items.map { it.prompt }
                )
            }
        }
    }

    @Test
    fun `model wire parsing and billing SKUs match backend contracts`() {
        assertEquals(SubscriptionTier.FREE, SubscriptionTier.fromWire(null))
        assertEquals(SubscriptionTier.PRO, SubscriptionTier.fromWire("pro"))
        assertEquals(SubscriptionTier.MAX, SubscriptionTier.fromWire("max"))
        assertEquals(RadarCategory.TECH, RadarCategory.fromWire("tech"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromWire("system"))
        assertEquals(
            "com.eiqazapp.blexyon.ACTION_REFRESH_WIDGET",
            BlexyonWidgetProvider.ACTION_REFRESH_WIDGET
        )
        assertEquals(
            setOf(
                "blexyon_pro_monthly",
                "blexyon_pro_yearly",
                "blexyon_max_monthly",
                "blexyon_max_yearly"
            ),
            BlexyonBillingManager.ALL_SUBSCRIPTION_SKUS.toSet()
        )
    }
}
