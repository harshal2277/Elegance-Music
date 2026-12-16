package com.elegance.innertube

import com.elegance.innertube.models.*
import com.elegance.innertube.models.YouTubeClient.Companion.WEB
import com.elegance.innertube.models.YouTubeClient.Companion.WEB_REMIX
import com.elegance.innertube.models.response.*
import com.elegance.innertube.pages.*
import com.elegance.innertube.pages.cleanText
import com.elegance.innertube.utils.ApiText
import io.ktor.client.call.body
import io.ktor.client.statement.bodyAsText
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive

/**
 * High-level YouTube Music InnerTube API facade.
 */
object YouTube {
    private val innerTube = InnerTube()
    private val VISITOR_DATA_REGEX = Regex("^Cg[t|s]")

    var locale: YouTubeLocale
        get() = innerTube.locale
        set(value) {
            innerTube.locale = value
        }

    var visitorData: String?
        get() = innerTube.visitorData
        set(value) {
            innerTube.visitorData = value
        }

    var dataSyncId: String?
        get() = innerTube.dataSyncId
        set(value) {
            innerTube.dataSyncId = value
        }

    var cookie: String?
        get() = innerTube.cookie
        set(value) {
            innerTube.cookie = value
        }

    var useLoginForBrowse: Boolean
        get() = innerTube.useLoginForBrowse
        set(value) {
            innerTube.useLoginForBrowse = value
        }

    enum class SearchFilter(val value: String) {
        SONG("EgWKAQIIAWoKEAkQBRAKEAMQBA%3D%3D"),
        VIDEO("EgWKAQIQAWoKEAkQChAFEAMQBA%3D%3D"),
        ALBUM("EgWKAQIYAWoKEAkQChAFEAMQBA%3D%3D"),
        ARTIST("EgWKAQIgAWoKEAkQChAFEAMQBA%3D%3D"),
        PLAYLIST("EgWKAQIoAWoKEAkQChAFEAMQBA%3D%3D"),
    }

    suspend fun visitorData(): Result<String> = runCatching {
        val raw = innerTube.getSwJsData().bodyAsText()
        val jsonPayload = if (raw.startsWith(")]}'")) raw.substring(5) else raw
        Json.parseToJsonElement(jsonPayload)
            .jsonArray[0].jsonArray[2].jsonArray
            .first { elem ->
                (elem as? JsonPrimitive)?.contentOrNull?.let { VISITOR_DATA_REGEX.containsMatchIn(it) } == true
            }
            .jsonPrimitive.content
    }

    suspend fun refreshVisitorData(): Result<String> = visitorData().onSuccess { visitorData = it }

    suspend fun accountInfo(): Result<AccountInfo> = runCatching {
        parseAccountInfoResponse(innerTube.accountMenu(WEB_REMIX).body<AccountMenuResponse>())
            ?: error("Account info unavailable")
    }

    internal fun parseAccountInfoResponse(response: AccountMenuResponse): AccountInfo? =
        response.actions.firstNotNullOfOrNull {
            it.openPopupAction?.popup?.multiPageMenuRenderer?.header?.activeAccountHeaderRenderer?.toAccountInfo()
        }

    suspend fun home(
        continuation: String? = null,
        browseId: String = "FEmusic_home",
        params: String? = null,
    ): Result<HomePage> = runCatching {
        if (continuation != null) {
            val response = innerTube.browse(WEB_REMIX, continuation = continuation).body<BrowseResponse>()
            return@runCatching parseHomeContinuationResponse(response)
        }

        val response = innerTube.browse(WEB_REMIX, browseId = browseId, params = params).body<BrowseResponse>()
        parseHomeResponse(response)
    }

    internal fun parseHomeContinuationResponse(response: BrowseResponse): HomePage {
        val cont = response.continuationContents?.sectionListContinuation
        val sections =
            cont?.contents.orEmpty()
                .mapNotNull { it.musicCarouselShelfRenderer }
                .mapNotNull { HomePage.Section.fromMusicCarouselShelfRenderer(it) }
        return HomePage(null, sections, cont?.continuations?.getContinuation())
    }

    private fun extractSectionList(response: BrowseResponse): SectionListRenderer? =
        response.contents?.singleColumnBrowseResultsRenderer?.tabs
            ?.firstNotNullOfOrNull { it?.tabRenderer?.content?.sectionListRenderer }
            ?: response.contents?.sectionListRenderer

    internal fun parseHomeResponse(response: BrowseResponse): HomePage {
        val sectionList = extractSectionList(response)
        val sections =
            sectionList?.contents.orEmpty()
                .mapNotNull { it?.musicCarouselShelfRenderer }
                .mapNotNull { HomePage.Section.fromMusicCarouselShelfRenderer(it) }
        val chips = sectionList?.header?.chipCloudRenderer?.chips?.mapNotNull { it?.let(HomePage.Chip::fromChip) }
        return HomePage(chips, sections, sectionList?.continuations?.getContinuation())
    }

