package com.elegance.innertube.pages

import com.elegance.innertube.models.*
import com.elegance.innertube.utils.ApiText
import com.elegance.innertube.utils.parseTimeSeconds

object PageHelper {
    private val LIBRARY_ADD_ICONS = setOf("LIBRARY_ADD", "BOOKMARK_BORDER")
    private val LIBRARY_SAVED_ICONS = setOf("LIBRARY_SAVED", "BOOKMARK", "LIBRARY_REMOVE")

    data class LibraryFeedbackTokens(
        val addToken: String?,
        val removeToken: String?,
    )

    fun extractLibraryTokensFromMenuItems(menuItems: List<Menu.MenuRenderer.Item>?): LibraryFeedbackTokens {
        if (menuItems == null) return LibraryFeedbackTokens(null, null)
        var addToken: String? = null
        var removeToken: String? = null

        for (item in menuItems) {
            val toggle = item.toggleMenuServiceItemRenderer ?: continue
            val iconType = toggle.defaultIcon?.iconType ?: continue
            if (iconType == "KEEP" || iconType == "KEEP_OFF") continue
            val defaultToken = toggle.defaultServiceEndpoint?.feedbackEndpoint?.feedbackToken
            val toggledToken = toggle.toggledServiceEndpoint?.feedbackEndpoint?.feedbackToken

            when {
                iconType in LIBRARY_ADD_ICONS -> {
                    if (addToken == null) addToken = defaultToken
                    if (removeToken == null) removeToken = toggledToken
                }
                iconType in LIBRARY_SAVED_ICONS -> {
                    if (removeToken == null) removeToken = defaultToken
                    if (addToken == null) addToken = toggledToken
                }
            }
        }
        return LibraryFeedbackTokens(addToken, removeToken)
    }

    fun extractRuns(columns: List<MusicResponsiveListItemRenderer.FlexColumn?>?, typeLike: String): List<Run> {
        val out = mutableListOf<Run>()
        for (column in columns.orEmpty()) {
            val runs = column?.musicResponsiveListItemFlexColumnRenderer?.text?.runs ?: continue
            for (run in runs) {
                val typeStr =
                    run.navigationEndpoint?.watchEndpoint?.watchEndpointMusicSupportedConfigs
                        ?.watchEndpointMusicConfig?.musicVideoType
                        ?: run.navigationEndpoint?.browseEndpoint?.browseEndpointContextSupportedConfigs
                            ?.browseEndpointContextMusicConfig?.pageType
                        ?: continue
                if (typeLike in typeStr) out += run
            }
        }
        return out
    }
}

internal fun Runs?.cleanText(): String? =
    this?.runs?.joinToString("") { it.text }?.let(ApiText::clean)?.takeIf { it.isNotBlank() }

data class HomePage(
    val chips: List<Chip>?,
    val sections: List<Section>,
    val continuation: String? = null,
) {
    data class Chip(
        val title: String,
        val endpoint: BrowseEndpoint?,
        val deselectEndpoint: BrowseEndpoint?,
    ) {
        companion object {
            fun fromChip(chip: SectionListRenderer.Header.ChipCloudRenderer.Chip): Chip? {
                val r = chip.chipCloudChipRenderer ?: return null
                val title = r.text.cleanText() ?: return null
                return Chip(
                    title = title,
                    endpoint = r.navigationEndpoint?.browseEndpoint?.takeIf { it.browseId.isNotBlank() },
                    deselectEndpoint = r.onDeselectedCommand?.browseEndpoint?.takeIf { it.browseId.isNotBlank() },
                )
            }
        }
    }

    data class Section(
        val title: String,
        val label: String?,
        val endpoint: BrowseEndpoint?,
        val items: List<YTItem>,
    ) {
        companion object {
            fun fromMusicCarouselShelfRenderer(renderer: MusicCarouselShelfRenderer): Section? {
                val header = renderer.header?.musicCarouselShelfBasicHeaderRenderer ?: return null
                val title = header.title.cleanText() ?: return null
                val items =
                    renderer.contents.orEmpty().mapNotNull { content ->
                        content?.musicTwoRowItemRenderer?.let { ItemParsers.fromTwoRow(it) }
                            ?: content?.musicResponsiveListItemRenderer?.let { ItemParsers.fromListItem(it) }
                    }
                if (items.isEmpty()) return null
                return Section(
                    title = title,
                    label = header.strapline.cleanText(),
                    endpoint =
                        header.moreContentButton?.buttonRenderer?.navigationEndpoint?.browseEndpoint
                            ?.takeIf { it.browseId.isNotBlank() }
                            ?: header.title?.runs?.firstNotNullOfOrNull { it.navigationEndpoint?.browseEndpoint }
                                ?.takeIf { it.browseId.isNotBlank() },
                    items = items,
                )
            }

            fun fromMusicShelfRenderer(renderer: MusicShelfRenderer): Section? {
                val title = renderer.title.cleanText() ?: return null
                val items =
                    renderer.contents.orEmpty().mapNotNull { content ->
                        content?.musicResponsiveListItemRenderer?.let { ItemParsers.fromListItem(it) }
                            ?: content?.musicTwoRowItemRenderer?.let { ItemParsers.fromTwoRow(it) }
                    }
                if (items.isEmpty()) return null
                return Section(
                    title = title,
                    label = null,
                    endpoint =
                        renderer.bottomEndpoint?.browseEndpoint?.takeIf { it.browseId.isNotBlank() }
                            ?: renderer.title?.runs?.firstNotNullOfOrNull { it.navigationEndpoint?.browseEndpoint }
                                ?.takeIf { it.browseId.isNotBlank() },
                    items = items,
                )
            }
        }
    }
}

