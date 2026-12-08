# Tutsville Estate — Technical Account Transfer & Handover Runbook

This runbook documents **every technical action, credential, certificate fingerprint, database pointer, security rule, and release build step** required to transfer **Tutsville Estate** completely off the outgoing developer accounts and onto the owner's independent **Google Play Organization Console**, **Firebase / Google Cloud**, and **Clean ZIP Archive (plus optional GitHub)** setup with zero remaining links to the developer.

> **Migration Scope Confirmed**
> - **Google Play Path**: Owner creates & verifies a new **Google Play Developer Organization account**, then receives the transferred Play Console app listing (`com.aistudio.tutsville.kxpm`) with Play App Signing continuity intact.
> - **Database Path**: Provision a **clean, empty Cloud Firestore database** inside the owner's Firebase project (no test data migration).
> - **Source Code Path**: Deliver a sanitized **Clean ZIP Archive** as the primary handover package (with **Private GitHub Repository** clearly marked as optional).
> - **Security Posture**: Remove all developer access (bootstrap admin email, IAM roles, Play Console permissions, and optional GitHub access) once cutover is verified.

---

## 0. Complete Inventory of Outgoing Developer Bindings

Every identifier below is currently tied to the developer's environment and **must be replaced or transferred** during cutover:

| Component | Current Developer Value | Exact File Touchpoints | Target Owner Value |
| :--- | :--- | :--- | :--- |
| **Android Package ID** | `com.aistudio.tutsville.kxpm` | `app/build.gradle.kts`, `app/google-services.json` | **Keep identical** (required for Play Console app transfer) |
| **Current App Version** | `versionCode = 34`, `versionName = "34.0"` | `app/build.gradle.kts` | Bump to `35` / `"35.0"` (or higher) for first owner release |
| **Firebase / GCP Project** | `gen-lang-client-0434716598` (`project_number: 60659309135`) | `app/google-services.json` | Owner's new Firebase project ID & fresh `google-services.json` |
| **Google Sign-In Web Client ID** | Auto-generated `R.string.default_web_client_id` from `client_type: 3` in `app/google-services.json` | `app/google-services.json`, read by `AuthScreen.kt` | Auto-regenerated from owner's new `google-services.json` |
| **Cloud Firestore Database ID** | `ai-studio-android-tutsvill-d32054fc-09ff-4509-8bdd-53cb7f4790e9` | 1. `app/src/main/res/values/firebase_applet_config.xml`<br>2. `app/src/main/java/com/example/tutsville/data/repository/EstateRepository.kt` (`DEFAULT_DATABASE_ID`)<br>3. `firebase.json`<br>4. `app/src/test/java/com/example/base/FirestoreEmulatorTestBase.kt` | `(default)` *(Spark or Blaze)* **or** custom named ID *(Blaze only)* — **all 4 must match exactly** |
| **Bootstrap Manager Email** | `baobabstack@gmail.com` | 1. `app/src/main/java/com/example/tutsville/data/repository/EstateRepository.kt` (`BOOTSTRAP_MANAGER_EMAIL`)<br>2. `firestore.rules` (`isBootstrapAdmin()` & `allow delete` guard on `/admins/{adminUid}`)<br>3. `firestore.test.js` (`MANAGER_EMAIL`)<br>4. `README.md` | Owner's verified Google account email (lowercase) |
| **Release Upload Keystore** | `my-upload-key.jks` (`keyAlias = "upload"`, env vars `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`) | `app/build.gradle.kts` (`signingConfigs.release`) | Transferred securely off-Git **or** newly generated + Play Console Upload Key Reset |
| **Play App Signing Key** | Held by Google Play under `com.aistudio.tutsville.kxpm` | Google Play Console → App Integrity | Transfers automatically with Play Console app listing |

---

## Gate 1 — Owner Creates Google Play Organization Account & Prerequisites

