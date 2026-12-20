# ParkavimasMieste app (what it is and why it exists)

Looked at on 2026-12-20 after finding it on Google Maps with a very low
rating. Evidence labels: **APK** = the Play build, **web** = its public
web pages and Google Play listing. The APK stays on the owner's computer
(`apk/`, `work/`, gitignored).

## In one sentence

ParkavimasMieste is **not** for city street parking: it is the payment app
for ~50 **private car parks** (mostly supermarkets and shopping centres —
Maxima, Rimi, Iki, Akropolis Kaunas, Ozas, Vilnius airport…) in ten
Lithuanian towns, and technically it is a **thin wrapper around a web site**.

## Build (APK)

- Package `lt.parkavimasmieste`, version 1.0.14 (27), target SDK 36; Google
  Play App Signing key, Play source stamp.
- Expo / React Native (Hermes). The whole app is a WebView that opens
  `https://app.parkavimasmieste.lt` with location enabled and a **desktop
  Chrome user agent** (`Windows NT 10.0 … Chrome/135`).
- Expo development-client libraries (`expo-dev-launcher`, `expo-dev-menu`)
  are bundled — normally left out of store builds.
- Also: Google ML Kit barcode scanning, expo-location (foreground only).

## Permissions (APK)

Location (fine + coarse, **no background**), internet / network / Wi-Fi
state, storage (legacy), vibrate, `SYSTEM_ALERT_WINDOW` (comes with the
React Native dev tooling), Play licence check. No SMS, camera, contacts.

## Trackers (APK)

None found in the app: no Firebase Analytics / Crashlytics, no Meta, no
attribution or session-recording SDK. The only Google parts are ML Kit and
its transport library. What the **web app** loads is up to the server; its
login page loaded only its own files and Cloudflare (checked once, not
logged in). The marketing site `parkavimasmieste.lt` uses Cookiebot with
statistics and marketing cookie categories.

## How it works (web)

- Account required: e-mail + password, or Apple / Google / Facebook. The
  "register" link goes to `app.adcparking.com` — the service runs on the
  ADC Parking platform; the site names UAB „DK investicijos“.
- You add your plates and a payment card; in camera-controlled car parks the
  fee is **charged to the card automatically when you drive out**. Some car
  parks sell 30-day passes and business plans.
- Car parks can also be paid at the on-site machine or on the web page
  without the app.

## Why the low rating (Play: 1.3★, 82 reviews, 10k+ installs)

Themes in the visible reviews: the system did not find the user's plate /
no bill to pay, so they had to use the machine anyway; "does not work";
the support phone number did not answer. The Play data-safety section says
**"no data collected"** — while the app's purpose is managing plates and
payment cards (in the web app behind the WebView).

## Relevance for LT Parking

None directly: different problem (private car parks with plate cameras,
card on file) and no city street zones. Kept here because people find it
when searching for parking apps.
