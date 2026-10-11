package com.scrollguard.core.domain.model

/**
 * Immutable daily usage limits for individual platforms and an optional global daily cap.
 */
data class UsageLimit(
    val instagramLimit: Int = DEFAULT_INSTAGRAM_LIMIT,
    val youtubeLimit: Int = DEFAULT_YOUTUBE_LIMIT,
    val facebookLimit: Int = DEFAULT_FACEBOOK_LIMIT,
    val globalLimitEnabled: Boolean = false,
    val globalLimitCount: Int = DEFAULT_GLOBAL_LIMIT
) {
    init {
        require(instagramLimit > 0) { "Instagram limit must be greater than 0" }
        require(youtubeLimit > 0) { "YouTube limit must be greater than 0" }
        require(facebookLimit > 0) { "Facebook limit must be greater than 0" }
        require(globalLimitCount > 0) { "Global limit count must be greater than 0" }
    }

    /**
     * Retrieves the specific limit assigned to the provided [app].
     */
    fun limitFor(app: ShortVideoApp): Int = when (app) {
        ShortVideoApp.INSTAGRAM -> instagramLimit
        ShortVideoApp.YOUTUBE -> youtubeLimit
        ShortVideoApp.FACEBOOK -> facebookLimit
    }

    companion object {
        const val DEFAULT_INSTAGRAM_LIMIT = 100
        const val DEFAULT_YOUTUBE_LIMIT = 75
        const val DEFAULT_FACEBOOK_LIMIT = 50
        const val DEFAULT_GLOBAL_LIMIT = 150
    }
}
