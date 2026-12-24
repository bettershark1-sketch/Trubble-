package com.example.data.provider.ytmusic

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull

/**
 * Resilient JSON extractors for YouTube Music (`WEB_REMIX`) InnerTube responses:
 * home feed, mood chips, genre categories, search shelves, albums, artists, playlists,
 * podcasts, automix radio queues, lyrics, and library shelves.
 */
internal object InnerTubeParsers {

    private val DURATION_TOKEN_RE = Regex("^\\d{1,2}:\\d{2}(?::\\d{2})?$")
    private val NOISE_RUNS = setOf(
        "•", "·", ",", "&", "-", "|", "Song", "Video", "Album", "Single", "EP",
        "Artist", "Playlist", "Podcast", "Episode", "Profile",
    )

    fun JsonElement?.obj(): JsonObject? = this as? JsonObject
    fun JsonElement?.arr(): JsonArray? = this as? JsonArray
    fun JsonElement?.str(): String? = (this as? JsonPrimitive)?.contentOrNull

    fun JsonObject?.path(vararg keys: Any): JsonElement? {
        var cur: JsonElement? = this
        for (k in keys) {
            cur = when (k) {
                is String -> (cur as? JsonObject)?.get(k)
                is Int -> (cur as? JsonArray)?.let { if (k in it.indices) it[k] else null }
                else -> null
            } ?: return null
        }
        return cur
    }

    fun runsText(el: JsonElement?): String {
        val o = el.obj() ?: return el.str().orEmpty()
        o["simpleText"].str()?.let { return it }
        val runs = o["runs"].arr() ?: return ""
        val sb = StringBuilder()
        for (r in runs) sb.append(r.obj()?.get("text").str().orEmpty())
        return sb.toString().trim()
    }

    fun bestThumbnail(el: JsonElement?): String? {
        val o = el.obj() ?: return null
        val thumbs = o["thumbnails"].arr()
            ?: o.path("musicThumbnailRenderer", "thumbnail", "thumbnails").arr()
            ?: o.path("croppedSquareThumbnailRenderer", "thumbnail", "thumbnails").arr()
            ?: o.path("thumbnail", "musicThumbnailRenderer", "thumbnail", "thumbnails").arr()
            ?: return null
        var bestUrl: String? = null
        var bestArea = -1
        for (item in thumbs) {
            val t = item.obj() ?: continue
            val url = t["url"].str()?.takeIf { it.isNotBlank() } ?: continue
            val w = t["width"]?.let { (it as? JsonPrimitive)?.intOrNull } ?: 0
            val h = t["height"]?.let { (it as? JsonPrimitive)?.intOrNull } ?: 0
            val area = w * h
            if (area >= bestArea) {
                bestArea = area
                bestUrl = url
            }
        }
        return upscaleArtwork(bestUrl, 544)
    }

    private fun extractExplicit(o: JsonObject): Boolean {
        val badges = o["badges"].arr() ?: o["subtitleBadges"].arr() ?: return false
        for (b in badges) {
            val icon = b.obj()?.path("musicInlineBadgeRenderer", "icon", "iconType").str()
            if (icon != null && icon.contains("EXPLICIT", ignoreCase = true)) return true
        }
        return false
    }

