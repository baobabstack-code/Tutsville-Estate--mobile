# Tutsville Estate — Kotlin Multiplatform (Android + iOS) Migration Guide

This step-by-step engineering guide explains how to evolve the existing **Tutsville Estate** Android app (`com.aistudio.tutsville.kxpm`, version `34.0`) into a unified **Kotlin Multiplatform (KMP) & Compose Multiplatform** application targeting **Android and iOS**, while keeping **~80–85% of the existing Kotlin/Compose code** and sharing the exact same **owner Firebase project, Cloud Firestore database, and zero-trust `firestore.rules`**.

> **Confirmed Migration Strategy**
> - **Target Platforms**: **Android + iOS** (single shared codebase, zero Web/Desktop overhead).
> - **UI Strategy**: **Shared UI with Compose Multiplatform** — Tutsville Estate's Material 3 screens, theme, dialogs, and role-gated navigation run identically on Android and iOS.
> - **Backend Continuity**: **Zero backend rewrite** — both Android and iOS connect to the owner's Cloud Firestore database (all 14 collections) under the existing zero-trust `firestore.rules`.
> - **Handover Sequence**: Complete the owner account handover in **[HANDOVER.md](./HANDOVER.md)** first (or alongside Phase 1) so the iOS app is registered directly inside the **owner's** Firebase project from Day 1.

---

## 1. Executive Feasibility & Codebase Reuse Audit

Tutsville Estate is unusually well-suited for Kotlin Multiplatform + Compose Multiplatform because its current codebase uses **pure Material 3 Jetpack Compose**, **`MutableStateFlow` ViewModels**, and **custom screen enum navigation**—with **no** XML layouts, Hilt, Room, CameraX, Maps, or Retrofit active in production.

### What Moves Directly to Shared `commonMain` (~80–85%)

| Layer | Current Android Modules | Migration Effort to `commonMain` |
| :--- | :--- | :--- |
| **Domain Models & Business Rules** | `EstateModels.kt` (all 14 collection models, enums, SLA rules, urgency calculators) | **Very Low** — swap `java.util`/`SimpleDateFormat` date helpers to `kotlinx-datetime` |
| **State & Role Routing** | `EstateViewModel.kt` (`StateFlow` streams, role resolution, calendar/audit aggregation) | **Low** — switch `androidx.lifecycle.ViewModel` to JetBrains Multiplatform Lifecycle ViewModel and inject platform bridges |
| **Design System & Theme** | `Color.kt`, `Type.kt`, `Theme.kt` (Forest Green, Sage, Warm Gold, Material 3 tokens) | **Very Low** — move directly to `commonMain`; load fonts via Compose Multiplatform Resources |
| **Manager & Resident UI Screens** | Dashboard, Cases, Units, Tenants, Amenities, Calendar, Contracts, Contractors, Audit Reports, Pending Access | **Low** — replace Android `R.*`, `Toast`, `Intent`, and `BackHandler` calls with shared resources & bridge callbacks |
| **Cloud Firestore & Security Rules** | 14 collections, atomic `/slot_locks` transactions, `firestore.rules`, `firestore.test.js` | **Zero Backend Changes** — identical schema and rules serve Android and iOS simultaneously |

### The Exact 8 Android-Only Touchpoints to Abstract

Every Android-specific API currently used in Tutsville Estate falls into these **8 isolated boundaries**:

