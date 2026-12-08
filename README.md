# Haven

Roommates sharing a home often struggle to manage shared expenses and household chores fairly. Bills get split inconsistently, payments are forgotten, and chores fall unevenly on one or two people. Because these issues are usually tracked informally, through group chats or scattered payment apps, there’s no single, transparent record of who owes what or who's done what. This lack of visibility leads to resentment, awkward confrontations, and strained relationships between roommates.

‘Haven’ is a shared household management app that brings shared expenses, household chores and groceries into one place, along with a personalized dashboard for each roommate.

**Stack:** Kotlin · Jetpack Compose (Material 3) · MVVM (ViewModel + StateFlow) · Navigation Compose · Room · Firebase Authentication, Cloud Firestore, Cloud Storage, Cloud Messaging and Cloud Functions (Node.js) · CameraX + ML Kit · OkHttp · Coil

**Status:** Complete

---

## Table of Contents

1. [Features](#features)
   - [Account & Household](#account--household)
   - [Dashboard](#dashboard)
   - [Expenses](#expenses)
   - [Chores](#chores)
   - [Vacation Mode](#vacation-mode)
   - [Groceries](#groceries)
   - [Notifications](#notifications)
   - [Data & Offline Support](#data--offline-support)
   - [Privacy & Permissions](#privacy--permissions)
2. [Setup Instructions](#setup-instructions)
   - [Firebase Configuration](#firebase-configuration)
   - [USDA API Key](#usda-api-key)
   - [Cloud Functions](#cloud-functions)
   - [Required Firebase Services](#required-firebase-services)
3. [Build and Run](#build-and-run)
   - [Tests](#tests)
4. [App Flow](#app-flow)
5. [Architecture](#architecture)
6. [Known Limitations](#known-limitations)
7. [Credits & Licenses](#credits--licenses)
8. [Team & Work Split](#team--work-split)
   - [Branches](#branches)
9. [Use of Generative AI](#use-of-generative-ai)
10. [Deliverables](#deliverables)

---

## Features

### Account & household
- Sign up/log in with email and password (Firebase Auth); returning users go straight to their household
- Create a household, or join one with a 6-character invite code or by scanning the household's QR code
- After joining: a welcome screen with the household's name, then a step to choose which of this month's shared expenses and upcoming recurring expenses to join (or skip)
- Household details: name, invite code and QR code (with regenerate), members
- Members popup: current members and collapsible past members; remove a member (once their balances are settled)
- Leave household: only allowed once all balances are settled
- Delete account: available from the setup screen, once the user isn't in a household
- Profile screen: username, email, household and membership details; edit username and profile picture
- Settings: app theme (System, Light, Dark), camera access, push notifications and preferences for each type of alert

### Dashboard
- Household nameplate at the top; tapping it opens Household details
- Greeting with the user's name
- Summary card that switches between an expense summary (totals and spending by category) and household chore contributions every 7 seconds, with manual switching available (stops auto-switching when TalkBack is on)
- Pending chore handover requests with accept and decline options
- Balance card ("You owe/You're owed") that opens the Ledger
- Chores card (what's due, or an "all caught up" message) and grocery card (items to buy, "+N more")
- Navigation drawer: Profile, Household, Vacation mode, Settings, Log out

### Expenses
- Ledger: balance card, category filter, "My expenses" filter, expenses grouped by month
- Add expense: description, amount, category, who paid, date (today, yesterday or a chosen date), even split or custom split
- Recurring expenses: weekly, every 2 weeks or monthly, with an optional end date; due expenses are created automatically when the app opens (missed ones are caught up, without duplicates)
- Recurring screen: see upcoming recurring expenses, skip the next one or stop it; only shown to the roommates involved
- Edit and delete expenses (with confirmation)
- Expenses involving a member who left the household are locked (can't be edited or deleted)
- Unsaved add expense forms are kept as drafts in Room and restored next time
- Settle up: balance with each roommate, full or partial payments; all balances update live

### Chores
- Add, edit, complete and delete chores, with categories and notes
- One time or repeating (daily, weekly, every 2 weeks), with an optional end date and a schedule preview
- Household or personal chores (personal chores are only visible to their owner)
- Manual assignment, or automatic assignment based on each roommate's contribution compared with their fair share and their current workload (fair share is based on days spent in the household, not counting vacations)
- "Take turns": a repeating chore passes to the next roommate after each completion
- Undo after marking a chore done
- Chore history: finished chores grouped by day, showing who did them and whether they were picked up or handed over
- Add chore forms are kept as drafts in Room
- Filter chores by Mine or Everyone
- Overdue chores remain outstanding until completed
- Repeating chores can stay assigned to the same roommate or rotate between roommates
- Automatic assignment prioritizes the largest fair share shortfall, followed by upcoming workload and random selection

### Vacation mode
- Accessed from the navigation drawer; blocked until the user's unfinished household chores are done or handed over
- Handovers are offers the roommate can accept or decline; declined requests are automatically forwarded to the next eligible roommate
- Handover journey showing pending, accepted and declined requests
- Resend notifications for pending requests after a 5-minute cooldown
- While away, the user is skipped by automatic assignment and chore rotation
- Application dimmed while Vacation Mode is active
- Displays the number of days spent on vacation
- Confirmation before ending Vacation Mode
- Vacation periods lasting at least 24 hours are recorded in Vacation History and taken into account in fair share calculations

### Groceries
- Shared household list with To Buy and Bought sections; add, edit (name and note) and delete items
- Checking an item off records who bought it and when; only the buyer can uncheck it
- Suggestions while typing: the household's past items plus generic food names from the USDA FoodData Central API (debounced, falls back to history only when offline)
- Barcode scanning with CameraX + ML Kit; the product is looked up with the Open Food Facts API (loading, found, not found and error states, with retry)
- "Add to expense": enter a price for each bought item, then the Add Expense form opens prefilled with the total; the items leave the list once the expense is saved
- Bought history grouped by day

### Notifications
- Push notifications through Cloud Functions and FCM when:
  - an expense is added or edited, or a payment is made
  - a shared chore is assigned to you
  - a roommate asks you to take over a chore, or accepts/declines one you handed over
  - a new roommate joins the household
- A daily morning reminder for chores due that day (scheduled Cloud Function)
- Resend notifications for pending chore handover requests
- Tapping a notification opens the matching screen (Ledger, Chores or Household details)
- Master notification switch within Haven, without having to change Android settings each time
- Each type of notification can be turned on or off separately in Settings
- Individual notification preferences are retained when the master switch is turned off

### Data & offline
- Firestore is the shared source of truth between roommates, with live listeners to keep data synchronized across devices
- Expenses and settlements are cached in Room, so the Ledger and balances work offline
- Supported offline writes are queued and synced when the connection is restored; operations requiring Firestore transactions need an internet connection
- Unfinished Add Expense and Add Chore forms are saved locally as drafts
- Local data (Room) is cleared on logout, and the device's push token is removed from the user's account

### Privacy & permissions
- Camera access can be enabled or disabled within Haven's settings
- Camera permission handling is shared between grocery barcode scanning and household QR scanning
- Manual entry is available when camera access is disabled or denied
- Barcode and QR code scanning run on the device; only the barcode number is sent to Open Food Facts, never images
- Notifications can be enabled or disabled within Haven while respecting Android's system permissions
- Individual notification preferences are stored in the user's profile
- Personal chores are only displayed to their owner within the application
- API keys live in git-ignored `local.properties` and reach the app through `BuildConfig`

---

## Setup Instructions

### 1. Firebase configuration

Haven requires a `google-services.json` file to connect to Firebase.

1. Open the [Firebase Console](https://console.firebase.google.com/).
2. Create or select the Firebase project associated with Haven.
3. Navigate to **Project Settings** → **General**.
4. Under **Your apps**, select the Android application.
5. Find the **SDK setup and configuration** section and download `google-services.json`.
6. Place the downloaded file directly inside the project's `app/` directory.

### 2. USDA API key (grocery suggestions)

1. Get a free key from [api.data.gov](https://api.data.gov/signup/).
2. Add it to `local.properties` in the project root (this file is git-ignored):
   
   ```properties
   USDA_API_KEY=your_key_here
   ```
*Without a key, the app still runs; suggestions just come from the household's past items only. Open Food Facts doesn't need a key.

### 3. Cloud Functions (push notifications)

The functions in `functions/` (Node.js 24) send a push notification when an expense or settlement is written to Firestore.

```bash
cd functions
npm install -g firebase-tools
firebase login
firebase projects:list
firebase init functions
firebase deploy --only functions
```

*Cloud Functions deployment requires the Firebase Blaze billing plan.*

### Final layout

```text
Haven/
├── app/
│   ├── google-services.json
│   ├── build.gradle.kts
│   └── src/
├── functions/
│   └── index.js
├── build.gradle.kts
├── local.properties        (USDA_API_KEY, not committed)
└── settings.gradle.kts
```

### Required Firebase services

- Firebase Authentication (Email/Password)
- Cloud Firestore
- Cloud Storage (profile pictures)
- Cloud Messaging (push notifications)
- Cloud Functions

---

## Build and Run

1. Open the project in Android Studio.
2. Complete the setup steps above.
3. Allow Gradle to sync and download the required dependencies.
4. Connect an Android device or start an emulator.
5. Build and run the application.

### Tests

- **Unit tests (158)** (`app/src/test`): expense splitting, balances, settlements, locked expenses, recurring expenses, chore assignment, rotation, completion, contribution calculations, vacation rules, grocery history and API parsing. They run on the computer, no emulator needed:
  
  ```bash
  ./gradlew :app:testDebugUnitTest
  ```
- **Compose UI tests (22)** (`app/src/androidTest`): dashboard widgets, top bar, navigation drawer, grocery list, recurring expenses and joining shared expenses. They need a running emulator or device:
  
  ```bash
  ./gradlew :app:connectedDebugAndroidTest
  ```
---

## App flow

```text
Launch → signed in?
   ├─ no  → Welcome → Log in / Sign up
   └─ yes → in a household?
             ├─ no  → Join (invite code or QR scan) / Create household · Log out · Delete account
             │         └─ after joining → Welcome to <household> → Join shared expenses (pick or skip)
             └─ yes → Home (dashboard)
                       ├─ Household nameplate → Household details
                       ├─ Summary cards (expenses / contribution) · Balance card → Ledger
                       ├─ Chores card → Chores · Grocery card → Grocery
                       └─ Menu → Profile · Household · Vacation mode · Settings · Log out
Bottom tabs: Home · Ledger · Chores · Grocery
Ledger  → + Add expense (one-time or recurring) · tap expense to Edit
          · Balances → Settle up · Recurring → Skip next / Stop
Chores  → + Add chore · tap chore to Edit · Chore history · Hand-over offers
Grocery → Scan barcode · Show bought items · Add to expense → Enter prices → Add expense (prefilled)
Household details → Members · Invite code / QR · Remove member · Leave household
Vacation mode → Outstanding chores → Send handover requests
              · Track requests → Start vacation → End vacation
              · Vacation history
Profile → Edit username · Change profile picture
Settings → Light / Dark / System
         · Push notifications · Individual alert preferences
         · Camera access
Notification tap → expense/settlement: Ledger · chore: Chores · roommate joined: Household details
```

## Architecture

- **UI:** Jetpack Compose screens (`view/`) - only know their ViewModel
- **State:** ViewModels (`viewmodel/`) exposing `StateFlow`, created through factories
- **Data:** repositories (`actions/`) - Firestore with live listeners, Room cache and drafts; API clients for Open Food Facts and USDA (`data/api/`)
- **Domain:** pure Kotlin models and logic (`domain/`) - splits, balances, validation, chore assignment, vacation rules, API parsing (unit tested)
- **Models:** Firestore models (`data/model/`), Room entities/DAOs/database (`data/local/`)
- **Notifications:** Cloud Functions (`functions/`) send pushes through FCM; `HavenMessagingService` handles them on the device (`notifications/`)
- **Wiring:** `HavenApplication` + `AppContainer` (manual dependency injection) build the data layer once
- **Permissions:** shared camera and notification permission handlers, with device-level preferences stored locally
- **Theme:** shared Material 3 typography, colors and reusable components, with Light, Dark and System appearance support

---

## Known limitations

- No password recovery
- Users can't edit recurring expenses once saved
- Recurring expenses are generated when the application opens rather than through a scheduled backend process
- Automatic chore assignment treats all chores as equal units of work, regardless of the effort required
- Automatic forwarding of declined handover requests depends on the requesting user's application observing the updates
- Daily chore reminders follow a fixed Eastern Time schedule
- Some operations, particularly Firestore transactions, require an internet connection
- Firestore household access rules require stricter permissions before production release
  
---

## Credits & licenses

### Data and APIs

- **[Open Food Facts](https://world.openfoodfacts.org/)**: product data for barcode lookups, available under the [Open Database License (ODbL)](https://opendatacommons.org/licenses/odbl/1-0/).
- **[USDA FoodData Central](https://fdc.nal.usda.gov/)**: generic food names for grocery suggestions. The data is in the public domain (CC0).
- **[Firebase](https://firebase.google.com/)**: Authentication, Cloud Firestore, Cloud Storage, Cloud Messaging and Cloud Functions, used under the Firebase Terms of Service.
- **[ML Kit Barcode Scanning](https://developers.google.com/ml-kit/vision/barcode-scanning)**: on-device barcode reading, used under the ML Kit Terms.

### Libraries

Built with [Android Jetpack](https://developer.android.com/jetpack) (Compose, Navigation, Lifecycle, Room, CameraX), Kotlin Coroutines, [OkHttp](https://square.github.io/okhttp/), [Coil](https://coil-kt.github.io/coil/) and [ZXing](https://github.com/zxing/zxing), all under the Apache License 2.0.

---

## Team & work split

| Member | Main contributions |
|---|---|
| **Chris** | Firebase/Firestore and Room data models <br> AppContainer (manual dependency injection) <br> Expenses: splitting logic, ledger, add/edit, settle up, locked expenses, drafts, recurring expenses and joining expenses for new members <br> Expense summary and balance calculations <br> Profile screen and photo upload <br> Member removal and account deletion <br> Grocery list, purchase history and grocery-to-expense integration <br> Push notifications and Cloud Functions setup <br> Notification preferences <br> CameraX and ML Kit setup <br> Barcode scanning (Open Food Facts) and grocery suggestions (USDA) <br> Domain unit tests and Compose UI tests |
| **Nandana** | Login and sign-up logic <br> Welcome screen and household creation/joining <br> Dashboard and its individual cards <br> Chores: add/edit, automatic and manual assignment, fair share calculations, rotation, overdue logic, chore history, personal chores and drafts <br> Chore contribution calculations and dashboard chart <br> Vacation Mode: chore handovers, redistribution of declined requests, notification resend, vacation duration and history <br> Scheduled chore reminders <br> QR code invite scanning <br> Household details screen and invite code management <br> Member leaving logic <br> Profile editing and household membership details <br> Camera and notification permission handling <br> Navigation setup <br> UI design and redesign across all screens <br> Light, Dark and System appearance <br> Project folder structure <br> Domain unit tests and Compose UI tests |

### Branches

| Branch          | What it contains                                                                                                        |
|-----------------|-------------------------------------------------------------------------------------------------------------------------|
| `main`          | Integrated, working app                                                                                                 |
| `chris_work`    | Expense feature: models, logic, tests, repository, Ledger, add/edit expense, settle up; early Ledger UI                 |
| `nanda-branch`  | Login/sign-up fixes and initial screens                                                                                 |
| `room`          | Room persistence (expenses, settlements), app container, expense drafts, offline write fix                              |
| `profile`       | Profile screen + photo upload, Ledger UI refresh, locked expenses                                                       |
| `dashboard`     | Dashboard screen, balance summary, recent activity overview                                                             |
| `chores`        | Chore creation, assignments, recurring schedules, automatic rotation, completion tracking, vacation mode and hand-overs |
| `grocery-list`  | Shared household grocery list, adding items, checking off purchased items, bought history, add to expense               |
| `notifications` | Push notifications: Cloud Functions, FCM tokens, notification channel, Profile settings                                 |
| `open-food-api` | Barcode scanning with Open Food Facts, USDA suggestions                                                                 |
| `qr-code`       | QR invite scanning, navigation bar, profile and household redesign, dashboard cards                                     |
| `testing`       | Compose UI tests for the dashboard                                                                                      |
| `ui`            | UI redesign across the application                                                                                      |

---

## Use of generative AI

Generative AI tools (Claude) were used as assistants during development of this project. All AI-generated output was reviewed, tested, and edited by the team before being included, and we take full responsibility for the final code and documentation.

**Where AI was used**

- Development assistance on new topics (eg., Room, MVVM flow, CameraX, Cloud Functions, etc)
- Brainstorming solutions (eg., introduction of Manual DI) and logic
- Unit test development for testing logic in the domain files
- Removal of any redundant code
- Debugging and explaining errors

**Verification**

- Every AI suggestion was read, understood, and modified before being committed. Code was compiled, run, and tested, and changes went through our team's normal review process. We did not merge code we couldn't explain.

---

## Deliverables

All of our semester deliverables, including the final report, are in the [`Deliverables/`](Deliverables/) folder:

- [Proposal](Deliverables/Proposal_Haven.pdf)
- [Preliminary presentation](Deliverables/Haven_preelim_ppt%20%281%29.pdf)
- [Update 1 presentation](Deliverables/HAVEN_UPDATE1_PPT.pdf)
- [Update 2 presentation](Deliverables/HAVEN_Update2.pdf)
- [Final report](Deliverables/FinalReport_CS501_Haven.pdf)

