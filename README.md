## Slowdive Android

Music recommendations app for Android built with Kotlin and Jetpack Compose. Integrates Spotify and Health Connect to personalize recommendations using biodata fetched from smart watches or fitness bands (heart rate, SpO₂, steps).

### Features
- **Authentication**: Email/password auth and Spotify OAuth (PKCE)
- **Recommendations**: Fetch curated tracks from backend
- **Health data**: Reads heart rate, oxygen saturation, and steps via Health Connect
- **Profile**: Manage preferred genres and artists
- **Modern UI**: Jetpack Compose + Material 3

### Screenshots

<table width="100%">
  <tr>
    <td align="center" width="50%">
      <a href="images/sign-in.png"><img src="images/sign-in.png" alt="Sign in" width="420"/></a><br/>
      <sub>Sign in</sub>
    </td>
    <td align="center" width="50%">
      <a href="images/sign-up.png"><img src="images/sign-up.png" alt="Sign up" width="420"/></a><br/>
      <sub>Sign up</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="50%">
      <a href="images/profile-1.png"><img src="images/profile-1.png" alt="Profile" width="420"/></a><br/>
      <sub>Profile</sub>
    </td>
    <td align="center" width="50%">
      <a href="images/profile-2.png"><img src="images/profile-2.png" alt="Profile (adding new favourite genre)" width="420"/></a><br/>
      <sub>Profile (adding new favourite genre)</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="50%">
      <a href="images/profile-3.png"><img src="images/profile-3.png" alt="Profile (updating avatar)" width="420"/></a><br/>
      <sub>Profile (updating avatar)</sub>
    </td>
    <td align="center" width="50%">
      <a href="images/profile-4.png"><img src="images/profile-4.png" alt="Profile (removing artist from favourites)" width="420"/></a><br/>
      <sub>Profile (removing artist from favourites)</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="50%">
      <a href="images/biomedical-data.png"><img src="images/biomedical-data.png" alt="Biomedical data" width="420"/></a><br/>
      <sub>Biomedical data</sub>
    </td>
    <td align="center" width="50%">
      <a href="images/home-loading.png"><img src="images/home-loading.png" alt="Home loading screen" width="420"/></a><br/>
      <sub>Home loading screen</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="50%">
      <a href="images/home-1.png"><img src="images/home-1.png" alt="Home" width="420"/></a><br/>
      <sub>Home</sub>
    </td>
    <td align="center" width="50%">
      <a href="images/home-2.png"><img src="images/home-2.png" alt="Home" width="420"/></a><br/>
      <sub>Home</sub>
    </td>
  </tr>
</table>

### Tech stack
- **Kotlin**, **Jetpack Compose**, **Navigation**, **Material 3**
- **Hilt** for DI, **Retrofit/OkHttp** for networking, **Gson** for JSON
- **Coroutines**, **DataStore Preferences**
- **Health Connect** client, **Spotify Auth SDK** + App Remote (`libs/spotify-app-remote-release-0.8.0.aar`)

### Requirements
- Android Studio (Hedgehog or newer)
- JDK 11, Android SDK 26+
- Device or emulator with Health Connect (and Spotify app installed for playback control)

### Quickstart
1. Clone and open in Android Studio.
2. Sync Gradle; ensure all dependencies download.
3. Run on a device/emulator.

Build from CLI:
```bash
./gradlew :app:assembleDebug
```

### Project structure (high-level)
- `app/src/main/java/com/slowdive/auth` — Auth API, models, screens
- `app/src/main/java/com/slowdive/main` — Spotify, recommendations, main UI
- `app/src/main/java/com/slowdive/biodata` — Health Connect integration
- `app/src/main/java/com/slowdive/profile` — Profile API, screens
- `app/src/main/java/com/slowdive/di` — Hilt modules (network, repositories)
- `app/src/main/java/com/slowdive/ui` — Theming, navigation

### Configuration
- **Backend base URL**: Set in `app/src/main/java/com/slowdive/di/NetworkModule.kt` (`.baseUrl("https://slowdive-backend.onrender.com")`).
- **Spotify OAuth**: `com.slowdive.main.auth.SpotifyAuthManager` defines `CLIENT_ID` and `REDIRECT_URI` (`com.slowdive://callback`). Ensure your Spotify app in the Developer Dashboard uses the same redirect URI. Intent filter is declared in `app/src/main/AndroidManifest.xml`.
- **Health Connect permissions**: Declared in the manifest. Grant at runtime when prompted.
