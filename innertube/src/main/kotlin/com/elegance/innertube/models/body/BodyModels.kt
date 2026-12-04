package com.elegance.innertube.models.body

import com.elegance.innertube.models.Context
import kotlinx.serialization.Serializable

@Serializable
data class AccountMenuBody(
    val context: Context,
    val deviceTheme: String = "DEVICE_THEME_SELECTED",
    val userInterfaceTheme: String = "USER_INTERFACE_THEME_DARK",
)

@Serializable
data class BrowseBody(
    val context: Context,
    val browseId: String? = null,
    val params: String? = null,
    val continuation: String? = null,
)

@Serializable
data class SearchBody(
    val context: Context,
    val query: String? = null,
    val params: String? = null,
)

@Serializable
data class GetSearchSuggestionsBody(
    val context: Context,
    val input: String,
)

@Serializable
data class NextBody(
    val context: Context,
    val videoId: String? = null,
    val playlistId: String? = null,
    val playlistSetVideoId: String? = null,
    val index: Int? = null,
    val params: String? = null,
    val continuation: String? = null,
)

@Serializable
data class PlayerBody(
    val context: Context,
    val videoId: String,
    val playlistId: String? = null,
    val playbackContext: PlaybackContext? = null,
    val serviceIntegrityDimensions: ServiceIntegrityDimensions? = null,
    val contentCheckOk: Boolean = true,
    val racyCheckOk: Boolean = true,
) {
    @Serializable
    data class PlaybackContext(val contentPlaybackContext: ContentPlaybackContext) {
        @Serializable
        data class ContentPlaybackContext(val signatureTimestamp: Int)
    }

    @Serializable
    data class ServiceIntegrityDimensions(val poToken: String)
}

@Serializable
data class LikeBody(
    val context: Context,
    val target: Target,
) {
    @Serializable
    sealed class Target {
        @Serializable
        data class VideoTarget(val videoId: String) : Target()

        @Serializable
        data class PlaylistTarget(val playlistId: String) : Target()
    }
}

@Serializable
data class FeedbackBody(
    val context: Context,
    val feedbackTokens: List<String>,
)

@Serializable
data class CreatePlaylistBody(
    val context: Context,
    val title: String,
    val privacyStatus: String = "PRIVATE",
)

@Serializable
data class PlaylistDeleteBody(
    val context: Context,
    val playlistId: String,
)

@Serializable
data class EditPlaylistBody(
    val context: Context,
    val playlistId: String,
    val actions: List<Action>,
) {
    @Serializable
    sealed class Action {
        @Serializable
        data class AddVideoAction(
            val action: String = "ACTION_ADD_VIDEO",
            val addedVideoId: String,
        ) : Action()

        @Serializable
        data class RemoveVideoAction(
            val action: String = "ACTION_REMOVE_VIDEO",
            val removedVideoId: String,
            val setVideoId: String,
        ) : Action()
    }
}

@Serializable
data class GetTranscriptBody(
    val context: Context,
    val params: String,
)
