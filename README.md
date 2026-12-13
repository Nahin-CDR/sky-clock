# Sky Clock · আকাশঘড়ি

Native Android (Kotlin, RemoteViews) Bengali home-screen widget for today's sunrise, sunset, moonrise and moonset. No backend, advertising, account or runtime web API. The APK does not request Internet access.

## Open on macOS

1. Install Android Studio, Android SDK 35 and JDK 17. Set Android Studio's Gradle JDK to 17 (or a supported bundled JDK).
2. From this directory run `bash bootstrap-gradle.sh` to generate the standard Gradle 8.9 wrapper. The initial setup needs internet access to download dependencies. Alternatively use a local Gradle 8.9 installation and run `gradle wrapper --gradle-version 8.9`.
3. Open this folder in Android Studio and sync. Build and run the `app` configuration on Android 8.0 or later.
4. Open the app and choose GPS (precise permission required), manually enter coordinates, or use the clearly labeled Mymensingh preset. Pin the widget from the app or long-press the launcher and add the Sky Clock widget.

## Behavior and limits

- Uses Astronomy Engine 2.1.19 (MIT; [upstream](https://github.com/cosinekitty/astronomy/tree/v2.1.19/source/kotlin)); dependencies are bundled at build time. Device time zone defines the local date; an event outside that date is displayed as `আজ নেই`.
- Location is acquired only on explicit request in the foreground, then stored locally. Moving to a different city requires refreshing the GPS location manually. GPS does not need an Internet connection but can take longer to fix. No reverse geocoding service is used.
- WorkManager checks every 15 minutes (best effort), with platform widget updates, clock/time-zone/boot triggers where delivered and a manual refresh action. Doze, force-stop and launcher/device restrictions can delay updates. Exact midnight refresh is not guaranteed. No background location tracking.
- Widget uses system light/dark resources. Its intended size is 4×3 cells; actual launcher sizing varies. Time format and Gregorian dates are Bengali. Elevation is approximated at sea level; terrain, obstruction and weather are not modeled.
- Application ID: `com.bynahin.skyclock`. min SDK 26; compile/target SDK 35. Public repository: do not commit local.properties, signing keys or device coordinates.

## Verification

`./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug`

CI workflow included. This source delivery has not yet been built with the Android SDK or tested on a physical device. The Gradle wrapper JAR and scripts must be generated using the bootstrap step (not bundled here).

Manual acceptance: add widget, compare today's four events against a trusted almanac for identical coordinates/date/time zone; turn on airplane mode; refresh; change date/time zone; reboot; test permission denial, GPS disabled, location timeout, launcher resizing, dark mode, missing moonrise/moonset dates and polar day/night. Confirm the merged manifest does not request INTERNET. No claimed PASS for unrun tests.
