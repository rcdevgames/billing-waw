# Integrated API — Backend Integration Development Plan

## Current State

- App uses **local-only** storage (Room DB) for: allowed apps, PIN (bcrypt hashed), packages, session end time
- Billing countdown runs locally in `BillingService` via `active_session_end` timestamp
- Onboarding: 5 slides → set PIN → manage apps → done
- No network layer exists (no HTTP client, no API calls)

---

## Goal

Move all business logic to a backend server:
- **Allowed apps list** → fetched from backend
- **Admin PIN** → validated against backend (online auth)
- **Package pricing** → fetched from backend
- **QRIS payment** → processed via backend + payment gateway
- **Device registration** → only registered devices can sync
- **Heartbeat ping** → mobile pings backend every 10–15 min
- **Transaction & session logging** → all tracked on backend

---

## Architecture Overview

```
┌──────────────┐         HTTPS          ┌──────────────┐
│  BillingWaw  │ ◄────────────────────► │   Backend    │
│  (Android)   │   REST API (Retrofit)  │  (Server)    │
└──────────────┘                        └──────┬───────┘
                                               │
                                        ┌──────▼───────┐
                                        │ QRIS Payment │
                                        │   Gateway    │
                                        └──────────────┘
```

**Communication: Mobile → Backend (pull-based)**
- Mobile initiates all requests (ping, session check, payment)
- Backend responds with authoritative data
- No WebSocket/push needed for 10–15 min frequency

---

## API Endpoints Specification

### Device Management

| Method | Endpoint | Description |
|--------|----------|-------------|
| `POST` | `/api/device/register` | Register new device (device_id, model, name) |
| `POST` | `/api/device/sync` | Full sync: get allowed apps, packages, pricing. Validates device_id is registered |
| `POST` | `/api/device/ping` | Heartbeat. Sends device_id, active_session_id, timestamp. Returns session status |

### Session & Billing

| Method | Endpoint | Description |
|--------|----------|-------------|
| `POST` | `/api/session/start` | Request new billing session (after payment confirmed) |
| `POST` | `/api/session/check` | Validate session still active, get remaining time |
| `POST` | `/api/session/end` | End session (manual stop or time expired) |

### Payment (QRIS)

| Method | Endpoint | Description |
|--------|----------|-------------|
| `POST` | `/api/payment/create` | Create QRIS payment order (amount, device_id). Returns QR code URL |
| `POST` | `/api/payment/status` | Poll payment status (pending → paid → failed) |
| `POST` | `/api/payment/callback` | Webhook endpoint for payment gateway notifications |

### Admin

| Method | Endpoint | Description |
|--------|----------|-------------|
| `POST` | `/api/admin/auth` | Admin login (PIN validation, online) |
| `GET`  | `/api/admin/devices` | List all registered/active devices |
| `GET`  | `/api/admin/transactions` | Transaction log with filters |
| `POST` | `/api/admin/config` | Update allowed apps, pricing, device status |

---

## Request/Response Examples

### `POST /api/device/sync`

```json
// Request
{
  "device_id": "abc123-unique-device-id",
  "app_version": "1.2.0",
  "timestamp": 1718400000000
}

// Response (200 OK)
{
  "success": true,
  "data": {
    "allowed_apps": ["com.example.game1", "com.example.game2"],
    "packages": [
      { "id": "pkg_1h", "name": "1 Jam", "price": 3000, "duration_minutes": 60 },
      { "id": "pkg_30m", "name": "30 Menit", "price": 2000, "duration_minutes": 30 }
    ],
    "server_time": 1718400001000
  }
}

// Response (403 — device not registered)
{
  "success": false,
  "error": "DEVICE_NOT_REGISTERED",
  "message": "This device is not registered. Contact admin."
}
```

### `POST /api/payment/create`

```json
// Request
{
  "device_id": "abc123-unique-device-id",
  "package_id": "pkg_1h",
  "amount": 3000
}

// Response
{
  "success": true,
  "data": {
    "order_id": "ORD-20260615-001",
    "qr_url": "https://payment-gateway.example.com/qr/xxx.png",
    "amount": 3000,
    "expires_at": 1718400600000
  }
}
```

