# PharmaDCR Android Application

PharmaDCR is an Android field-force management and Daily Call Reporting (DCR) application built for pharmaceutical Medical Promotion Officers (MPOs) and Area Managers. It handles doctor chamber visits with GPS verification, prescription image capture and medicine tagging, new doctor onboarding, sample and gift stock tracking, tour plan execution, and offline data synchronization.

---

## User Roles

1. **MPO (Medical Promotion Officer)**
   - Views assigned tour plans, approved doctors, discovery tasks, and available sample/gift stock.
   - Logs GPS-verified doctor calls (`Morning` or `Evening` shift).
   - Captures prescription photos and tags prescribed medicines.
   - Submits new doctor onboarding requests with chamber GPS and nameplate photos.

2. **Manager / Admin**
   - Reviews pending doctor onboarding requests, inspects zoomed nameplate photos, and approves or rejects submissions.
   - Assigns tour plans to MPOs with chamber-level locking so the same chamber is not assigned to multiple MPOs during an active cycle.
   - Monitors each MPO's chamber visit progress (`Visited` vs. `Not Visited`).
   - Reviews combined `APP` and `WEB` activity logs.
   - Can also perform field doctor calls and capture prescriptions.

---

## Core Features

- **Role-Based Access & Data Isolation:** Displays screens based on user role (`MPO`, `MANAGER`, `ADMIN`). Signing out clears all local database tables so data from one account is never visible to another user on the same device.
- **Offline-First Storage & Sync:** Saves doctor calls, prescription drafts, and new doctor submissions locally in SQLite (Room) and syncs them with the backend API when internet access is available.
- **50-Meter Chamber Geofencing:** Checks the user's live GPS distance against the doctor's registered chamber coordinates before allowing a doctor call to be submitted.
- **Batch Prescription Capture:** Allows taking multiple prescription photos in one camera session, saving them as drafts, zooming into the image, searching a 500+ medicine catalog, and submitting tagged prescriptions.
- **Visit-Locked Prescription Submission:** Restricts prescription submission strictly to doctors who have already been visited in the current active tour plan cycle.
- **Doctor Onboarding & Tasks:** Supports manager-assigned doctor discovery tasks and standalone new doctor requests with BMDC registration details, chamber GPS coordinates, and nameplate photography.
- **Sample & Promotional Gift Inventory:** Tracks allocated and remaining sample medicines and promotional gifts, deducting quantities automatically when distributed during a doctor call.

---

## Application Process Flow

### 1. Login and Master Data Sync
- The user logs in with their employee code and password.
- The app stores the authentication token and downloads assigned tour plans, approved doctors, medicine catalog, sample stocks, gift items, and discovery tasks into the local database.

### 2. Tour Plan Assignment and Cycle Rules
- A Manager selects an MPO from a searchable list and assigns one or more approved doctor chambers.
- Once assigned to an MPO, those chambers are locked from being assigned to another MPO until the current cycle completes.
- The assigned tour plan stays active across days until the Manager assigns a new plan list.

### 3. Executing a Doctor Call
- The MPO selects a doctor from the Active Tour Plan or the Doctors list and opens the Doctor Call screen.
- The app fetches the current GPS location and verifies that the device is within 50 meters of the chamber coordinates.
- The user chooses the visit shift (`Morning` or `Evening`), selects detailed products, enters sample and gift quantities given, writes optional remarks, and completes the call.
- Once completed, that doctor is marked as called for the active cycle.

### 4. Capturing and Submitting Prescriptions
- From the Home screen or Doctors screen, the user opens the in-app camera to capture one or more prescription photos.
- Captured images are stored locally as drafts.
- The user opens a draft, pinches to zoom in on the handwriting, selects a doctor who has already been visited in the active cycle, searches and selects the prescribed medicines, and submits the record.

### 5. Adding a New Doctor and Manager Approval
- The MPO opens a pending discovery task or taps Add Doctor, fills in doctor credentials (name, BMDC registration number, degree, specialty, category), captures live chamber GPS coordinates, takes a photo of the chamber nameplate, and submits.
- The Manager opens the Approvals tab, zooms into the nameplate photo to verify details, and either approves (activating the doctor) or rejects (with a reason).

### 6. Progress Tracking and Activity Logs
- Managers open any MPO card on the Home screen to inspect `Visited` and `Not Visited` chambers along with visit dates, shifts, GPS distances, remarks, and prescription counts.
- Managers and Admins open Activity Logs to filter and search actions performed across both the mobile app (`APP`) and web portal (`WEB`).

---

## Required Device Permissions and Access

The application requests the following device permissions and access during use:

| Permission / Access | Purpose | When Requested |
| :--- | :--- | :--- |
| **Precise & Approximate Location (`ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION`)** | Verifies that the user is within 50 meters of a doctor's chamber during a Doctor Call, records chamber coordinates when adding a new doctor, and attaches location metadata to prescription captures. | When starting a Doctor Call, opening the Add Doctor form, or starting a prescription capture session. |
| **Camera (`CAMERA`)** | Captures prescription photos and doctor chamber nameplate photos directly inside the app. | When opening the prescription camera or capturing a doctor nameplate photo. |
| **Internet & Network State (`INTERNET`, `ACCESS_NETWORK_STATE`)** | Connects to the backend server for login, master data sync, offline queue uploads, approval actions, and activity logs. | Granted automatically at install; used during API communication and background sync. |
| **App-Private Local Storage** | Stores captured photos temporarily in the app's private cache/files directory before uploading and maintains the local offline database. | Used internally by the app; no broad access to personal gallery or external storage is required. |

---

## Tech Stack

- **Language:** Kotlin
- **UI Framework:** Jetpack Compose (Material 3)
- **Architecture:** MVVM with ViewModel, Repository pattern, and Kotlin Coroutines / StateFlow
- **Local Database:** Room (SQLite)
- **Networking:** Retrofit, OkHttp, Gson
- **Camera:** AndroidX CameraX
- **Location Services:** Google Play Services Location (`FusedLocationProviderClient`)
- **Backend Integration:** Node.js REST API with Oracle Database

---

## Project Structure

```text
app/src/main/java/com/pharmadcr/app/
├── data/
│   ├── local/          # Session preferences and Room database entities/DAOs
│   ├── remote/         # Retrofit API interfaces, interceptors, and DTOs
│   └── repository/     # Sync, visit, prescription, and doctor repositories
├── ui/
│   ├── auth/           # Login screen and authentication state
│   ├── camera/         # CameraX multi-shot capture screen
│   ├── components/     # Reusable UI components (zoomable image dialog)
│   ├── doctors/        # Doctor directory, details sheet, and Add Doctor form
│   ├── main/           # Main bottom-navigation shell and Home dashboard
│   ├── manager/        # Approvals, tour plan assignment, MPO progress, and logs
│   ├── navigation/     # App-level navigation and role routing
│   ├── prescriptions/  # Draft prescriptions list and medicine tagging screen
│   ├── stock/          # Sample medicine and promotional gift inventory screen
│   ├── tasks/          # Doctor discovery tasks screen
│   └── visits/         # GPS-verified Doctor Call screen and visit history
└── util/               # GPS location helper and image compression utilities
```

## Setup and Build Instructions
1. Clone the repository:
```bash
git clone <repository-url>
cd pharmadcr-app
```
2. Open the project in Android Studio (Ladybug or newer recommended).
3. Verify the backend API base URL in your network configuration (`RetrofitClient`).
4. Let Gradle sync all dependencies (`minSdk 26`, `targetSdk 35`).
5. Connect an Android device (or start an emulator with Location and Camera enabled) and click **Run (Shift + F10)**.