    suspend fun charts(): Result<HomePage> = runCatching {
        val response = innerTube.browse(WEB_REMIX, browseId = "FEmusic_charts").body<BrowseResponse>()
        parseChartsResponse(response)
    }

    internal fun parseChartsResponse(response: BrowseResponse): HomePage {
        val sectionList = extractSectionList(response)
        val sections =
            sectionList?.contents.orEmpty().mapNotNull { content ->
                content?.musicCarouselShelfRenderer?.let { HomePage.Section.fromMusicCarouselShelfRenderer(it) }
                    ?: content?.musicShelfRenderer?.let { HomePage.Section.fromMusicShelfRenderer(it) }
            }
        val chips = sectionList?.header?.chipCloudRenderer?.chips?.mapNotNull { it?.let(HomePage.Chip::fromChip) }
        return HomePage(chips, sections, sectionList?.continuations?.getContinuation())
    }

    suspend fun searchSuggestions(query: String): Result<SearchSuggestions> = runCatching {
        parseSearchSuggestionsResponse(innerTube.getSearchSuggestions(WEB_REMIX, query).body<GetSearchSuggestionsResponse>())
    }

    internal fun parseSearchSuggestionsResponse(response: GetSearchSuggestionsResponse): SearchSuggestions {
        val queries =
            response.contents?.getOrNull(0)?.searchSuggestionsSectionRenderer?.contents.orEmpty()
                .mapNotNull { item ->
                    item.searchSuggestionRenderer?.suggestion?.runs?.joinToString("") { it.text }
                }
        val items =
            response.contents?.getOrNull(1)?.searchSuggestionsSectionRenderer?.contents.orEmpty()
                .mapNotNull { it.musicResponsiveListItemRenderer?.let { r -> ItemParsers.fromListItem(r) } }
        return SearchSuggestions(queries, items)
    }

    suspend fun searchSummary(query: String): Result<SearchSummaryPage> = runCatching {
        parseSearchSummaryResponse(innerTube.search(WEB_REMIX, query = query).body<SearchResponse>())
    }

    internal fun parseSearchSummaryResponse(response: SearchResponse): SearchSummaryPage {
        val contents =
            response.contents?.tabbedSearchResultsRenderer?.tabs
                ?.firstNotNullOfOrNull { it?.tabRenderer }
                ?.content?.sectionListRenderer?.contents.orEmpty()

        val summaries = mutableListOf<SearchSummary>()
        contents.forEach { content ->
            content?.musicCardShelfRenderer?.let { card ->
                val list =
                    listOfNotNull(ItemParsers.fromCardShelf(card)) +
                        card.contents.orEmpty().mapNotNull { it.musicResponsiveListItemRenderer }
                            .mapNotNull { ItemParsers.fromListItem(it) }
                if (list.isNotEmpty()) {
                    val title = card.header?.musicCardShelfHeaderBasicRenderer?.title?.runs?.firstOrNull()?.text ?: "Top result"
                    summaries += SearchSummary(title, list.distinctBy { it.id })
                }
            }
            content?.musicShelfRenderer?.let { shelf ->
                val list =
                    shelf.contents?.getItems().orEmpty()
                        .mapNotNull { ItemParsers.fromListItem(it) }
                        .distinctBy { it.id }
                if (list.isNotEmpty()) {
                    val title = shelf.title?.runs?.firstOrNull()?.text ?: "Results"
                    summaries += SearchSummary(title, list)
                }
            }
        }
        return SearchSummaryPage(summaries)
    }

    suspend fun search(query: String, filter: SearchFilter): Result<SearchResult> = runCatching {
        parseSearchResponse(innerTube.search(WEB_REMIX, query = query, params = filter.value).body<SearchResponse>())
    }

    internal fun parseSearchResponse(response: SearchResponse): SearchResult {
        val shelf =
            response.contents?.tabbedSearchResultsRenderer?.tabs
                ?.firstNotNullOfOrNull { it?.tabRenderer }
                ?.content?.sectionListRenderer?.contents
                ?.firstNotNullOfOrNull { it?.musicShelfRenderer }
        return SearchResult(
            items = shelf?.contents?.getItems().orEmpty().mapNotNull { ItemParsers.fromListItem(it) },
            continuation = shelf?.continuations?.getContinuation(),
        )
    }

    suspend fun searchContinuation(continuation: String): Result<SearchResult> = runCatching {
        parseSearchContinuationResponse(innerTube.search(WEB_REMIX, continuation = continuation).body<SearchResponse>())
    }

    internal fun parseSearchContinuationResponse(response: SearchResponse): SearchResult {
        val shelf = response.continuationContents?.musicShelfContinuation
        val items = shelf?.contents.orEmpty().mapNotNull { it.musicResponsiveListItemRenderer?.let(ItemParsers::fromListItem) }
        return SearchResult(items = items, continuation = if (items.isEmpty()) null else shelf?.continuations?.getContinuation())
    }