data class SearchResult(
    val items: List<YTItem>,
    val continuation: String? = null,
)

data class SearchSummary(
    val title: String,
    val items: List<YTItem>,
)

data class SearchSummaryPage(
    val summaries: List<SearchSummary>,
)

data class PlaylistPage(
    val playlist: PlaylistItem,
    val songs: List<SongItem>,
    val songsContinuation: String?,
    val continuation: String?,
)

data class AlbumPage(
    val album: AlbumItem,
    val songs: List<SongItem>,
)

data class ArtistPage(
    val artist: ArtistItem,
    val description: String?,
    val sections: List<ArtistSection>,
    val bannerThumbnail: String? = null,
    val subscriberCountText: String? = null,
    val monthlyAudienceText: String? = null,
    val latestRelease: YTItem? = null,
) {
    enum class SectionKind {
        TOP_SONGS,
        LATEST_RELEASE,
        ALBUMS,
        SINGLES,
        VIDEOS,
        PLAYLISTS,
        RELATED_ARTISTS,
        OTHER,
    }

    data class ArtistSection(
        val title: String,
        val items: List<YTItem>,
        val moreEndpoint: BrowseEndpoint? = null,
        val kind: SectionKind = SectionKind.OTHER,
    )
}

data class LibraryPage(
    val items: List<YTItem>,
    val continuation: String?,
)

data class NextResult(
    val title: String? = null,
    val items: List<SongItem>,
    val currentIndex: Int? = null,
    val lyricsEndpoint: BrowseEndpoint? = null,
    val continuation: String?,
    val endpoint: WatchEndpoint,
)

object ItemParsers {
    private val MEDIA_TYPE_LABELS = setOf("song", "video", "single", "ep", "episode", "podcast", "album", "audiobook")
    private val METRIC_OR_DURATION_REGEX =
        Regex("^(\\d[\\d.,]*\\s*[KMBkmb]?\\s+(plays|views|listeners|subscribers|songs|tracks)|\\d{1,2}:\\d{2}(:\\d{2})?)$", RegexOption.IGNORE_CASE)

    private fun isNonArtistLabel(text: String): Boolean {
        val clean = text.trim()
        return clean.isEmpty() || METRIC_OR_DURATION_REGEX.matches(clean)
    }

    private fun extractArtistsFromGroups(groups: List<List<Run>>): List<Artist> {
        if (groups.isEmpty()) return emptyList()
        val artistEndpointGroup =
            groups.firstOrNull { group ->
                group.any { it.navigationEndpoint?.browseEndpoint?.isArtistLikeEndpoint == true }
            }
        val chosenGroup =
            artistEndpointGroup
                ?: run {
                    val firstText = groups.first().joinToString("") { it.text }.trim().lowercase()
                    if (groups.size > 1 && firstText in MEDIA_TYPE_LABELS) groups[1] else groups.first()
                }
        return chosenGroup
            .oddElements()
            .filter { run ->
                val id = run.navigationEndpoint?.browseEndpoint?.browseId?.takeIf(String::isNotBlank)
                id == null || (!id.startsWith("MPREb_") && !id.startsWith("VL"))
            }
            .mapNotNull { run ->
                val name = ApiText.clean(run.text)
                if (isNonArtistLabel(name)) null
                else Artist(name, run.navigationEndpoint?.browseEndpoint?.browseId?.takeIf(String::isNotBlank))
            }
    }

