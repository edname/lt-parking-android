# JUDU app (privacy check)

Looked at on 2026-12-20 to answer one question honestly: is JUDU a privacy
problem, or could the owner just use it? Evidence labels: **APK** = read from
the Play build, **policy** = judu.lt privacy policy (updated 2026-07-03).
The APK and its unpacked files stay on the owner's computer (`apk/`, `work/`,
gitignored).

## Build

- Package `com.judu`, version 1.11.0 (150), target SDK 36; signed with a
  Google Play App Signing key, Play source stamp. Flutter app. (APK)
- Only the base APK was available. The Dart code (`libapp.so`) is in the
  ABI split, so what the app *does* with the data (what it sends, when it
  reads the location) was **not** checked. (APK)
- Operator: SĮ „Susisiekimo paslaugos“ (Vilnius municipal company); the same
  policy covers m.Ticket, m.Parking and JUDU. (policy)

## Permissions (APK)

- Location: fine + coarse, **no background location**. The geolocator
  plugin declares a location foreground service, but the app does not
  request `FOREGROUND_SERVICE`, so it cannot run it. → location only while
  the app is open.
- No SMS, contacts, camera, microphone or Bluetooth permissions.
- Advertising: `AD_ID`, `ACCESS_ADSERVICES_AD_ID`, `…_ATTRIBUTION`,
  `…_CUSTOM_AUDIENCE`, `…_TOPICS` (Privacy Sandbox ad APIs).
- Also: biometrics, notifications, install referrer, Play licence check.

## Third-party SDKs (APK)

| SDK | What it is | Settings found |
|---|---|---|
| Firebase Analytics | usage analytics | `google_analytics_adid_collection_enabled = true` (advertising ID collected); automatic screen reporting off |
| Firebase Crashlytics | crash reports | — |
| Firebase Messaging | push notifications | — |
| Facebook SDK (app events) | Meta analytics / ads | `AutoLogAppEventsEnabled = false`, `AdvertiserIDCollectionEnabled = false` |
| Singular | marketing attribution (install / campaign tracking) | — |
| Microsoft Clarity (`clarity_flutter`) | session analytics, heatmaps / session replay | plugin registered; its config is in the Dart code (not checked) |
| `android_id`, `device_info_plus` | device identifiers / info | — |
| Google Sign-In, Sign in with Apple | login | — |

## What the policy says (policy)

- An **account is required**: name + e-mail, or Google / Apple sign-in.
- In-app analytics: Firebase sessions, app/OS version, device model, usage
  events (screens, route searches, ticket purchase started) and an internal
  **User ID that links one user's sessions**; Crashlytics for crashes.
- "Analytics data are not used for advertising, personalised marketing or
  tracking across other apps or websites."
- Parking sessions, payments and ticket use are kept in the back end
  (history) for as long as the account exists.
- Data may go to Meta, Google, LinkedIn and **Microsoft (Clarity)**; the
  e-mail address may be shared with Meta / Google for ad audiences (with
  consent).
- Singular is **not named** in the policy.

## Verdict

JUDU is not spyware: no background location, Facebook auto-logging and its
advertiser-ID collection are switched off, and the policy limits analytics
to app quality. But for "just pay for parking" it brings a lot along: an
account, Firebase Analytics with a user ID and the advertising ID, a
marketing-attribution SDK (Singular), Microsoft Clarity session analytics
and the Meta SDK.

Being fair to both sides: paying by SMS is not anonymous either — the 1332
service records the phone number, plate, zone and times. LT Parking avoids
the extra layer (account, analytics, attribution, session recording), not
the parking record itself.

## Open

- Check the Dart code from the ABI split (`split_config.arm64_v8a.apk`):
  location use, API endpoints, Clarity masking / session replay settings.