    fun parseResponsiveItemAsTrack(
        renderer: JsonObject,
        fallbackArtist: String? = null,
        fallbackAlbum: String? = null,
        fallbackArtwork: String? = null,
    ): MusicTrack? {
        val flex = renderer["flexColumns"].arr() ?: return null
        val titleRuns = flex.getOrNull(0).obj()
            ?.path("musicResponsiveListItemFlexColumnRenderer", "text").obj()
        val title = runsText(titleRuns).trim()
        if (title.isEmpty()) return null

        val videoId = renderer.path("playlistItemData", "videoId").str()
            ?: titleRuns?.path("runs", 0, "navigationEndpoint", "watchEndpoint", "videoId").str()
            ?: renderer.path("overlay", "musicItemThumbnailOverlayRenderer", "content", "musicPlayButtonRenderer", "playNavigationEndpoint", "watchEndpoint", "videoId").str()
            ?: renderer.path("navigationEndpoint", "watchEndpoint", "videoId").str()
            ?: findFirstVideoIdInMenu(renderer["menu"])
            ?: return null

        val setVideoId = renderer.path("playlistItemData", "playlistSetVideoId").str()
            ?: findSetVideoIdInMenu(renderer["menu"])

        var artist = ""
        var artistBrowseId: String? = null
        var album: String? = fallbackAlbum
        var albumBrowseId: String? = null
        var durationSec = 0
        var isPodcast = false

        // Scan remaining flex columns for artist, album, duration.
        for (idx in 1 until flex.size) {
            val runs = flex[idx].obj()
                ?.path("musicResponsiveListItemFlexColumnRenderer", "text", "runs").arr() ?: continue
            val artistParts = ArrayList<String>()
            for (rEl in runs) {
                val r = rEl.obj() ?: continue
                val txt = r["text"].str()?.trim().orEmpty()
                if (txt.isEmpty()) continue
                if (txt.equals("Podcast", ignoreCase = true) || txt.equals("Episode", ignoreCase = true)) {
                    isPodcast = true
                }
                if (DURATION_TOKEN_RE.matches(txt)) {
                    if (durationSec == 0) durationSec = parseDurationText(txt)
                    continue
                }
                val browse = r.path("navigationEndpoint", "browseEndpoint").obj()
                val browseId = browse?.get("browseId").str()
                val pageType = browse?.path("browseEndpointContextSupportedConfigs", "browseEndpointContextMusicConfig", "pageType").str()
                when {
                    pageType == "MUSIC_PAGE_TYPE_ARTIST" || pageType == "MUSIC_PAGE_TYPE_USER_CHANNEL" ||
                        (browseId != null && browseId.startsWith("UC")) -> {
                        artistParts.add(txt)
                        if (artistBrowseId == null) artistBrowseId = browseId
                    }
                    pageType == "MUSIC_PAGE_TYPE_ALBUM" || (browseId != null && browseId.startsWith("MPREb_")) -> {
                        if (album == null) album = txt
                        if (albumBrowseId == null) albumBrowseId = browseId
                    }
                    pageType == "MUSIC_PAGE_TYPE_PODCAST_SHOW_DETAIL_PAGE" || pageType == "MUSIC_PAGE_TYPE_NON_MUSIC_AUDIO_TRACK_PAGE" -> {
                        isPodcast = true
                        if (artistParts.isEmpty()) artistParts.add(txt)
                    }
                    idx == 1 && artistParts.isEmpty() && txt !in NOISE_RUNS &&
                        !txt.endsWith("plays", ignoreCase = true) &&
                        !txt.endsWith("views", ignoreCase = true) &&
                        !txt.endsWith("likes", ignoreCase = true) &&
                        !txt.endsWith("subscribers", ignoreCase = true) -> {
                        artistParts.add(txt)
                    }
                }
            }
            if (artist.isEmpty() && artistParts.isNotEmpty()) {
                artist = artistParts.distinct().joinToString(", ")
            }
        }

        // Fixed columns usually hold duration in album/playlist tracklists.
        renderer["fixedColumns"].arr()?.forEach { col ->
            if (durationSec > 0) return@forEach
            val textObj = col.obj()?.path("musicResponsiveListItemFixedColumnRenderer", "text")
            val firstRun = textObj.obj()?.path("runs", 0, "text").str()
            val fullText = firstRun?.takeIf { it.isNotBlank() } ?: runsText(textObj)
            if (fullText.isNotBlank()) {
                val d = parseDurationText(fullText)
                if (d > 0) durationSec = d
            }
        }
        // Fallback: lengthText or accessibility label (e.g. "3 minutes, 45 seconds")
        if (durationSec == 0) {
            val lenText = runsText(renderer["lengthText"])
            if (lenText.isNotBlank()) {
                durationSec = parseDurationText(lenText)
            }
        }
        if (durationSec == 0) {
            val a11y = renderer.path("accessibility", "accessibilityData", "label").str()
            if (!a11y.isNullOrBlank()) {
                val d = parseDurationText(a11y)
                if (d > 0) durationSec = d
            }
        }

        if (artist.isBlank()) artist = fallbackArtist ?: "Unknown Artist"
        val art = bestThumbnail(renderer["thumbnail"]) ?: upscaleArtwork(fallbackArtwork, 544)
            ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"

        return MusicTrack(
            videoId = videoId,
            title = title,
            artist = artist.removeSuffix(" - Topic").trim(),
            artistBrowseId = artistBrowseId,
            album = album,
            albumBrowseId = albumBrowseId,
            artworkUrl = art,
            durationSec = durationSec,
            setVideoId = setVideoId,
            isExplicit = extractExplicit(renderer),
            isPodcast = isPodcast,
        )
    }

