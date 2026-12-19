# LT Parking

A simple Android app for paying for street parking in Lithuanian cities:
see the paid parking zones on a map, pick your car, and start or stop
parking with one tap. No account, no ads, no tracking.

The first version targets **Vilnius**, where parking can be paid by SMS to
the short number 1332. Other cities will follow.

> Background: the m.Parking app, which many drivers used for years, has been
> discontinued. LT Parking is an independent, open-source app and is not
> affiliated with m.Parking, JUDU, Susisiekimo paslaugos or any municipality.

## Status

Early development (v0.1.0, Vilnius) — see [`docs/status.md`](docs/status.md).

## How payment works (Vilnius)

The app prepares a standard SMS that you send from your own phone:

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
