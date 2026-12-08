# Tutsville Estate — Owner Handover & Sign-Off Checklist

Use this checklist during the final handover meeting to confirm that all accounts, digital assets, security controls, and application features for **Tutsville Estate** have been transferred to the owner and verified live.

> **Looking for engineer-level migration commands?** See **[HANDOVER.md](./HANDOVER.md)** for exact CLI commands, SHA-1/SHA-256 certificate steps, Firestore rules deployment, and signed release `.aab` build instructions.

---

## App & Release Snapshot

| Item | Value |
| :--- | :--- |
| **Application Name** | Tutsville Estate |
| **Platform & OS Support** | Android (Android 7.0+ / API 24 to API 36) |
| **Android Package ID** | `com.aistudio.tutsville.kxpm` |
| **Handover Version** | `34.0` (`versionCode = 34`) |
| **Authentication** | Verified Google Sign-In (Android Credential Manager + Firebase Auth) |
| **Cloud Backend** | Cloud Firestore (14 collections, zero-trust security rules) |

---

## 1. Owner Pre-Transfer Setup — Create Google Play Organization Account

> **Important Timeline Note**: Because you are registering a **Google Play Organization** account for your business/estate entity, start this section **1–4 weeks ahead of handover** so D-U-N-S and business verification are complete before the app transfer begins.

- [ ] **Dedicated Estate / Company Google Account**: Set up an organization-owned Google account (with 2-Step Verification enabled) to own Play Console and Firebase.
- [ ] **D-U-N-S Number**: Obtain or confirm your business/estate entity's free 9-digit Dun & Bradstreet **D-U-N-S Number** (can take 5–30 business days if newly requested).
- [ ] **Google Play Organization Registration**:
  - [ ] Sign up at `play.google.com/console/signup` and select **An organization**.
  - [ ] Ensure your Google Payments Profile legal business name and address match your D-U-N-S record **exact character-for-character**.
  - [ ] Pay the **$25 USD one-time registration fee** and save the **Registration Transaction ID** from `pay.google.com` (required to transfer the app).
  - [ ] Complete **Organization Identity Verification** (official business registration document, authorized representative government ID, business phone/email, and website domain).
  - [ ] Confirm Play Console shows **Account Verified** and share your **Target Developer Account ID** and **Registration Transaction ID** with the developer to trigger the app transfer.
  - *(Advantage: Verified Organization accounts skip the personal-account 12-tester / 14-day closed testing requirement.)*

---

## 2. Accounts, Ownership & Security Transfer

Confirm every external account, source package, and secret is fully under the owner's control:

- [ ] **Google Play Console Listing**: `com.aistudio.tutsville.kxpm` transferred into the owner's verified Google Play Organization account with Google Play App Signing active.
- [ ] **Release Upload Keystore**: Owner has secured custody of the release upload keystore (`*.jks`) and passwords (or completed a Play Console Upload Key Reset) stored in an owner password vault—separate from the source code ZIP.
- [ ] **Owner Firebase & Google Cloud Project**: Live app connected to the owner's Firebase project with Google Sign-In enabled, OAuth Consent Screen published with owner branding/support email, and all required SHA-1/SHA-256 certificates registered.
- [ ] **Clean Cloud Firestore Database**: Fresh empty production Firestore database live on the owner's Firebase project with zero-trust `firestore.rules` deployed and verified.
- [ ] **Root Estate Manager Email Swapped**: Owner's verified Google email configured as the protected root manager; outgoing developer email completely removed from code and rules.
- [ ] **Clean Source Code ZIP Archive Delivered**: Owner has received the sanitized source code ZIP archive (`TutsvilleEstate-Source-Handover.zip`) containing the full Android project, Firestore rules/tests, `README.md`, `HANDOVER.md`, and `OWNER_HANDOVER_CHECKLIST.md` (with zero local caches or developer secrets).
- [ ] *(Optional)* **Private GitHub Repository**: If the owner chooses to use GitHub, the sanitized source code has been pushed to a private repository owned by the estate/company.
- [ ] **Store Compliance Metadata**: Owner's Privacy Policy URL, support email, website, and Data Safety disclosures updated in Google Play Console.
- [ ] **Outgoing Developer Access Revoked**: Developer removed from Play Console, Firebase/GCP IAM, Firestore `/admins`, and optional GitHub repo (unless retained under a separate maintenance agreement).

---

## 3. Live Walkthrough — Estate Manager Portal Acceptance

Sign in with the owner's root Manager Google account on an Android device installed from the owner's Play Store track and verify each module:

### Access & Governance
- [ ] **Landing Page & Google Sign-In**: Branded Tutsville Estate landing screen (logo + estate clubhouse/pool photo) signs in cleanly via Google Sign-In with no certificate or configuration errors.
- [ ] **Manager Portal Access**: Owner account opens directly into the **Estate Manager Portal** (4 bottom tabs: `Dashboard`, `Cases`, `Units`, `Calendar` + 8 navigation drawer items).
- [ ] **Manage Managers / Landlords**: Can invite a co-manager or landlord by email, see `PENDING` / `CLAIMED` status, and revoke access while the root owner account remains protected.