    fun parseResponsiveItemAsEntity(renderer: JsonObject): MusicEntity? {
        val flex = renderer["flexColumns"].arr() ?: return null
        val title = runsText(flex.getOrNull(0).obj()?.path("musicResponsiveListItemFlexColumnRenderer", "text")).trim()
        if (title.isEmpty()) return null
        val subtitle = (1 until flex.size).mapNotNull { i ->
            runsText(flex[i].obj()?.path("musicResponsiveListItemFlexColumnRenderer", "text")).takeIf { it.isNotBlank() }
        }.joinToString(" · ").ifBlank { null }

        val browse = renderer.path("navigationEndpoint", "browseEndpoint").obj()
            ?: flex.getOrNull(0).obj()?.path("musicResponsiveListItemFlexColumnRenderer", "text", "runs", 0, "navigationEndpoint", "browseEndpoint").obj()
            ?: return null
        val browseId = browse["browseId"].str()?.takeIf { it.isNotBlank() } ?: return null
        val params = browse["params"].str()
        val pageType = browse.path("browseEndpointContextSupportedConfigs", "browseEndpointContextMusicConfig", "pageType").str()
        val kind = classifyEntityKind(browseId, pageType, subtitle)
        val playlistId = renderer.path("overlay", "musicItemThumbnailOverlayRenderer", "content", "musicPlayButtonRenderer", "playNavigationEndpoint", "watchPlaylistEndpoint", "playlistId").str()
            ?: renderer.path("overlay", "musicItemThumbnailOverlayRenderer", "content", "musicPlayButtonRenderer", "playNavigationEndpoint", "watchEndpoint", "playlistId").str()
            ?: if (kind == MusicEntityKind.PLAYLIST) browseId.removePrefix("VL") else null
        return MusicEntity(
            kind = kind,
            id = browseId,
            title = title,
            subtitle = subtitle,
            artworkUrl = bestThumbnail(renderer["thumbnail"]),
            playlistId = playlistId,
            params = params,
        )
    }

    fun parseTwoRowItem(renderer: JsonObject): Pair<MusicTrack?, MusicEntity?> {
        val title = runsText(renderer["title"]).trim()
        if (title.isEmpty()) return null to null
        val subtitle = runsText(renderer["subtitle"]).trim()
        val artwork = bestThumbnail(renderer["thumbnailRenderer"]) ?: bestThumbnail(renderer["thumbnail"])

        val nav = renderer["navigationEndpoint"].obj()
        val watch = nav?.get("watchEndpoint").obj()
        val videoId = watch?.get("videoId").str()
        if (!videoId.isNullOrBlank()) {
            val subtitleRuns = renderer.path("subtitle", "runs").arr()
            val artistParts = ArrayList<String>()
            var artistBrowseId: String? = null
            var durationSec = 0
            subtitleRuns?.forEach { rEl ->
                val r = rEl.obj() ?: return@forEach
                val txt = r["text"].str()?.trim().orEmpty()
                if (txt.isEmpty() || txt in NOISE_RUNS) return@forEach
                if (DURATION_TOKEN_RE.matches(txt)) { durationSec = parseDurationText(txt); return@forEach }
                if (txt.endsWith("views", true) || txt.endsWith("plays", true)) return@forEach
                val bId = r.path("navigationEndpoint", "browseEndpoint", "browseId").str()
                if (artistBrowseId == null && bId?.startsWith("UC") == true) artistBrowseId = bId
                if (artistParts.size < 2) artistParts.add(txt)
            }
            if (durationSec == 0) {
                durationSec = parseDurationText(subtitle)
                    .takeIf { it > 0 }
                    ?: parseDurationText(runsText(renderer["lengthText"]))
            }
            val artist = artistParts.joinToString(", ").ifBlank {
                subtitle.substringBefore("•").substringBefore("·").trim().ifBlank { "YouTube Music" }
            }
            return MusicTrack(
                videoId = videoId,
                title = title,
                artist = artist.removeSuffix(" - Topic").trim(),
                artistBrowseId = artistBrowseId,
                artworkUrl = artwork ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg",
                durationSec = durationSec,
                isExplicit = extractExplicit(renderer),
            ) to null
        }

        val browse = nav?.get("browseEndpoint").obj()
        val watchPlaylist = nav?.get("watchPlaylistEndpoint").obj()
        val browseId = browse?.get("browseId").str() ?: watchPlaylist?.get("playlistId").str() ?: return null to null
        val pageType = browse?.path("browseEndpointContextSupportedConfigs", "browseEndpointContextMusicConfig", "pageType").str()
        val kind = classifyEntityKind(browseId, pageType, subtitle)
        val playlistId = watchPlaylist?.get("playlistId").str()
            ?: renderer.path("thumbnailOverlay", "musicItemThumbnailOverlayRenderer", "content", "musicPlayButtonRenderer", "playNavigationEndpoint", "watchPlaylistEndpoint", "playlistId").str()
            ?: renderer.path("thumbnailOverlay", "musicItemThumbnailOverlayRenderer", "content", "musicPlayButtonRenderer", "playNavigationEndpoint", "watchEndpoint", "playlistId").str()
            ?: if (kind == MusicEntityKind.PLAYLIST) browseId.removePrefix("VL") else null
        return null to MusicEntity(
            kind = kind,
            id = browseId,
            title = title,
            subtitle = subtitle.ifBlank { null },
            artworkUrl = artwork,
            playlistId = playlistId,
            params = browse?.get("params").str(),
        )
    }