    suspend fun playlist(playlistId: String): Result<PlaylistPage> = runCatching {
        val cleanId = playlistId.removePrefix("VL")
        val response = innerTube.browse(WEB_REMIX, browseId = "VL$cleanId", setLogin = true).body<BrowseResponse>()
        parsePlaylistResponse(cleanId, response)
    }

    internal fun parsePlaylistResponse(playlistId: String, response: BrowseResponse): PlaylistPage {
        val cleanId = playlistId.removePrefix("VL")
        val tabContents =
            (response.contents?.twoColumnBrowseResultsRenderer?.tabs
                ?.firstNotNullOfOrNull { it?.tabRenderer }
                ?: response.contents?.singleColumnBrowseResultsRenderer?.tabs
                    ?.firstNotNullOfOrNull { it?.tabRenderer })
                ?.content?.sectionListRenderer?.contents.orEmpty()
        val header =
            tabContents.firstNotNullOfOrNull { it?.musicResponsiveHeaderRenderer }
                ?: tabContents.firstNotNullOfOrNull { it?.musicEditablePlaylistDetailHeaderRenderer?.header?.musicResponsiveHeaderRenderer }
                ?: response.header?.musicEditablePlaylistDetailHeaderRenderer?.header?.musicResponsiveHeaderRenderer
                ?: response.header?.musicResponsiveHeaderRenderer
        val detailHeader = response.header?.musicDetailHeaderRenderer
        val isEditable =
            tabContents.any { it?.musicEditablePlaylistDetailHeaderRenderer != null } ||
                response.header?.musicEditablePlaylistDetailHeaderRenderer != null
        val secondarySectionList = response.contents?.twoColumnBrowseResultsRenderer?.secondaryContents?.sectionListRenderer
        val shelfContent =
            secondarySectionList?.contents?.firstOrNull {
                it?.musicPlaylistShelfRenderer != null || it?.musicShelfRenderer != null
            } ?: tabContents.firstOrNull {
                it?.musicPlaylistShelfRenderer != null || it?.musicShelfRenderer != null
            }
        val rawItems =
            shelfContent?.musicPlaylistShelfRenderer?.contents?.getItems()
                ?: shelfContent?.musicShelfRenderer?.contents?.getItems()
                ?: emptyList()
        val songs = rawItems.mapNotNull { ItemParsers.fromListItem(it) as? SongItem }

        val headerMenu =
            header?.buttons?.firstNotNullOfOrNull { it.menuRenderer }?.let { Menu(menuRenderer = it) }
                ?: detailHeader?.menu
        val playEndpoint =
            header?.buttons?.firstNotNullOfOrNull {
                it.musicPlayButtonRenderer?.playNavigationEndpoint?.anyWatchEndpoint
            }

        return PlaylistPage(
            playlist =
                PlaylistItem(
                    id = cleanId,
                    title =
                        header?.title?.runs?.firstOrNull()?.text?.let(ApiText::clean)?.takeIf { it.isNotBlank() }
                            ?: detailHeader?.title?.runs?.firstOrNull()?.text?.let(ApiText::clean)?.takeIf { it.isNotBlank() }
                            ?: "Playlist",
                    author =
                        header?.straplineTextOne?.runs?.firstOrNull()?.let {
                            Artist(ApiText.clean(it.text), it.navigationEndpoint?.browseEndpoint?.browseId?.takeIf(String::isNotBlank))
                        },
                    songCountText =
                        header?.secondSubtitle?.runs?.firstOrNull()?.text
                            ?: detailHeader?.secondSubtitle?.runs?.firstOrNull()?.text,
                    thumbnail =
                        header?.thumbnail?.getThumbnailUrl()
                            ?: detailHeader?.thumbnail?.getThumbnailUrl(),
                    playEndpoint = playEndpoint,
                    shuffleEndpoint = ItemParsers.findMenuEndpoint(headerMenu, "MUSIC_SHUFFLE"),
                    radioEndpoint = ItemParsers.findMenuEndpoint(headerMenu, "MIX"),
                    isEditable = isEditable,
                ),
            songs = songs,
            songsContinuation =
                shelfContent?.musicPlaylistShelfRenderer?.contents?.getContinuation()
                    ?: shelfContent?.musicPlaylistShelfRenderer?.continuations?.getContinuation()
                    ?: shelfContent?.musicShelfRenderer?.contents?.getContinuation()
                    ?: shelfContent?.musicShelfRenderer?.continuations?.getContinuation(),
            continuation = secondarySectionList?.continuations?.getContinuation(),
        )
    }

    suspend fun playlistContinuation(continuation: String): Result<Pair<List<SongItem>, String?>> = runCatching {
        parsePlaylistContinuationResponse(
            innerTube.browse(WEB_REMIX, continuation = continuation, setLogin = true).body<BrowseResponse>(),
        )
    }

