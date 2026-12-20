# Panduan Build APK & AAB di GitHub Actions (Taktik FC)

Workflow otomatis sudah tersedia di `.github/workflows/build-android.yml`.

## 1. Build Debug APK (Otomatis)
- Setiap kali kamu push/commit ke branch `main` atau `master`, GitHub Actions akan langsung membuat **Debug APK**.
- Hasil file APK bisa diunduh di tab **Actions** → pilih run terbaru → bagian **Artifacts** → **TaktikFC-debug-apk**.
- Jika kamu ingin Google Sign-In langsung berjalan pada APK debug, daftarkan **SHA-1** & **SHA-256** (yang tercetak di ringkasan run GitHub Actions) ke **Firebase Console → Project Settings → Your Apps → Add fingerprint**.
- *(Opsional)* Agar SHA-1 debug selalu sama di setiap build, tambahkan Secret `DEBUG_KEYSTORE_BASE64` berisi isi `debug.keystore` dalam format Base64.

## 2. Build Release APK / AAB (Untuk Distribusi & Google Play)
1. Buat upload keystore baru di komputer (alias harus **`upload`** sesuai konfigurasi proyek):
   ```bash
   keytool -genkeypair -v -keystore my-upload-key.jks \
     -alias upload -keyalg RSA -keysize 2048 -validity 10000
   ```
2. Ubah file `my-upload-key.jks` menjadi Base64 (satu baris):
   - Linux/macOS: `base64 -w 0 my-upload-key.jks` (macOS: `base64 -i my-upload-key.jks | tr -d '\n'`)
   - Windows PowerShell: `[Convert]::ToBase64String([IO.File]::ReadAllBytes("my-upload-key.jks"))`
3. Di repo GitHub, buka **Settings → Secrets and variables → Actions → New repository secret**, lalu tambahkan:
   - `RELEASE_KEYSTORE_BASE64` — hasil Base64 dari `my-upload-key.jks`
   - `STORE_PASSWORD` — password keystore
   - `KEY_PASSWORD` — password key alias `upload`
4. Daftarkan juga SHA-1 & SHA-256 dari `my-upload-key.jks` ke **Firebase Console** (untuk Google Sign-In).
5. Buka tab **Actions → Build Android APK & AAB → Run workflow**, lalu pilih:
   - `debug` — Debug APK
   - `release-apk` — Release APK
   - `release-aab` — Release AAB (Google Play)
   - `release-both` — Release APK sekaligus AAB

> **Keamanan:** Jangan pernah meng-commit file `.jks` / `.keystore` atau password ke dalam repositori GitHub. Simpan selalu di **GitHub Secrets**.