    fun fromTwoRow(renderer: MusicTwoRowItemRenderer): YTItem? {
        val thumb = renderer.thumbnailRenderer?.getThumbnailUrl() ?: return null
        val title = renderer.title.cleanText() ?: return null
        val navEndpoint = renderer.navigationEndpoint ?: return null

        return when {
            renderer.isSong -> {
                val videoId = navEndpoint.watchEndpoint?.videoId?.takeIf { it.isNotBlank() } ?: return null
                val allSubtitleRuns = renderer.subtitle?.runs.orEmpty()
                val artists = extractArtistsFromGroups(allSubtitleRuns.splitBySeparator())
                SongItem(
                    id = videoId,
                    title = title,
                    artists = artists,
                    album =
                        allSubtitleRuns
                            .firstOrNull { it.navigationEndpoint?.browseEndpoint?.browseId?.startsWith("MPREb_") == true }
                            ?.let { run ->
                                run.navigationEndpoint?.browseEndpoint?.browseId?.takeIf(String::isNotBlank)?.let { id ->
                                    Album(ApiText.clean(run.text), id)
                                }
                            },
                    musicVideoType = navEndpoint.musicVideoType,
                    thumbnail = thumb,
                    explicit = isExplicit(renderer.subtitleBadges),
                    endpoint = navEndpoint.watchEndpoint,
                )
            }
            renderer.isAlbum -> {
                val browseId = navEndpoint.browseEndpoint?.browseId?.takeIf { it.isNotBlank() } ?: return null
                val playlistId =
                    renderer.thumbnailOverlay?.musicItemThumbnailOverlayRenderer?.content
                        ?.musicPlayButtonRenderer?.playNavigationEndpoint?.watchPlaylistEndpoint?.playlistId
                        ?: ""
                val subtitleRuns = renderer.subtitle?.runs.orEmpty()
                val year = subtitleRuns.lastOrNull()?.text?.trim()?.toIntOrNull()?.takeIf { it in 1900..2100 }
                val artistCandidates =
                    subtitleRuns.filter { it.navigationEndpoint?.browseEndpoint?.isArtistLikeEndpoint == true }
                        .ifEmpty {
                            val groups = subtitleRuns.splitBySeparator()
                            val nonTypeGroups =
                                groups.filterNot { group ->
                                    val text = group.joinToString("") { it.text }.trim()
                                    text.lowercase() in MEDIA_TYPE_LABELS || (text.toIntOrNull() in 1900..2100)
                                }
                            nonTypeGroups.flatMap { it.oddElements() }
                        }
                val artists =
                    artistCandidates.mapNotNull { run ->
                        val name = ApiText.clean(run.text)
                        if (name.isBlank() || name == "&" || name == "," || (name.toIntOrNull() in 1900..2100)) null
                        else Artist(name, run.navigationEndpoint?.browseEndpoint?.browseId?.takeIf(String::isNotBlank))
                    }.ifEmpty { null }
                AlbumItem(
                    browseId = browseId,
                    playlistId = playlistId,
                    title = title,
                    artists = artists,
                    year = year,
                    thumbnail = thumb,
                    explicit = isExplicit(renderer.subtitleBadges),
                )
            }
            renderer.isPlaylist -> {
                val id = navEndpoint.browseEndpoint?.browseId?.removePrefix("VL")?.takeIf { it.isNotBlank() } ?: return null
                PlaylistItem(
                    id = id,
                    title = title,
                    author = renderer.subtitle?.runs?.firstOrNull()?.let { Artist(ApiText.clean(it.text), null) },
                    songCountText = renderer.subtitle?.runs?.lastOrNull()?.text,
                    thumbnail = thumb,
                    playEndpoint =
                        renderer.thumbnailOverlay?.musicItemThumbnailOverlayRenderer?.content
                            ?.musicPlayButtonRenderer?.playNavigationEndpoint?.watchPlaylistEndpoint,
                    shuffleEndpoint = findMenuEndpoint(renderer.menu, "MUSIC_SHUFFLE"),
                    radioEndpoint = findMenuEndpoint(renderer.menu, "MIX"),
                    isEditable =
                        renderer.menu?.menuRenderer?.items?.any {
                            it.menuNavigationItemRenderer?.icon?.iconType == "EDIT"
                        } == true,
                )
            }
            renderer.isArtist -> {
                val id = navEndpoint.browseEndpoint?.browseId?.takeIf { it.isNotBlank() } ?: return null
                ArtistItem(
                    id = id,
                    title = title,
                    thumbnail = thumb,
                    shuffleEndpoint = findMenuEndpoint(renderer.menu, "MUSIC_SHUFFLE"),
                    radioEndpoint = findMenuEndpoint(renderer.menu, "MIX"),
                )
            }
            else -> null
        }
    }

