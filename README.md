# YUVA QR Attendance — Android source

## Included in this starter build
- Admin first-run setup (mobile + password)
- Employee self-registration with `PENDING` status
- Admin approval/rejection of Employee requests
- Admin-created Staff accounts only
- Optional Staff permission to approve Employee requests
- Passwords stored as PBKDF2-HMAC-SHA256 hashes (not plaintext)
- GitHub Actions workflow builds and uploads a debug APK

## Important limitation
This version is a **single-device local prototype**. Its account records are stored in app-private local preferences. Therefore an Employee request is visible only on the same device; it does not sync to another Admin/Staff phone. It is not suitable for real multi-device attendance deployment yet. For the intended shared workflow, connect Firebase Authentication + Firestore (or a secured backend), add server-side role/permission rules, and move approval status to the backend. QR scanner, rotating anti-proxy QR validation, monthly attendance calendar, cloud backup, and production reports are not included in this starter build.

## Build on GitHub from your phone
1. Create a new GitHub repository named `YUVA-QR-Attendance`.
2. Upload all files/folders from this ZIP to the repository root.
3. Open **Actions** and enable workflows if GitHub asks.
4. Push to `main`/`master`, or choose **YUVA Android APK Build → Run workflow**.
5. Open the successful workflow run, scroll to **Artifacts**, and download `YUVA-debug-apk`.
6. Extract the artifact ZIP and install `app-debug.apk` on Android.

## First launch
The Admin setup screen has the supplied mobile number prefilled: 9981919371. On first launch, enter the Admin name and choose a password (minimum 6 characters). The password is not embedded in the APK. Admin can then create Staff accounts and grant approval permission. Employees can self-register; approval activates their account.