    fun parseNavigationButton(renderer: JsonObject): MusicEntity? {
        val title = runsText(renderer["buttonText"]).trim()
        if (title.isEmpty()) return null
        val browse = renderer.path("clickCommand", "browseEndpoint").obj() ?: return null
        val browseId = browse["browseId"].str() ?: return null
        val color = renderer.path("solid", "leftStripeColor")?.let { (it as? JsonPrimitive)?.longOrNull }
        return MusicEntity(
            kind = MusicEntityKind.MOOD,
            id = browseId,
            title = title,
            params = browse["params"].str(),
            accentArgb = color,
        )
    }

    fun parsePlaylistPanelVideo(renderer: JsonObject): MusicTrack? {
        val videoId = renderer["videoId"].str()
            ?: renderer.path("navigationEndpoint", "watchEndpoint", "videoId").str()
            ?: return null
        val title = runsText(renderer["title"]).trim().ifEmpty { return null }
        val bylineRuns = renderer.path("longBylineText", "runs").arr()
            ?: renderer.path("shortBylineText", "runs").arr()
        val artists = ArrayList<String>()
        var artistId: String? = null
        var album: String? = null
        var albumId: String? = null
        bylineRuns?.forEach { el ->
            val r = el.obj() ?: return@forEach
            val txt = r["text"].str()?.trim().orEmpty()
            if (txt.isEmpty() || txt in NOISE_RUNS) return@forEach
            val b = r.path("navigationEndpoint", "browseEndpoint").obj()
            val bId = b?.get("browseId").str()
            val pt = b?.path("browseEndpointContextSupportedConfigs", "browseEndpointContextMusicConfig", "pageType").str()
            when {
                pt == "MUSIC_PAGE_TYPE_ALBUM" || bId?.startsWith("MPREb_") == true -> {
                    if (album == null) album = txt
                    if (albumId == null) albumId = bId
                }
                pt == "MUSIC_PAGE_TYPE_ARTIST" || bId?.startsWith("UC") == true -> {
                    artists.add(txt)
                    if (artistId == null) artistId = bId
                }
                artists.isEmpty() && !txt.contains("views", true) && !txt.matches(Regex("^\\d{4}$")) -> {
                    artists.add(txt)
                }
            }
        }
        val rawLenText = renderer.path("lengthText", "runs", 0, "text").str()
            ?: runsText(renderer["lengthText"])
        var dur = parseDurationText(rawLenText)
        if (dur == 0) {
            dur = parseDurationText(runsText(renderer["longBylineText"]))
                .takeIf { it > 0 }
                ?: parseDurationText(runsText(renderer["shortBylineText"]))
        }
        val art = bestThumbnail(renderer["thumbnail"]) ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
        return MusicTrack(
            videoId = videoId,
            title = title,
            artist = artists.joinToString(", ").removeSuffix(" - Topic").trim().ifBlank { "Unknown Artist" },
            artistBrowseId = artistId,
            album = album,
            albumBrowseId = albumId,
            artworkUrl = art,
            durationSec = dur,
            setVideoId = renderer["playlistSetVideoId"].str(),
            isExplicit = extractExplicit(renderer),
        )
    }

    fun parseHomeFeed(root: JsonObject): MusicHomeFeed {
        val sectionList = root.path(
            "contents", "singleColumnBrowseResultsRenderer", "tabs", 0,
            "tabRenderer", "content", "sectionListRenderer",
        ).obj()
            ?: root.path("continuationContents", "sectionListContinuation").obj()

        val chips = ArrayList<MusicMoodChip>()
        sectionList?.path("header", "chipCloudRenderer", "chips").arr()?.forEach { el ->
            val chip = el.obj()?.get("chipCloudChipRenderer").obj() ?: return@forEach
            val label = runsText(chip["text"]).trim()
            val params = chip.path("navigationEndpoint", "browseEndpoint", "params").str()
            val selected = chip["isSelected"]?.let { (it as? JsonPrimitive)?.booleanOrNull } ?: false
            if (label.isNotEmpty() && !params.isNullOrBlank()) {
                chips.add(MusicMoodChip(label, params, selected))
            }
        }

        val shelves = parseSectionContents(sectionList?.get("contents").arr())
        val cont = extractContinuation(sectionList)
        return MusicHomeFeed(chips = chips, shelves = shelves, continuation = cont)
    }