    fun fromCardShelf(renderer: MusicCardShelfRenderer): YTItem? {
        val thumb = renderer.thumbnail?.getThumbnailUrl() ?: return null
        val title = renderer.title.cleanText() ?: return null
        val subtitleRuns = renderer.subtitle?.runs.orEmpty()
        val subtitle = subtitleRuns.splitBySeparator()
        val onTap = renderer.onTap ?: renderer.title?.runs?.firstOrNull()?.navigationEndpoint ?: return null
        return when {
            onTap.watchEndpoint != null -> {
                val videoId = onTap.watchEndpoint.videoId?.takeIf { it.isNotBlank() } ?: return null
                SongItem(
                    id = videoId,
                    title = title,
                    artists = extractArtistsFromGroups(subtitle),
                    album =
                        subtitleRuns
                            .firstOrNull { it.navigationEndpoint?.browseEndpoint?.browseId?.startsWith("MPREb_") == true }
                            ?.let { run ->
                                run.navigationEndpoint?.browseEndpoint?.browseId?.takeIf(String::isNotBlank)?.let { id ->
                                    Album(ApiText.clean(run.text), id)
                                }
                            },
                    duration = subtitle.lastOrNull()?.firstOrNull()?.text?.parseTimeSeconds(),
                    musicVideoType = onTap.musicVideoType,
                    thumbnail = thumb,
                    explicit = isExplicit(renderer.subtitleBadges),
                    endpoint = onTap.watchEndpoint,
                )
            }
            onTap.browseEndpoint?.isArtistLikeEndpoint == true -> {
                val browseId = onTap.browseEndpoint.browseId.takeIf { it.isNotBlank() } ?: return null
                ArtistItem(
                    id = browseId,
                    title = title,
                    thumbnail = thumb,
                    shuffleEndpoint = null,
                    radioEndpoint = null,
                )
            }
            onTap.browseEndpoint?.isAlbumEndpoint == true -> {
                val browseId = onTap.browseEndpoint.browseId.takeIf { it.isNotBlank() } ?: return null
                AlbumItem(
                    browseId = browseId,
                    playlistId = "",
                    title = title,
                    artists = extractArtistsFromGroups(subtitle).ifEmpty { null },
                    year = subtitle.lastOrNull()?.firstOrNull()?.text?.trim()?.toIntOrNull()?.takeIf { it in 1900..2100 },
                    thumbnail = thumb,
                    explicit = isExplicit(renderer.subtitleBadges),
                )
            }
            onTap.browseEndpoint?.isPlaylistEndpoint == true -> {
                val id = onTap.browseEndpoint.browseId.removePrefix("VL").takeIf { it.isNotBlank() } ?: return null
                PlaylistItem(
                    id = id,
                    title = title,
                    author = subtitle.getOrNull(1)?.firstOrNull()?.let {
                        Artist(ApiText.clean(it.text), it.navigationEndpoint?.browseEndpoint?.browseId?.takeIf(String::isNotBlank))
                    },
                    songCountText = null,
                    thumbnail = thumb,
                )
            }
            else -> null
        }
    }