| # | Capability | Current Android Implementation | Target KMP / iOS Replacement |
| :---: | :--- | :--- | :--- |
| **1** | **Firestore & Auth SDK** | `com.google.firebase:firebase-firestore` & `firebase-auth` | **GitLive Firebase Kotlin SDK** (`dev.gitlive:firebase-firestore`, `firebase-auth`) backed by Firebase Android SDK + Firebase iOS SDK |
| **2** | **User Authentication** | Jetpack `CredentialManager` (`GetGoogleIdOption` / `GetSignInWithGoogleOption`) | `expect/actual` `AuthBridge`: Android Credential Manager vs. iOS **GoogleSignIn-iOS** + mandatory **Sign in with Apple** (Guideline 4.8) |
| **3** | **Dates & Calendars** | `java.text.SimpleDateFormat`, `java.util.Date`, `java.util.Calendar`, `Locale` | Pure Kotlin **`kotlinx-datetime`** (`Instant`, `LocalDate`, `TimeZone`) in `commonMain` |
| **4** | **Images, Fonts & Strings** | Android `R.drawable.*` (`tutsville_estate_scenic.jpg`, logos), `R.string.*` | **Compose Multiplatform Resources** (`Res.drawable.*`, `Res.string.*`, `Res.font.*`) |
| **5** | **Contract PDF Picker & Viewer** | `ActivityResultContracts.OpenDocument`, `ContentResolver`, `Intent.ACTION_VIEW` | `expect/actual` `DocumentBridge`: Android SAF vs. iOS `UIDocumentPickerViewController` + `QLPreviewController` (QuickLook) |
| **6** | **Share, Clipboard & Toasts** | `Intent.ACTION_SEND`, `ClipboardManager`, `Toast.makeText` | Shared Material 3 `SnackbarHostState` + `expect/actual` `PlatformActions` (`UIActivityViewController`, `UIPasteboard`) |
| **7** | **Local Estate Alerts** | `TutsvilleNotificationHelper` (`NotificationManagerCompat`, `POST_NOTIFICATIONS`) | `expect/actual` `EstateNotifier`: Android NotificationChannel vs. iOS `UNUserNotificationCenter` |
| **8** | **Deep Links & Back Navigation** | `AndroidManifest.xml` (`tutsville://onboard`, `tutsville://invite`), `BackHandler` | iOS `Info.plist` `CFBundleURLTypes` + `onOpenURL` forwarding + safe-area insets & swipe-back support |

---

## 2. Owner Accounts, Hardware & Tooling Prerequisites

> [!WARNING]
> **macOS + Xcode Requirement**: You cannot compile, sign, or submit an iOS `.ipa` inside an Android-only or Windows/Linux environment. Building and publishing the iOS target requires either a **Mac (Apple Silicon M-series recommended) running Xcode 16+** or a **cloud macOS CI runner** (such as GitHub Actions `macos-15` or Codemagic).

