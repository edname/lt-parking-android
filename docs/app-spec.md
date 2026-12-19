# App specification (v1, Vilnius)

Owner's goal (2026-12-19): a simple app where you see the zone map, your own
location, tap a zone to see its price, press Start with a chosen duration,
and the app pays by SMS and **stops the parking automatically** at the end
so nobody forgets.

## Screens and flow

1. **Map (main screen)**
   - Full-screen map, Vilnius zone polygons in their colours.
   - "My location" button: centre on the user, show nearby zones.
   - Current zone auto-detected from GPS (point-in-polygon, as m.Parking did).
   - Tap a zone → **zone card** (see below).
   - **Zone card** (bottom sheet):
     - colour / name and SMS code;
     - status line in large text: **"Paid now · until 20:00"** or
       **"Free now · paid from Mon 08:00"**;
     - weekly schedule Mon–Sun with paid hours, today highlighted, free days
       marked "free" (e.g. yellow: Mon–Fri 8–20, Sat–Sun free);
     - prices: per hour, minimum charge (e.g. €0.20 / 12 min), blue zone's
       first-hour price and later hours, EV note;
     - seasonal rules (lake-side areas paid only 1 May – 30 Sep);
     - source and date of the tariff data;
     - "Start here" button (same rules as the main Start button).
2. **Start** — a big "▲ Start" button at the bottom opens a sheet:
   - car (saved plate, several cars possible),
   - zone (auto-detected or tapped, can be changed),
   - duration: **30 min / 1 h / 2 h / custom** (time picker),
   - estimated price and end time.
   - Confirm → SMS `Start <code> <plate>` to 1332.
   - **Start is disabled when the zone is free right now** (outside paid
     hours, free weekday, off-season); the button shows why, e.g.
     "Free now · paid from Mon 08:00". No SMS can be sent then.
   - Duration is capped at the end of today's paid period: if the user picks
     2 h but paid time ends in 40 min, the app shows "paid until 20:00 — the
     order ends automatically" and does not schedule a Stop after it.
3. **Active parking**
   - Countdown, end time, zone, car, estimated cost.
   - Buttons: **Stop now**, **Extend** (+30 min / +1 h / custom).
   - Ongoing notification with the countdown and a "Stop now" action.
   - Optional reminder N minutes before the end ("extend?").
4. **Auto-stop** at the end time → SMS `Stop` to 1332, notification
   "Parking stopped at HH:MM". If sending fails: retry, then a loud
   notification asking the user to stop manually.
5. **Settings**: cars, default duration, reminder minutes, language (LT/EN).

## Rules from the official source (judu.lt)

- SMS cannot carry a duration: the order runs until `Stop` or the end of the
  zone's paid period that day. The app's timer is what makes "30 min / 1 h"
  possible.
- If the chosen end is after the paid period ends, no Stop is needed then —
  the app should say so and not send it (or send harmlessly; to verify).
- Blue zone is paid 24/7. Paying for a zone covers cheaper zones too.
- Lithuanian phone numbers only; the operator adds a service fee (m.Parking
  UI text) — show this once on first start.
- The operator sends a confirmation SMS and hourly reminders; the app does
  not read incoming SMS.

## Tariff data model

One versioned in-app table (JSON) per city, keyed by SMS zone code:

```json
{
  "code": "G", "name": "Yellow",
  "schedule": [{"days": "MON-FRI", "from": "08:00", "to": "20:00"}],
  "price": {"perHour": 1.00, "minimum": {"amount": 0.20, "minutes": 12}},
  "season": null,
  "source": "https://judu.lt/en/?p=71977", "checked": "2026-12-19"
}
```

`isPaidNow(zone, time)` and `nextPaidStart(zone, time)` drive both the
zone card and the Start button. Lithuanian public holidays: rule unknown —
see open questions.

## Technical choices (proposal)

- Kotlin + Jetpack Compose, minSdk 26 (same as SendVis).
- Map: MapLibre Native with free vector tiles without an API key (F-Droid
  friendly); no Google Play Services.
- Zones: downloaded from the public ArcGIS layer at runtime and cached;
  tariffs as an in-app table with source date.
- Timer: `AlarmManager.setExactAndAllowWhileIdle` (needs the user to allow
  "Alarms & reminders", `SCHEDULE_EXACT_ALARM`, Android 14+), receiver sends
  the Stop SMS and checks the send result.
- No account, no server, no analytics; data (plates) stays on the phone.

## SMS sending — the key decision (proposal: A)

| | A: fully automatic | B: Play Store compatible |
|---|---|---|
| Start | app sends SMS itself | opens SMS app prefilled, user taps Send |
| Auto-stop | app sends `Stop` itself at the end | notification at the end, user taps → prefilled `Stop` → Send |
| Permission | `SEND_SMS` + `RECEIVE_SMS` (replies from 1332 only) | none |
| Google Play | **not allowed** (SMS permissions only for default SMS apps) | allowed |
| Distribution | GitHub releases, F-Droid (like SendVis) | Google Play + others |

Only A meets the "never forget" goal fully. Possible later: two build
flavours (A for GitHub/F-Droid, B for Play).

## Open questions

- Public holidays: are zones free on Lithuanian public holidays (yellow and
  green are Mon–Fri only — what about a holiday on a weekday)?
- Exact time zone/border rules for zones that share a street.

- White zone: judu.lt lists no SMS code — can it be paid by SMS at all?
- Dual-SIM: which SIM sends (Start and Stop must come from the same number).
- Does `STOP <plate>` (m.Parking UI) also work? (`Stop` is verified.)
- Does a Stop after the paid period cause any charge or error SMS?
- Other cities: Kaunas, Klaipėda, Trakai — SMS formats and zone sources.