### `POST /api/device/ping`

```json
// Request
{
  "device_id": "abc123-unique-device-id",
  "session_id": "SES-001",
  "timestamp": 1718400900000
}

// Response
{
  "success": true,
  "data": {
    "session_valid": true,
    "remaining_seconds": 1800,
    "server_time": 1718400901000,
    "force_lock": false
  }
}

// If admin force-locked or session expired:
{
  "success": true,
  "data": {
    "session_valid": false,
    "remaining_seconds": 0,
    "force_lock": true,
    "reason": "ADMIN_OVERRIDE"
  }
}
```

---

## Development Tasks

### Task 1: Add Network Dependencies
- Add **Retrofit2** + **OkHttp3** + **Moshi/Gson converter** to `build.gradle.kts`
- Add **WorkManager** dependency for periodic ping
- Add `INTERNET` and `ACCESS_NETWORK_STATE` permissions to `AndroidManifest.xml`

### Task 2: Create API Client Layer
- New package: `net.rcdevgames.billingwaw.network`
- `ApiService.kt` — Retrofit interface with all endpoint definitions
- `ApiClient.kt` — Retrofit builder with base URL from settings, interceptors (device_id header, auth token)
- `ApiModels.kt` — Request/Response data classes for all endpoints
- `NetworkMonitor.kt` — Connectivity check utility (is device online?)

### Task 3: Update Onboarding Flow
- **OnboardingSlide4** (or new slide): Replace local app management with **Base URL input** screen
  - User enters backend URL (e.g., `https://billing.myserver.com`)
  - Validate URL format
- **OnboardingSlide5**: Replace/supplement with **Sync & Device Validation** step
  - On "Finish": call `POST /api/device/sync` with device_id
  - If backend unreachable → show error, retry
  - If device not registered → show "Contact admin to register this device"
  - If success → save allowed_apps + packages to local DB (cache), proceed to `PackageSelectionScreen`
- PIN setup may become optional locally (primary auth is backend)

### Task 4: Package Selection with Backend Pricing
- Refactor `PackageSelectionScreen.kt`:
  - Fetch package list from backend sync data (cached locally)
  - Display dynamic pricing from backend
  - On package selected → create QRIS payment via `POST /api/payment/create`
  - Show QR code on screen for user to scan
  - Poll `POST /api/payment/status` until paid or timeout
  - On payment confirmed → `POST /api/session/start` → receive session end time
  - Save `active_session_end` locally → navigate to Home

### Task 5: QRIS Payment Screen
- New screen: `PaymentScreen.kt`
  - Display QR code image (from `qr_url`)
  - Show amount, package name, expiry countdown
  - Auto-poll payment status every 3–5 seconds
  - On success → auto-start session
  - On timeout/failure → show retry/cancel options

### Task 6: Heartbeat Ping (WorkManager)
- New class: `PingWorker.kt` (extends `CoroutineWorker`)
  - Runs every 15 minutes via `PeriodicWorkRequest`
  - Calls `POST /api/device/ping`
  - If `session_valid = false` or `force_lock = true`:
    - Update local session end → stop BillingService
    - Navigate back to package selection (or lock screen)
  - If ping fails (network error):
    - Grace period: allow 2–3 missed pings (~30–45 min)
    - After grace period → invalidate session, lock device
  - Schedule on app start, cancel on session end

### Task 7: Online-Only Session Validation
- Refactor `BillingService.kt`:
  - In `startTimer()`: periodically check `session_valid` from ping response
  - Server time is authoritative (not local clock)
  - Use `remaining_seconds` from server to calculate local countdown offset
- Refactor `MainActivity.kt`:
  - On app resume: check connectivity, if offline + session active → warn user
  - Session resume logic must validate with backend before resuming

