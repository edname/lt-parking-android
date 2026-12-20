# LT Parking

A small, fast Android app for paying for street parking in Lithuanian cities.
Open it, see the paid zones around you, press **Start** — and forget about
it: the app stops the parking for you when your time is up.

No account, no PIN, no card details, no ads, no tracking.

## Why this app exists

For years many Vilnius drivers paid for parking with the m.Parking app. It
was discontinued and replaced by a larger combined app. LT Parking was
started to keep the part that mattered most: a quick way to start and stop
paid parking, with the zones on a map.

There are other good options — for example the UNIPARK app also covers the
Vilnius zones and adds card and bank payments, private car parks and EV
charging, if you are happy to create an account. LT Parking stays
deliberately small: it only uses the city's SMS service, so it needs no
account and nothing about you leaves your phone except the SMS itself.

LT Parking is an independent, open-source project and is not affiliated with
m.Parking, JUDU, UNIPARK, Susisiekimo paslaugos or any municipality.

## What it does

- **Zone map** — the paid zones of Vilnius in their colours (city open data),
  and your location with one button.
- **Zone card** — tap a zone: paid or free right now, the weekly paid hours
  and the prices. Start is disabled while the zone is free.
- **Start** — pick a car and 30 min / 1 h / 2 h / until a time. The app sends
  the SMS to 1332 itself.
- **Automatic Stop** — at the end the app sends `Stop`, with a reminder a few
  minutes before and +30 min / +1 h from the notification.
- **History** — finished parkings with times and an estimated cost, and
  this month's total; stored only on the phone.
- **Knows the replies** — reads the answers from 1332 (only from 1332):
  confirmed, already running (started earlier), stopped, or an error.

The first version covers **Vilnius**. Other cities will follow.

## Status

Test builds (0.1.x, Vilnius) — see [`docs/status.md`](docs/status.md).

## How payment works (Vilnius)

The app sends a standard SMS from your own phone number:

| Action | SMS to 1332 |
|---|---|
| Start | `Start <zone> <plate>`, e.g. `Start M ABC123` |
| Stop  | `Stop` |

Zone codes: **M** blue, **R** red, **G** yellow, **Z** green. You pay through
your mobile operator; requires a Lithuanian phone number. Details and sources:
[`docs/zones-and-payment.md`](docs/zones-and-payment.md).

## Zone data

Zone boundaries come from the City of Vilnius public ArcGIS service. They are
not stored in this repository; download them with:

```sh
scripts/fetch-zones.sh
```

## Install

Download the APK from [Releases](https://github.com/edname/lt-parking-android/releases).
Android 13+ blocks the SMS permission for apps installed from a browser
("restricted setting"). To allow it: *Settings → Apps → LT Parking → ⋮ →
Allow restricted settings*, then *Permissions → SMS → Allow*. The app shows
these steps when the permission is missing.

The SMS permission covers two things: sending `Start`/`Stop` to 1332 and
reading the replies **from 1332 only** (confirmed / already running / stopped /
error). Other messages are ignored; nothing leaves the phone.

## Build

Requires JDK 17+ and the Android SDK.

```sh
./gradlew testDebugUnitTest assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/`.

## License

GPL-3.0-or-later — see [`LICENSE`](LICENSE).
