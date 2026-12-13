# GymNexus — Gym management for multi-location owners

Native Android app (Kotlin · Jetpack Compose · Material 3 · Room). Works fully offline, with no server and no API key.

## Features
- **Business profile**: gym name, owner, phone, email and logo, saved once and shown on the dashboard and receipts.
- **Multiple locations**: each location has its own members, plans, subscriptions, payments and due list. A location switcher sits in the top bar, and the dashboard can also show "All locations".
- **Members**: contact details, alternate phone, address, gender, emergency contact and health notes.
- **Memberships**: plans set up per location (four defaults are created for every new location), renew, freeze/unfreeze, discounts and part payments.
- **Receipts**: numbered PDF receipts you can share from the phone.
- **Due list**: Overdue / Expiring (7/15/30 days) / Partly paid / Expired views, one-tap WhatsApp/SMS/Call, a reminder template you can edit, and CSV export.
- **Daily notification** with the overdue and expiring counts.
- **Backup / Restore** to a JSON file. Choose **Google Drive** in the Android file picker to keep the backup in the cloud.
- Pastel UI, rounded cards, animated stats, a bar chart and dark mode.

## Build
Every push to `main` runs **.github/workflows/build-apk.yml**:
- The unit tests run first, then the debug and release APKs are built.
- The APK is uploaded as the `GymNexus-APK` artifact and also attached to a GitHub Release.

Optional signed release builds need these repository secrets: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.

## Data and storage
- All data lives on the device in a Room/SQLite database (`gymnexus.db`).
- Cloud backup uses the system document picker (Storage Access Framework). When you pick Google Drive there, the backup is saved to Drive with no OAuth setup.