    internal fun parsePlaylistContinuationResponse(response: BrowseResponse): Pair<List<SongItem>, String?> {
        val shelf = response.continuationContents?.musicPlaylistShelfContinuation
        val songs =
            shelf?.contents.orEmpty()
                .mapNotNull { it.musicResponsiveListItemRenderer }
                .mapNotNull { ItemParsers.fromListItem(it) as? SongItem }
        val next = shelf?.continuations?.getContinuation() ?: shelf?.contents?.getContinuation()
        return songs to next
    }

    suspend fun album(browseId: String): Result<AlbumPage> = runCatching {
        parseAlbumResponse(browseId, innerTube.browse(WEB_REMIX, browseId = browseId, setLogin = true).body<BrowseResponse>())
    }

    internal fun parseAlbumResponse(browseId: String, response: BrowseResponse): AlbumPage {
        val tabContents =
            (response.contents?.twoColumnBrowseResultsRenderer?.tabs
                ?.firstNotNullOfOrNull { it?.tabRenderer }
                ?: response.contents?.singleColumnBrowseResultsRenderer?.tabs
                    ?.firstNotNullOfOrNull { it?.tabRenderer })
                ?.content?.sectionListRenderer?.contents.orEmpty()
        val header =
            tabContents.firstNotNullOfOrNull { it?.musicResponsiveHeaderRenderer }
                ?: response.header?.musicResponsiveHeaderRenderer
        val detailHeader = response.header?.musicDetailHeaderRenderer
        val shelf =
            tabContents.firstNotNullOfOrNull { it?.musicShelfRenderer }
                ?: response.contents?.twoColumnBrowseResultsRenderer?.secondaryContents
                    ?.sectionListRenderer?.contents?.firstNotNullOfOrNull { it?.musicShelfRenderer }

        val title =
            header?.title?.runs?.firstOrNull()?.text?.let(ApiText::clean)?.takeIf { it.isNotBlank() }
                ?: detailHeader?.title?.runs?.firstOrNull()?.text?.let(ApiText::clean)?.takeIf { it.isNotBlank() }
                ?: "Album"
        val thumb =
            response.background?.getThumbnailUrl()
                ?: header?.thumbnail?.getThumbnailUrl()
                ?: detailHeader?.thumbnail?.getThumbnailUrl()
                ?: ""
        val playlistId =
            response.microformat?.microformatDataRenderer?.urlCanonical
                ?.takeIf { it.contains("=") }
                ?.substringAfterLast("=")
                ?.takeIf { it.isNotBlank() }
                ?: header?.buttons?.firstNotNullOfOrNull {
                    it.musicPlayButtonRenderer?.playNavigationEndpoint?.anyWatchEndpoint?.playlistId
                }
                ?: ""
        val artists =
            header?.straplineTextOne?.runs?.oddElements()?.map {
                Artist(ApiText.clean(it.text), it.navigationEndpoint?.browseEndpoint?.browseId?.takeIf(String::isNotBlank))
            }?.ifEmpty { null }
                ?: detailHeader?.subtitle?.runs?.splitBySeparator()?.getOrNull(1)?.oddElements()?.map {
                    Artist(ApiText.clean(it.text), it.navigationEndpoint?.browseEndpoint?.browseId?.takeIf(String::isNotBlank))
                }
                ?: emptyList()
        val albumItem =
            AlbumItem(
                browseId = browseId,
                playlistId = playlistId,
                title = title,
                artists = artists,
                year =
                    header?.subtitle?.runs?.lastOrNull()?.text?.toIntOrNull()
                        ?: detailHeader?.subtitle?.runs?.lastOrNull()?.text?.toIntOrNull(),
                thumbnail = thumb,
                explicit = ItemParsers.isExplicit(header?.subtitleBadges ?: detailHeader?.subtitleBadges),
            )
        val songs =
            shelf?.contents?.getItems().orEmpty()
                .mapNotNull { ItemParsers.fromListItem(it, fallbackThumb = thumb) as? SongItem }
                .map { if (it.artists.isEmpty()) it.copy(artists = artists) else it }
        return AlbumPage(albumItem, songs)
    }

    suspend fun artist(browseId: String): Result<ArtistPage> = runCatching {
        parseArtistResponse(browseId, innerTube.browse(WEB_REMIX, browseId = browseId, setLogin = true).body<BrowseResponse>())
    }

    suspend fun browseItems(browseId: String, params: String? = null): Result<List<YTItem>> = runCatching {
        parseBrowseItemsResponse(
            innerTube.browse(WEB_REMIX, browseId = browseId, params = params, setLogin = true).body<BrowseResponse>(),
        )
    }

