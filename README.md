# LT Parking — privacy-friendly parking payment app for Vilnius (m.Parking alternative)

**LT Parking** is a small, free and open-source Android app for paying for
street parking in Vilnius, Lithuania, by SMS. See the paid parking zones on a
map, press **Start**, and the app stops the parking for you when your time is
up. A simple alternative for drivers who used **m.Parking**.

No account, no PIN, no card details, no ads, no analytics, no tracking.

## Why we built it

For years many Vilnius drivers paid for parking with the **m.Parking** app.
m.Parking has been discontinued, and parking was moved into **JUDU**, a single
combined app for the city's mobility services.

We did not want to follow the "one app for everything" approach. Putting
parking, public transport and the rest into one app with one account means
more of your daily movements are collected in one place. We only wanted to
pay for parking — quickly, and without being tracked more than necessary.

What we found in JUDU 1.11.0 (details: [`docs/judu-analysis.md`](docs/judu-analysis.md)):
it needs an account; it ships Firebase Analytics with a user ID and
advertising-ID collection on, the Singular marketing-attribution SDK,
Microsoft Clarity session analytics and the Meta (Facebook) SDK. To be fair:
it does not ask for background location, and its Facebook auto-logging is
off. It is not spyware — just much more than paying for parking needs.

So we made our own, privacy-oriented app: it uses the city's existing SMS
parking service (short number **1332**), keeps everything on your phone and
talks to nobody except your mobile operator. There are other options too —
for example the UNIPARK app also covers the Vilnius zones if you are happy to
create an account.

### Why not just send the SMS by hand?

Paying by SMS to 1332 works well — no account, no app, the fee goes on your
phone bill. But doing it by hand has two real problems:

- **You cannot schedule the stop.** The parking runs until you send `Stop`.
  If you know you will stay one hour and then forget, you keep paying. The
  service only sends a reminder about an hour after the start, so you may
  find out late and **pay for time you did not use**.
- **You often do not know which zone you are in.** The SMS needs the zone
  code (`M`, `R`, `G`, `Z`), and street signs are easy to miss. Sending the
  wrong code means paying the wrong tariff — or getting a fine.

LT Parking keeps the SMS payment and fixes exactly these two things: you
pick how long you stay and the app **sends `Stop` for you on time** (with a
reminder before), and a **map of the zones with your location** shows which
zone you are in, its prices and when it is free.

LT Parking is an independent, open-source project and is not affiliated with
m.Parking, JUDU, UNIPARK, Susisiekimo paslaugos or any municipality.

## Privacy

- No account, no registration, no phone number or e-mail asked.
- No analytics, crash reporting, advertising IDs or trackers.
- Your cars, active parking and history are stored **only on your phone**.
- The only network traffic: map tiles (OpenFreeMap) and the public zone map of
  the City of Vilnius. Payments go as normal SMS through your mobile operator.
- Honest note: paying by SMS is not anonymous — the city's 1332 service sees
  your phone number, plate, zone and times, as with any parking payment.
  LT Parking only avoids the extra layer: account, analytics, ad IDs.

## Why the app asks for SMS permissions

Paying by SMS is the **only** payment method the app uses: the parking fee is
added to your mobile operator's bill. That is why LT Parking needs:

- **Send SMS** — to send `Start <zone> <plate>` and `Stop` to 1332. Without it
  the app simply cannot start or stop parking.
- **Receive SMS** — to read the replies **from 1332 only** (confirmed, already
  running, stopped, error). All other messages are ignored.

Google Play allows these permissions only for default SMS apps, so LT Parking
is **not on Google Play**. It is distributed as an APK on GitHub (and later
F-Droid). Because of that, Android 13+ treats the SMS permission as a
"restricted setting" — see [Install](#install) for the one-time steps.

## Research

Before building, we took apart the apps Vilnius drivers use — m.Parking,
JUDU, UNIPARK and ParkavimasMieste — to see how they work and what they collect: permissions,
SDKs and trackers, back ends, privacy policies. Method, findings and a side
by side comparison: **[`docs/research.md`](docs/research.md)**.

Short version: m.Parking was simple and is gone; JUDU and UNIPARK need an
account and carry analytics and marketing SDKs; LT Parking needs no account
and has none — but needs the SMS permission, because SMS is its only way
to pay.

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

Tip: installing through [Obtainium](https://github.com/ImranR98/Obtainium)
(add this repository's URL) avoids the restricted-setting step and keeps the
app updated from GitHub Releases.

## Build

Requires JDK 17+ and the Android SDK.

```sh
./gradlew testDebugUnitTest assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/`.

## License

GPL-3.0-or-later — see [`LICENSE`](LICENSE).
