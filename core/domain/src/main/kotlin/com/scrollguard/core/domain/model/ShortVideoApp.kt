package com.scrollguard.core.domain.model

/**
 * Supported short-form video platforms managed by ScrollGuard.
 */
enum class ShortVideoApp(
    val packageName: String,
    val displayName: String
) {
    INSTAGRAM(
        packageName = "com.instagram.android",
        displayName = "Instagram Reels"
    ),
    YOUTUBE(
        packageName = "com.google.android.youtube",
        displayName = "YouTube Shorts"
    ),
    FACEBOOK(
        packageName = "com.facebook.katana",
        displayName = "Facebook Reels"
    );

    companion object {
        private val packageMap = entries.associateBy { it.packageName }

        /**
         * Resolves the [ShortVideoApp] corresponding to a given Android package name,
         * or null if the package is not a supported platform.
         */
        fun fromPackageName(packageName: String): ShortVideoApp? = packageMap[packageName]
    }
}