    internal fun parseBrowseItemsResponse(response: BrowseResponse): List<YTItem> {
        val primaryContents = extractSectionList(response)?.contents.orEmpty()
        val secondaryContents =
            response.contents?.twoColumnBrowseResultsRenderer?.secondaryContents
                ?.sectionListRenderer?.contents.orEmpty()
        return (primaryContents + secondaryContents).flatMap { content ->
            when {
                content?.musicPlaylistShelfRenderer != null ->
                    content.musicPlaylistShelfRenderer.contents.getItems().mapNotNull { ItemParsers.fromListItem(it) }
                content?.musicShelfRenderer != null ->
                    content.musicShelfRenderer.contents.orEmpty().mapNotNull {
                        it?.musicResponsiveListItemRenderer?.let { r -> ItemParsers.fromListItem(r) }
                            ?: it?.musicTwoRowItemRenderer?.let { r -> ItemParsers.fromTwoRow(r) }
                    }
                content?.gridRenderer != null ->
                    content.gridRenderer.items.mapNotNull {
                        it.musicTwoRowItemRenderer?.let(ItemParsers::fromTwoRow)
                            ?: it.musicResponsiveListItemRenderer?.let(ItemParsers::fromListItem)
                    }
                content?.musicCarouselShelfRenderer != null ->
                    content.musicCarouselShelfRenderer.contents.orEmpty().mapNotNull {
                        it?.musicTwoRowItemRenderer?.let(ItemParsers::fromTwoRow)
                            ?: it?.musicResponsiveListItemRenderer?.let(ItemParsers::fromListItem)
                    }
                content?.musicCardShelfRenderer != null ->
                    listOfNotNull(ItemParsers.fromCardShelf(content.musicCardShelfRenderer)) +
                        content.musicCardShelfRenderer.contents.orEmpty().mapNotNull {
                            it.musicResponsiveListItemRenderer?.let(ItemParsers::fromListItem)
                                ?: it.musicTwoRowItemRenderer?.let(ItemParsers::fromTwoRow)
                        }
                else -> emptyList()
            }
        }.distinctBy { it.id }
    }