### Core Estate Operations
- [ ] **Dashboard & Estate Announcements**: Live KPI cards load cleanly; **Post Announcement** publishes a broadcast announcement visible to residents and managers, and announcements can be deleted.
- [ ] **Units Management**:
  - [ ] Can create/edit units with square meters (`sqMeters`), bedrooms/bathrooms, amenities, rent, and status.
  - [ ] Existing registered tenants can be picked during unit creation to autofill resident details.
  - [ ] **Manage Options** on Floor Elevations supports Create, inline Edit/Rename, and Delete.
  - [ ] Assigning a tenant marks the unit `Occupied` and auto-creates an active lease; vacating terminates the active lease and returns the unit to `Available`.
- [ ] **Tenants Directory**:
  - [ ] Can add/edit tenants with emergency contacts and select an existing unit from the dropdown—or create a unit immediately via **+ Create New Unit** (saving the unit on the profile while keeping lease assignment separate).
  - [ ] Can share `tutsville://onboard` invite links and personal invite codes.
- [ ] **Cases & Work Orders**:
  - [ ] **Report Case** and **Edit Case** provide an optional unit dropdown defaulting to **Estate Wide**.
  - [ ] **Manage Discipline** supports Create, Edit/Rename, and Delete for Case Category Disciplines.
  - [ ] Can dispatch an approved contractor, append chronological Manager Notes without altering the resident's original complaint description, and progress status (`Open → Assigned → In Progress → Resolved`).
- [ ] **Contracts & Document Archive**:
  - [ ] **Register Contract** supports `Tenant Lease`, `Vendor SLA`, and `Equipment Warranty`.
  - [ ] **Tenant Name** dropdown lists registered tenants with autofill plus an **Enter Unlisted Tenant...** manual option.
  - [ ] **Unit / Scope** dropdown offers **Estate Wide**, existing units, and **Custom Scope...** manual entry alongside quick-pick chips.
  - [ ] Can attach & open local PDF/image files (`Signed Contract` and `Code of Conduct`), use one-tap renewal, and Archive/Unarchive agreements.
- [ ] **Amenities & Booking Approvals**:
  - [ ] Creating/editing an amenity requires **only Amenity Name** (all other fields optional).
  - [ ] **Category Tag** (**Manage Options**) and **Time Slots** (**Manage Times**) support Create, Edit/Rename, and Delete.
  - [ ] Can approve or decline resident booking requests; approved slots automatically lock hourly windows to prevent double-booking.
- [ ] **Unified Estate Calendar**:
  - [ ] Can schedule events (`Maintenance`, `General`, `Inspection`, `Community`) targeting **All Residents** or **Specific Units**.
  - [ ] Separate **Engineering Disciplines** list (**Manage Discipline**) supports Create, Edit/Rename, and Delete independently of Case disciplines.
- [ ] **Approved Contractors**: Can add/edit/delete contractors, customize Contractor Disciplines via **Manage Options**, and view live active job counts.
- [ ] **Reports & Audits**: Monthly and **Rolling 30 Days** filters display KPI breakdowns and a chronological audit log of case movements and notes.

---

## 4. Live Walkthrough — Resident Concierge Portal Acceptance

Verify on a second Google account:

- [ ] **Unregistered Security Gate**: An uninvited Google account lands on the locked **Pending Access** screen and cannot view any estate units, residents, cases, contracts, or announcements.
- [ ] **Resident Onboarding**: After being added as a tenant by the Manager, signing in (or opening the `tutsville://onboard` invite link) opens the **Resident Concierge Portal** (`Dashboard`, `Cases`, `Amenities`, `Calendar` + 5 drawer items).
- [ ] **Assigned-Unit Case Lock**: When reporting or editing an `Open` case, the location is automatically locked to the resident's assigned unit (residents cannot choose or target another unit).
- [ ] **Amenities Booking**: Residents can request available time slots on configured amenities, cannot book amenities without configured slots, and cannot overlap already-approved reservations.
- [ ] **Scoped Privacy**: Residents see only their own cases, own amenity bookings, own lease contract (read-only), estate-wide or unit-targeted calendar events, and official estate announcements/notifications.

---

## 5. Day-1 Owner Launch Checklist (Initial Setup)

Recommended sequence for setting up the live estate on Day 1:

1. [ ] Sign in with the Owner's root Manager Google account to activate the Manager Portal.
2. [ ] Open Drawer → **Manage Managers / Landlords** and invite any property managers or co-landlords.
3. [ ] Customize estate dropdown lists using **Manage Options / Manage Times / Manage Discipline** (Floor Elevations, Amenity Tags & Time Slots, Case Disciplines, Engineering Disciplines, Contractor Disciplines).
4. [ ] Add all estate **Units**, **Approved Contractors**, and **Amenities** (with bookable time slots).
5. [ ] Add **Tenants**, assign leases (or register contracts with signed PDFs), and share `tutsville://onboard` invite links.
6. [ ] Publish a welcome message using **Post Announcement** on the Dashboard.

---

## 6. Formal Handover & Acceptance Sign-Off

By signing below, both parties confirm that ownership of the Tutsville Estate Android application, associated accounts, source code, and documentation has been transferred and verified according to the checklist above.

| Role | Full Name | Email | Signature | Date |
| :--- | :--- | :--- | :--- | :--- |
| **Outgoing Developer** | | | | |
| **Receiving Owner** | | | | |
