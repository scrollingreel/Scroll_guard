---
phase: 2
plan: 3
wave: 3
depends_on:
  - "02"
files_modified:
  - app/src/main/kotlin/com/scrollguard/android/ScrollGuardApplication.kt
  - app/src/main/kotlin/com/scrollguard/android/di/AppModule.kt
  - app/src/main/kotlin/com/scrollguard/android/MainActivity.kt
  - app/src/main/kotlin/com/scrollguard/android/navigation/NavDestinations.kt
  - app/src/main/kotlin/com/scrollguard/android/navigation/ScrollGuardNavHost.kt
autonomous: true
user_setup: []

must_haves:
  truths:
    - "ScrollGuardApplication is annotated with @HiltAndroidApp as the application entry point"
    - "MainActivity is annotated with @AndroidEntryPoint and wraps content with ScrollGuardTheme from :core:designsystem"
    - "Navigation Compose graph scaffolding manages Dashboard, Profile, and Settings destinations cleanly"
  artifacts:
    - "app/src/main/kotlin/com/scrollguard/android/ScrollGuardApplication.kt exists"
    - "app/src/main/kotlin/com/scrollguard/android/MainActivity.kt exists"
    - "app/src/main/kotlin/com/scrollguard/android/navigation/ScrollGuardNavHost.kt exists"
---

# Plan 2.3: Application Entry Point, Hilt DI & Navigation Compose Scaffolding

<objective>
Implement the core application entry point (`ScrollGuardApplication`), Hilt dependency injection foundation, `MainActivity`, and `Navigation Compose` graph scaffolding, connecting the Phase 1 `ScrollGuardTheme` to the root application shell.
</objective>

<context>
Load for context:
- .gsd/SPEC.md
- .gsd/REQUIREMENTS.md
- .gsd/phases/2/RESEARCH.md
- core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/theme/Theme.kt
- app/build.gradle.kts
</context>

<tasks>

<task type="auto">
  <name>Implement ScrollGuardApplication and Hilt DI Module</name>
  <files>
    app/src/main/kotlin/com/scrollguard/android/ScrollGuardApplication.kt
    app/src/main/kotlin/com/scrollguard/android/di/AppModule.kt
  </files>
  <action>
    1. Create `ScrollGuardApplication.kt`:
       - Extend `android.app.Application`.
       - Annotate with `@HiltAndroidApp`.
       - Clean `onCreate()` lifecycle hook.
    2. Create `di/AppModule.kt`:
       - `@Module` and `@InstallIn(SingletonComponent::class)`.
       - Provide standard application dispatchers (IoDispatcher, DefaultDispatcher) using `@Provides` and custom qualifiers.
    
    AVOID: Initializing analytics, network inspectors, or crash reporters.
    USE: Minimalist, local-first dependency injection foundation.
  </action>
  <verify>
    powershell -Command "Test-Path app/src/main/kotlin/com/scrollguard/android/ScrollGuardApplication.kt, app/src/main/kotlin/com/scrollguard/android/di/AppModule.kt"
  </verify>
  <done>
    `ScrollGuardApplication` and base Hilt `AppModule` created with standard coroutine dispatcher bindings.
  </done>
</task>

<task type="auto">
  <name>Implement MainActivity, ScrollGuardTheme Integration, and Navigation Graph</name>
  <files>
    app/src/main/kotlin/com/scrollguard/android/MainActivity.kt
    app/src/main/kotlin/com/scrollguard/android/navigation/NavDestinations.kt
    app/src/main/kotlin/com/scrollguard/android/navigation/ScrollGuardNavHost.kt
  </files>
  <action>
    1. Create `navigation/NavDestinations.kt`:
       - Define type-safe destinations: `Dashboard`, `Analytics`, `Profile`, `Settings`.
    2. Create `navigation/ScrollGuardNavHost.kt`:
       - Composable function taking `navController: NavHostController`.
       - Set `startDestination = "dashboard"`.
       - Set up composable destinations for Dashboard, Analytics, Profile, Settings with clean placeholder shells integrating `ScrollGuardTheme.colors`.
    3. Create `MainActivity.kt`:
       - Extend `ComponentActivity()`.
       - Annotate with `@AndroidEntryPoint`.
       - In `setContent {}`, wrap the content in `ScrollGuardTheme` (from `com.scrollguard.core.designsystem.theme.ScrollGuardTheme`).
       - Instantiate `rememberNavController()` and host `ScrollGuardNavHost`.
    
    AVOID: Implementing Phase 7 full dashboard screens or Phase 3 database calls prematurely.
    USE: Modular navigation scaffolding connecting Phase 1 theme to the application shell.
  </action>
  <verify>
    powershell -Command "Test-Path app/src/main/kotlin/com/scrollguard/android/MainActivity.kt, app/src/main/kotlin/com/scrollguard/android/navigation/NavDestinations.kt, app/src/main/kotlin/com/scrollguard/android/navigation/ScrollGuardNavHost.kt"
  </verify>
  <done>
    `MainActivity` and `ScrollGuardNavHost` implemented, cleanly wrapping the root application in `ScrollGuardTheme`.
  </done>
</task>

</tasks>

<verification>
After all tasks complete, verify:
- [ ] `ScrollGuardApplication.kt` is annotated with `@HiltAndroidApp`
- [ ] `MainActivity.kt` wraps the app in `ScrollGuardTheme`
- [ ] `ScrollGuardNavHost.kt` configures start destination to "dashboard"
</verification>

<success_criteria>
- [ ] Application entry point properly wired to Hilt DI and Navigation Compose
- [ ] Seamless integration of `:core:designsystem` module into `:app`
</success_criteria>