    internal fun parseArtistResponse(browseId: String, response: BrowseResponse): ArtistPage {
        val immersive = response.header?.musicImmersiveHeaderRenderer
        val visual = response.header?.musicVisualHeaderRenderer
        val musicHeader = response.header?.musicHeaderRenderer
        val headerTitle =
            immersive?.title.cleanText()
                ?: visual?.title.cleanText()
                ?: musicHeader?.title.cleanText()
        val name = headerTitle ?: "Artist"
        val avatarThumb =
            visual?.foregroundThumbnail?.getThumbnailUrl()
                ?: immersive?.thumbnail?.getThumbnailUrl()
                ?: visual?.thumbnail?.getThumbnailUrl()
        val bannerThumb =
            immersive?.thumbnail?.getThumbnailUrl()
                ?: visual?.thumbnail?.getThumbnailUrl()
                ?: visual?.foregroundThumbnail?.getThumbnailUrl()

        val subRenderer =
            (immersive?.subscriptionButton ?: visual?.subscriptionButton ?: musicHeader?.subscriptionButton)
                ?.subscribeButtonRenderer
        val subscriberCountText =
            subRenderer?.longSubscriberCountText.cleanText()
                ?: subRenderer?.subscriberCountWithSubscribeText.cleanText()
                    ?.takeIf { !it.equals("Subscribe", ignoreCase = true) && !it.startsWith("Subscribe ", ignoreCase = true) }
                ?: subRenderer?.subscriberCountText.cleanText()
                ?: subRenderer?.shortSubscriberCountText.cleanText()
        val monthlyAudienceText =
            immersive?.monthlyListenerCount.cleanText()
                ?: visual?.monthlyListenerCount.cleanText()

        val sectionContents = extractSectionList(response)?.contents.orEmpty()
        val description =
            immersive?.description.cleanText()
                ?: sectionContents.firstNotNullOfOrNull { it?.musicDescriptionShelfRenderer?.description.cleanText() }

        val rawSections =
            sectionContents.mapNotNull { content ->
                when {
                    content?.musicCarouselShelfRenderer != null -> {
                        val carousel = content.musicCarouselShelfRenderer
                        val header = carousel.header?.musicCarouselShelfBasicHeaderRenderer ?: return@mapNotNull null
                        val title = header.title.cleanText() ?: return@mapNotNull null
                        val items =
                            carousel.contents.orEmpty().mapNotNull {
                                it?.musicTwoRowItemRenderer?.let(ItemParsers::fromTwoRow)
                                    ?: it?.musicResponsiveListItemRenderer?.let(ItemParsers::fromListItem)
                            }.let { backfillArtistOnItems(it, headerTitle, browseId) }
                        if (items.isEmpty()) return@mapNotNull null
                        val moreEndpoint =
                            header.moreContentButton?.buttonRenderer?.navigationEndpoint?.browseEndpoint
                                ?.takeIf { it.browseId.isNotBlank() }
                                ?: header.title?.runs?.firstNotNullOfOrNull { it.navigationEndpoint?.browseEndpoint }
                                    ?.takeIf { it.browseId.isNotBlank() }
                        ArtistPage.ArtistSection(
                            title = title,
                            items = items,
                            moreEndpoint = moreEndpoint,
                            kind = classifyArtistSectionKind(title, items),
                        )
                    }
                    content?.musicShelfRenderer != null -> {
                        val shelf = content.musicShelfRenderer
                        val title = shelf.title.cleanText() ?: "Songs"
                        val items =
                            shelf.contents.orEmpty().mapNotNull {
                                it?.musicResponsiveListItemRenderer?.let(ItemParsers::fromListItem)
                                    ?: it?.musicTwoRowItemRenderer?.let(ItemParsers::fromTwoRow)
                            }.let { backfillArtistOnItems(it, headerTitle, browseId) }
                        if (items.isEmpty()) return@mapNotNull null
                        val moreEndpoint =
                            shelf.bottomEndpoint?.browseEndpoint?.takeIf { it.browseId.isNotBlank() }
                                ?: shelf.title?.runs?.firstNotNullOfOrNull { it.navigationEndpoint?.browseEndpoint }
                                    ?.takeIf { it.browseId.isNotBlank() }
                        ArtistPage.ArtistSection(
                            title = title,
                            items = items,
                            moreEndpoint = moreEndpoint,
                            kind = classifyArtistSectionKind(title, items),
                        )
                    }
                    content?.musicCardShelfRenderer != null -> {
                        val card = content.musicCardShelfRenderer
                        val title = card.header?.musicCardShelfHeaderBasicRenderer?.title.cleanText() ?: "Latest release"
                        val items =
                            (listOfNotNull(ItemParsers.fromCardShelf(card)) +
                                card.contents.orEmpty().mapNotNull {
                                    it.musicResponsiveListItemRenderer?.let(ItemParsers::fromListItem)
                                        ?: it.musicTwoRowItemRenderer?.let(ItemParsers::fromTwoRow)
                                })
                                .distinctBy { it.id }
                                .let { backfillArtistOnItems(it, headerTitle, browseId) }
                        if (items.isEmpty()) return@mapNotNull null
                        ArtistPage.ArtistSection(
                            title = title,
                            items = items,
                            moreEndpoint = null,
                            kind = classifyArtistSectionKind(title, items),
                        )
                    }
                    content?.gridRenderer != null -> {
                        val grid = content.gridRenderer
                        val title = grid.header?.gridHeaderRenderer?.title.cleanText() ?: "Releases"
                        val items =
                            grid.items.mapNotNull {
                                it.musicTwoRowItemRenderer?.let(ItemParsers::fromTwoRow)
                                    ?: it.musicResponsiveListItemRenderer?.let(ItemParsers::fromListItem)
                            }.let { backfillArtistOnItems(it, headerTitle, browseId) }
                        if (items.isEmpty()) return@mapNotNull null
                        ArtistPage.ArtistSection(
                            title = title,
                            items = items,
                            moreEndpoint = null,
                            kind = classifyArtistSectionKind(title, items),
                        )
                    }
                    else -> null
                }
            }

        val orderedSections = rawSections.sortedBy { artistSectionPriority(it.kind) }
        val latestRelease =
            orderedSections.firstOrNull { it.kind == ArtistPage.SectionKind.LATEST_RELEASE }?.items?.firstOrNull()
                ?: orderedSections
                    .filter { it.kind == ArtistPage.SectionKind.SINGLES || it.kind == ArtistPage.SectionKind.ALBUMS }
                    .mapNotNull { it.items.firstOrNull() }
                    .maxByOrNull { (it as? AlbumItem)?.year ?: 0 }

        val playSource = immersive?.playButton ?: visual?.playButton
        val radioSource = immersive?.startRadioButton ?: visual?.startRadioButton

        return ArtistPage(
            artist =
                ArtistItem(
                    id = browseId,
                    title = name,
                    thumbnail = avatarThumb,
                    shuffleEndpoint =
                        playSource?.buttonRenderer?.navigationEndpoint?.anyWatchEndpoint
                            ?: playSource?.musicPlayButtonRenderer?.playNavigationEndpoint?.anyWatchEndpoint,
                    radioEndpoint =
                        radioSource?.buttonRenderer?.navigationEndpoint?.anyWatchEndpoint
                            ?: radioSource?.musicPlayButtonRenderer?.playNavigationEndpoint?.anyWatchEndpoint,
                ),
            description = description,
            sections = orderedSections,
            bannerThumbnail = bannerThumb,
            subscriberCountText = subscriberCountText,
            monthlyAudienceText = monthlyAudienceText,
            latestRelease = latestRelease,
        )
    }

    private fun backfillArtistOnItems(items: List<YTItem>, artistName: String?, browseId: String): List<YTItem> {
        val cleanName = artistName?.takeIf { it.isNotBlank() } ?: return items
        val fallbackArtist = listOf(Artist(cleanName, browseId.takeIf { it.isNotBlank() }))
        return items.map { item ->
            when {
                item is SongItem && item.artists.isEmpty() -> item.copy(artists = fallbackArtist)
                item is AlbumItem && item.artists.isNullOrEmpty() -> item.copy(artists = fallbackArtist)
                else -> item
            }
        }
    }

