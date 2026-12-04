package com.elegance.innertube.models

import kotlinx.serialization.Serializable

@Serializable
data class Runs(
    val runs: List<Run>? = null,
)

@Serializable
data class Run(
    val text: String = "",
    val navigationEndpoint: NavigationEndpoint? = null,
)

fun List<Run>.splitBySeparator(): List<List<Run>> {
    val result = mutableListOf<List<Run>>()
    var current = mutableListOf<Run>()
    forEach { run ->
        if (run.text == " • ") {
            result.add(current)
            current = mutableListOf()
        } else {
            current.add(run)
        }
    }
    result.add(current)
    return result
}

fun List<Run>.oddElements(): List<Run> = filterIndexed { index, _ -> index % 2 == 0 }

@Serializable
data class Thumbnails(
    val thumbnails: List<Thumbnail> = emptyList(),
)

@Serializable
data class Thumbnail(
    val url: String = "",
    val width: Int? = null,
    val height: Int? = null,
)

@Serializable
data class ThumbnailRenderer(
    val musicThumbnailRenderer: MusicThumbnailRenderer? = null,
    val croppedSquareThumbnailRenderer: MusicThumbnailRenderer? = null,
    val musicAnimatedThumbnailRenderer: MusicAnimatedThumbnailRenderer? = null,
) {
    fun getThumbnailUrl(): String? =
        musicThumbnailRenderer?.getThumbnailUrl()
            ?: croppedSquareThumbnailRenderer?.getThumbnailUrl()
            ?: musicAnimatedThumbnailRenderer?.getThumbnailUrl()

    @Serializable
    data class MusicThumbnailRenderer(
        val thumbnail: Thumbnails? = null,
    ) {
        fun getThumbnailUrl(): String? =
            thumbnail?.thumbnails?.lastOrNull { it.url.isNotBlank() }?.url
    }

    @Serializable
    data class MusicAnimatedThumbnailRenderer(
        val animatedThumbnail: Thumbnails? = null,
        val backupRenderer: ThumbnailRenderer? = null,
    ) {
        fun getThumbnailUrl(): String? =
            backupRenderer?.getThumbnailUrl()
                ?: animatedThumbnail?.thumbnails?.lastOrNull { it.url.isNotBlank() }?.url
    }
}

@Serializable
data class Icon(
    val iconType: String? = null,
)

@Serializable
data class Badges(
    val musicInlineBadgeRenderer: MusicInlineBadgeRenderer? = null,
) {
    @Serializable
    data class MusicInlineBadgeRenderer(
        val icon: Icon? = null,
    )
}

@Serializable
data class MusicPlayButtonRenderer(
    val playNavigationEndpoint: NavigationEndpoint? = null,
)

@Serializable
data class ToggleButtonRenderer(
    val isToggled: Boolean? = null,
    val isDisabled: Boolean? = null,
    val defaultIcon: Icon? = null,
    val toggledIcon: Icon? = null,
    val defaultServiceEndpoint: DefaultServiceEndpoint? = null,
    val toggledServiceEndpoint: ToggledServiceEndpoint? = null,
    val defaultNavigationEndpoint: NavigationEndpoint? = null,
    val toggledNavigationEndpoint: NavigationEndpoint? = null,
)

@Serializable
data class Button(
    val buttonRenderer: ButtonRenderer? = null,
    val musicPlayButtonRenderer: MusicPlayButtonRenderer? = null,
    val toggleButtonRenderer: ToggleButtonRenderer? = null,
) {
    @Serializable
    data class ButtonRenderer(
        val text: Runs? = null,
        val navigationEndpoint: NavigationEndpoint? = null,
        val icon: Icon? = null,
    )
}

@Serializable
data class Menu(
    val menuRenderer: MenuRenderer? = null,
    val musicPlayButtonRenderer: MusicPlayButtonRenderer? = null,
    val toggleButtonRenderer: ToggleButtonRenderer? = null,
    val buttonRenderer: Button.ButtonRenderer? = null,
) {
    @Serializable
    data class MenuRenderer(
        val items: List<Item>? = null,
        val topLevelButtons: List<TopLevelButton>? = null,
    ) {
        @Serializable
        data class Item(
            val menuNavigationItemRenderer: MenuNavigationItemRenderer? = null,
            val menuServiceItemRenderer: MenuServiceItemRenderer? = null,
            val toggleMenuServiceItemRenderer: ToggleMenuServiceRenderer? = null,
        ) {
            @Serializable
            data class MenuNavigationItemRenderer(
                val text: Runs? = null,
                val icon: Icon? = null,
                val navigationEndpoint: NavigationEndpoint? = null,
            )

            @Serializable
            data class MenuServiceItemRenderer(
                val text: Runs? = null,
                val icon: Icon? = null,
                val serviceEndpoint: NavigationEndpoint? = null,
            )

            @Serializable
            data class ToggleMenuServiceRenderer(
                val defaultIcon: Icon? = null,
                val defaultServiceEndpoint: DefaultServiceEndpoint? = null,
                val toggledServiceEndpoint: ToggledServiceEndpoint? = null,
            )
        }

        @Serializable
        data class TopLevelButton(
            val buttonRenderer: ButtonRenderer? = null,
            val likeButtonRenderer: LikeButtonRenderer? = null,
        ) {
            @Serializable
            data class ButtonRenderer(
                val icon: Icon? = null,
                val navigationEndpoint: NavigationEndpoint? = null,
            )

            @Serializable
            data class LikeButtonRenderer(
                val target: Target? = null,
                val likeStatus: String? = null,
            ) {
                @Serializable
                data class Target(
                    val videoId: String? = null,
                    val playlistId: String? = null,
                )
            }
        }
    }
}

@Serializable
data class Continuation(
    val nextContinuationData: NextContinuationData? = null,
    val nextRadioContinuationData: NextContinuationData? = null,
) {
    @Serializable
    data class NextContinuationData(
        val continuation: String? = null,
    )
}

fun List<Continuation>.getContinuation(): String? =
    firstNotNullOfOrNull {
        (it.nextContinuationData?.continuation ?: it.nextRadioContinuationData?.continuation)
            ?.takeIf(String::isNotBlank)
    }
