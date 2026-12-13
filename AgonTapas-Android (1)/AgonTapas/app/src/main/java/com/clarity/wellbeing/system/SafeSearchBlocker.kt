package com.clarity.wellbeing.system

import android.net.Uri
import android.webkit.WebResourceResponse
import java.io.ByteArrayInputStream

object SafeSearchBlocker {

    private val blockedAdultKeywords = listOf(
        "porn", "xxx", "nsfw", "hentai", "erotic", "onlyfans",
        "xvideos", "pornhub", "xnxx", "redtube", "brazzers", "camgirl",
        "xhamster", "youporn", "spankbang", "chaturbate", "stripchat",
        "adult video", "18+ video", "nude", "rule34"
    )

    private val blockedAdultDomains = setOf(
        "pornhub.com", "xvideos.com", "xnxx.com", "xhamster.com",
        "redtube.com", "youporn.com", "onlyfans.com", "chaturbate.com",
        "stripchat.com", "spankbang.com", "brazzers.com", "rule34.xxx"
    )

    private val blockedSocialHosts = setOf(
        "instagram.com", "www.instagram.com",
        "tiktok.com", "www.tiktok.com",
        "facebook.com", "www.facebook.com", "m.facebook.com",
        "snapchat.com", "www.snapchat.com",
        "reddit.com", "www.reddit.com",
        "x.com", "twitter.com"
    )

    private val adTrackerHosts = setOf(
        "doubleclick.net",
        "googlesyndication.com",
        "googleadservices.com",
        "googletagmanager.com",
        "google-analytics.com",
        "connect.facebook.net",
        "ads.twitter.com",
        "taboola.com",
        "outbrain.com",
        "adnxs.com",
        "scorecardresearch.com"
    )

    fun isQueryBlocked(query: String): Boolean {
        val normalized = query.lowercase().trim()
        return blockedAdultKeywords.any { normalized.contains(it) } ||
            blockedAdultDomains.any { normalized.contains(it) }
    }

    fun isAdultContent(textOrUrl: String): Boolean {
        val normalized = textOrUrl.lowercase().trim()
        if (normalized.isEmpty()) return false
        return blockedAdultKeywords.any { normalized.contains(it) } ||
            blockedAdultDomains.any { normalized.contains(it) }
    }

    fun buildSafeSearchUrl(query: String): String {
        val encoded = Uri.encode(query.trim())
        // Load distraction-free Wikipedia directly with zero external ad/social links
        return "https://en.m.wikipedia.org/w/index.php?search=$encoded"
    }

    fun isUrlBlocked(
        url: String,
        customBlockedDomains: Set<String>,
        blockAdult: Boolean = true
    ): Boolean {
        val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return false
        val host = uri.host?.lowercase() ?: return false
        val path = uri.path?.lowercase() ?: ""

        if (path.contains("/shorts/") || path.contains("/reels/")) return true
        if (blockAdult && (isAdultContent(host) || isAdultContent(path))) return true
        if (blockedSocialHosts.any { host == it || host.endsWith(".$it") }) return true
        if (customBlockedDomains.any { custom ->
                val clean = custom.lowercase().trim()
                clean.isNotEmpty() && (host == clean || host.endsWith(".$clean"))
            }) {
            return true
        }
        return false
    }

    fun shouldBlockRequestAsAdOrTracker(url: String): Boolean {
        val host = runCatching { Uri.parse(url).host?.lowercase() }.getOrNull() ?: return false
        return adTrackerHosts.any { tracker -> host == tracker || host.endsWith(".$tracker") }
    }

    fun emptyWebResourceResponse(): WebResourceResponse {
        return WebResourceResponse(
            "text/plain",
            "UTF-8",
            ByteArrayInputStream(ByteArray(0))
        )
    }

    /**
     * Injected into embedded WebView onPageFinished to enforce text-only,
     * link-free Wikipedia reading on AMOLED black background with zero rabbit-hole links.
     */
    val DISTRACTION_STRIP_JS = """
        (function() {
            const style = document.createElement('style');
            style.textContent = `
                html, body, #mw-mf-page-center, .mw-body, .content {
                    background: #000000 !important;
                    color: #E4E4E7 !important;
                    font-family: sans-serif !important;
                }
                header, .header-container, .minerva-header, nav, .mw-editsection, .page-actions-menu,
                .hatnote, .navbox, .reflist, .mw-references-wrap, footer, .minerva-footer,
                img, video, iframe, table.infobox, .thumb, .mw-search-createlink,
                [href*="/shorts/"], [href*="/reels/"], .ad, [id*="ad-"] {
                    display: none !important;
                }
                p, li, .mw-search-result-heading, .searchresult {
                    color: #E4E4E7 !important;
                    font-size: 15px !important;
                    line-height: 1.6 !important;
                }
            `;
            document.head.appendChild(style);
            document.querySelectorAll('a[href*="/shorts/"], a[href*="/reels/"], video, iframe').forEach(el => el.remove());
            document.querySelectorAll('a[href]').forEach(el => {
                el.removeAttribute('href');
                el.style.pointerEvents = 'none';
                el.style.textDecoration = 'none';
                el.style.color = '#E4E4E7';
            });
        })();
    """.trimIndent()
}
