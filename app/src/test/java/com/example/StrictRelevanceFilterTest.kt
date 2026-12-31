package com.example

import com.example.data.model.DefaultFeedsAndKeywords
import com.example.data.model.PriorityLevel
import com.example.data.model.RawFeedItem
import com.example.data.model.ReliabilityGrade
import com.example.data.network.RssCollectorService
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StrictRelevanceFilterTest {

    private val service = RssCollectorService()

    private fun item(title: String, desc: String = "") = RawFeedItem(
        title = title,
        url = "https://example.com/article",
        normalizedUrl = "https://example.com/article",
        description = desc,
        sourceName = "Test",
        sourceReliability = ReliabilityGrade.A,
        sourcePriority = PriorityLevel.P1,
        language = "EN",
        publishedAtMs = System.currentTimeMillis(),
        imageUrl = null,
        suggestedVolume = null
    )

    @Test
    fun all25RequestedRssUrlsArePresentInDefaultSources() {
        val required = listOf(
            "https://www.navalnews.com/feed/",
            "https://news.usni.org/feed",
            "https://blog.usni.org/feed",
            "https://www.navaltoday.com/feed/",
            "https://www.naval-technology.com/news/feed/",
            "https://breakingdefense.com/category/sea/feed",
            "https://gcaptain.com/category/maritime-defense-news/feed/",
            "https://defence-blog.com/category/news/navy/feed/",
            "https://www.twz.com/category/sea/feed",
            "https://www.janes.com/feeds/news",
            "https://navalpost.com/feed/",
            "https://www.hisutton.com/feed.xml",
            "https://cimsec.org/feed/",
            "https://seapowermagazine.org/feed/",
            "https://www.navytimes.com/arc/outboundfeeds/rss/?outputType=xml",
            "https://taskandpurpose.com/category/navy/feed/",
            "https://www.navy.mil/DesktopModules/ArticleCS/RSS.ashx?ContentType=1&Site=1067&max=10",
            "https://www.navylookout.com/feed/",
            "https://ukdefencejournal.org.uk/news/sea/feed",
            "https://www.navalreview.ca/feed/",
            "https://asiapacificdefencereporter.com/feed",
            "https://www.defenceconnect.com.au/naval?format=feed&type=rss",
            "https://idrw.org/feed/",
            "https://www.aviation-defence-universe.com/navy-news/feed/",
            "https://devrimyaylali.com/feed/"
        )
        val configuredRss = DefaultFeedsAndKeywords.defaultSources.mapNotNull { it.rssUrl }.toSet()
        for (url in required) {
            assertTrue("Missing RSS URL: $url", url in configuredRss)
        }
    }

    @Test
    fun acceptsNavalAndMarineRoyaleItems() {
        assertTrue(service.passesThreeLayerRelevance(item("French Navy commissions new FREMM frigate"), emptyList()))
        assertTrue(service.passesThreeLayerRelevance(item("Marine Royale intercepts drug boat near Strait of Gibraltar"), emptyList()))
        assertTrue(service.passesThreeLayerRelevance(item("Submarine sea trials completed at shipyard"), emptyList()))
        assertTrue(service.passesThreeLayerRelevance(item("UKMTO reports vessel attack in Red Sea near Bab el-Mandeb"), emptyList()))
        assertTrue(service.passesThreeLayerRelevance(item("البحرية الملكية تستعد لمناورات بحرية مشتركة"), emptyList()))
    }

    @Test
    fun acceptsDirectRoyalActivityAndRejectsIndirectOnly() {
        assertTrue(service.passesThreeLayerRelevance(item("SM le Roi Mohammed VI préside le Conseil des ministres"), emptyList()))
        assertTrue(service.passesThreeLayerRelevance(item("الملك محمد السادس يدشن مشروعاً استراتيجياً"), emptyList()))
        assertFalse(service.passesThreeLayerRelevance(item("Un séminaire organisé sur hautes instructions de SM le Roi Mohammed VI"), emptyList()))
    }

    @Test
    fun acceptsMigrationOnSmallIslandsAndEnclaves() {
        assertTrue(service.passesThreeLayerRelevance(item("Dozens of migrants from Morocco reach Chafarinas islands by boat"), emptyList()))
        assertTrue(service.passesThreeLayerRelevance(item("Patera intercepted near Peñón de Vélez de la Gomera"), emptyList()))
        assertTrue(service.passesThreeLayerRelevance(item("Swimmers cross border into Ceuta amid migration surge from Morocco"), emptyList()))
        assertTrue(service.passesThreeLayerRelevance(item("إنقاذ مهاجرين قرب جزر إشفارن"), emptyList()))
        assertTrue(service.passesThreeLayerRelevance(item("Spain deploys anti-drone systems on Chafarinas islands"), emptyList()))
    }

    @Test
    fun rejectsUnrelatedNonNavalNews() {
        assertFalse(service.passesThreeLayerRelevance(item("Airport support report boosts domestic tourism"), emptyList()))
        assertFalse(service.passesThreeLayerRelevance(item("Army buys 200 new main battle tanks for land brigade"), emptyList()))
        assertFalse(service.passesThreeLayerRelevance(item("New fighter jet completes desert flight test"), emptyList()))
        assertFalse(service.passesThreeLayerRelevance(item("Football match ends in draw in Melilla"), emptyList()))
        assertFalse(service.passesThreeLayerRelevance(item("Parliament debates pension reform and tomato prices"), emptyList()))
    }
}
