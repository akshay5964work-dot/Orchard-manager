# Orchard Manager (Android starter project)

An offline-first Android Studio starter app for managing an established orchard.

## Included in this MVP
- Local Room database (no internet required for data entry)
- Tree register with automatically generated permanent IDs in the format B01-T001 (Block 1, Tree 1), plus species, variety, status, planting year, GPS coordinates and notes
- Harvest records by tree, quantity, grade and price
- Loss records by tree, quantity and reason
- Dashboard totals for tree status, harvest and recorded losses

## Open and run
1. Install Android Studio (Koala or newer).
2. Open this folder as a project.
3. Allow Gradle to sync.
4. Connect an Android phone with USB debugging enabled, or use an emulator.
5. Press Run.

## Important current limitations
This is a starter MVP source project, not a signed APK. It has not been compiled or device-tested in this environment. GPS fields can be entered manually; live GPS capture, photo attachments, QR scanning, Excel/PDF export, cloud backup/sync, staff accounts and multi-user access are planned next steps. Back up the app data before uninstalling because records are stored only on the device.

## Suggested tree status values
Healthy, Weak, Diseased, Dead, Missing, Replaced.

## Suggested loss reasons
Fruit drop, Pest damage, Disease, Weather damage, Animal damage, Handling damage, Rejected grade, Other.


## Automatic tree numbering
When adding a tree, enter its block number (for example `1`). The app assigns IDs sequentially within that block: `B01-T001`, `B01-T002`, etc. For named blocks, enter a short block name; the app creates a compact prefix from that name. Avoid renaming blocks after registering trees so IDs remain consistent.


## Build an APK using only an Android phone (GitHub Actions)
This project includes `.github/workflows/android-apk.yml` for a cloud build.

1. In your phone browser, sign in to GitHub and create a **new repository**.
2. Upload the contents of this project ZIP to the repository (extract the ZIP first; include the `.github` folder).
3. Open the repository's **Actions** tab and select **Build Orchard Manager APK**.
4. Tap **Run workflow** and wait for the run to finish.
5. Open the completed workflow run, scroll to **Artifacts**, and download `OrchardManager-debug-apk`.
6. Extract that downloaded artifact; it contains `app-debug.apk`. Tap it to install. Android may ask you to allow installs from your browser or file manager.

The cloud workflow builds a debug APK for testing and personal installation, not a Play Store release. Records remain on the device; cloud sync is not included.