> [!WARNING]
> **Start Early (1–4 Week Lead Time)**: Google Play **Organization** developer accounts require a verified **D-U-N-S Number** and business verification before an app transfer can begin. Start Step 1.1 immediately so it does not delay transfer day.

### 1.1 Create & Verify Owner's Google Play Organization Account
- [ ] **Dedicated Estate / Company Google Account**: Create or designate an organization-owned Google account (e.g., `admin@tutsville.com` or dedicated estate Gmail) rather than a personal employee account. Enable **2-Step Verification (2FA)**.
- [ ] **Obtain / Verify D-U-N-S Number**:
  - Look up the business/estate entity's 9-digit **D-U-N-S Number** via Dun & Bradstreet (free for Apple/Google developers).
  - If the entity does not have one yet, submit a free D-U-N-S request (processing typically takes **5–30 business days**).
- [ ] **Register Google Play Console as an Organization**:
  - Sign in at [play.google.com/console/signup](https://play.google.com/console/signup) and choose **An organization**.
  - Create or select a **Google Payments Profile** whose legal business name and physical address match the D-U-N-S record **character-for-character**.
  - Pay the **$25 USD one-time registration fee**.
  - **Save the Registration Transaction ID** immediately from [pay.google.com](https://pay.google.com) (Google Play requires both accounts' Transaction IDs to transfer `com.aistudio.tutsville.kxpm`).
- [ ] **Complete Organization Verification**:
  - Submit official business registration documents and the authorized representative's government-issued ID.
  - Verify the organization's public phone number, contact email, and official website domain.
  - Wait for Google Play Console to show **Account Verified** and record:
    - **Target Developer Account Name & Email**: `______________________________`
    - **Target Developer Account ID**: `______________________________`
    - **Target Registration Transaction ID**: `______________________________`
  - *(Bonus: Verified Organization accounts are exempt from the personal-account 12-tester / 14-day closed testing requirement.)*

### 1.2 Other Owner Account & Environment Prerequisites
- [ ] **Google Cloud / Firebase Account**: Same or dedicated owner Google account able to create a Firebase project.
- [ ] **Owner Bootstrap Manager Google Email**: The verified Google email that will be hardcoded as the protected root manager (can later invite unlimited co-managers from inside the app).
- [ ] **Public Legal & Support Assets**:
  - Hosted **Privacy Policy URL** (owned by the estate / company)
  - Official **Support Email** and website URL for the Google Play Store listing and GCP OAuth Consent Screen.
- [ ] *(Optional)* **Private GitHub Account / Organization**: Only needed if the owner wants cloud Git hosting in addition to the Clean ZIP archive.
- [ ] **Owner Build Workstation Prerequisites** (for any engineer maintaining the app):
  - JDK 11+
  - Android SDK with `compileSdk 36.1` (`targetSdk 36`, `minSdk 24`)
  - System **Gradle CLI** (`gradle` on `PATH` — this repo uses system `gradle`, not `./gradlew`)
  - Node.js 18+ and Firebase CLI (`npm install -g firebase-tools`)

---

## Gate 2 — Google Play Console App Transfer & Certificate Extraction

> [!IMPORTANT]
> Transferring the Play Console app listing keeps `com.aistudio.tutsville.kxpm`, Play App Signing, and Closed Testing continuity intact. Complete this **before** generating the owner's `google-services.json` so you have the exact Play App Signing SHA-1 / SHA-256 certificates.

### 2.1 Pre-Transfer Verification (Outgoing Developer Play Console)
- [ ] Confirm there are **no pending draft releases** or rejected policy violations blocking transfers on `com.aistudio.tutsville.kxpm`.
- [ ] Confirm **Google Play App Signing** is active under **Setup → App Integrity → App Signing**.
- [ ] Record your outgoing Play Developer Account ID and Registration Transaction ID.
- [ ] Submit the official **Google Play App Transfer Request** (via Google Play Console Help → *Transfer apps to a different developer account*) using both accounts' IDs and transaction IDs.
- [ ] Wait for Google Play Support confirmation that `com.aistudio.tutsville.kxpm` now appears in the **Owner's Play Console**.

### 2.2 Extract Play App Signing Fingerprints (Owner Play Console)
- [ ] In the **Owner's Play Console**, open **Tutsville Estate** → **Test and release → Setup → App Integrity → App Signing**.
- [ ] Copy and save both fingerprints under **App signing key certificate**:
  - **Play App Signing SHA-1**: `__________________________________________________`
  - **Play App Signing SHA-256**: `__________________________________________________`

### 2.3 Upload Key Handover or Reset (Choose One Option)
Every `.aab` uploaded to Google Play must be signed with the authorized **Upload Key** (`keyAlias = "upload"`):

- **Option A — Securely Transfer Existing Upload Keystore**
  - [ ] Transfer `my-upload-key.jks` and its `STORE_PASSWORD` / `KEY_PASSWORD` to the owner via an encrypted password manager or encrypted archive (never via Git or plain email).
  - [ ] Extract its fingerprints for Firebase:
    ```bash
    keytool -list -v -keystore /path/to/my-upload-key.jks -alias upload
    ```
- **Option B — Generate a Brand-New Owner Upload Keystore + Play Console Reset (Recommended for Zero Shared Secrets)**
  - [ ] Owner generates a fresh release upload keystore on their machine:
    ```bash
    keytool -genkeypair -v \
      -keystore tutsville-upload-key.jks \
      -alias upload \
      -keyalg RSA -keysize 2048 -validity 10000
    ```
  - [ ] Export the PEM certificate for Google Play:
    ```bash
    keytool -export -rfc \
      -keystore tutsville-upload-key.jks \
      -alias upload \
      -file upload_certificate.pem
    ```
  - [ ] In **Owner's Play Console → App Integrity → App Signing → Request upload key reset**, upload `upload_certificate.pem` and wait for Google's approval window (~48 hours) to activate.
  - [ ] Extract and record the new upload keystore's **SHA-1** and **SHA-256**:
    ```bash
    keytool -list -v -keystore tutsville-upload-key.jks -alias upload
    ```
  - [ ] Store `tutsville-upload-key.jks` and passwords in the owner's secret vault / password manager.

### 2.4 Update Play Store Listing Metadata (Owner Play Console)
- [ ] Update **Store Settings / Contact Details** (developer support email, phone, website) to the owner's details.
- [ ] Update **App Content → Privacy Policy** URL to the owner's hosted privacy policy.
- [ ] Review **App Content → Data Safety** declarations (Google Sign-In email/name, user-entered resident/case/contract data stored in Firestore, no ad tracking).

---

## Gate 3 — Owner Firebase Project, Google Sign-In & OAuth Setup

> [!CAUTION]
> **Prevent Play Store Sign-In Failures**: Android Jetpack `CredentialManager` (`AuthScreen.kt`) verifies the app's signing certificate against Firebase/GCP OAuth clients. If the **Play App Signing SHA-1 / SHA-256** is missing from the owner's Firebase project, Google Sign-In will work locally in debug builds but **fail on every Play Store install**.

- [ ] **Create Owner Firebase Project**:
  - Go to [Firebase Console](https://console.firebase.google.com) under the owner's Google account → **Add project** (e.g., `tutsville-estate-prod`).
- [ ] **Enable Google Authentication**:
  - Go to **Build → Authentication → Get started → Sign-in method → Google → Enable**.
  - Set the **Project support email** to the owner's support email and click **Save**.
  - Confirm **Anonymous sign-in remains DISABLED** (prohibited by zero-trust security rules).
- [ ] **Configure Google Cloud OAuth Consent Screen**:
  - Open [Google Cloud Console](https://console.cloud.google.com) for the owner's Firebase project → **APIs & Services → OAuth consent screen** (or **Google Auth Platform → Branding**).
  - Set App Name (`Tutsville Estate`), User Support Email (owner email), App Logo, Privacy Policy link, and Developer Contact Email (owner email).
  - Set Publishing Status to **In Production** (so any resident with a Google account can sign in without a 100-user testing cap).
- [ ] **Register Android App**:
  - In Firebase Console → **Project Settings → General → Your apps → Add app → Android**.
  - **Android package name**: `com.aistudio.tutsville.kxpm` *(must match `applicationId` exactly)*.
  - **App nickname**: `Tutsville Estate`.
- [ ] **Register ALL THREE SHA-1 & SHA-256 Certificate Pairs** under **Project Settings → General → Your apps → SHA certificate fingerprints → Add fingerprint**:
  1. [ ] **Play App Signing SHA-1 & SHA-256** (copied from Gate 2.2 — *required for Play Store builds*)
  2. [ ] **Release Upload Keystore SHA-1 & SHA-256** (copied from Gate 2.3 — *required for local release builds*)
  3. [ ] **Owner Local Debug Keystore SHA-1 & SHA-256** (*required for Android Studio / `gradle assembleDebug`*):
     ```bash
     keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android -keypass android
     ```
- [ ] **Download Fresh `google-services.json`**:
  - Download `google-services.json` from Firebase Console **after** adding all SHA fingerprints and enabling Google Sign-In.
  - Replace `app/google-services.json` in the owner's repository copy.
  - **Verify OAuth Entries Inside New `app/google-services.json`**:
    - [ ] `project_info.project_id` is the **owner's** Firebase project ID (NOT `gen-lang-client-0434716598`).
    - [ ] `client[0].client_info.android_client_info.package_name` is `com.aistudio.tutsville.kxpm`.
    - [ ] `client[0].oauth_client` contains at least one `"client_type": 1` (Android) entry **AND** at least one `"client_type": 3` (Web) entry.
    - *(Why: The Google Services Gradle plugin generates `R.string.default_web_client_id` strictly from the `client_type: 3` entry; if missing, `AuthScreen.kt` throws `"Google Sign-In configuration missing: default_web_client_id not found"`.)*

---

## Gate 4 — Clean Cloud Firestore Creation, Database ID Alignment & Bootstrap Admin Swap

### 4.1 Create Clean Empty Firestore Database
- [ ] In the owner's Firebase Console → **Build → Firestore Database → Create database**.
- [ ] Choose the target **Location / Region** closest to Tutsville Estate residents (cannot be changed later).
- [ ] Select **Start in production mode** (we will deploy the verified zero-trust `firestore.rules` in Step 4.4).
- [ ] **Choose Database ID Strategy**:
  - **Recommended (Works on Free Spark & Paid Blaze Plans)**: Use the default database ID **`(default)`**.
  - **Optional (Requires Paid Blaze Plan)**: Create a named database (e.g., `tutsville-estate-prod`).
  - *(Important: Firebase's free Spark tier only supports `(default)`. Attempting to use the old AI Studio named ID `ai-studio-android-tutsvill-d32054fc-09ff-4509-8bdd-53cb7f4790e9` on a Spark project will fail with `NOT_FOUND`.)*

### 4.2 Update All 4 Database ID Pointers in Sync
Replace `ai-studio-android-tutsvill-d32054fc-09ff-4509-8bdd-53cb7f4790e9` with your chosen owner database ID (e.g., `(default)`) in **all four files**:

1. [ ] `app/src/main/res/values/firebase_applet_config.xml`
   ```xml
   <string name="firestore_database_id" translatable="false">(default)</string>
   ```
2. [ ] `app/src/main/java/com/example/tutsville/data/repository/EstateRepository.kt`
   ```kotlin
   const val DEFAULT_DATABASE_ID = "(default)"
   ```
3. [ ] `firebase.json`
   ```json
   "database": "(default)",
   ```
4. [ ] `app/src/test/java/com/example/base/FirestoreEmulatorTestBase.kt`
   - Update fallback string from `"ai-studio-android-tutsvill-d32054fc-09ff-4509-8bdd-53cb7f4790e9"` to `"(default)"`.

### 4.3 Swap Bootstrap Manager Email (`baobabstack@gmail.com` → Owner Email)
Replace `baobabstack@gmail.com` with the owner's lowercase verified Google email (e.g., `owner@yourdomain.com`) in **all four files**:

1. [ ] `app/src/main/java/com/example/tutsville/data/repository/EstateRepository.kt`
   ```kotlin
   const val BOOTSTRAP_MANAGER_EMAIL = "owner@yourdomain.com"
   ```
2. [ ] `firestore.rules` (**both lines**):
   - Line ~43 inside `isBootstrapAdmin()`:
     ```javascript
     return isVerifiedEmail() && tokenEmail() == 'owner@yourdomain.com';
     ```
   - Line ~326 inside `match /admins/{adminUid}` (`allow delete` protection):
     ```javascript
     allow delete: if isAdmin() && isValidId(adminUid) && existing().email != 'owner@yourdomain.com';
     ```
3. [ ] `firestore.test.js`:
   - Update `const MANAGER_EMAIL = "owner@yourdomain.com";` (line ~12) and test label.
4. [ ] `README.md`:
   - Update the configured coordinates table and setup notes to match the owner's database ID and bootstrap manager email.

### 4.4 Zero-Residual Verification & Security Rules Deployment
- [ ] Run this audit grep from the repository root and confirm **ZERO** matches remain for old developer identifiers:
  ```bash
  grep -rnI --exclude-dir=.gradle --exclude-dir=build --exclude-dir=.git \
    -E 'baobabstack|gen-lang-client-0434716598|60659309135|d32054fc-09ff-4509-8bdd-53cb7f4790e9' .
  ```
- [ ] Run the automated 9-test Firestore security rules suite against local emulators:
  ```bash
  firebase emulators:exec --only firestore "FIRESTORE_EMULATOR_HOST=127.0.0.1:8085 node --test firestore.test.js"
  ```
  - Confirm **9/9 passing, 0 failures**.
- [ ] Run Android JVM & Robolectric unit tests:
  ```bash
  gradle :app:testDebugUnitTest --tests "com.example.ExampleUnitTest" --tests "com.example.ExampleRobolectricTest"
  ```
  - Confirm **14/14 passing, 0 failures**.
- [ ] Authenticate Firebase CLI under the **Owner's Google Account** and deploy rules to the owner's project:
  ```bash
  firebase login
  firebase use <OWNER_FIREBASE_PROJECT_ID>
  firebase deploy --only firestore:rules
  ```
- [ ] Confirm in **Owner's Firebase Console → Firestore Database → Rules** that the newly published rules timestamp matches and `isBootstrapAdmin()` points exclusively to the owner's email.

---

## Gate 5 — Clean ZIP Source Code Handover, Signing Secrets & Optional GitHub

### 5.1 Primary Delivery — Sanitized Clean ZIP Archive
Prepare a clean, self-contained archive (e.g., `TutsvilleEstate-Source-v35.zip`) containing the owner-configured codebase:

- [ ] **Verify Included Files**:
  - `app/src/`, `app/build.gradle.kts`, `app/proguard-rules.pro`, and the owner's **new** `app/google-services.json`
  - `build.gradle.kts`, `settings.gradle.kts`, `gradle.properties`, `gradle/libs.versions.toml`
  - `firestore.rules`, `firebase-blueprint.json`, `firebase.json`, `firestore.test.js`
  - `README.md`, `HANDOVER.md`, `OWNER_HANDOVER_CHECKLIST.md`, `.env.example`, `.gitignore`
- [ ] **Exclude All Developer / Build / Secret Artifacts Before Zipping**:
  - [ ] Exclude `.gradle/`, `app/build/`, `.build-outputs/`, `.aistudio/`, `.git/`
  - [ ] Exclude `public/` (AI Studio chat attachment scratch folder — not referenced by Android builds)
  - [ ] Exclude `debug.keystore`, `debug.keystore.base64`, `.env`, `local.properties`, and `*-debug.log`
  - [ ] **Exclude any `*.jks` / `*.keystore` release upload keystores** — transfer the upload keystore & passwords in a **separate encrypted vault / transfer channel**, never inside the source ZIP.
- [ ] Example packaging command from the sanitized project root:
  ```bash
  zip -r TutsvilleEstate-Source-Handover.zip . \
    -x ".git/*" ".gradle/*" "app/build/*" ".build-outputs/*" ".aistudio/*" \
       "public/*" "*.jks" "*.keystore" "debug.keystore.base64" ".env" \
       "local.properties" "*-debug.log"
  ```
- [ ] Confirm the owner receives and stores two separate encrypted backups:
  1. `TutsvilleEstate-Source-Handover.zip` (clean source code + documentation)
  2. Release upload keystore (`*.jks`) + `STORE_PASSWORD` + `KEY_PASSWORD` (inside owner's password manager / encrypted vault)

### 5.2 Configure Release Signing Environment Variables
On the owner's build workstation (or optional CI/CD), set these environment variables before running `gradle bundleRelease`:
```bash
export KEYSTORE_PATH="/secure/path/to/tutsville-upload-key.jks"
export STORE_PASSWORD="<owner-store-password>"
export KEY_PASSWORD="<owner-key-password>"
```
- *(Note: `app/build.gradle.kts` reads `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD` with `keyAlias = "upload"` automatically during release builds, and `.gitignore` blocks `*.jks`, `*.keystore`, `my-upload-key.jks`, `.env`, and `local.properties`.)*

### 5.3 *(Optional)* Push to Owner's Private GitHub Repository
Only needed if the owner wants cloud version control on GitHub:
- [ ] Owner creates a **Private** repository under their GitHub account/organization (e.g., `tutsville-estate-android`).
- [ ] Push the sanitized source tree (confirming `*.jks`, `.env`, and `local.properties` are ignored):
  ```bash
  git init
  git add .
  git commit -m "Initial owner handover commit — Tutsville Estate"
  git branch -M main
  git remote add origin https://github.com/<OWNER_ORG>/tutsville-estate-android.git
  git push -u origin main
  ```
- [ ] *(Optional)* If using GitHub Actions for builds, store the base64 keystore, `STORE_PASSWORD`, and `KEY_PASSWORD` strictly in **Repository Secrets**.

---

## Gate 6 — Signed Release AAB Build, Play Store Cutover & End-to-End Smoke Tests

### 6.1 Build Signed Release Android App Bundle (`.aab`)
- [ ] Increment `versionCode` and `versionName` in `app/build.gradle.kts` (e.g., `versionCode = 35`, `versionName = "35.0"` — must be strictly greater than `34`).
- [ ] Build the signed, R8-minified release `.aab` with full native debug symbols:
  ```bash
  gradle bundleRelease
  ```
- [ ] Confirm outputs exist:
  - Signed Bundle: `app/build/outputs/bundle/release/app-release.aab`
  - R8 ProGuard Mapping File: `app/build/outputs/mapping/release/mapping.txt`
- [ ] Verify the `.aab` signature matches the owner's upload keystore:
  ```bash
  jarsigner -verify -verbose -certs app/build/outputs/bundle/release/app-release.aab
  ```

### 6.2 Upload & Verify via Owner's Play Console
- [ ] In **Owner's Play Console → Tutsville Estate**, upload `app-release.aab` to **Internal Testing** (first) or **Closed Testing**, and attach `mapping.txt` if not automatically bundled.
- [ ] Install the newly published version directly from the **Google Play Store** on a physical Android device (do not rely solely on sideloaded debug APKs, because Play App Signing re-signs the APK).

### 6.3 Production Smoke Test Checklist (All Must Pass)
- [ ] **Google Sign-In (Play Store Build)**: Tap **Sign in with Google** → completes smoothly with zero `Developer Error` / `10` / `default_web_client_id` errors.
- [ ] **Owner Bootstrap Auto-Elevation**: Sign in with the owner's bootstrap Google email → automatically creates `/admins/{uid}` in the owner's Firestore and opens the **Estate Manager Portal** (4 bottom tabs + 8 drawer items).
- [ ] **Zero-Trust Unregistered Gate**: Sign in on a second device/account with an uninvited Google email → held on `PendingAccessScreen`, zero estate data visible.
- [ ] **Co-Manager Invite Flow**: From Manager Portal → Drawer → **Manage Managers / Landlords** → invite a secondary manager email → confirm invite writes to `/manager_invites` and claims cleanly on sign-in.
- [ ] **Core CRUD & Deep-Link Onboarding**:
  - [ ] Create a Unit (`Units`), add a Tenant (`Tenants`) using the unit dropdown, assign lease, and verify `tutsville://onboard` invite link opens the app with email prefilled.
  - [ ] Report a Case as Manager (optional location defaults to `Estate Wide`) and as Resident (location locked to assigned unit).
  - [ ] Create an Amenity (optional-first, name only + managed time slots), submit a booking as Resident, and approve as Manager (verifying `/slot_locks` creation).
  - [ ] Post an Estate Announcement (`Post Announcement`) and confirm local notification & bell badge update.
- [ ] Once Internal/Closed Testing smoke tests pass, promote the release to **Production** in the owner's Play Console.

---

## Gate 7 — Developer Access Revocation & Decommissioning

Complete only **after** Gate 6 is signed off by the owner:

- [ ] **Owner Firestore Check**: Verify the outgoing developer email (`baobabstack@gmail.com`) does **not** exist in `/admins` or `/manager_invites` in the owner's Firebase project.
- [ ] **Owner Play Console**: Remove outgoing developer from **Users and permissions**.
- [ ] **Owner Firebase / GCP IAM**: Remove outgoing developer from **Project Settings → Users and permissions** and GCP IAM.
- [ ] *(If GitHub was used)* **Owner GitHub Repo**: Remove outgoing developer from repository collaborators (unless retained for ongoing maintenance).
- [ ] **Decommission Old Developer Firebase Project**: Archive or delete `gen-lang-client-0434716598` once the owner confirms production stability so zero residual test infrastructure remains active.

---

## Handover Sign-Off Summary

| Deliverable | Owner Verified | Notes |
| :--- | :---: | :--- |
| Owner Google Play Organization Account Created & Verified | [ ] | D-U-N-S + $25 fee + Transaction ID saved |
| Google Play Listing (`com.aistudio.tutsville.kxpm`) Transferred | [ ] | Play App Signing active |
| Release Upload Keystore & Passwords Secured by Owner | [ ] | Stored separately in owner vault |
| Owner Firebase Project + Google Auth + All 3 SHA Pairs Configured | [ ] | Play Signing + Upload + Debug |
| Clean Firestore Database + Deployed Zero-Trust `firestore.rules` | [ ] | 9/9 rules tests passing |
| Bootstrap Admin Swapped to Owner Email (`baobabstack@gmail.com` removed) | [ ] | Verified via audit grep |
| Clean Source Code Delivered via ZIP Archive *(+ Optional Private GitHub)* | [ ] | Sanitized; zero dev secrets |
| First Owner-Signed Release `.aab` Live & Smoke-Tested from Play Store | [ ] | Sign-In + CRUD verified |
| Outgoing Developer Access Revoked Across All Services | [ ] | Full ownership transfer complete |