    fun parseSectionContents(contents: JsonArray?): List<MusicShelf> {
        if (contents == null) return emptyList()
        val out = ArrayList<MusicShelf>()
        for (el in contents) {
            val item = el.obj() ?: continue
            item["musicCarouselShelfRenderer"].obj()?.let { r ->
                parseCarouselShelf(r)?.takeUnless { it.isEmpty }?.let(out::add)
            }
            item["musicShelfRenderer"].obj()?.let { r ->
                parseMusicShelf(r)?.takeUnless { it.isEmpty }?.let(out::add)
            }
            item["gridRenderer"].obj()?.let { r ->
                parseGridShelf(r)?.takeUnless { it.isEmpty }?.let(out::add)
            }
            item["musicPlaylistShelfRenderer"].obj()?.let { r ->
                val tracks = r["contents"].arr()?.mapNotNull { c ->
                    c.obj()?.get("musicResponsiveListItemRenderer").obj()?.let { parseResponsiveItemAsTrack(it) }
                }.orEmpty().dedupeTracks()
                if (tracks.isNotEmpty()) out.add(MusicShelf(title = "Tracks", tracks = tracks))
            }
        }
        return out
    }

    private fun parseCarouselShelf(r: JsonObject): MusicShelf? {
        val header = r.path("header", "musicCarouselShelfBasicHeaderRenderer").obj()
        val title = runsText(header?.get("title")).trim().ifEmpty { "Featured" }
        val subtitle = runsText(header?.get("strapline")).trim().ifEmpty { null }
        val moreBrowse = header?.path("moreContentButton", "buttonRenderer", "navigationEndpoint", "browseEndpoint").obj()
            ?: header?.path("title", "runs", 0, "navigationEndpoint", "browseEndpoint").obj()
        val tracks = ArrayList<MusicTrack>()
        val entities = ArrayList<MusicEntity>()
        r["contents"].arr()?.forEach { cEl ->
            val c = cEl.obj() ?: return@forEach
            c["musicResponsiveListItemRenderer"].obj()?.let { li ->
                val t = parseResponsiveItemAsTrack(li)
                if (t != null) tracks.add(t) else parseResponsiveItemAsEntity(li)?.let(entities::add)
            }
            c["musicTwoRowItemRenderer"].obj()?.let { tr ->
                val (t, e) = parseTwoRowItem(tr)
                if (t != null) tracks.add(t)
                if (e != null) entities.add(e)
            }
            c["musicNavigationButtonRenderer"].obj()?.let { nb ->
                parseNavigationButton(nb)?.let(entities::add)
            }
        }
        return MusicShelf(
            title = title,
            subtitle = subtitle,
            tracks = tracks.dedupeTracks(),
            entities = entities.distinctBy { "${it.kind}:${it.id}:${it.params}" },
            moreBrowseId = moreBrowse?.get("browseId").str(),
            moreParams = moreBrowse?.get("params").str(),
        )
    }

    private fun parseMusicShelf(r: JsonObject): MusicShelf? {
        val title = runsText(r["title"]).trim().ifEmpty { "Songs" }
        val moreBrowse = r.path("bottomEndpoint", "browseEndpoint").obj()
        val tracks = ArrayList<MusicTrack>()
        val entities = ArrayList<MusicEntity>()
        r["contents"].arr()?.forEach { cEl ->
            val li = cEl.obj()?.get("musicResponsiveListItemRenderer").obj() ?: return@forEach
            val t = parseResponsiveItemAsTrack(li)
            if (t != null) tracks.add(t) else parseResponsiveItemAsEntity(li)?.let(entities::add)
        }
        return MusicShelf(
            title = title,
            tracks = tracks.dedupeTracks(),
            entities = entities.distinctBy { "${it.kind}:${it.id}" },
            moreBrowseId = moreBrowse?.get("browseId").str(),
            moreParams = moreBrowse?.get("params").str(),
        )
    }

    private fun parseGridShelf(r: JsonObject): MusicShelf? {
        val title = runsText(r.path("header", "gridHeaderRenderer", "title")).trim().ifEmpty { "Browse" }
        val tracks = ArrayList<MusicTrack>()
        val entities = ArrayList<MusicEntity>()
        r["items"].arr()?.forEach { itemEl ->
            val o = itemEl.obj() ?: return@forEach
            o["musicTwoRowItemRenderer"].obj()?.let { tr ->
                val (t, e) = parseTwoRowItem(tr)
                if (t != null) tracks.add(t)
                if (e != null) entities.add(e)
            }
            o["musicNavigationButtonRenderer"].obj()?.let { nb ->
                parseNavigationButton(nb)?.let(entities::add)
            }
            o["musicResponsiveListItemRenderer"].obj()?.let { li ->
                val t = parseResponsiveItemAsTrack(li)
                if (t != null) tracks.add(t) else parseResponsiveItemAsEntity(li)?.let(entities::add)
            }
        }
        return MusicShelf(
            title = title,
            tracks = tracks.dedupeTracks(),
            entities = entities.distinctBy { "${it.kind}:${it.id}:${it.params}" },
        )
    }

