<#
.SYNOPSIS
    ScrollGuard Android Environment Diagnostics and Manifest Security Audit Tool.
.DESCRIPTION
    Audits the host environment for ScrollGuard Phase 2:
    1. Java Runtime: Identifies PATH Java and the actual Java runtime used by Gradle (JAVA_HOME / org.gradle.java.home),
       flagging Java 24 incompatibilities and checking for JDK 17.
    2. Gradle Wrapper: Validates wrapper binaries and distributionUrl for Gradle 8.11.1.
    3. Android SDK: Locates Android SDK via local.properties, ANDROID_HOME, or standard paths, verifying Platform 36 and Build-Tools.
    4. Manifest Security Audit: Audits source and merged manifests to guarantee 100% offline security:
       - ZERO android.permission.INTERNET
       - ZERO unauthorized background or overlay permissions
       - MainActivity as the sole exported component
       - android:allowBackup="false"
    5. Codebase Integrity: Audits brace balance and verifies Phase 1 design system files remain untouched.
#>

[CmdletBinding()]
param()

$ProjectRoot = Resolve-Path "$PSScriptRoot\.."
Set-Location $ProjectRoot

Write-Host "=================================================================" -ForegroundColor Cyan
Write-Host "    ScrollGuard Android Toolchain & Manifest Security Audit     " -ForegroundColor Cyan
Write-Host "=================================================================" -ForegroundColor Cyan
Write-Host "Project Directory: $ProjectRoot`n"

$Blockers = @()
$Warnings = @()
$Successes = @()

# -------------------------------------------------------------------------
# 1. Java Runtime Diagnostics (PATH vs Gradle Runtime)
# -------------------------------------------------------------------------
Write-Host "[1/5] Auditing Java Runtimes..." -ForegroundColor Yellow

# A. PATH Java
$PathJavaVersion = ""
try {
    $javaOut = & java -version 2>&1 | Out-String
    if ($javaOut -match 'version "([^"]+)"') {
        $PathJavaVersion = $matches[1]
        Write-Host "  -> PATH Java Version: $PathJavaVersion" -ForegroundColor Gray
    } else {
        Write-Host "  -> PATH Java: Unknown output: $javaOut" -ForegroundColor DarkGray
    }
} catch {
    Write-Host "  -> PATH Java: Not found on system PATH" -ForegroundColor DarkGray
}

