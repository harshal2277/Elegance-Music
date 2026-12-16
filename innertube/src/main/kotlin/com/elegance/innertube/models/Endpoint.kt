package com.elegance.innertube.models

import kotlinx.serialization.Serializable

@Serializable
sealed class Endpoint

@Serializable
data class WatchEndpoint(
    val videoId: String? = null,
    val playlistId: String? = null,
    val playlistSetVideoId: String? = null,
    val params: String? = null,
    val index: Int? = null,
    val watchEndpointMusicSupportedConfigs: WatchEndpointMusicSupportedConfigs? = null,
) : Endpoint() {
    @Serializable
    data class WatchEndpointMusicSupportedConfigs(
        val watchEndpointMusicConfig: WatchEndpointMusicConfig? = null,
    ) {
        @Serializable
        data class WatchEndpointMusicConfig(
            val musicVideoType: String? = null,
        ) {
            companion object {
                const val MUSIC_VIDEO_TYPE_ATV = "MUSIC_VIDEO_TYPE_ATV"
                const val MUSIC_VIDEO_TYPE_OMV = "MUSIC_VIDEO_TYPE_OMV"
                const val MUSIC_VIDEO_TYPE_UGC = "MUSIC_VIDEO_TYPE_UGC"
                const val MUSIC_VIDEO_TYPE_PODCAST_EPISODE = "MUSIC_VIDEO_TYPE_PODCAST_EPISODE"
            }
        }
    }
}

@Serializable
data class BrowseEndpoint(
    val browseId: String = "",
    val params: String? = null,
    val browseEndpointContextSupportedConfigs: BrowseEndpointContextSupportedConfigs? = null,
) : Endpoint() {
    val isArtistEndpoint: Boolean
        get() =
            browseEndpointContextSupportedConfigs
                ?.browseEndpointContextMusicConfig
                ?.pageType
                .let {
                    it == BrowseEndpointContextSupportedConfigs.BrowseEndpointContextMusicConfig.MUSIC_PAGE_TYPE_ARTIST ||
                        it == BrowseEndpointContextSupportedConfigs.BrowseEndpointContextMusicConfig.MUSIC_PAGE_TYPE_LIBRARY_ARTIST ||
                        it == BrowseEndpointContextSupportedConfigs.BrowseEndpointContextMusicConfig.MUSIC_PAGE_TYPE_USER_CHANNEL
                }

    internal val isArtistLikeEndpoint: Boolean
        get() =
            isArtistEndpoint ||
                (browseEndpointContextSupportedConfigs?.browseEndpointContextMusicConfig?.pageType == null &&
                    browseId.startsWith("UC"))

    val isAlbumEndpoint: Boolean
        get() =
            browseEndpointContextSupportedConfigs
                ?.browseEndpointContextMusicConfig
                ?.pageType
                .let {
                    it == BrowseEndpointContextSupportedConfigs.BrowseEndpointContextMusicConfig.MUSIC_PAGE_TYPE_ALBUM ||
                        it == BrowseEndpointContextSupportedConfigs.BrowseEndpointContextMusicConfig.MUSIC_PAGE_TYPE_AUDIOBOOK
                }

    val isPlaylistEndpoint: Boolean
        get() =
            browseEndpointContextSupportedConfigs
                ?.browseEndpointContextMusicConfig
                ?.pageType ==
                BrowseEndpointContextSupportedConfigs.BrowseEndpointContextMusicConfig.MUSIC_PAGE_TYPE_PLAYLIST

    @Serializable
    data class BrowseEndpointContextSupportedConfigs(
        val browseEndpointContextMusicConfig: BrowseEndpointContextMusicConfig? = null,
    ) {
        @Serializable
        data class BrowseEndpointContextMusicConfig(
            val pageType: String? = null,
        ) {
            companion object {
                const val MUSIC_PAGE_TYPE_ALBUM = "MUSIC_PAGE_TYPE_ALBUM"
                const val MUSIC_PAGE_TYPE_AUDIOBOOK = "MUSIC_PAGE_TYPE_AUDIOBOOK"
                const val MUSIC_PAGE_TYPE_PLAYLIST = "MUSIC_PAGE_TYPE_PLAYLIST"
                const val MUSIC_PAGE_TYPE_ARTIST = "MUSIC_PAGE_TYPE_ARTIST"
                const val MUSIC_PAGE_TYPE_LIBRARY_ARTIST = "MUSIC_PAGE_TYPE_LIBRARY_ARTIST"
                const val MUSIC_PAGE_TYPE_USER_CHANNEL = "MUSIC_PAGE_TYPE_USER_CHANNEL"
            }
        }
    }
}

@Serializable
data class SearchEndpoint(
    val params: String? = null,
    val query: String? = null,
) : Endpoint()

@Serializable
data class FeedbackEndpoint(
    val feedbackToken: String? = null,
) : Endpoint()

@Serializable
data class QueueAddEndpoint(
    val queueInsertPosition: String? = null,
    val queueTarget: QueueTarget? = null,
) : Endpoint() {
    @Serializable
    data class QueueTarget(
        val videoId: String? = null,
        val playlistId: String? = null,
    )
}

@Serializable
data class ShareEntityEndpoint(
    val serializedShareEntity: String? = null,
) : Endpoint()

@Serializable
data class DefaultServiceEndpoint(
    val subscribeEndpoint: SubscribeEndpoint? = null,
    val feedbackEndpoint: FeedbackEndpoint? = null,
) : Endpoint() {
    @Serializable
    data class SubscribeEndpoint(
        val channelIds: List<String> = emptyList(),
        val params: String? = null,
    ) : Endpoint()
}

@Serializable
data class ToggledServiceEndpoint(
    val feedbackEndpoint: FeedbackEndpoint? = null,
) : Endpoint()

@Serializable
data class NavigationEndpoint(
    val watchEndpoint: WatchEndpoint? = null,
    val watchPlaylistEndpoint: WatchEndpoint? = null,
    val browseEndpoint: BrowseEndpoint? = null,
    val searchEndpoint: SearchEndpoint? = null,
    val queueAddEndpoint: QueueAddEndpoint? = null,
    val shareEntityEndpoint: ShareEntityEndpoint? = null,
    val feedbackEndpoint: FeedbackEndpoint? = null,
    val continuationCommand: ContinuationCommand? = null,
) {
    @Serializable
    data class ContinuationCommand(
        val token: String? = null,
    )

    val endpoint: Endpoint?
        get() =
            watchEndpoint
                ?: watchPlaylistEndpoint
                ?: browseEndpoint
                ?: searchEndpoint
                ?: queueAddEndpoint
                ?: shareEntityEndpoint

    val anyWatchEndpoint: WatchEndpoint?
        get() = watchEndpoint ?: watchPlaylistEndpoint

    val musicVideoType: String?
        get() = anyWatchEndpoint?.watchEndpointMusicSupportedConfigs?.watchEndpointMusicConfig?.musicVideoType
}