    private fun classifyArtistSectionKind(title: String, items: List<YTItem>): ArtistPage.SectionKind {
        val lower = title.lowercase()
        val words = lower.split(' ', '&', '/', '-', '•').filter { it.isNotBlank() }
        return when {
            "latest" in lower || "new release" in lower -> ArtistPage.SectionKind.LATEST_RELEASE
            "video" in lower -> ArtistPage.SectionKind.VIDEOS
            "single" in lower || "ep" in words || "eps" in words -> ArtistPage.SectionKind.SINGLES
            "album" in lower -> ArtistPage.SectionKind.ALBUMS
            "song" in lower || "popular" in lower || "top track" in lower -> ArtistPage.SectionKind.TOP_SONGS
            "like" in lower || "similar" in lower || "related" in lower || "artist" in lower ->
                ArtistPage.SectionKind.RELATED_ARTISTS
            "featured" in lower || "playlist" in lower -> ArtistPage.SectionKind.PLAYLISTS
            items.all { it is ArtistItem } -> ArtistPage.SectionKind.RELATED_ARTISTS
            items.all { it is PlaylistItem } -> ArtistPage.SectionKind.PLAYLISTS
            items.all { it is SongItem && it.isVideoSong } -> ArtistPage.SectionKind.VIDEOS
            items.all { it is SongItem } -> ArtistPage.SectionKind.TOP_SONGS
            items.all { it is AlbumItem } -> ArtistPage.SectionKind.ALBUMS
            else -> ArtistPage.SectionKind.OTHER
        }
    }

    private fun artistSectionPriority(kind: ArtistPage.SectionKind): Int =
        when (kind) {
            ArtistPage.SectionKind.TOP_SONGS -> 0
            ArtistPage.SectionKind.LATEST_RELEASE -> 1
            ArtistPage.SectionKind.ALBUMS,
            ArtistPage.SectionKind.SINGLES,
            -> 2
            ArtistPage.SectionKind.VIDEOS -> 3
            ArtistPage.SectionKind.PLAYLISTS -> 4
            ArtistPage.SectionKind.OTHER -> 5
            ArtistPage.SectionKind.RELATED_ARTISTS -> 6
        }

    suspend fun library(browseId: String): Result<LibraryPage> = runCatching {
        parseLibraryResponse(innerTube.browse(WEB_REMIX, browseId = browseId, setLogin = true).body<BrowseResponse>())
    }

    internal fun parseLibraryResponse(response: BrowseResponse): LibraryPage {
        val contents =
            response.contents?.singleColumnBrowseResultsRenderer?.tabs
                ?.firstNotNullOfOrNull { it?.tabRenderer }
                ?.content?.sectionListRenderer?.contents.orEmpty()
        val grid = contents.firstNotNullOfOrNull { it?.gridRenderer }
        val shelf = contents.firstNotNullOfOrNull { it?.musicShelfRenderer }
        return when {
            grid != null -> {
                val items =
                    grid.items
                        .mapNotNull { it.musicTwoRowItemRenderer }
                        .mapNotNull { ItemParsers.fromTwoRow(it) }
                LibraryPage(items, grid.continuations?.getContinuation())
            }
            shelf != null -> {
                val items =
                    shelf.contents?.getItems().orEmpty()
                        .mapNotNull { ItemParsers.fromListItem(it) }
                LibraryPage(items, shelf.continuations?.getContinuation())
            }
            else -> LibraryPage(emptyList(), null)
        }
    }

    internal data class ParsedNextResponse(
        val result: NextResult,
        val automixEndpoint: WatchEndpoint?,
    )

    suspend fun next(endpoint: WatchEndpoint, continuation: String? = null): Result<NextResult> = runCatching {
        val response =
            innerTube.next(
                client = WEB_REMIX,
                videoId = endpoint.videoId,
                playlistId = endpoint.playlistId,
                playlistSetVideoId = endpoint.playlistSetVideoId,
                index = endpoint.index,
                params = endpoint.params,
                continuation = continuation,
            ).body<NextResponse>()
        val parsed = parseNextResponse(endpoint, response)
        if (parsed.automixEndpoint != null) {
            val autoResult = next(parsed.automixEndpoint).getOrThrow()
            return@runCatching autoResult.copy(
                title = parsed.result.title,
                items = (parsed.result.items + autoResult.items).distinctBy { it.id },
                lyricsEndpoint = parsed.result.lyricsEndpoint,
                currentIndex = parsed.result.currentIndex,
                endpoint = parsed.automixEndpoint,
            )
        }
        parsed.result
    }