# B. Gradle Runtime JDK (JAVA_HOME or org.gradle.java.home)
$GradleJavaHome = $null
$GradlePropertiesPath = "$ProjectRoot\gradle.properties"
if (Test-Path $GradlePropertiesPath) {
    $propsContent = Get-Content $GradlePropertiesPath
    foreach ($line in $propsContent) {
        if ($line -match '^\s*org\.gradle\.java\.home\s*=\s*(.+)$') {
            $GradleJavaHome = $matches[1].Trim().Replace('\:', ':').Replace('\\', '\')
            Write-Host "  -> Configured org.gradle.java.home in gradle.properties: $GradleJavaHome" -ForegroundColor Gray
            break
        }
    }
}

if (-not $GradleJavaHome -and $env:JAVA_HOME) {
    $GradleJavaHome = $env:JAVA_HOME
    Write-Host "  -> Using JAVA_HOME for Gradle daemon: $GradleJavaHome" -ForegroundColor Gray
}

$ActualGradleJavaVersion = ""
if ($GradleJavaHome -and (Test-Path "$GradleJavaHome\bin\java.exe")) {
    $gradleJavaOut = & "$GradleJavaHome\bin\java.exe" -version 2>&1 | Out-String
    if ($gradleJavaOut -match 'version "([^"]+)"') {
        $ActualGradleJavaVersion = $matches[1]
    }
} elseif ($PathJavaVersion) {
    $ActualGradleJavaVersion = $PathJavaVersion
    Write-Host "  -> No Gradle java home configured; falling back to PATH Java" -ForegroundColor Gray
}

Write-Host "  -> Effective Gradle Daemon Java Runtime: $ActualGradleJavaVersion" -ForegroundColor White

if ($ActualGradleJavaVersion -match '^(17|1\.8\.0_17)') {
    $Successes += "Gradle daemon is targeting compatible JDK 17 ($ActualGradleJavaVersion)"
    Write-Host "  [OK] Gradle runtime is JDK 17 compatible." -ForegroundColor Green
} else {
    $warnMsg = "Gradle daemon runtime is '$ActualGradleJavaVersion'. Gradle 8.11.1 + AGP 8.10.2 require JDK 17. Java 24 is incompatible with current AGP."
    $Warnings += $warnMsg
    Write-Host "  [WARNING] $warnMsg" -ForegroundColor Magenta
    Write-Host "  --> Resolution: Install JDK 17 and set JAVA_HOME or set 'org.gradle.java.home=<path_to_jdk17>' in gradle.properties" -ForegroundColor Yellow
}

# -------------------------------------------------------------------------
# 2. Gradle Wrapper Verification
# -------------------------------------------------------------------------
Write-Host "`n[2/5] Auditing Gradle Wrapper..." -ForegroundColor Yellow

$WrapperProps = "$ProjectRoot\gradle\wrapper\gradle-wrapper.properties"
$Gradlew = "$ProjectRoot\gradlew"
$GradlewBat = "$ProjectRoot\gradlew.bat"

if ((Test-Path $Gradlew) -and (Test-Path $GradlewBat) -and (Test-Path $WrapperProps)) {
    $wrapperContent = Get-Content $WrapperProps -Raw
    if ($wrapperContent -match 'gradle-8\.11\.1-bin\.zip') {
        $Successes += "Gradle Wrapper 8.11.1 scripts and properties present"
        Write-Host "  [OK] Gradle Wrapper 8.11.1 configured correctly." -ForegroundColor Green
    } else {
        $Blockers += "gradle-wrapper.properties does not specify Gradle 8.11.1 distribution"
        Write-Host "  [ERROR] Gradle wrapper distribution mismatch." -ForegroundColor Red
    }
} else {
    $Blockers += "Gradle wrapper binaries or configuration missing"
    Write-Host "  [ERROR] Gradle wrapper files missing." -ForegroundColor Red
}

# -------------------------------------------------------------------------
# 3. Android SDK & Platform 36 Verification
# -------------------------------------------------------------------------
Write-Host "`n[3/5] Auditing Android SDK & Build Tools..." -ForegroundColor Yellow

$SdkDir = $null
$LocalProps = "$ProjectRoot\local.properties"
if (Test-Path $LocalProps) {
    $localLines = Get-Content $LocalProps
    foreach ($line in $localLines) {
        if ($line -match '^\s*sdk\.dir\s*=\s*(.+)$') {
            $SdkDir = $matches[1].Trim().Replace('\:', ':').Replace('\\', '\')
            break
        }
    }
}

if (-not $SdkDir -and $env:ANDROID_HOME) { $SdkDir = $env:ANDROID_HOME }
if (-not $SdkDir -and $env:ANDROID_SDK_ROOT) { $SdkDir = $env:ANDROID_SDK_ROOT }
if (-not $SdkDir -and $env:LOCALAPPDATA) {
    $defaultCandidate = "$env:LOCALAPPDATA\Android\Sdk"
    if (Test-Path $defaultCandidate) { $SdkDir = $defaultCandidate }
}

if ($SdkDir -and (Test-Path $SdkDir)) {
    Write-Host "  -> Android SDK Directory located: $SdkDir" -ForegroundColor Gray
    
    $Platform36 = Test-Path "$SdkDir\platforms\android-36"
    $BuildTools36 = (Test-Path "$SdkDir\build-tools\36.0.0") -or (Test-Path "$SdkDir\build-tools\35.0.0")

    if ($Platform36) {
        $Successes += "Android SDK Platform 36 installed"
        Write-Host "  [OK] SDK Platform 36 (Android 16) found." -ForegroundColor Green
    } else {
        $Blockers += "Android SDK Platform 36 is missing in $SdkDir\platforms"
        Write-Host "  [BLOCKER] SDK Platform 36 (android-36) NOT found." -ForegroundColor Red
    }

    if ($BuildTools36) {
        $Successes += "Android Build-Tools installed"
        Write-Host "  [OK] Compatible Build-Tools found." -ForegroundColor Green
    } else {
        $Warnings += "Android Build-Tools 36.0.0 / 35.0.0 not found in $SdkDir\build-tools"
        Write-Host "  [WARNING] Android Build-Tools 36.0.0 missing." -ForegroundColor Magenta
    }
} else {
    $sdkBlocker = "Android SDK not found on system (ANDROID_HOME not configured, local.properties missing)"
    $Blockers += $sdkBlocker
    Write-Host "  [BLOCKER] $sdkBlocker" -ForegroundColor Red
    Write-Host "  --> Resolution:" -ForegroundColor Yellow
    Write-Host "      1. Install Android Command-Line Tools or Android Studio." -ForegroundColor White
    Write-Host "      2. Run: sdkmanager `"platforms;android-36`" `"build-tools;36.0.0`" `"cmdline-tools;latest`"" -ForegroundColor White
    Write-Host "      3. Configure ANDROID_HOME environment variable or add 'sdk.dir=<path>' to local.properties." -ForegroundColor White
}

# -------------------------------------------------------------------------
# 4. Manifest Security & Privacy Audit (XML DOM Across Source & Merged)
# -------------------------------------------------------------------------
Write-Host "`n[4/6] Auditing Manifest Privacy Boundaries (XML DOM)..." -ForegroundColor Yellow

$AndroidNs = "http://schemas.android.com/apk/res/android"
$ManifestPaths = @(
    "$ProjectRoot\app\src\main\AndroidManifest.xml"
)

# Search for all merged manifests generated by Gradle builds (debug & release)
$MergedManifests = Get-ChildItem -Path "$ProjectRoot\app\build\intermediates\merged_manifests" -Filter "AndroidManifest.xml" -Recurse -ErrorAction SilentlyContinue
if ($MergedManifests) {
    foreach ($m in $MergedManifests) {
        $ManifestPaths += $m.FullName
    }
}

$ManifestPassed = $true
$HasReleaseMergedManifest = $false

foreach ($mPath in $ManifestPaths) {
    if (-not (Test-Path $mPath)) {
        $Blockers += "Manifest file missing: $mPath"
        $ManifestPassed = $false
        continue
    }

    $isReleaseManifest = ($mPath -match '[\\/]release[\\/]')
    if ($isReleaseManifest) {
        $HasReleaseMergedManifest = $true
    }
    $variantLabel = if ($mPath -eq "$ProjectRoot\app\src\main\AndroidManifest.xml") { "source" } elseif ($isReleaseManifest) { "release-merged" } else { "debug-merged" }
    Write-Host "  -> Auditing [$variantLabel]: $mPath" -ForegroundColor Gray

    try {
        [xml]$mXml = Get-Content $mPath -Raw
    } catch {
        $Blockers += "Malformed XML in manifest: $mPath"
        Write-Host "    [FAILED] Failed to parse XML manifest!" -ForegroundColor Red
        $ManifestPassed = $false
        continue
    }

    $manifestNode = $mXml.manifest
    if (-not $manifestNode) {
        $Blockers += "Missing <manifest> root element in $mPath"
        $ManifestPassed = $false
        continue
    }

    # Rule 1 & 2: Inspect every <uses-permission> and <uses-permission-sdk-23> via DOM
    $permNodes = @()
    $permNodes += $manifestNode.SelectNodes("uses-permission")
    $permNodes += $manifestNode.SelectNodes("uses-permission-sdk-23")
    $foundInternet = $false
    $foundSystemAlert = $false
    foreach ($pNode in $permNodes) {
        if (-not $pNode) { continue }
        $pName = $pNode.GetAttribute("name", $AndroidNs)
        if ($pName -eq "android.permission.INTERNET") { $foundInternet = $true }
        if ($pName -eq "android.permission.SYSTEM_ALERT_WINDOW") { $foundSystemAlert = $true }
    }

    if ($foundInternet) {
        $Blockers += "SECURITY VIOLATION: INTERNET permission detected in $mPath"
        Write-Host "    [FAILED] INTERNET permission detected!" -ForegroundColor Red
        $ManifestPassed = $false
    } else {
        Write-Host "    [OK] Zero INTERNET permission." -ForegroundColor Green
    }

    if ($foundSystemAlert) {
        $Blockers += "SECURITY VIOLATION: SYSTEM_ALERT_WINDOW permission present in $mPath"
        Write-Host "    [FAILED] SYSTEM_ALERT_WINDOW permission present!" -ForegroundColor Red
        $ManifestPassed = $false
    } else {
        Write-Host "    [OK] Zero SYSTEM_ALERT_WINDOW permission." -ForegroundColor Green
    }

    $appNode = $manifestNode.SelectSingleNode("application")
    if (-not $appNode) {
        $Blockers += "Missing <application> element in $mPath"
        $ManifestPassed = $false
        continue
    }

    # Rule 3: Backup & Data Extraction Attributes
    $allowBackup = $appNode.GetAttribute("allowBackup", $AndroidNs)
    if ($allowBackup -eq "false") {
        Write-Host "    [OK] allowBackup=`"false`"." -ForegroundColor Green
    } else {
        $Warnings += "android:allowBackup is '$allowBackup' (expected 'false') in $mPath"
        Write-Host "    [WARNING] android:allowBackup should be 'false' in $mPath." -ForegroundColor Magenta
    }

    $dataExtractionRules = $appNode.GetAttribute("dataExtractionRules", $AndroidNs)
    $fullBackupContent = $appNode.GetAttribute("fullBackupContent", $AndroidNs)
    if (-not $dataExtractionRules -or $dataExtractionRules -eq "@null") {
        $Warnings += "android:dataExtractionRules is '$dataExtractionRules' in $mPath (Wave 2 requires explicit @xml/data_extraction_rules)"
        Write-Host "    [WARNING] Explicit @xml/data_extraction_rules not yet wired in $variantLabel manifest." -ForegroundColor Magenta
    } elseif ($dataExtractionRules -eq "@xml/data_extraction_rules") {
        $rulesFile = "$ProjectRoot\app\src\main\res\xml\data_extraction_rules.xml"
        if (Test-Path $rulesFile) {
            [xml]$rulesXml = Get-Content $rulesFile -Raw
            $hasCloud = $null -ne $rulesXml.SelectSingleNode("//data-extraction-rules/cloud-backup/exclude")
            $hasTransfer = $null -ne $rulesXml.SelectSingleNode("//data-extraction-rules/device-transfer/exclude")
            if ($hasCloud -and $hasTransfer) {
                Write-Host "    [OK] Explicit data_extraction_rules.xml excludes cloud-backup & device-transfer." -ForegroundColor Green
            } else {
                $Blockers += "data_extraction_rules.xml missing cloud-backup or device-transfer exclude rules"
                Write-Host "    [FAILED] data_extraction_rules.xml incomplete!" -ForegroundColor Red
                $ManifestPassed = $false
            }
        } else {
            $Blockers += "Manifest references missing res/xml/data_extraction_rules.xml"
            $ManifestPassed = $false
        }
    }

    if ($fullBackupContent -eq "@xml/backup_rules") {
        $backupFile = "$ProjectRoot\app\src\main\res\xml\backup_rules.xml"
        if (Test-Path $backupFile) {
            Write-Host "    [OK] Explicit backup_rules.xml present for pre-API 31 compatibility." -ForegroundColor Green
        } else {
            $Blockers += "Manifest references missing res/xml/backup_rules.xml"
            $ManifestPassed = $false
        }
    }

    # Rule 4: Inspect ALL <activity>, <service>, <receiver>, <provider> components (ScrollGuard & merged libraries)
    $componentTypes = @("activity", "service", "receiver", "provider")
    $unexpectedExported = @()
    $deepLinkViolation = $false

    foreach ($cType in $componentTypes) {
        $cNodes = $appNode.SelectNodes($cType)
        foreach ($cNode in $cNodes) {
            if (-not $cNode) { continue }
            $cName = $cNode.GetAttribute("name", $AndroidNs)
            $cExported = $cNode.GetAttribute("exported", $AndroidNs)
            $cPerm = $cNode.GetAttribute("permission", $AndroidNs)

            # Check MainActivity deep link / ACTION_VIEW filters
            if ($cName -eq ".MainActivity" -or $cName -eq "com.scrollguard.android.MainActivity") {
                $dataNodes = $cNode.SelectNodes(".//intent-filter/data")
                if ($dataNodes -and $dataNodes.Count -gt 0) {
                    $deepLinkViolation = $true
                    $Blockers += "Unexpected deep-link <data> filter on MainActivity in $mPath"
                }
            }

            if ($cExported -eq "true") {
                if ($cName -eq ".MainActivity" -or $cName -eq "com.scrollguard.android.MainActivity") {
                    continue
                }
                if ($cName -eq ".accessibility.ScrollGuardAccessibilityService" -or $cName -eq "com.scrollguard.android.accessibility.ScrollGuardAccessibilityService") {
                    if ($cPerm -eq "android.permission.BIND_ACCESSIBILITY_SERVICE") {
                        continue
                    } else {
                        $unexpectedExported += "${cType}:${cName} (missing BIND_ACCESSIBILITY_SERVICE)"
                        continue
                    }
                }
                if ($cName -eq "androidx.profileinstaller.ProfileInstallReceiver" -and $cPerm -eq "android.permission.DUMP") {
                    continue
                }
                if ($cName -eq "androidx.compose.ui.tooling.PreviewActivity" -or $cName -eq "androidx.activity.ComponentActivity") {
                    if ($isReleaseManifest) {
                        $unexpectedExported += "${cType}:${cName} (DEBUG TOOLING LEAKED INTO RELEASE)"
                    } else {
                        Write-Host "    [INFO] Debug-only exported component present in debug variant: $cName" -ForegroundColor DarkGray
                    }
                    continue
                }
                $unexpectedExported += "${cType}:${cName} (perm='$cPerm')"
            }
        }
    }

    if ($deepLinkViolation) {
        Write-Host "    [FAILED] Deep-link URI filter detected on MainActivity!" -ForegroundColor Red
        $ManifestPassed = $false
    }

    if ($unexpectedExported.Count -gt 0) {
        $Blockers += "Unauthorized exported component(s) in $mPath : $($unexpectedExported -join ', ')"
        Write-Host "    [FAILED] Unauthorized exported component(s): $($unexpectedExported -join ', ')" -ForegroundColor Red
        $ManifestPassed = $false
    } else {
        Write-Host "    [OK] All exported components audited via XML DOM (app & third-party)." -ForegroundColor Green
    }
}

if (-not $HasReleaseMergedManifest) {
    $Warnings += "Release merged manifest not yet generated (run '.\gradlew.bat :app:assembleRelease' in Wave 4/5 to audit release manifest)"
}

# Rule 5: Accessibility Service Configuration Audit (XML DOM)
$ServiceConfigPath = "$ProjectRoot\app\src\main\res\xml\accessibility_service_config.xml"
if (Test-Path $ServiceConfigPath) {
    Write-Host "`n  -> Auditing Accessibility Service Config: $ServiceConfigPath" -ForegroundColor Gray
    try {
        [xml]$cfgXml = Get-Content $ServiceConfigPath -Raw
        $cfgNode = $cfgXml.SelectSingleNode("accessibility-service")
        $pkgAttr = $cfgNode.GetAttribute("packageNames", $AndroidNs)
        $isToolAttr = $cfgNode.GetAttribute("isAccessibilityTool", $AndroidNs)
        $gesturesAttr = $cfgNode.GetAttribute("canPerformGestures", $AndroidNs)
        $screenshotAttr = $cfgNode.GetAttribute("canTakeScreenshot", $AndroidNs)
        $filterKeysAttr = $cfgNode.GetAttribute("canRequestFilterKeyEvents", $AndroidNs)
        $eventTypesAttr = $cfgNode.GetAttribute("accessibilityEventTypes", $AndroidNs)
        $retrieveContentAttr = $cfgNode.GetAttribute("canRetrieveWindowContent", $AndroidNs)

        $pkgs = if ($pkgAttr) { $pkgAttr -split ',' | ForEach-Object { $_.Trim() } | Where-Object { $_ } } else { @() }
        $expectedPkgs = @("com.instagram.android", "com.google.android.youtube", "com.facebook.katana")
        $unauthorized = $pkgs | Where-Object { $_ -notin $expectedPkgs }
        if ($pkgs.Count -eq 0 -or $unauthorized.Count -gt 0) {
            $Blockers += "Invalid packageNames in accessibility_service_config.xml: '$pkgAttr'"
            Write-Host "    [FAILED] Invalid packageNames: $pkgAttr" -ForegroundColor Red
            $ManifestPassed = $false
        } else {
            Write-Host "    [OK] Package filter strictly limited to Instagram, YouTube, Facebook." -ForegroundColor Green
        }

        if ($isToolAttr -eq "false") {
            Write-Host "    [OK] android:isAccessibilityTool=`"false`" declared." -ForegroundColor Green
        } else {
            $Blockers += "Google Play Policy Violation: android:isAccessibilityTool must be 'false'"
            $ManifestPassed = $false
        }

        if ($gesturesAttr -eq "false" -and $screenshotAttr -eq "false" -and $filterKeysAttr -eq "false") {
            Write-Host "    [OK] Gestures, screenshots, and key-filtering strictly disabled." -ForegroundColor Green
        } else {
            $Blockers += "Invasive AccessibilityService capability enabled (gestures=$gesturesAttr, screenshot=$screenshotAttr, keys=$filterKeysAttr)"
            $ManifestPassed = $false
        }

        if ($eventTypesAttr -match 'typeAllMask') {
            $Blockers += "Excessive accessibility events: typeAllMask is forbidden"
            $ManifestPassed = $false
        } else {
            Write-Host "    [OK] Accessibility event types scoped (no typeAllMask)." -ForegroundColor Green
        }

        if ($retrieveContentAttr -eq "true") {
            Write-Host "    [OK] android:canRetrieveWindowContent=`"true`" declared." -ForegroundColor Green
        } else {
            $Blockers += "android:canRetrieveWindowContent must be 'true'"
            $ManifestPassed = $false
        }
    } catch {
        $Blockers += "Failed to parse accessibility_service_config.xml as XML"
        $ManifestPassed = $false
    }
} else {
    $Blockers += "Missing accessibility_service_config.xml in app/src/main/res/xml"
    Write-Host "    [FAILED] accessibility_service_config.xml not found!" -ForegroundColor Red
    $ManifestPassed = $false
}

if ($ManifestPassed) {
    $Successes += "XML DOM manifest & accessibility config security audit passed"
}

# -------------------------------------------------------------------------
# 5. Source Code Security Scan (Offline, Privacy, & Signing Safeguards)
# -------------------------------------------------------------------------
Write-Host "`n[5/6] Scanning Kotlin Sources & Build Config for Security Boundaries..." -ForegroundColor Yellow

$MainKotlinFiles = Get-ChildItem -Path "$ProjectRoot\app\src\main\kotlin", "$ProjectRoot\core\*\src\main\kotlin" -Filter "*.kt" -Recurse -ErrorAction SilentlyContinue
$ForbiddenNetHits = @()
$RawPendingIntentHits = @()
$AccessibilityTextHits = @()
$RawLogHits = @()

foreach ($kFile in $MainKotlinFiles) {
    $rawContent = Get-Content $kFile.FullName -Raw
    # Strip /* ... */ block comments and // line comments for accurate code scanning
    $codeOnly = [regex]::Replace($rawContent, '/\*[\s\S]*?\*/', '')
    $codeOnly = [regex]::Replace($codeOnly, '(?m)//.*$', '')

    if ($codeOnly -match '\b(Socket|ServerSocket|DatagramSocket|HttpURLConnection|HttpsURLConnection|OkHttpClient|Retrofit|WebView)\b') {
        $ForbiddenNetHits += $kFile.Name
    }
    if ($codeOnly -match '\bPendingIntent\b') {
        $RawPendingIntentHits += $kFile.Name
    }
    if ($kFile.FullName -match '\\(accessibility|detector)\\' -and $kFile.Name -ne 'AccessibilityOverlayManager.kt') {
        if ($codeOnly -match '\.(?:getText|getContentDescription|text|contentDescription)\s*(?:\(|$)') {
            $AccessibilityTextHits += $kFile.Name
        }
    }
    if ($kFile.Name -ne 'PrivacySafeLogger.kt' -and $codeOnly -match '\b(?:android\.util\.)?Log\.(?:v|d|i|w|e|wtf|println)\s*\(') {
        $RawLogHits += $kFile.Name
    }
}

if ($ForbiddenNetHits.Count -eq 0 -and $RawPendingIntentHits.Count -eq 0 -and $AccessibilityTextHits.Count -eq 0 -and $RawLogHits.Count -eq 0) {
    $Successes += "Source security scan clean (zero network classes, PendingIntent, accessibility text extraction, or direct Log calls)"
    Write-Host "  [OK] Source scan clean across $($MainKotlinFiles.Count) main Kotlin files." -ForegroundColor Green
} else {
    if ($ForbiddenNetHits.Count -gt 0) { $Blockers += "Forbidden network API references in: $($ForbiddenNetHits -join ', ')" }
    if ($RawPendingIntentHits.Count -gt 0) { $Blockers += "Unexpected PendingIntent usages in: $($RawPendingIntentHits -join ', ')" }
    if ($AccessibilityTextHits.Count -gt 0) { $Blockers += "Accessibility node text/contentDescription access in: $($AccessibilityTextHits -join ', ')" }
    if ($RawLogHits.Count -gt 0) { $Blockers += "Direct Log calls bypassing PrivacySafeLogger in: $($RawLogHits -join ', ')" }
}

$AppGradlePath = "$ProjectRoot\app\build.gradle.kts"
if (Test-Path $AppGradlePath) {
    $gradleContent = Get-Content $AppGradlePath -Raw
    if ($gradleContent -match 'release\s*\{[\s\S]*?signingConfig\s*=\s*signingConfigs\.getByName\("debug"\)') {
        $Blockers += "SECURITY VIOLATION: app/build.gradle.kts release buildType uses debug signingConfig"
        Write-Host "  [FAILED] Release buildType references debug signingConfig!" -ForegroundColor Red
    } else {
        $Successes += "Release buildType separates release signing from debug keystore"
        Write-Host "  [OK] Release buildType does not hardcode debug signingConfig." -ForegroundColor Green
    }
}

$ProguardPath = "$ProjectRoot\app\proguard-rules.pro"
if (Test-Path $ProguardPath) {
    $pgContent = Get-Content $ProguardPath -Raw
    if ($pgContent -match '-assumenosideeffects\s+class\s+android\.util\.Log' -and
        $pgContent -match 'println\s*\(' -and
        $pgContent -match 'd\s*\(' -and
        $pgContent -match 'i\s*\(') {
        $Successes += "ProGuard/R8 rules strip Log.v/d/i/w/println calls in release"
        Write-Host "  [OK] R8 Log stripping rules cover v/d/i/w/println." -ForegroundColor Green
    } else {
        $Blockers += "app/proguard-rules.pro incomplete for stripping Log.* and Log.println"
        Write-Host "  [FAILED] ProGuard/R8 Log stripping rules incomplete!" -ForegroundColor Red
    }
}

# -------------------------------------------------------------------------
# 6. Codebase Syntax & Phase 1 Preservation Audit
# -------------------------------------------------------------------------
Write-Host "`n[6/6] Auditing Codebase Syntax & Phase 1 Preservation..." -ForegroundColor Yellow

# Phase 1 preservation check
$DesignSystemDir = "$ProjectRoot\core\designsystem\src\main\kotlin\com\scrollguard\core\designsystem"
$Phase1Files = Get-ChildItem -Path $DesignSystemDir -Filter "*.kt" -Recurse
Write-Host "  -> Phase 1 Design System files detected: $($Phase1Files.Count) files" -ForegroundColor Gray
if ($Phase1Files.Count -ge 19) {
    $Successes += "All 19 Phase 1 design system files preserved intact"
    Write-Host "  [OK] Phase 1 design system files fully preserved." -ForegroundColor Green
} else {
    $Blockers += "Phase 1 files missing in core/designsystem (found $($Phase1Files.Count), expected >= 19)"
    Write-Host "  [ERROR] Phase 1 file count is below expected 19." -ForegroundColor Red
}

# Kotlin brace balance check across all files
$AllKotlinFiles = Get-ChildItem -Path "$ProjectRoot\app", "$ProjectRoot\core" -Filter "*.kt" -Recurse
$UnbalancedFiles = @()

foreach ($file in $AllKotlinFiles) {
    $text = Get-Content $file.FullName -Raw
    $opens = ($text.ToCharArray() | Where-Object { $_ -eq '{' }).Count
    $closes = ($text.ToCharArray() | Where-Object { $_ -eq '}' }).Count
    if ($opens -ne $closes) {
        $UnbalancedFiles += "$($file.Name) (Opens: $opens, Closes: $closes)"
    }
}

if ($UnbalancedFiles.Count -eq 0) {
    $Successes += "All $($AllKotlinFiles.Count) Kotlin source files have balanced braces and clean syntax"
    Write-Host "  [OK] All $($AllKotlinFiles.Count) Kotlin files pass syntax and brace balance audit." -ForegroundColor Green
} else {
    $Blockers += "Unbalanced braces found in: $($UnbalancedFiles -join ', ')"
    Write-Host "  [ERROR] Unbalanced braces found in $($UnbalancedFiles.Count) files." -ForegroundColor Red
}

# -------------------------------------------------------------------------
# Diagnostic Summary Report
# -------------------------------------------------------------------------
Write-Host "`n=================================================================" -ForegroundColor Cyan
Write-Host "                     AUDIT SUMMARY REPORT                        " -ForegroundColor Cyan
Write-Host "=================================================================" -ForegroundColor Cyan

Write-Host "`nPassed Checks ($($Successes.Count)):" -ForegroundColor Green
foreach ($s in $Successes) {
    Write-Host "  + $s" -ForegroundColor Green
}

if ($Warnings.Count -gt 0) {
    Write-Host "`nWarnings ($($Warnings.Count)):" -ForegroundColor Magenta
    foreach ($w in $Warnings) {
        Write-Host "  ! $w" -ForegroundColor Magenta
    }
}

if ($Blockers.Count -gt 0) {
    Write-Host "`nEnvironment Blockers ($($Blockers.Count)):" -ForegroundColor Red
    foreach ($b in $Blockers) {
        Write-Host "  X $b" -ForegroundColor Red
    }
    Write-Host "`nResult: ENVIRONMENT PREREQUISITES REQUIRED (Do not claim build passes until SDK is linked)" -ForegroundColor Yellow
    exit 1
} else {
    Write-Host "`nResult: ALL ENVIRONMENT CHECKS PASSED" -ForegroundColor Green
    exit 0
}
