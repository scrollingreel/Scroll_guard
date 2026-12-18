package com.scrollguard.android.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class ReleaseBuildConfigAuditTest {

    private fun resolveRepoFile(relativePath: String): File {
        val direct = File(relativePath)
        if (direct.exists()) return direct
        val parent = File("..", relativePath)
        if (parent.exists()) return parent
        return direct
    }

    @Test
    fun versionCatalog_containsZeroNetworkTelemetryOrAdDependencies() {
        val tomlFile = resolveRepoFile("gradle/libs.versions.toml")
        assertTrue("Expected gradle/libs.versions.toml to exist", tomlFile.exists())
        val content = tomlFile.readText().lowercase()

        val forbiddenTokens = listOf(
            "okhttp",
            "retrofit",
            "ktor",
            "volley",
            "apollo",
            "firebase",
            "crashlytics",
            "sentry",
            "play-services-ads",
            "admob",
            "sqlcipher"
        )
        forbiddenTokens.forEach { token ->
            assertFalse("Forbidden library token '$token' found in libs.versions.toml", content.contains(token))
        }
    }

    @Test
    fun appBuildGradle_separatesReleaseSigningAndEnforcesMinification() {
        val gradleFile = resolveRepoFile("app/build.gradle.kts")
        assertTrue("Expected app/build.gradle.kts to exist", gradleFile.exists())
        val content = gradleFile.readText()

        assertFalse(
            "Release buildType must NEVER use signingConfigs.getByName(\"debug\")",
            content.contains("""signingConfigs.getByName("debug")""")
        )
        assertTrue(content.contains("isDebuggable = false"))
        assertTrue(content.contains("isMinifyEnabled = true"))
        assertTrue(content.contains("isShrinkResources = true"))
        assertFalse(
            "MissingApplicationIcon must no longer be suppressed now that adaptive launcher icons ship",
            content.contains("MissingApplicationIcon")
        )
        assertTrue(resolveRepoFile("keystore.properties.example").exists())
    }

    @Test
    fun proguardRules_stripAllLogMethodsAndPreserveRoomEnums() {
        val appRules = resolveRepoFile("app/proguard-rules.pro").readText()
        assertTrue(appRules.contains("-assumenosideeffects class android.util.Log"))
        assertTrue(appRules.contains("v(...)"))
        assertTrue(appRules.contains("d(...)"))
        assertTrue(appRules.contains("i(...)"))
        assertTrue(appRules.contains("w(...)"))
        assertTrue(appRules.contains("println(...)"))
        assertTrue(appRules.contains("PrivacySafeLogger"))

        val dataRules = resolveRepoFile("core/data/consumer-rules.pro").readText()
        assertTrue(dataRules.contains("ShortVideoApp"))
        assertTrue(dataRules.contains("RoomDatabase"))
    }

    @Test
    fun gitignore_excludesReleaseKeystoresAndProperties() {
        val gitignore = resolveRepoFile(".gitignore").readText()
        assertTrue(gitignore.contains("*.jks"))
        assertTrue(gitignore.contains("*.keystore"))
        assertTrue(gitignore.contains("keystore.properties"))
    }

    @Test
    fun gradleVerificationMetadata_existsAndConfiguresSha256Checksums() {
        val metaFile = resolveRepoFile("gradle/verification-metadata.xml")
        assertTrue("Expected gradle/verification-metadata.xml to exist", metaFile.exists())
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(metaFile)
        assertEquals("verification-metadata", doc.documentElement.tagName)
        assertTrue(
            "Expected sha256 verification checksum entries",
            doc.getElementsByTagName("sha256").length > 0
        )
    }
}
