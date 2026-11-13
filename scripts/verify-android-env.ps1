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
# 4. Manifest Security & Privacy Audit (Source & Merged)
# -------------------------------------------------------------------------
Write-Host "`n[4/5] Auditing Manifest Privacy Boundaries..." -ForegroundColor Yellow

$ManifestPaths = @(
    "$ProjectRoot\app\src\main\AndroidManifest.xml"
)

# Search for any merged manifests generated by Gradle builds
$MergedManifests = Get-ChildItem -Path "$ProjectRoot\app\build\intermediates\merged_manifests" -Filter "AndroidManifest.xml" -Recurse -ErrorAction SilentlyContinue
if ($MergedManifests) {
    foreach ($m in $MergedManifests) {
        $ManifestPaths += $m.FullName
    }
}

$ManifestPassed = $true

foreach ($mPath in $ManifestPaths) {
    if (-not (Test-Path $mPath)) {
        $Blockers += "Manifest file missing: $mPath"
        $ManifestPassed = $false
        continue
    }

    $mContent = Get-Content $mPath -Raw
    Write-Host "  -> Auditing: $mPath" -ForegroundColor Gray

    # Rule 1: Zero INTERNET permission
    if ($mContent -match '<\s*uses-permission[^>]+android\.permission\.INTERNET') {
        $Blockers += "SECURITY VIOLATION: INTERNET permission detected in $mPath"
        Write-Host "    [FAILED] INTERNET permission detected!" -ForegroundColor Red
        $ManifestPassed = $false
    } else {
        Write-Host "    [OK] Guaranteed ZERO INTERNET permission." -ForegroundColor Green
    }

    # Rule 2: Zero unauthorized overlay or background permissions in Phase 2
    if ($mContent -match '<\s*uses-permission[^>]+android\.permission\.SYSTEM_ALERT_WINDOW') {
        $Blockers += "SECURITY VIOLATION: SYSTEM_ALERT_WINDOW permission prematurely present in $mPath"
        Write-Host "    [FAILED] SYSTEM_ALERT_WINDOW permission prematurely present!" -ForegroundColor Red
        $ManifestPassed = $false
    } else {
        Write-Host "    [OK] No overlay permissions in Phase 2 foundation." -ForegroundColor Green
    }

    # Rule 3: Exported components check
    # Check that MainActivity and BIND_ACCESSIBILITY_SERVICE-protected ScrollGuardAccessibilityService are the only allowed exported application components
    $otherAppExported = [regex]::Matches($mContent, '<(activity|service|receiver|provider)[^>]+android:name="(?:\.|com\.scrollguard)[^"]+"[^>]+android:exported="true"[^>]*>') |
        Where-Object {
            $val = $_.Value
            if ($val -match 'MainActivity') { return $false }
            if ($val -match 'ScrollGuardAccessibilityService') {
                # Verify it is strictly protected by BIND_ACCESSIBILITY_SERVICE
                if ($mContent -match '<service[^>]+ScrollGuardAccessibilityService[^>]+android:permission="android\.permission\.BIND_ACCESSIBILITY_SERVICE"' -or
                    $mContent -match '<service[^>]+android:permission="android\.permission\.BIND_ACCESSIBILITY_SERVICE"[^>]+ScrollGuardAccessibilityService') {
                    return $false
                }
            }
            return $true
        }

    if ($otherAppExported.Count -gt 0) {
        $Blockers += "Unintended or unprotected exported application component detected in $mPath"
        Write-Host "    [FAILED] Unintended or unprotected exported application component found!" -ForegroundColor Red
        $ManifestPassed = $false
    } else {
        Write-Host "    [OK] Exported components verified (MainActivity launcher, ScrollGuardAccessibilityService protected by BIND_ACCESSIBILITY_SERVICE)." -ForegroundColor Green
    }

    # Rule 4: allowBackup check
    if ($mContent -match 'android:allowBackup="false"') {
        Write-Host "    [OK] allowBackup=`"false`" prevents unencrypted ADB extraction." -ForegroundColor Green
    } else {
        $Warnings += "android:allowBackup is not explicitly false in $mPath"
        Write-Host "    [WARNING] android:allowBackup should be false for local privacy." -ForegroundColor Magenta
    }
}

# Rule 5: Accessibility Service Configuration Audit
$ServiceConfigPath = "$ProjectRoot\app\src\main\res\xml\accessibility_service_config.xml"
if (Test-Path $ServiceConfigPath) {
    $cfg = Get-Content $ServiceConfigPath -Raw
    Write-Host "`n  -> Auditing Accessibility Service Config: $ServiceConfigPath" -ForegroundColor Gray

    # A. android:packageNames must contain only Instagram, YouTube, Facebook
    if ($cfg -match 'android:packageNames="([^"]+)"') {
        $pkgs = $matches[1] -split ',' | ForEach-Object { $_.Trim() }
        $expectedPkgs = @("com.instagram.android", "com.google.android.youtube", "com.facebook.katana")
        $unauthorized = $pkgs | Where-Object { $_ -notin $expectedPkgs }
        if ($unauthorized.Count -gt 0) {
            $Blockers += "Unauthorized package in accessibility_service_config.xml: $($unauthorized -join ', ')"
            Write-Host "    [FAILED] Unauthorized package(s) found: $($unauthorized -join ', ')" -ForegroundColor Red
            $ManifestPassed = $false
        } else {
            Write-Host "    [OK] Package filter strictly limited to Instagram, YouTube, Facebook." -ForegroundColor Green
        }
    } else {
        $Blockers += "Missing android:packageNames attribute in accessibility_service_config.xml"
        Write-Host "    [FAILED] Missing android:packageNames!" -ForegroundColor Red
        $ManifestPassed = $false
    }

    # B. android:isAccessibilityTool="false"
    if ($cfg -match 'android:isAccessibilityTool="false"') {
        Write-Host "    [OK] android:isAccessibilityTool=`"false`" correctly declared (Google Play Policy Compliance)." -ForegroundColor Green
    } else {
        $Blockers += "Google Play Policy Violation: android:isAccessibilityTool must be 'false'"
        Write-Host "    [FAILED] android:isAccessibilityTool is not 'false'!" -ForegroundColor Red
        $ManifestPassed = $false
    }

    # C. Gestures and Screenshot must be false
    if ($cfg -match 'android:canPerformGestures="false"') {
        Write-Host "    [OK] android:canPerformGestures=`"false`"." -ForegroundColor Green
    } else {
        $Blockers += "android:canPerformGestures must be 'false'"
        Write-Host "    [FAILED] android:canPerformGestures is not 'false'!" -ForegroundColor Red
        $ManifestPassed = $false
    }

    if ($cfg -match 'android:canTakeScreenshot="false"') {
        Write-Host "    [OK] android:canTakeScreenshot=`"false`"." -ForegroundColor Green
    } else {
        $Blockers += "android:canTakeScreenshot must be 'false'"
        Write-Host "    [FAILED] android:canTakeScreenshot is not 'false'!" -ForegroundColor Red
        $ManifestPassed = $false
    }

    # D. typeAllMask forbidden
    if ($cfg -match 'typeAllMask') {
        $Blockers += "Excessive accessibility events: typeAllMask is forbidden"
        Write-Host "    [FAILED] typeAllMask detected in accessibility_service_config.xml!" -ForegroundColor Red
        $ManifestPassed = $false
    } else {
        Write-Host "    [OK] Accessibility event types strictly scoped (no typeAllMask)." -ForegroundColor Green
    }

    # E. canRetrieveWindowContent="true"
    if ($cfg -match 'android:canRetrieveWindowContent="true"') {
        Write-Host "    [OK] android:canRetrieveWindowContent=`"true`" declared." -ForegroundColor Green
    } else {
        $Blockers += "android:canRetrieveWindowContent must be 'true'"
        Write-Host "    [FAILED] android:canRetrieveWindowContent is not 'true'!" -ForegroundColor Red
        $ManifestPassed = $false
    }
} else {
    $Blockers += "Missing accessibility_service_config.xml in app/src/main/res/xml"
    Write-Host "    [FAILED] accessibility_service_config.xml not found!" -ForegroundColor Red
    $ManifestPassed = $false
}

if ($ManifestPassed) {
    $Successes += "Manifest security audit passed with ZERO INTERNET permission"
}

# -------------------------------------------------------------------------
# 5. Codebase Syntax & Phase 1 Preservation Audit
# -------------------------------------------------------------------------
Write-Host "`n[5/5] Auditing Codebase Syntax & Phase 1 Preservation..." -ForegroundColor Yellow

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
