# Tech City Internet: Customer App (Android)

Kotlin + Jetpack Compose. Server: `https://isp.techcity.net.bd/api/v1/` (Laravel API, Step 1-2 deploy kora thakte hobe).

## Step 4 e notun (v1.1.0)
- Bottom navigation: Home, Bills, Usage, Support
- Bills: bill list (mash wise), bill detail, payment history, total due
- bKash / Nagad payment: server theke gateway URL -> Chrome Custom Tab -> app e phire server e status check (app nijer-nijer sofol dhore na)
- Usage: ei mash er download/upload, 30 din er bar chart, online status ar session
- Support: ticket list, notun ticket (category soho), chat-style reply, resolution
- Home e due thakle "Pay now" button

## Step 3 e ki ache
- Login (client code + portal password), prothom login e password change bodhyotamulok
- Token Android Keystore (AES-256-GCM) diye encrypt kore rakha, device ID, auto logout (401 e)
- Fingerprint / screen lock (Settings theke on/off), 30 sec background er por lock
- Home dashboard: package, online/offline, due, expiry, last payment (`/me`)
- Maintenance mode ar force-update gate (`/app/config`)
- Bangla + English (phone er language onujayi)
- Security: HTTPS only (release), TLS 1.2+, allowBackup=false, login/lock screen e screenshot bondho (release), R8 obfuscation

Ei step e nai (pore): push notification, package change request, certificate pinning, Play Integrity, Play Store release.

## Chalanor niyom
1. Android Studio (notun version) install koro, JDK 17 (Studio er sathe ashe)
2. **File > Open** > `TechCityISP` folder select koro. Prothom bar Gradle sync e kichukkhon lagbe (internet lagbe, VPN bondho)
3. Phone e **Developer options > USB debugging** chalu, USB diye jorte, upore Run (green triangle)
4. Login: portal e Admin > Client > Edit > **Generate password** diye code + password nao

### Local portal diye test (PC te)
PC te portal chalu thakle, phone USB e jorte:
```
adb reverse tcp:80 tcp:80
```
`gradle.properties` e `API_BASE_URL=http://localhost/api/v1/` koro, Sync Now chapo. (Debug build e http cholbe, release e cholbe na.) Test shesh hole abar `https://isp.techcity.net.bd/api/v1/` e fire jao.

## Folder
```
app/src/main/java/bd/net/techcity/customer/
  TechCityApp.kt, AppContainer.kt     shared object (DI)
  MainActivity.kt, AppRoot.kt         screen gate
  MainViewModel.kt                    login/lock/maintenance decision
  core/        SecureStore (Keystore), Biometrics, helpers
  data/api/    Retrofit, models, error handling
  data/repo/   AuthRepository
  ui/          login, password, home, lock, common, theme
app/src/main/res/values (English), values-bn (Bangla)
```

## Payment test
1. Admin > Payment gateway e bKash/Nagad **Enabled** (Sandbox hole bhalo)
2. App > Bills > ekta unpaid bill > Pay > bKash. Browser e payment shesh hole "App e fire jao" chapo
3. App e status check hoy, Billing list e bill **Paid** hoye jay

## Gradle sync e error ashle
Ei project ei sandbox e compile kora jayni (Android SDK nai), tai prothom sync e chhoto version/dependency error ashte pare. Error er lekha copy kore pathao, ami fix kore dibo.

## Release (pore)
Play Store e dewar age: signing key banano, `versionCode` barano, certificate pinning, Play Integrity. Keystore file kokhono git e dio na (`.gitignore` e ache).