    fun fromListItem(renderer: MusicResponsiveListItemRenderer, fallbackThumb: String? = null): YTItem? {
        val thumb = renderer.thumbnail?.getThumbnailUrl() ?: fallbackThumb ?: return null
        val flexColumns = renderer.flexColumns.orEmpty()
        val title =
            flexColumns.firstOrNull()?.musicResponsiveListItemFlexColumnRenderer?.text.cleanText()
                ?: return null
        val secondaryLine =
            flexColumns.getOrNull(1)?.musicResponsiveListItemFlexColumnRenderer?.text?.runs
                ?.splitBySeparator().orEmpty()
        val tokens = PageHelper.extractLibraryTokensFromMenuItems(renderer.menu?.menuRenderer?.items)
        val navEndpoint = renderer.effectiveNavigationEndpoint

        return when {
            renderer.isSong -> {
                val videoId =
                    (renderer.playlistItemData?.videoId
                        ?: renderer.navigationEndpoint?.watchEndpoint?.videoId
                        ?: renderer.overlay?.musicItemThumbnailOverlayRenderer?.content
                            ?.musicPlayButtonRenderer?.playNavigationEndpoint?.watchEndpoint?.videoId
                        ?: flexColumns.firstOrNull()?.musicResponsiveListItemFlexColumnRenderer
                            ?.text?.runs?.firstOrNull()?.navigationEndpoint?.watchEndpoint?.videoId)
                        ?.takeIf { it.isNotBlank() }
                        ?: return null
                val allColumnGroups =
                    flexColumns.drop(1).flatMap { col ->
                        col?.musicResponsiveListItemFlexColumnRenderer?.text?.runs?.splitBySeparator().orEmpty()
                    }
                val artists =
                    allColumnGroups
                        .firstOrNull { group -> group.any { it.navigationEndpoint?.browseEndpoint?.isArtistLikeEndpoint == true } }
                        ?.let { extractArtistsFromGroups(listOf(it)) }
                        ?: extractArtistsFromGroups(secondaryLine)
                val duration =
                    renderer.fixedColumns.orEmpty().firstOrNull()?.musicResponsiveListItemFlexColumnRenderer?.text?.runs
                        ?.firstOrNull()?.text?.parseTimeSeconds()
                        ?: secondaryLine.lastOrNull()?.firstOrNull()?.text?.parseTimeSeconds()
                SongItem(
                    id = videoId,
                    title = title,
                    artists = artists,
                    album =
                        flexColumns.getOrNull(2)?.musicResponsiveListItemFlexColumnRenderer?.text
                            ?.runs?.firstOrNull()?.let {
                                val id = it.navigationEndpoint?.browseEndpoint?.browseId
                                if (!id.isNullOrBlank()) Album(ApiText.clean(it.text), id) else null
                            } ?: PageHelper.extractRuns(flexColumns, "MUSIC_PAGE_TYPE_ALBUM")
                            .firstOrNull()?.let {
                                val id = it.navigationEndpoint?.browseEndpoint?.browseId
                                if (!id.isNullOrBlank()) Album(ApiText.clean(it.text), id) else null
                            },
                    duration = duration,
                    musicVideoType = renderer.musicVideoType,
                    thumbnail = thumb,
                    explicit = isExplicit(renderer.badges),
                    endpoint =
                        renderer.overlay?.musicItemThumbnailOverlayRenderer?.content
                            ?.musicPlayButtonRenderer?.playNavigationEndpoint?.watchEndpoint
                            ?: renderer.navigationEndpoint?.watchEndpoint
                            ?: flexColumns.firstOrNull()?.musicResponsiveListItemFlexColumnRenderer
                                ?.text?.runs?.firstOrNull()?.navigationEndpoint?.watchEndpoint,
                    setVideoId =
                        renderer.playlistItemData?.playlistSetVideoId
                            ?: renderer.navigationEndpoint?.watchEndpoint?.playlistSetVideoId,
                    libraryAddToken = tokens.addToken,
                    libraryRemoveToken = tokens.removeToken,
                )
            }
            renderer.isArtist -> {
                val id = navEndpoint?.browseEndpoint?.browseId?.takeIf { it.isNotBlank() } ?: return null
                ArtistItem(
                    id = id,
                    title = title,
                    thumbnail = thumb,
                    shuffleEndpoint = findMenuEndpoint(renderer.menu, "MUSIC_SHUFFLE"),
                    radioEndpoint = findMenuEndpoint(renderer.menu, "MIX"),
                )
            }
            renderer.isAlbum -> {
                val browseId = navEndpoint?.browseEndpoint?.browseId?.takeIf { it.isNotBlank() } ?: return null
                val playlistId =
                    renderer.overlay?.musicItemThumbnailOverlayRenderer?.content
                        ?.musicPlayButtonRenderer?.playNavigationEndpoint?.anyWatchEndpoint?.playlistId
                        ?: ""
                val albumArtists =
                    extractArtistsFromGroups(secondaryLine)
                        .filter { it.name.toIntOrNull() !in 1900..2100 }
                        .ifEmpty { null }
                val year =
                    secondaryLine.lastOrNull()?.firstOrNull()?.text?.trim()?.toIntOrNull()
                        ?.takeIf { it in 1900..2100 }
                AlbumItem(
                    browseId = browseId,
                    playlistId = playlistId,
                    title = title,
                    artists = albumArtists,
                    year = year,
                    thumbnail = thumb,
                    explicit = isExplicit(renderer.badges),
                )
            }
            renderer.isPlaylist -> {
                val id = navEndpoint?.browseEndpoint?.browseId?.removePrefix("VL")?.takeIf { it.isNotBlank() } ?: return null
                PlaylistItem(
                    id = id,
                    title = title,
                    author = secondaryLine.firstOrNull()?.firstOrNull()?.let {
                        Artist(ApiText.clean(it.text), it.navigationEndpoint?.browseEndpoint?.browseId?.takeIf(String::isNotBlank))
                    },
                    songCountText = secondaryLine.lastOrNull()?.lastOrNull()?.text,
                    thumbnail = thumb,
                    playEndpoint =
                        renderer.overlay?.musicItemThumbnailOverlayRenderer?.content
                            ?.musicPlayButtonRenderer?.playNavigationEndpoint?.watchPlaylistEndpoint,
                    shuffleEndpoint = findMenuEndpoint(renderer.menu, "MUSIC_SHUFFLE"),
                    radioEndpoint = findMenuEndpoint(renderer.menu, "MIX"),
                )
            }
            else -> null
        }
    }

