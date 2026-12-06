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

private fun Runs?.cleanText(): String? =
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
) {
    data class ArtistSection(
        val title: String,
        val items: List<YTItem>,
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
    fun fromTwoRow(renderer: MusicTwoRowItemRenderer): YTItem? {
        val thumb = renderer.thumbnailRenderer?.getThumbnailUrl() ?: return null
        val title = renderer.title.cleanText() ?: return null
        val navEndpoint = renderer.navigationEndpoint ?: return null

        return when {
            renderer.isSong -> {
                val videoId = navEndpoint.watchEndpoint?.videoId?.takeIf { it.isNotBlank() } ?: return null
                val allSubtitleRuns = renderer.subtitle?.runs.orEmpty()
                val artistRuns =
                    allSubtitleRuns
                        .filter { it.navigationEndpoint?.browseEndpoint?.isArtistEndpoint == true }
                        .ifEmpty {
                            allSubtitleRuns.splitBySeparator().firstOrNull()?.oddElements().orEmpty()
                                .filter {
                                    val id = it.navigationEndpoint?.browseEndpoint?.browseId?.takeIf(String::isNotBlank)
                                    id == null || !id.startsWith("MPREb_")
                                }
                        }
                val artists =
                    artistRuns.mapNotNull { run ->
                        val name = ApiText.clean(run.text)
                        if (name.isBlank()) null
                        else Artist(name, run.navigationEndpoint?.browseEndpoint?.browseId?.takeIf(String::isNotBlank))
                    }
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
                AlbumItem(
                    browseId = browseId,
                    playlistId = playlistId,
                    title = title,
                    artists =
                        renderer.subtitle?.runs?.oddElements()?.drop(1)?.map {
                            Artist(ApiText.clean(it.text), it.navigationEndpoint?.browseEndpoint?.browseId?.takeIf(String::isNotBlank))
                        },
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
        val title = renderer.title?.runs?.firstOrNull()?.text?.let(ApiText::clean)?.takeIf { it.isNotBlank() } ?: return null
        val subtitle = renderer.subtitle?.runs?.splitBySeparator()
        val onTap = renderer.onTap ?: return null
        return when {
            onTap.watchEndpoint != null -> {
                val videoId = onTap.watchEndpoint.videoId?.takeIf { it.isNotBlank() } ?: return null
                SongItem(
                    id = videoId,
                    title = title,
                    artists =
                        subtitle?.getOrNull(1)?.oddElements()?.map {
                            Artist(ApiText.clean(it.text), it.navigationEndpoint?.browseEndpoint?.browseId?.takeIf(String::isNotBlank))
                        }.orEmpty(),
                    duration = subtitle?.lastOrNull()?.firstOrNull()?.text?.parseTimeSeconds(),
                    musicVideoType = onTap.musicVideoType,
                    thumbnail = thumb,
                    explicit = isExplicit(renderer.subtitleBadges),
                )
            }
            onTap.browseEndpoint?.isArtistEndpoint == true -> {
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
                    artists =
                        subtitle?.getOrNull(1)?.oddElements()?.map {
                            Artist(ApiText.clean(it.text), it.navigationEndpoint?.browseEndpoint?.browseId?.takeIf(String::isNotBlank))
                        },
                    thumbnail = thumb,
                    explicit = isExplicit(renderer.subtitleBadges),
                )
            }
            onTap.browseEndpoint?.isPlaylistEndpoint == true -> {
                val id = onTap.browseEndpoint.browseId.removePrefix("VL").takeIf { it.isNotBlank() } ?: return null
                PlaylistItem(
                    id = id,
                    title = title,
                    author = subtitle?.getOrNull(1)?.firstOrNull()?.let { Artist(ApiText.clean(it.text), null) },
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
                val artists =
                    PageHelper.extractRuns(flexColumns, "MUSIC_PAGE_TYPE_ARTIST").mapNotNull { run ->
                        val name = ApiText.clean(run.text)
                        if (name.isBlank()) null
                        else Artist(name, run.navigationEndpoint?.browseEndpoint?.browseId?.takeIf(String::isNotBlank))
                    }.ifEmpty {
                        secondaryLine.firstOrNull()?.oddElements().orEmpty().mapNotNull { run ->
                            val name = ApiText.clean(run.text)
                            if (name.isBlank()) null
                            else Artist(name, run.navigationEndpoint?.browseEndpoint?.browseId?.takeIf(String::isNotBlank))
                        }
                    }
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
                AlbumItem(
                    browseId = browseId,
                    playlistId = playlistId,
                    title = title,
                    artists =
                        secondaryLine.getOrNull(1)?.oddElements()?.map {
                            Artist(ApiText.clean(it.text), it.navigationEndpoint?.browseEndpoint?.browseId?.takeIf(String::isNotBlank))
                        },
                    year = secondaryLine.getOrNull(2)?.firstOrNull()?.text?.toIntOrNull(),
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
        val title = renderer.title?.runs?.firstOrNull()?.text?.let(ApiText::clean)?.takeIf { it.isNotBlank() } ?: return null
        val longByline = renderer.longBylineText?.runs?.splitBySeparator().orEmpty()
        val tokens = PageHelper.extractLibraryTokensFromMenuItems(renderer.menu?.menuRenderer?.items)
        val albumRun = longByline.getOrNull(1)?.firstOrNull()
        val albumId = albumRun?.navigationEndpoint?.browseEndpoint?.browseId?.takeIf { it.isNotBlank() }
        return SongItem(
            id = videoId,
            title = title,
            artists =
                longByline.firstOrNull()?.oddElements()?.map {
                    Artist(ApiText.clean(it.text), it.navigationEndpoint?.browseEndpoint?.browseId?.takeIf(String::isNotBlank))
                }.orEmpty(),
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
