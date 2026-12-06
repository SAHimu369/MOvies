package com.example

import com.lagradost.cloudstream3.*
import com.lagradost.cloudstream3.utils.*
import org.jsoup.nodes.Element

class ExampleProvider : MainAPI() {
    // 1. Basic Site Info
    override var mainUrl = "https://movielinkbd.tv/"
    override var name = "ExampleProvider"
    override val hasMainPage = true
    override var lang = "en"
    override val supportedTypes = setOf(TvType.Movie, TvType.TvSeries)

    // 2. Home Page Categories (Optional)
    override val mainPage = mainPageOf(
        "$mainUrl/language/bangla" to "Bangla Movies",
        "$mainUrl/live" to "Live",
        "$mainUrl/mcu-marvel-cinematic-universe" to "MCU Universe",
        "$mainUrl/collection/dc-universe-dceu-dcu" to "DC Universe",
        "$mainUrl/language/bangla-dubbed" to "Bangla Dubbed Movies",
        "$mainUrl/bollywood" to "Bollywood Movies",
        "$mainUrl/language/hindi" to "Hindi Movies",
        "$mainUrl/language/hindi-dubbed" to "Hindi Dubbed Movies",
        "$mainUrl/language/dual-audio" to "Dual Audio Movies",
        "$mainUrl/language/indonesian" to "Indonesian Movies",
        "$mainUrl/language/english" to "English Movies",
        "$mainUrl/genre/action" to "Action Movies",
        "$mainUrl/genre/thriller" to "Thriller Movies",
        "$mainUrl/genre/horror" to "Horror Movies",
        "$mainUrl/genre/romance" to "Romance Movies",
        "$mainUrl/type/movies" to "All Movies",
        "$mainUrl/type/series" to "All Series",
        "$mainUrl/category/wwe" to "WWE"

      
    )

    override suspend fun getMainPage(page: Int, request: MainPageRequest): HomePageResponse {
        val document = app.get(request.data + page).document
        val home = document.select("div.movie-card").mapNotNull { it.toSearchResult() }
        return newHomePageResponse(request.name, home)
    }

    // Helper: Convert an HTML card into a CloudStream search item
    private fun Element.toSearchResult(): SearchResponse? {
        val title = this.selectFirst("h3.title")?.text()?.trim() ?: return null
        val href = fixUrl(this.selectFirst("a")?.attr("href") ?: return null)
        val posterUrl = fixUrlNull(this.selectFirst("img")?.attr("src"))

        return newMovieSearchResponse(title, href, TvType.Movie) {
            this.posterUrl = posterUrl
        }
    }

    // 3. Search Function
    override suspend fun search(query: String): List<SearchResponse> {
        val document = app.get("$mainUrl/search?q=$query").document
        return document.select("div.movie-card").mapNotNull { it.toSearchResult() }
    }

    // 4. Details Page (Title, Plot, Poster, Stream URL or Episodes)
    override suspend fun load(url: String): LoadResponse? {
        val document = app.get(url).document
        val title = document.selectFirst("h1.title")?.text()?.trim() ?: return null
        val poster = fixUrlNull(document.selectFirst("img.poster")?.attr("src"))
        val plot = document.selectFirst("div.description")?.text()?.trim()

        // Example for a single Movie: pass the page URL (or direct video URL) to loadLinks()
        return newMovieLoadResponse(title, url, TvType.Movie, url) {
            this.posterUrl = poster
            this.plot = plot
        }
    }

    // 5. Extract Playable Video / Embed Links
    override suspend fun loadLinks(
        data: String,
        isCasting: Boolean,
        subtitleCallback: (SubtitleFile) -> Unit,
        callback: (ExtractorLink) -> Unit
    ): Boolean {
        val document = app.get(data).document

        // Option A: Pass an embedded player iframe to CloudStream's built-in extractors
        val iframeUrl = document.selectFirst("iframe")?.attr("src")
        if (!iframeUrl.isNullOrBlank()) {
            loadExtractor(fixUrl(iframeUrl), data, subtitleCallback, callback)
        }

        // Option B: Direct .mp4 or .m3u8 link inside a <video> or <source> tag
        val directVideo = document.selectFirst("video source")?.attr("src")
        if (!directVideo.isNullOrBlank()) {
            callback.invoke(
                newExtractorLink(
                    source = this.name,
                    name = this.name,
                    url = fixUrl(directVideo)
                ) {
                    this.referer = data
                    this.quality = Qualities.Unknown.value
                }
            )
        }

        
        return true
    }
}
