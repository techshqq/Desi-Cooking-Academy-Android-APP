package com.example

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.util.DeepLinkResolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Cooking & Baking", appName)
    }

    @Test
    fun `resolve https deep link preserves path and query`() {
        val intent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://cooking-baking.com/recipes/sourdough?servings=4"),
        )
        assertTrue(DeepLinkResolver.hasSupportedDeepLink(intent))
        assertEquals(
            "https://cooking-baking.com/recipes/sourdough?servings=4",
            DeepLinkResolver.resolveIntentUrl(intent),
        )
    }

    @Test
    fun `resolve http deep link upgrades to https`() {
        val intent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("http://www.cooking-baking.com/baking/croissants"),
        )
        assertTrue(DeepLinkResolver.hasSupportedDeepLink(intent))
        assertEquals(
            "https://www.cooking-baking.com/baking/croissants",
            DeepLinkResolver.resolveIntentUrl(intent),
        )
    }

    @Test
    fun `resolve custom scheme deep link maps to https route`() {
        val intent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("cookingbaking://recipes/chocolate-cake?tab=comments"),
        )
        assertTrue(DeepLinkResolver.hasSupportedDeepLink(intent))
        assertEquals(
            "https://cooking-baking.com/recipes/chocolate-cake?tab=comments",
            DeepLinkResolver.resolveIntentUrl(intent),
        )
    }

    @Test
    fun `untrusted external host falls back to base url`() {
        val intent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://evil-example.com/phish"),
        )
        assertFalse(DeepLinkResolver.hasSupportedDeepLink(intent))
        assertEquals(DeepLinkResolver.BASE_URL, DeepLinkResolver.resolveIntentUrl(intent))
    }
}