    internal fun parseNextResponse(endpoint: WatchEndpoint, response: NextResponse): ParsedNextResponse {
        val panel =
            response.continuationContents?.playlistPanelContinuation
                ?: response.contents?.singleColumnMusicWatchNextResultsRenderer?.tabbedRenderer
                    ?.watchNextTabbedResultsRenderer?.tabs?.getOrNull(0)?.tabRenderer?.content
                    ?.musicQueueRenderer?.content?.playlistPanelRenderer
                ?: error("Missing playlistPanelRenderer")

        val title =
            response.contents?.singleColumnMusicWatchNextResultsRenderer?.tabbedRenderer
                ?.watchNextTabbedResultsRenderer?.tabs?.getOrNull(0)?.tabRenderer?.content
                ?.musicQueueRenderer?.header?.musicQueueHeaderRenderer?.subtitle?.runs?.firstOrNull()?.text

        val pairs =
            panel.contents.mapNotNull { c ->
                c.playlistPanelVideoRenderer?.let(ItemParsers::fromPlaylistPanelVideo)?.let {
                    it to c.playlistPanelVideoRenderer.selected
                }
            }
        val songs = pairs.map { it.first }
        val currentIdx = pairs.indexOfFirst { it.second }.takeIf { it >= 0 }
        val tabs =
            response.contents?.singleColumnMusicWatchNextResultsRenderer?.tabbedRenderer
                ?.watchNextTabbedResultsRenderer?.tabs
        val lyricsEndpoint = tabs?.getOrNull(1)?.tabRenderer?.endpoint?.browseEndpoint

        val automixEndpoint =
            panel.contents.lastOrNull()?.automixPreviewVideoRenderer?.content
                ?.automixPlaylistVideoRenderer?.navigationEndpoint?.watchPlaylistEndpoint

        return ParsedNextResponse(
            result =
                NextResult(
                    title = title,
                    items = songs,
                    currentIndex = currentIdx,
                    lyricsEndpoint = lyricsEndpoint,
                    continuation = panel.continuations?.getContinuation(),
                    endpoint = endpoint,
                ),
            automixEndpoint = automixEndpoint,
        )
    }

    suspend fun player(
        videoId: String,
        playlistId: String? = null,
        client: YouTubeClient = WEB_REMIX,
        signatureTimestamp: Int? = null,
        poToken: String? = null,
    ): Result<PlayerResponse> = runCatching {
        innerTube.player(client, videoId, playlistId, signatureTimestamp, poToken).body<PlayerResponse>()
    }

    suspend fun lyrics(endpoint: BrowseEndpoint): Result<String?> = runCatching {
        parseLyricsResponse(innerTube.browse(WEB_REMIX, endpoint.browseId, endpoint.params).body<BrowseResponse>())
    }

    internal fun parseLyricsResponse(response: BrowseResponse): String? =
        (response.contents?.sectionListRenderer?.contents
            ?: response.contents?.singleColumnBrowseResultsRenderer?.tabs
                ?.firstNotNullOfOrNull { it?.tabRenderer }
                ?.content?.sectionListRenderer?.contents)
            ?.firstOrNull { it?.musicDescriptionShelfRenderer != null }
            ?.musicDescriptionShelfRenderer?.description?.runs?.joinToString("") { it.text }

    suspend fun transcript(videoId: String): Result<String> = runCatching {
        parseTranscriptResponse(innerTube.getTranscript(WEB, videoId).body<GetTranscriptResponse>())
    }

    internal fun parseTranscriptResponse(response: GetTranscriptResponse): String =
        response.actions?.firstNotNullOfOrNull {
            it.updateEngagementPanelAction?.content?.transcriptRenderer?.body?.transcriptBodyRenderer?.cueGroups
        }?.mapNotNull { group ->
            val cue = group.transcriptCueGroupRenderer?.cues?.firstOrNull()?.transcriptCueRenderer ?: return@mapNotNull null
            val ms = cue.startOffsetMs
            val line = cue.cue?.simpleText?.trim('♪', ' ') ?: return@mapNotNull null
            "[%02d:%02d.%03d]%s".format(ms / 60000, (ms / 1000) % 60, ms % 1000, line)
        }?.takeIf { it.isNotEmpty() }?.joinToString("\n") ?: error("No transcript")

    suspend fun likeVideo(videoId: String, like: Boolean): Result<Unit> = runCatching {
        if (like) innerTube.likeVideo(WEB_REMIX, videoId) else innerTube.unlikeVideo(WEB_REMIX, videoId)
    }

    suspend fun feedback(tokens: List<String>): Result<Unit> = runCatching {
        innerTube.feedback(WEB_REMIX, tokens)
    }

    suspend fun createPlaylist(title: String): Result<String> = runCatching {
        innerTube.createPlaylist(WEB_REMIX, title).body<CreatePlaylistResponse>().playlistId
    }

    suspend fun addToPlaylist(playlistId: String, videoId: String): Result<Unit> = runCatching {
        innerTube.addToPlaylist(WEB_REMIX, playlistId, videoId)
    }

    suspend fun removeFromPlaylist(playlistId: String, videoId: String, setVideoId: String): Result<Unit> = runCatching {
        innerTube.removeFromPlaylist(WEB_REMIX, playlistId, videoId, setVideoId)
    }

    suspend fun deletePlaylist(playlistId: String): Result<Unit> = runCatching {
        innerTube.deletePlaylist(WEB_REMIX, playlistId)
    }
}