### 2.1 Apple Developer Organization Account (Owner Action)
- [ ] **Reuse Existing D-U-N-S Number**: If the owner already obtained a 9-digit **D-U-N-S Number** for their Google Play Organization account (see `HANDOVER.md` Gate 1), **the exact same D-U-N-S Number works for Apple Developer Organization enrollment**.
- [ ] **Enroll in Apple Developer Program (Organization)**:
  - Register at [developer.apple.com/programs/enroll](https://developer.apple.com/programs/enroll/) using an organization-owned Apple Account (with 2FA enabled).
  - Fee: **$99 USD / year** (annual subscription, unlike Google Play's $25 one-time fee).
  - Complete legal entity verification (typically 3–10 business days once D-U-N-S is active).
- [ ] **Confirm iOS Bundle Identifier**:
  - Recommended: match Android (`com.aistudio.tutsville.kxpm`) or use a clean estate reverse-domain ID (e.g., `com.tutsville.estate`).
  - Register the Bundle ID in **Apple Developer → Certificates, Identifiers & Profiles → Identifiers** and enable the **Sign in with Apple** capability.

### 2.2 Register iOS App Inside the Owner's Existing Firebase Project
- [ ] Open the **owner's Firebase Console** (same project used by Android) → **Project Settings → General → Add app → iOS**.
- [ ] Enter the exact **Apple Bundle ID**, App Nickname (`Tutsville Estate iOS`), and App Store ID (optional until created in App Store Connect).
- [ ] Download **`GoogleService-Info.plist`** (do **not** commit to public Git remotes; keep inside `iosApp/iosApp/`).
- [ ] Open **Build → Authentication → Sign-in method**:
  - Confirm **Google** is enabled.
  - Click **Add new provider → Apple → Enable** (required for iOS App Store Review Guideline 4.8).
- [ ] Open `GoogleService-Info.plist` and copy the **`REVERSED_CLIENT_ID`** value (looks like `com.googleusercontent.apps.<id>`) — you will register this as a URL Scheme in `iosApp/iosApp/Info.plist` for Google Sign-In callbacks.

### 2.3 Developer Workstation Setup (macOS)
- [ ] **macOS 15+** with **Xcode 16+** (open Xcode once to install iOS Simulator runtimes and command-line tools).
- [ ] **JDK 17+** (`java -version`).
- [ ] **Android Studio** (Meerkat / Narwhal or newer) with the official **Kotlin Multiplatform** plugin installed.
- [ ] **KDoctor Verification** (validates Xcode, JDK, CocoaPods/SPM, and Android SDK in one command):
  ```bash
  brew install kdoctor
  kdoctor
  ```

---

## 3. Target KMP + Compose Multiplatform Architecture

### 3.1 System Layout Diagram

```text
┌──────────────────────────────────────────────────────────────────────────┐
│                 SHARED MODULE (composeApp / commonMain)                  │
│  ┌───────────────────────┐   ┌────────────────────────────────────────┐  │
│  │ Material 3 UI & Theme │──▶│            EstateViewModel             │  │
│  │ Manager (8) & Tenant  │   │  StateFlows, Role Resolution, Filters, │  │
│  │ (5) Screens & Dialogs │   │  Unified Calendar & Audit Aggregation  │  │
│  └───────────────────────┘   └───────────────────┬────────────────────┘  │
│                                                  ▼                       │
│  ┌───────────────────────┐   ┌────────────────────────────────────────┐  │
│  │   Compose Resources   │   │            EstateRepository            │  │
│  │ (Scenic Hero, Logos,  │   │  GitLive Firebase Firestore & Auth +   │  │
│  │   Fonts & Strings)    │   │  kotlinx-datetime (14 Collections)     │  │
│  └───────────────────────┘   └───────────────────┬────────────────────┘  │
│                                                  ▼                       │
│  ┌────────────────────────────────────────────────────────────────────┐  │
│  │             expect / actual Platform Bridge Contracts              │  │
│  │   AuthBridge · DocumentBridge · PlatformActions · EstateNotifier   │  │
│  └────────────────┬─────────────────────────────────┬─────────────────┘  │
└───────────────────┼─────────────────────────────────┼────────────────────┘
                    ▼                                 ▼
┌────────────────────────────────────┐  ┌────────────────────────────────────┐
│       ANDROID (androidMain)        │  │         iOS (iosMain + iosApp)     │
│ • MainActivity (Edge-to-Edge)      │  │ • iOSApp.swift + MainViewController│
│ • Jetpack Credential Manager       │  │ • GoogleSignIn-iOS + Apple Sign-In │
│ • Android SAF + Intent Viewer      │  │ • UIDocumentPicker + QuickLook     │
│ • NotificationManagerCompat        │  │ • UNUserNotificationCenter         │
│ • Intent Share + BackHandler       │  │ • UIActivityViewController         │
│ • app/google-services.json         │  │ • iosApp/GoogleService-Info.plist  │
└─────────────────┬──────────────────┘  └─────────────────┬──────────────────┘
                  └───────────────────┬───────────────────┘
                                      ▼
          ┌───────────────────────────────────────────────────────┐
          │            SHARED OWNER FIREBASE BACKEND              │
          │  Firebase Auth (Google + Apple) · Cloud Firestore     │
          │  14 Collections · Identical Zero-Trust firestore.rules│
          └───────────────────────────────────────────────────────┘
```

### 3.2 Recommended Repository Module Layout

```text
TutsvilleEstateKMP/
├── composeApp/                              # Shared Kotlin Multiplatform + Compose module
│   ├── build.gradle.kts                     # Targets: androidTarget(), iosArm64(), iosSimulatorArm64()
│   └── src/
│       ├── commonMain/
│       │   ├── composeResources/            # drawable/, font/, values/strings.xml (shared assets)
│       │   └── kotlin/com/tutsville/
│       │       ├── App.kt                   # Shared root composable (Auth -> Pending -> Portal)
│       │       ├── data/model/              # EstateModels.kt (pure Kotlin + kotlinx-datetime)
│       │       ├── data/repository/         # EstateRepository.kt (GitLive Firebase SDK)
│       │       ├── platform/                # expect declarations for the platform bridges
│       │       └── ui/                      # theme/, auth/, components/, screens/, viewmodel/
│       ├── androidMain/                     # MainActivity, google-services.json, Android actuals
│       └── iosMain/                         # MainViewController.kt + iOS actuals
├── iosApp/                                  # Thin Xcode SwiftUI host project
│   └── iosApp/
│       ├── iOSApp.swift                     # FirebaseApp.configure(), onOpenURL, GoogleSignIn handle
│       ├── ContentView.swift                # UIViewControllerRepresentable wrapping MainViewController
│       ├── GoogleService-Info.plist         # Owner's Firebase iOS config (gitignored in public repos)
│       └── Info.plist                       # REVERSED_CLIENT_ID & tutsville:// URL schemes
├── firestore.rules                          # Unchanged zero-trust security rules
├── firestore.test.js                        # Unchanged 9-test rules verification suite
└── gradle/libs.versions.toml                # Multiplatform plugin & library versions
```

### 3.3 Core Multiplatform Plugins & Libraries (`gradle/libs.versions.toml`)

Add the official KMP & Compose Multiplatform plugins alongside your existing Kotlin `2.2.10` / AGP setup:

```toml
[versions]
kotlin = "2.2.10"
composeMultiplatform = "1.8.0"         # Match latest stable Compose Multiplatform for Kotlin 2.2.x
androidxLifecycleKmp = "2.8.4"         # JetBrains multiplatform Lifecycle & ViewModel
kotlinxDatetime = "0.6.2"
kotlinxSerialization = "1.8.1"
gitliveFirebase = "2.1.0"              # Check latest stable release compatible with Kotlin 2.2.x

[plugins]
kotlinMultiplatform = { id = "org.jetbrains.kotlin.multiplatform", version.ref = "kotlin" }
composeMultiplatform = { id = "org.jetbrains.compose", version.ref = "composeMultiplatform" }
kotlinCompose = { id = "org.jetbrains.kotlin.plugin.compose", version.ref = "kotlin" }
kotlinSerialization = { id = "org.jetbrains.kotlin.plugin.serialization", version.ref = "kotlin" }

[libraries]
kotlinx-datetime = { module = "org.jetbrains.kotlinx:kotlinx-datetime", version.ref = "kotlinxDatetime" }
kotlinx-serialization-json = { module = "org.jetbrains.kotlinx:kotlinx-serialization-json", version.ref = "kotlinxSerialization" }
jetbrains-lifecycle-viewmodel = { module = "org.jetbrains.androidx.lifecycle:lifecycle-viewmodel-compose", version.ref = "androidxLifecycleKmp" }
jetbrains-lifecycle-runtime = { module = "org.jetbrains.androidx.lifecycle:lifecycle-runtime-compose", version.ref = "androidxLifecycleKmp" }
gitlive-firebase-auth = { module = "dev.gitlive:firebase-auth", version.ref = "gitliveFirebase" }
gitlive-firebase-firestore = { module = "dev.gitlive:firebase-firestore", version.ref = "gitliveFirebase" }
```

In `composeApp/build.gradle.kts`, configure the iOS static framework so Xcode links cleanly with Firebase iOS via Swift Package Manager (SPM):

```kotlin
kotlin {
    androidTarget()
    listOf(iosArm64(), iosSimulatorArm64()).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "ComposeApp"
            isStatic = true
        }
    }
    sourceSets {
        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.materialIconsExtended)
            implementation(compose.components.resources)
            implementation(libs.kotlinx.datetime)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.jetbrains.lifecycle.viewmodel)
            implementation(libs.jetbrains.lifecycle.runtime)
            implementation(libs.gitlive.firebase.auth)
            implementation(libs.gitlive.firebase.firestore)
        }
        androidMain.dependencies {
            implementation(libs.androidx.activity.compose)
            implementation(libs.androidx.credentials)
            implementation(libs.androidx.credentials.play.services)
            implementation(libs.googleid)
        }
    }
}
```

---

## 4. Step-by-Step Implementation of the 8 Platform Bridges

### Bridge 1 — Shared Cloud Firestore & Firebase Auth (`dev.gitlive:firebase-*`)
- [ ] **Replace Android-Only Firebase Imports** in `EstateRepository.kt` and `FirestoreErrorHandler.kt`:
  - `com.google.firebase.Firebase` → `dev.gitlive.firebase.Firebase`
  - `com.google.firebase.auth.auth` → `dev.gitlive.firebase.auth.auth`
  - `com.google.firebase.firestore.FirebaseFirestore` → `dev.gitlive.firebase.firestore.FirebaseFirestore`
- [ ] **Named Database Alignment**: Initialize Firestore in `commonMain` pointing to the owner's database ID (recommended `(default)` per `HANDOVER.md` Gate 4):
  ```kotlin
  val db: FirebaseFirestore = Firebase.firestore(database = DEFAULT_DATABASE_ID)
  ```
- [ ] **Convert Snapshot Listeners to Coroutine Flows**: GitLive exposes `collection("cases").snapshots` directly as a Kotlin `Flow<QuerySnapshot>`, replacing manual `ListenerRegistration` boilerplate with structured coroutine scopes that cancel cleanly on sign-out on both Android and iOS.
- [ ] **Xcode Swift Package Manager Setup**:
  - Open `iosApp/iosApp.xcodeproj` → **File → Add Package Dependencies**.
  - Add `https://github.com/firebase/firebase-ios-sdk` (`FirebaseAuth`, `FirebaseFirestore`) and `https://github.com/google/GoogleSignIn-iOS` (`GoogleSignIn`).
  - Call `FirebaseApp.configure()` inside `iOSApp.swift` `init()`.

### Bridge 2 — Authentication: Google Sign-In + Mandatory Sign in with Apple

> [!CAUTION]
> **Apple App Store Review Guideline 4.8 (Blocking Requirement)**: Any iOS app offering a third-party sign-in option (Google Sign-In) **must also offer Sign in with Apple** as an equivalent option on iOS, or App Store Review will reject the build.

- [ ] **Define Shared `AuthBridge` Interface in `commonMain`**:
  ```kotlin
  sealed class AuthResult {
      data class Success(val email: String?, val uid: String) : AuthResult()
      data object Cancelled : AuthResult()
      data class Error(val message: String) : AuthResult()
  }

  interface AuthBridge {
      val supportsAppleSignIn: Boolean
      suspend fun signInWithGoogle(): AuthResult
      suspend fun signInWithApple(): AuthResult
      suspend fun signOut()
  }
  ```
- [ ] **Android Implementation (`androidMain`)**:
  - `supportsAppleSignIn = false` (only **Sign in with Google** renders on Android).
  - Keeps your existing working Jetpack `CredentialManager` (`GetGoogleIdOption` + `GetSignInWithGoogleOption`) exchanging the Google ID token into Firebase Auth.
- [ ] **iOS Implementation (`iosMain` + Swift Helper)**:
  - `supportsAppleSignIn = true` (show both **Sign in with Apple** and **Sign in with Google** on `AuthScreen` on iOS).
  - **Google Sign-In on iOS**: Invoke `GIDSignIn.sharedInstance.signIn(withPresenting: rootVC)` in Swift, extract `idToken` and `accessToken`, and pass to `Firebase.auth.signInWithCredential(GoogleAuthProvider.credential(idToken, accessToken))`.
  - **Sign in with Apple on iOS**: Use `ASAuthorizationAppleIDProvider` with a cryptographically random SHA-256 `nonce`, receive `identityToken`, and call `Firebase.auth.signInWithCredential(OAuthProvider.credential("apple.com", idToken, rawNonce))`.
- [ ] **Handle Apple Private Relay Emails Cleanly**:
  - Tutsville Estate's zero-trust `firestore.rules` matches residents and managers by verified email (`request.auth.token.email`).
  - **Recommended Operational Flow**: Instruct iOS residents using Sign in with Apple to choose **Share My Email** (matching the email registered by the Estate Manager), **or** optionally add a one-time **Claim Invite Code** action on `PendingAccessScreen` that verifies the tenant's 6-character invite code so even a `@privaterelay.appleid.com` Apple account can bind to their tenant record.

### Bridge 3 — Dates, Calendars & Audit Reports (`kotlinx-datetime`)
- [ ] Remove all `java.text.SimpleDateFormat`, `java.util.Date`, `java.util.Calendar`, and `java.util.Locale` imports from `EstateRepository.kt`, `EstateModels.kt`, `EstateViewModel.kt`, and `AuditReportsScreen.kt`.
- [ ] Replace with `kotlinx-datetime` helpers in `commonMain`:
  ```kotlin
  fun todayIsoDate(): String =
      Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date.toString()

  fun daysBetween(startIso: String, endIso: String): Int =
      LocalDate.parse(startIso).daysUntil(LocalDate.parse(endIso))
  ```
- [ ] Verify Rolling 30 Days audit filtering and contract urgency calculations (`<=14d`, `<=30d`, `<=60d`) in shared `commonTest` unit tests so both Android and iOS run identical date math.

### Bridge 4 — Shared Visual Assets, Fonts & Strings (Compose Resources)
- [ ] Move shared app artwork from `app/src/main/res/drawable/` into `composeApp/src/commonMain/composeResources/drawable/`:
  - `tutsville_estate_scenic.jpg` (landing page clubhouse/pool hero card)
  - `tutsville_estate_logo_trimmed.png` & `tutsville_logo_transparent.png`
  - `ic_google_logo.xml` (convert or export as Compose-compatible vector/PNG)
- [ ] Move custom `.ttf` typography files into `composeApp/src/commonMain/composeResources/font/` and strings into `composeApp/src/commonMain/composeResources/values/strings.xml`.
- [ ] Update Compose UI calls:
  - `painterResource(R.drawable.tutsville_estate_scenic)` → `painterResource(Res.drawable.tutsville_estate_scenic)`
  - `stringResource(R.string.app_name)` → `stringResource(Res.string.app_name)`
- [ ] Keep Android adaptive launcher icons (`ic_launcher*`) inside `androidMain/res/` and generate the matching 1024x1024 iOS AppIcon asset set inside `iosApp/iosApp/Assets.xcassets/AppIcon.appiconset/`.

### Bridge 5 — Contract PDF / Image Picker & Viewer
- [ ] Define `DocumentBridge` in `commonMain` for attaching and viewing `Signed Contract` and `Code of Conduct` files:
  ```kotlin
  data class PickedDocument(val uri: String, val displayName: String, val mimeType: String)

  interface DocumentBridge {
      suspend fun pickDocument(allowedMimeTypes: List<String>): PickedDocument?
      fun openDocument(uri: String, mimeType: String): Boolean
  }
  ```
- [ ] **Android (`androidMain`)**: Retain zero-permission SAF `ActivityResultContracts.OpenDocument` with `takePersistableUriPermission` and `Intent.ACTION_VIEW`.
- [ ] **iOS (`iosMain` / Swift)**:
  - Use `UIDocumentPickerViewController(forOpeningContentTypes: [.pdf, .image])`.
  - Copy the selected file into the app's sandboxed `Documents/contracts/` directory (using `startAccessingSecurityScopedResource()`) so it remains readable across app restarts, and open it via **`QLPreviewController` (QuickLook)**.
- [ ] *(Optional Future Enhancement)*: Because local device files are not synced between a Manager's Android phone and a Resident's iPhone, consider enabling **Firebase Cloud Storage** later if cross-device contract PDF downloads are required.

### Bridge 6 — Share Sheet, Clipboard & Snackbar Feedback
- [ ] Replace every Android `Toast.makeText(...)` call (in `Dialogs.kt`, `PropertyDialogs.kt`, and `AuthScreen.kt`) with a shared Material 3 **`SnackbarHostState`** inside `App.kt`—zero platform code needed.
- [ ] Define `PlatformActions` in `commonMain`:
  - `copyToClipboard(label: String, text: String)` → Android `ClipboardManager` vs. iOS `UIPasteboard.general.string`.
  - `shareText(title: String, body: String)` → Android `Intent.ACTION_SEND` vs. iOS `UIActivityViewController` (used for sharing `tutsville://onboard` tenant invite links).

### Bridge 7 — Local Estate Notifications
- [ ] Replace direct calls to `TutsvilleNotificationHelper` with an `EstateNotifier` interface in `commonMain`:
  - `requestPermissionIfNeeded()`
  - `showAlert(id: String, title: String, message: String)`
- [ ] **Android (`androidMain`)**: Keep existing `TutsvilleNotificationHelper` (`tutsville_estate_alerts` channel + `POST_NOTIFICATIONS` runtime prompt on Android 13+).
- [ ] **iOS (`iosMain`)**: Implement using `UNUserNotificationCenter.current()`:
  - Request `.alert`, `.badge`, and `.sound` authorization on first portal entry.
  - Dispatch `UNMutableNotificationContent` + `UNNotificationRequest` for unread notices authored by other estate users.
  - Configure `UNUserNotificationCenterDelegate` (`willPresent`) in `iOSApp.swift` so alerts display cleanly while the app is open.

### Bridge 8 — Deep Links (`tutsville://onboard`), Safe Areas & Back Navigation
- [ ] **Register Custom URL Scheme on iOS (`iosApp/iosApp/Info.plist`)**:
  ```xml
  <key>CFBundleURLTypes</key>
  <array>
    <dict>
      <key>CFBundleURLName</key>
      <string>com.tutsville.estate.deeplink</string>
      <key>CFBundleURLSchemes</key>
      <array>
        <string>tutsville</string>
      </array>
    </dict>
    <dict>
      <key>CFBundleURLSchemes</key>
      <array>
        <string>REVERSED_CLIENT_ID_FROM_GOOGLE_SERVICE_INFO_PLIST</string>
      </array>
    </dict>
  </array>
  ```
- [ ] **Forward Incoming URLs in `iOSApp.swift`**:
  ```swift
  WindowGroup {
      ContentView()
          .onOpenURL { url in
              if GIDSignIn.sharedInstance.handle(url) { return }
              DeepLinkBridgeKt.onIncomingDeepLink(urlString: url.absoluteString)
          }
  }
  ```
- [ ] **Back Navigation & Safe Areas**:
  - Wrap Android `BackHandler` behind a lightweight `expect @Composable fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit)` (active on Android; no-op on iOS since iOS uses top-bar back buttons and swipe-back gestures).
  - Ensure the root Scaffold and modals respect `WindowInsets.safeDrawing` so headers and bottom navigation tabs clear the iOS Dynamic Island and Home Indicator cleanly.

---

## 5. Phased Execution Plan & Effort Estimate

Estimated effort for **1 experienced Kotlin / Compose engineer** on macOS: **2–3 weeks total** (plus 1–2 weeks calendar lead time if Apple Organization enrollment is not yet started).

### Phase 1 — Pure Kotlin Preparation (Days 1–3)
- [ ] Replace `java.text.SimpleDateFormat` / `Calendar` / `Date` with `kotlinx-datetime`.
- [ ] Replace all `Toast.makeText` calls with Material 3 `SnackbarHostState`.
- [ ] Extract `AuthBridge`, `DocumentBridge`, `PlatformActions`, and `EstateNotifier` interfaces while keeping the existing Android build passing all 14 JVM/Robolectric tests.

### Phase 2 — KMP Gradle & Compose Multiplatform Conversion (Days 4–6)
- [ ] Create the `composeApp` KMP module (`androidTarget`, `iosArm64`, `iosSimulatorArm64`) and `iosApp` Xcode SwiftUI host project.
- [ ] Move `EstateModels`, `EstateViewModel`, `ui/theme`, `ui/components`, and `ui/screens` into `composeApp/src/commonMain/`.
- [ ] Migrate images, logos, fonts, and strings into `composeResources/`.
- [ ] Verify Android APK builds and behaves identically from the new KMP project structure.

### Phase 3 — Firebase KMP & iOS Platform Bridges (Days 7–11)
- [ ] Migrate `EstateRepository` & `FirestoreErrorHandler` to GitLive `firebase-firestore` & `firebase-auth`.
- [ ] Add `firebase-ios-sdk` + `GoogleSignIn-iOS` in Xcode SPM and drop `GoogleService-Info.plist` into `iosApp/iosApp/`.
- [ ] Implement iOS `AuthBridge` (Google Sign-In + Sign in with Apple), `DocumentBridge` (QuickLook), `PlatformActions` (Share/Clipboard), `EstateNotifier` (`UNUserNotificationCenter`), and `tutsville://onboard` URL handler.

### Phase 4 — iOS Polish & Cross-Platform QA (Days 12–14)
- [ ] Test on both iOS Simulator and a physical iPhone (keyboard avoidance inside dialogs, Dynamic Island / safe-area padding, scrolling smoothness, dark/light status bar contrast).
- [ ] Run the full cross-platform live interoperability suite (Section 6.1).

### Phase 5 — TestFlight & Apple App Store Launch (Days 15+)
- [ ] Archive signed iOS build in Xcode and upload to **App Store Connect → TestFlight**.
- [ ] Complete App Store metadata, screenshots, App Privacy declarations, and Review Demo Account instructions, then submit for App Store Review.

---

## 6. Cross-Platform QA, TestFlight & App Store Submission Checklist

### 6.1 Live Android ↔ iOS Interoperability Smoke Tests
Test with **one Android device** and **one iPhone** connected to the **exact same owner Firebase project**:

- [ ] **Google Sign-In (iPhone)** and **Sign in with Apple (iPhone)** both authenticate cleanly into Firebase Auth and route correctly (`MANAGER`, `TENANT`, or `PendingAccessScreen`).
- [ ] **Real-Time Sync (Android Manager → iOS Resident)**: Manager posts an announcement or creates a calendar event on Android → iOS resident sees it live and receives an iOS local alert.
- [ ] **Real-Time Sync (iOS Resident → Android Manager)**: Resident submits a maintenance case on iPhone (assigned-unit location locked) and requests an amenity slot → Android manager sees the case and booking request immediately.
- [ ] **Atomic Slot Lock Parity**: Manager approves booking on either platform → `/slot_locks` prevents double-booking on **both** Android and iOS.
- [ ] **Deep Link Onboarding**: Sharing a `tutsville://onboard?...` link via iMessage/WhatsApp opens Tutsville Estate on iPhone with the invited email prefilled.
- [ ] **Contract PDF Attachment**: Selecting a PDF from iOS Files attaches cleanly and opens via native iOS QuickLook (`QLPreviewController`).

### 6.2 Apple App Store Connect Readiness Checklist
- [ ] **Demo Reviewer Credentials (Critical)**: Because Tutsville Estate gates uninvited accounts behind `PendingAccessScreen`, provide Apple App Review with a **pre-provisioned demo Google/Apple reviewer account** (or test resident email) in App Store Connect → *App Review Information* so reviewers can log in and inspect the app.
- [ ] **Sign in with Apple Visible & Functional**: Verified on iOS `AuthScreen` alongside Google Sign-In (Guideline 4.8).
- [ ] **Account Deletion Compliance (Guideline 5.1.1(v))**: Apple requires apps supporting account sign-in/creation to document or provide a clear account/data deletion request path (e.g., in-app deletion request or estate administrator removal flow + published privacy policy deletion instructions).
- [ ] **App Privacy Nutrition Labels**: Match Google Play Data Safety disclosures (Name, Email, User Content stored in Firebase Firestore, no ad tracking / no ATT prompt required).
- [ ] **Store Assets**: 6.7" and 6.5" iPhone screenshots, 1024x1024 app icon (no alpha transparency), owner's hosted Privacy Policy URL, and official Support URL.
