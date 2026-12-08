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

## 1. Accounts, Ownership & Security Transfer

Confirm every external account and secret is fully under the owner's control:

- [ ] **Google Play Console Listing**: `com.aistudio.tutsville.kxpm` has been transferred to the owner's Google Play Developer account with Google Play App Signing active.
- [ ] **Release Upload Keystore**: Owner has secured custody of the release upload keystore (`*.jks`) and passwords (or completed a Play Console Upload Key Reset) stored safely in an owner password vault—never in Git.
- [ ] **Owner Firebase & Google Cloud Project**: Live app is connected to the owner's Firebase project with Google Sign-In enabled, OAuth Consent Screen published with owner branding/support email, and all required SHA-1/SHA-256 certificates registered.
- [ ] **Clean Cloud Firestore Database**: Fresh empty production Firestore database is live on the owner's Firebase project with zero-trust `firestore.rules` deployed and passing automated rules tests.
- [ ] **Root Estate Manager Email Swapped**: Owner's verified Google email is configured as the protected bootstrap manager; outgoing developer email is completely removed from code and rules.
- [ ] **Source Code Repository**: Complete, clean Android source code (including `README.md`, `HANDOVER.md`, and automated test suites) has been pushed to the owner's private GitHub repository.
- [ ] **Store Compliance Metadata**: Owner's Privacy Policy URL, support email, website, and Data Safety disclosures are updated in Google Play Console.
- [ ] **Outgoing Developer Access Revoked**: Developer has been removed from Play Console, Firebase/GCP IAM, Firestore `/admins`, and GitHub (unless retained under a separate maintenance agreement).

---

## 2. Live Walkthrough — Estate Manager Portal Acceptance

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

## 3. Live Walkthrough — Resident Concierge Portal Acceptance

Verify on a second Google account:

- [ ] **Unregistered Security Gate**: An uninvited Google account lands on the locked **Pending Access** screen and cannot view any estate units, residents, cases, contracts, or announcements.
- [ ] **Resident Onboarding**: After being added as a tenant by the Manager, signing in (or opening the `tutsville://onboard` invite link) opens the **Resident Concierge Portal** (`Dashboard`, `Cases`, `Amenities`, `Calendar` + 5 drawer items).
- [ ] **Assigned-Unit Case Lock**: When reporting or editing an `Open` case, the location is automatically locked to the resident's assigned unit (residents cannot choose or target another unit).
- [ ] **Amenities Booking**: Residents can request available time slots on configured amenities, cannot book amenities without configured slots, and cannot overlap already-approved reservations.
- [ ] **Scoped Privacy**: Residents see only their own cases, own amenity bookings, own lease contract (read-only), estate-wide or unit-targeted calendar events, and official estate announcements/notifications.

---

## 4. Day-1 Owner Launch Checklist (Initial Setup)

Recommended sequence for setting up the live estate on Day 1:

1. [ ] Sign in with the Owner's root Manager Google account to activate the Manager Portal.
2. [ ] Open Drawer → **Manage Managers / Landlords** and invite any property managers or co-landlords.
3. [ ] Customize estate dropdown lists using **Manage Options / Manage Times / Manage Discipline** (Floor Elevations, Amenity Tags & Time Slots, Case Disciplines, Engineering Disciplines, Contractor Disciplines).
4. [ ] Add all estate **Units**, **Approved Contractors**, and **Amenities** (with bookable time slots).
5. [ ] Add **Tenants**, assign leases (or register contracts with signed PDFs), and share `tutsville://onboard` invite links.
6. [ ] Publish a welcome message using **Post Announcement** on the Dashboard.

---

## 5. Formal Handover & Acceptance Sign-Off

By signing below, both parties confirm that ownership of the Tutsville Estate Android application, associated accounts, source code, and documentation has been transferred and verified according to the checklist above.

| Role | Full Name | Email | Signature | Date |
| :--- | :--- | :--- | :--- | :--- |
| **Outgoing Developer** | | | | |
| **Receiving Owner** | | | | |