    fun extractContinuation(container: JsonObject?): String? {
        if (container == null) return null
        container.path("continuations", 0, "nextContinuationData", "continuation").str()?.let { return it }
        container.path("continuations", 0, "nextRadioContinuationData", "continuation").str()?.let { return it }
        val contents = container["contents"].arr() ?: return null
        for (i in contents.indices.reversed()) {
            val token = contents[i].obj()
                ?.path("continuationItemRenderer", "continuationEndpoint", "continuationCommand", "token").str()
            if (!token.isNullOrBlank()) return token
        }
        return null
    }

    fun collectAllTracks(
        node: JsonElement?,
        fallbackArtist: String? = null,
        fallbackAlbum: String? = null,
        fallbackArtwork: String? = null,
        out: MutableList<MusicTrack> = ArrayList(),
    ): List<MusicTrack> {
        when (node) {
            is JsonObject -> {
                node["musicResponsiveListItemRenderer"].obj()?.let { li ->
                    parseResponsiveItemAsTrack(li, fallbackArtist, fallbackAlbum, fallbackArtwork)?.let(out::add)
                    return out
                }
                node["playlistPanelVideoRenderer"].obj()?.let { pv ->
                    parsePlaylistPanelVideo(pv)?.let(out::add)
                    return out
                }
                for ((_, v) in node) collectAllTracks(v, fallbackArtist, fallbackAlbum, fallbackArtwork, out)
            }
            is JsonArray -> for (el in node) collectAllTracks(el, fallbackArtist, fallbackAlbum, fallbackArtwork, out)
            else -> Unit
        }
        return out
    }

    fun collectAllEntities(
        node: JsonElement?,
        filterKind: MusicEntityKind? = null,
        out: MutableList<MusicEntity> = ArrayList(),
    ): List<MusicEntity> {
        when (node) {
            is JsonObject -> {
                node["musicTwoRowItemRenderer"].obj()?.let { tr ->
                    val (_, e) = parseTwoRowItem(tr)
                    if (e != null && (filterKind == null || e.kind == filterKind)) out.add(e)
                    return out
                }
                node["musicResponsiveListItemRenderer"].obj()?.let { li ->
                    val e = parseResponsiveItemAsEntity(li)
                    if (e != null && (filterKind == null || e.kind == filterKind)) out.add(e)
                    return out
                }
                node["musicNavigationButtonRenderer"].obj()?.let { nb ->
                    val e = parseNavigationButton(nb)
                    if (e != null && (filterKind == null || e.kind == filterKind)) out.add(e)
                    return out
                }
                for ((_, v) in node) collectAllEntities(v, filterKind, out)
            }
            is JsonArray -> for (el in node) collectAllEntities(el, filterKind, out)
            else -> Unit
        }
        return out
    }

    fun findDeepContinuation(node: JsonElement?): String? {
        when (node) {
            is JsonObject -> {
                node.path("nextContinuationData", "continuation").str()?.takeIf { it.isNotBlank() }?.let { return it }
                node.path("nextRadioContinuationData", "continuation").str()?.takeIf { it.isNotBlank() }?.let { return it }
                node.path("continuationItemRenderer", "continuationEndpoint", "continuationCommand", "token").str()
                    ?.takeIf { it.isNotBlank() }?.let { return it }
                for ((_, v) in node) findDeepContinuation(v)?.let { return it }
            }
            is JsonArray -> for (el in node) findDeepContinuation(el)?.let { return it }
            else -> Unit
        }
        return null
    }

