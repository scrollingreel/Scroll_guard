package com.scrollguard.android.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Document
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class ManifestSecurityAuditTest {

    private fun resolveAppFile(relativePath: String): File {
        val direct = File(relativePath)
        if (direct.exists()) return direct
        val fromRoot = File("app", relativePath)
        if (fromRoot.exists()) return fromRoot
        return direct
    }

    private fun parseXml(file: File): Document {
        assertTrue("Expected XML file to exist: ${file.absolutePath}", file.exists())
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
        }
        return factory.newDocumentBuilder().parse(file)
    }

    private fun androidAttr(element: Element, attrName: String): String {
        val nsVal = element.getAttributeNS(ANDROID_NS, attrName)
        if (!nsVal.isNullOrEmpty()) return nsVal
        return element.getAttribute("android:$attrName")
    }

    private fun manifestTargets(): List<Pair<String, File>> {
        val targets = mutableListOf(
            "source" to resolveAppFile("src/main/AndroidManifest.xml")
        )
        val debugMerged = resolveAppFile("build/intermediates/merged_manifests/debug/processDebugManifest/AndroidManifest.xml")
        if (debugMerged.exists()) {
            targets += "debug-merged" to debugMerged
        }
        val releaseMerged = resolveAppFile("build/intermediates/merged_manifests/release/processReleaseManifest/AndroidManifest.xml")
        if (releaseMerged.exists()) {
            targets += "release-merged" to releaseMerged
        }
        return targets
    }

    @Test
    fun manifests_containZeroInternetOrOverlayPermissions() {
        manifestTargets().forEach { (label, file) ->
            val doc = parseXml(file)
            val permNames = mutableListOf<String>()
            for (tag in listOf("uses-permission", "uses-permission-sdk-23")) {
                val nodes = doc.getElementsByTagName(tag)
                for (i in 0 until nodes.length) {
                    val elem = nodes.item(i) as? Element ?: continue
                    permNames += androidAttr(elem, "name")
                }
            }
            assertFalse(
                "[$label] INTERNET permission must never be requested",
                permNames.contains("android.permission.INTERNET")
            )
            assertFalse(
                "[$label] SYSTEM_ALERT_WINDOW permission must never be requested",
                permNames.contains("android.permission.SYSTEM_ALERT_WINDOW")
            )
        }
    }

    @Test
    fun manifests_onlyAllowlistedExportedComponentsWithoutDeepLinks() {
        manifestTargets().forEach { (label, file) ->
            val doc = parseXml(file)
            val appNodes = doc.getElementsByTagName("application")
            assertEquals("[$label] Expected exactly one <application>", 1, appNodes.length)
            val appElem = appNodes.item(0) as Element

            assertEquals(
                "[$label] android:allowBackup must be false",
                "false",
                androidAttr(appElem, "allowBackup")
            )
            assertEquals(
                "[$label] android:dataExtractionRules must reference explicit XML rules",
                "@xml/data_extraction_rules",
                androidAttr(appElem, "dataExtractionRules")
            )
            assertEquals(
                "[$label] android:fullBackupContent must reference explicit XML rules",
                "@xml/backup_rules",
                androidAttr(appElem, "fullBackupContent")
            )
            assertEquals(
                "[$label] android:icon must reference @mipmap/ic_launcher for Play Store readiness",
                "@mipmap/ic_launcher",
                androidAttr(appElem, "icon")
            )
            assertEquals(
                "[$label] android:roundIcon must reference @mipmap/ic_launcher_round",
                "@mipmap/ic_launcher_round",
                androidAttr(appElem, "roundIcon")
            )

            val isRelease = label == "release-merged"
            val children = appElem.childNodes
            for (i in 0 until children.length) {
                val elem = children.item(i) as? Element ?: continue
                if (elem.tagName !in setOf("activity", "service", "receiver", "provider")) continue

                val name = androidAttr(elem, "name")
                val exported = androidAttr(elem, "exported")
                val permission = androidAttr(elem, "permission")

                if (name == ".MainActivity" || name == "com.scrollguard.android.MainActivity") {
                    assertEquals("[$label] MainActivity must be exported", "true", exported)
                    val dataNodes = elem.getElementsByTagName("data")
                    assertEquals(
                        "[$label] MainActivity must not declare URI/deep-link <data> filters",
                        0,
                        dataNodes.length
                    )
                    continue
                }

                if (name == ".accessibility.ScrollGuardAccessibilityService" ||
                    name == "com.scrollguard.android.accessibility.ScrollGuardAccessibilityService"
                ) {
                    assertEquals("[$label] Accessibility service must be exported", "true", exported)
                    assertEquals(
                        "[$label] Accessibility service must require BIND_ACCESSIBILITY_SERVICE",
                        "android.permission.BIND_ACCESSIBILITY_SERVICE",
                        permission
                    )
                    continue
                }

                if (exported == "true") {
                    when (name) {
                        "androidx.profileinstaller.ProfileInstallReceiver" -> {
                            assertEquals(
                                "[$label] ProfileInstallReceiver must require DUMP permission",
                                "android.permission.DUMP",
                                permission
                            )
                        }
                        "androidx.compose.ui.tooling.PreviewActivity",
                        "androidx.activity.ComponentActivity" -> {
                            assertFalse(
                                "[$label] Debug tooling component '$name' must NEVER be exported in release manifest",
                                isRelease
                            )
                        }
                        else -> {
                            throw AssertionError("[$label] Unexpected exported component: ${elem.tagName} name=$name perm=$permission")
                        }
                    }
                }
            }
        }
    }

    @Test
    fun accessibilityServiceConfig_enforcesLeastPrivilegeFlagsAndExactPackages() {
        val configFile = resolveAppFile("src/main/res/xml/accessibility_service_config.xml")
        val doc = parseXml(configFile)
        val root = doc.documentElement
        assertNotNull(root)
        assertEquals("accessibility-service", root.tagName)

        val packageNames = androidAttr(root, "packageNames")
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()

        assertEquals(
            setOf(
                "com.instagram.android",
                "com.google.android.youtube",
                "com.facebook.katana"
            ),
            packageNames
        )

        assertEquals("false", androidAttr(root, "isAccessibilityTool"))
        assertEquals("false", androidAttr(root, "canPerformGestures"))
        assertEquals("false", androidAttr(root, "canTakeScreenshot"))
        assertEquals("false", androidAttr(root, "canRequestFilterKeyEvents"))
        assertEquals("true", androidAttr(root, "canRetrieveWindowContent"))

        val eventTypes = androidAttr(root, "accessibilityEventTypes")
        assertFalse("typeAllMask must never be requested", eventTypes.contains("typeAllMask"))
    }

    @Test
    fun backupRules_explicitlyExcludeDatabasesAndDataStoreFiles() {
        val extractionFile = resolveAppFile("src/main/res/xml/data_extraction_rules.xml")
        val extractionDoc = parseXml(extractionFile)
        val cloudBackupNodes = extractionDoc.getElementsByTagName("cloud-backup")
        val deviceTransferNodes = extractionDoc.getElementsByTagName("device-transfer")
        assertEquals(1, cloudBackupNodes.length)
        assertEquals(1, deviceTransferNodes.length)

        for (section in listOf(cloudBackupNodes.item(0) as Element, deviceTransferNodes.item(0) as Element)) {
            val excludes = (0 until section.getElementsByTagName("exclude").length).map { idx ->
                val el = section.getElementsByTagName("exclude").item(idx) as Element
                el.getAttribute("domain") to el.getAttribute("path")
            }.toSet()
            assertTrue("Must exclude database domain", excludes.contains("database" to "."))
            assertTrue("Must exclude file domain (DataStore)", excludes.contains("file" to "."))
            assertTrue("Must exclude root domain", excludes.contains("root" to "."))
        }

        val fullBackupFile = resolveAppFile("src/main/res/xml/backup_rules.xml")
        val fullBackupDoc = parseXml(fullBackupFile)
        val fullRoot = fullBackupDoc.documentElement
        assertEquals("full-backup-content", fullRoot.tagName)
        val legacyExcludes = (0 until fullRoot.getElementsByTagName("exclude").length).map { idx ->
            val el = fullRoot.getElementsByTagName("exclude").item(idx) as Element
            el.getAttribute("domain") to el.getAttribute("path")
        }.toSet()
        assertTrue("Legacy rules must exclude database", legacyExcludes.contains("database" to "."))
        assertTrue("Legacy rules must exclude file", legacyExcludes.contains("file" to "."))
    }

    companion object {
        private const val ANDROID_NS = "http://schemas.android.com/apk/res/android"
    }
}