### Task 8: Admin PIN — Online Validation
- Refactor `PinAuthScreen.kt`:
  - Instead of local bcrypt check → call `POST /api/admin/auth`
  - Fallback: if offline, use cached PIN hash (last synced) as emergency access
  - Add visual indicator: "Online" / "Offline (cached PIN)"

### Task 9: Settings & Admin Sync
- Refactor `SettingsScreen.kt`:
  - Allowed apps list → read-only (managed from backend)
  - Remove local "Manage Apps" (or keep as view-only)
  - Add "Server Status" indicator (last sync time, connectivity)
  - Add "Base URL" display/edit option
- Refactor `ManagePackagesScreen.kt`:
  - Display backend packages (read-only)
  - Add/remove managed from backend admin panel

### Task 10: Data Layer Updates
- Update `SettingsEntity` keys:
  - `base_url` — backend URL
  - `device_id` — unique device identifier
  - `last_sync_time` — timestamp of last successful sync
  - `session_id` — current active session ID from backend
  - `device_registered` — boolean flag
- New data class: `CachedPackage.kt` — local cache of backend packages
- Update `AppDatabase.kt` — add new entity/DAO if needed

### Task 11: Offline Behavior & Grace Period
- Define offline policy:
  - **During active session**: Allow 2–3 missed pings (30–45 min grace)
  - **After grace period**: Auto-lock, stop BillingService, show "Offline — reconnect to continue"
  - **On reconnect**: Re-sync with backend, validate session, resume if still valid
  - **No active session**: Cannot start new session while offline
- Implement `NetworkMonitor` callbacks in relevant screens

---

## Implementation Priority

| Priority | Task | Reason |
|----------|------|--------|
| P0 | Task 1 — Dependencies | Prerequisite for everything |
| P0 | Task 2 — API Client | Core network layer |
| P0 | Task 10 — Data Layer | Needed for sync/storage |
| P1 | Task 3 — Onboarding Sync | First user-facing flow |
| P1 | Task 4 — Package Selection | Core billing flow |
| P1 | Task 5 — QRIS Payment | Payment integration |
| P1 | Task 6 — Heartbeat Ping | Session keep-alive |
| P2 | Task 7 — Session Validation | Online enforcement |
| P2 | Task 8 — Admin PIN Online | Auth refactor |
| P3 | Task 9 — Settings Refactor | UI cleanup |
| P3 | Task 11 — Offline Behavior | Edge case handling |

---

## Key Technical Decisions

1. **HTTP Client**: Retrofit2 + OkHttp3 (industry standard, well-tested)
2. **Serialization**: Gson (already in project) or Moshi
3. **Periodic Work**: WorkManager `PeriodicWorkRequest` (15 min minimum interval, battery-safe)
4. **Server time authority**: All countdown calculations use server timestamp offset, not local clock
5. **Device ID**: Use existing `DeviceIdentifier.kt` utility for unique device fingerprint
6. **QRIS QR display**: Coil/Glide for loading QR image from URL
7. **Base URL storage**: Stored in Room settings, configurable during onboarding
8. **Auth token**: Backend issues JWT/token on device sync, sent as header on all requests

---

## Dependencies to Add

```kotlin
// Retrofit + OkHttp
implementation("com.squareup.retrofit2:retrofit:2.11.0")
implementation("com.squareup.retrofit2:converter-gson:2.11.0")
implementation("com.squareup.okhttp3:okhttp:4.12.0")
implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")

// WorkManager
implementation("androidx.work:work-runtime-ktx:2.10.0")

// Coil (for QR image loading in Compose)
implementation("io.coil-kt:coil-compose:2.6.0")
```

---

## Open Questions

- [ ] Which QRIS payment gateway provider? (Midtrans, Xendit, Tripay, etc.)
- [ ] Backend tech stack? (Node.js, Go, Laravel, etc.)
- [ ] Should admin panel be web-based or in-app?
- [ ] Token refresh strategy (JWT expiry handling)?
- [ ] Should device registration be done via admin panel or auto-approve on first sync?
- [ ] Maximum offline grace period before force-lock?