    fun parseAlbumPage(browseId: String, root: JsonObject): MusicAlbumPage {
        val header = root.path("header", "musicDetailHeaderRenderer").obj()
            ?: root.path("header", "musicEditablePlaylistDetailHeaderRenderer", "header", "musicDetailHeaderRenderer").obj()
            ?: root.path(
                "contents", "twoColumnBrowseResultsRenderer", "tabs", 0, "tabRenderer",
                "content", "sectionListRenderer", "contents", 0, "musicResponsiveHeaderRenderer",
            ).obj()

        val title = runsText(header?.get("title")).ifBlank { "Album" }
        val strapRuns = header?.path("straplineTextOne", "runs").arr()
            ?: header?.path("subtitle", "runs").arr()
        var artist = ""
        var artistBrowseId: String? = null
        var year: String? = null
        strapRuns?.forEach { el ->
            val r = el.obj() ?: return@forEach
            val txt = r["text"].str()?.trim().orEmpty()
            val bId = r.path("navigationEndpoint", "browseEndpoint", "browseId").str()
            if (bId?.startsWith("UC") == true) {
                if (artist.isEmpty()) artist = txt
                if (artistBrowseId == null) artistBrowseId = bId
            } else if (txt.matches(Regex("^\\d{4}$")) && year == null) {
                year = txt
            }
        }
        val subtitleText = runsText(header?.get("subtitle")).ifBlank { null }
        if (year == null && subtitleText != null) {
            year = Regex("\\b(19|20)\\d{2}\\b").find(subtitleText)?.value
        }
        if (artist.isBlank()) {
            artist = runsText(header?.get("straplineTextOne")).ifBlank {
                subtitleText?.split("•", "·")?.getOrNull(1)?.trim().orEmpty()
            }.ifBlank { "Unknown Artist" }
        }
        val artwork = bestThumbnail(header?.get("thumbnail"))
        val desc = runsText(header?.path("description", "musicDescriptionShelfRenderer", "description"))
            .ifBlank { runsText(header?.get("description")) }.ifBlank { null }
        val playlistId = root.path("microformat", "microformatDataRenderer", "urlCanonical").str()
            ?.substringAfter("list=", "")?.substringBefore('&')?.takeIf { it.isNotBlank() }

        val secondary = root.path("contents", "twoColumnBrowseResultsRenderer", "secondaryContents").obj()
            ?: root["contents"].obj()
        val rawTracks = collectAllTracks(secondary, artist, title, artwork).dedupeTracks()
        val related = collectAllEntities(secondary).filter { it.id != browseId }.distinctBy { it.id }.take(14)

        return MusicAlbumPage(
            browseId = browseId,
            playlistId = playlistId,
            title = title,
            artist = artist,
            artistBrowseId = artistBrowseId,
            year = year,
            subtitle = subtitleText,
            description = desc,
            artworkUrl = artwork ?: rawTracks.firstOrNull()?.artworkUrl,
            tracks = rawTracks,
            related = related,
        )
    }

    fun parsePlaylistHeader(playlistId: String, root: JsonObject): MusicPlaylist {
        val header = root.path("header", "musicDetailHeaderRenderer").obj()
            ?: root.path("header", "musicEditablePlaylistDetailHeaderRenderer", "header", "musicDetailHeaderRenderer").obj()
            ?: root.path(
                "contents", "twoColumnBrowseResultsRenderer", "tabs", 0, "tabRenderer",
                "content", "sectionListRenderer", "contents", 0, "musicResponsiveHeaderRenderer",
            ).obj()
            ?: root.path(
                "contents", "twoColumnBrowseResultsRenderer", "tabs", 0, "tabRenderer",
                "content", "sectionListRenderer", "contents", 0, "musicEditablePlaylistDetailHeaderRenderer",
                "header", "musicResponsiveHeaderRenderer",
            ).obj()

        val title = runsText(header?.get("title")).ifBlank {
            if (playlistId == "LM" || playlistId == "VLLM" || playlistId == "FEmusic_liked_videos") "Liked Music"
            else "Playlist"
        }
        val author = runsText(header?.get("straplineTextOne"))
            .ifBlank { runsText(header?.get("subtitle")) }
            .ifBlank { null }
        val desc = runsText(header?.get("description"))
            .ifBlank { runsText(header?.path("description", "musicDescriptionShelfRenderer", "description")) }
        val artwork = bestThumbnail(header?.get("thumbnail"))
        val secondary = root.path("contents", "twoColumnBrowseResultsRenderer", "secondaryContents").obj()
            ?: root["contents"].obj()
        val tracks = collectAllTracks(secondary, fallbackArtwork = null).dedupeTracks()
        val cleanRemote = playlistId.removePrefix("VL")
        return MusicPlaylist(
            id = "ytm:$cleanRemote",
            title = title,
            description = desc,
            author = author,
            artworkUrl = artwork ?: tracks.firstOrNull()?.artworkUrl,
            tracks = tracks,
            remotePlaylistId = cleanRemote,
            source = "ytm",
        )
    }