    fun fromPlaylistPanelVideo(renderer: PlaylistPanelVideoRenderer): SongItem? {
        val videoId = renderer.videoId?.takeIf { it.isNotBlank() } ?: return null
        val title = renderer.title.cleanText() ?: return null
        val bylineRuns = (renderer.longBylineText ?: renderer.shortBylineText)?.runs.orEmpty()
        val bylineGroups = bylineRuns.splitBySeparator()
        val tokens = PageHelper.extractLibraryTokensFromMenuItems(renderer.menu?.menuRenderer?.items)
        val albumRun =
            bylineRuns.firstOrNull {
                val ep = it.navigationEndpoint?.browseEndpoint
                ep != null && (ep.isAlbumEndpoint || ep.browseId.startsWith("MPREb_"))
            } ?: bylineGroups.getOrNull(1)?.firstOrNull()
        val albumId = albumRun?.navigationEndpoint?.browseEndpoint?.browseId?.takeIf { it.isNotBlank() }
        return SongItem(
            id = videoId,
            title = title,
            artists = extractArtistsFromGroups(bylineGroups),
            album = albumId?.let { Album(ApiText.clean(albumRun.text), it) },
            duration = renderer.lengthText?.runs?.firstOrNull()?.text?.parseTimeSeconds(),
            musicVideoType = renderer.navigationEndpoint?.musicVideoType,
            thumbnail = renderer.thumbnail?.thumbnails?.lastOrNull { it.url.isNotBlank() }?.url ?: return null,
            explicit = isExplicit(renderer.badges),
            libraryAddToken = tokens.addToken,
            libraryRemoveToken = tokens.removeToken,
        )
    }

    fun isExplicit(badges: List<Badges>?): Boolean =
        badges?.any { it.musicInlineBadgeRenderer?.icon?.iconType == "MUSIC_EXPLICIT_BADGE" } == true

    fun findMenuEndpoint(menu: Menu?, iconType: String): WatchEndpoint? =
        menu?.menuRenderer?.items?.find {
            it.menuNavigationItemRenderer?.icon?.iconType == iconType
        }?.menuNavigationItemRenderer?.navigationEndpoint?.watchPlaylistEndpoint
}