    fun parseArtistPage(browseId: String, root: JsonObject): MusicArtistPage {
        val header = root.path("header", "musicImmersiveHeaderRenderer").obj()
            ?: root.path("header", "musicVisualHeaderRenderer").obj()
            ?: root.path("header", "musicDetailHeaderRenderer").obj()
        val name = runsText(header?.get("title")).ifBlank { "Artist" }
        val subs = runsText(header?.path("subscriptionButton", "subscribeButtonRenderer", "subscriberCountText"))
            .ifBlank { runsText(header?.get("subtitle")) }.ifBlank { null }
        val desc = runsText(header?.get("description")).ifBlank { null }
        val artwork = bestThumbnail(header?.get("thumbnail"))
        val shuffleId = header?.path("playButton", "buttonRenderer", "navigationEndpoint", "watchEndpoint", "playlistId").str()
        val radioId = header?.path("startRadioButton", "buttonRenderer", "navigationEndpoint", "watchEndpoint", "playlistId").str()

        val sectionContents = root.path(
            "contents", "singleColumnBrowseResultsRenderer", "tabs", 0,
            "tabRenderer", "content", "sectionListRenderer", "contents",
        ).arr()
        val shelves = parseSectionContents(sectionContents)

        val topSongs = ArrayList<MusicTrack>()
        val albums = ArrayList<MusicEntity>()
        val singles = ArrayList<MusicEntity>()
        val playlists = ArrayList<MusicEntity>()
        val related = ArrayList<MusicEntity>()
        var songsMoreBrowseId: String? = null

        for (shelf in shelves) {
            val lower = shelf.title.lowercase()
            if (shelf.tracks.isNotEmpty() && topSongs.isEmpty()) {
                topSongs.addAll(shelf.tracks)
                songsMoreBrowseId = shelf.moreBrowseId
            }
            for (e in shelf.entities) {
                when {
                    lower.contains("single") || lower.contains("ep") -> singles.add(e.copy(kind = MusicEntityKind.ALBUM))
                    lower.contains("album") -> albums.add(e.copy(kind = MusicEntityKind.ALBUM))
                    lower.contains("fan") || lower.contains("similar") || e.kind == MusicEntityKind.ARTIST ->
                        related.add(e.copy(kind = MusicEntityKind.ARTIST))
                    e.kind == MusicEntityKind.ALBUM -> albums.add(e)
                    e.kind == MusicEntityKind.PLAYLIST -> playlists.add(e)
                }
            }
        }
        return MusicArtistPage(
            browseId = browseId,
            name = name,
            subscribers = subs,
            description = desc,
            artworkUrl = artwork ?: topSongs.firstOrNull()?.artworkUrl,
            shufflePlaylistId = shuffleId ?: songsMoreBrowseId?.removePrefix("VL"),
            radioPlaylistId = radioId,
            topSongs = topSongs.dedupeTracks(),
            albums = albums.distinctBy { it.id },
            singles = singles.distinctBy { it.id },
            playlists = playlists.distinctBy { it.id },
            relatedArtists = related.distinctBy { it.id },
        )
    }

    private fun classifyEntityKind(browseId: String, pageType: String?, subtitle: String?): MusicEntityKind = when {
        pageType == "MUSIC_PAGE_TYPE_ALBUM" || browseId.startsWith("MPREb_") || browseId.startsWith("OLAK5uy_") ->
            MusicEntityKind.ALBUM
        pageType == "MUSIC_PAGE_TYPE_ARTIST" || pageType == "MUSIC_PAGE_TYPE_USER_CHANNEL" || browseId.startsWith("UC") ->
            MusicEntityKind.ARTIST
        pageType == "MUSIC_PAGE_TYPE_PODCAST_SHOW_DETAIL_PAGE" || browseId.startsWith("MPSP") ->
            MusicEntityKind.PODCAST
        browseId.startsWith("FEmusic_moods") -> MusicEntityKind.MOOD
        subtitle?.startsWith("Album", ignoreCase = true) == true ||
            subtitle?.startsWith("Single", ignoreCase = true) == true ||
            subtitle?.startsWith("EP", ignoreCase = true) == true -> MusicEntityKind.ALBUM
        subtitle?.startsWith("Artist", ignoreCase = true) == true -> MusicEntityKind.ARTIST
        else -> MusicEntityKind.PLAYLIST
    }

    private fun findFirstVideoIdInMenu(menu: JsonElement?): String? {
        val items = menu.obj()?.path("menuRenderer", "items").arr() ?: return null
        for (it in items) {
            val v = it.obj()?.path("menuNavigationItemRenderer", "navigationEndpoint", "watchEndpoint", "videoId").str()
                ?: it.obj()?.path("menuServiceItemRenderer", "serviceEndpoint", "playlistEditEndpoint", "actions", 0, "removedVideoId").str()
            if (!v.isNullOrBlank()) return v
        }
        return null
    }

    private fun findSetVideoIdInMenu(menu: JsonElement?): String? {
        val items = menu.obj()?.path("menuRenderer", "items").arr() ?: return null
        for (it in items) {
            val sv = it.obj()?.path("menuServiceItemRenderer", "serviceEndpoint", "playlistEditEndpoint", "actions", 0, "setVideoId").str()
            if (!sv.isNullOrBlank()) return sv
        }
        return null
    }
}
