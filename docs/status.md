# Status

## Goal

A simple app only for paying for street parking: colour zones on a map, a
saved car, one tap to start / stop. Replaces what drivers used m.Parking for.
Vilnius first, then other Lithuanian cities.

## 2026-12-19

- The original m.Parking APK (`lt.sisp.itero.parking.client`) is not available:
  its Google Play page returns 404 (verified). A file believed to be it turned
  out to be the Aptoide store installer (`cm.aptoide.pt`), not m.Parking — so
  no analysis of the original app was possible. Not needed for the zone map.
- Zone boundaries found in a public ArcGIS service (layer 26 „Rinkliavos
  zonos“) and downloaded as GeoJSON (verified) — see
  [`zones-and-payment.md`](zones-and-payment.md). `scripts/fetch-zones.sh`
  re-downloads them; a Leaflet preview confirmed the polygons are correct.
- Vilnius SMS payment format and tariffs recorded from judu.lt (official source).
- Name chosen: **LT Parking** (see [`naming.md`](naming.md)).

- Got the genuine m.Parking 2.4.4 APK (`lt.sisp.itero.parking.client`,
  signer O=Itero). Static analysis in [`mparking-analysis.md`](mparking-analysis.md):
  React Native app, backend `mtis2.m-transportas.lt` (still alive, needs
  operator/PIN auth), payment by operator billing or bank card, zones
  downloaded at runtime as a SQLite DB, zone auto-detection by GPS.
  Conclusion: keep the SMS + public ArcGIS approach.

- **App v0.1.0** (`app/`, Kotlin + Compose, MapLibre with OpenFreeMap tiles,
  variant A: the app sends SMS itself). Verified on the `sendvis_test`
  emulator (Android 10, API 29), SMS stays inside the emulator:
  - zones load from ArcGIS and are drawn in colour; "My location" detects
    the zone (blue in the Old Town) and opens the zone card;
  - zone card: status line, weekly paid hours with today in bold, prices;
    yellow zone on Saturday shows "Free now · paid from Mon 08:00" and the
    Start button is disabled;
  - Start (blue, 30 min) sent `Start M ABC123` to 1332, active card shows
    end time and minutes left; Stop and reminder alarms were scheduled;
  - +30 min moved the Stop alarm (rounding bug found and fixed);
  - with the clock moved to the Stop time the app sent `Stop` to 1332 by
    itself and showed "Parking stopped".
  - Unit tests: 14 (tariff schedule, prices, plans, point-in-polygon).
- Not tested yet: a real phone with a real SIM (real SMS, operator
  confirmation), Android 12+ exact-alarm permission flow, Android 13+
  notification permission, Lithuanian UI on screen, phone reboot during an
  order.

- 2026-12-19, owner's phone (GrapheneOS, sideloaded 0.1.1 from a browser):
  pressing Start showed the system dialog "App was denied access to SMS" —
  Android's *restricted settings* for sideloaded apps; the runtime request
  is refused without asking. Fix: the app's dialog now explains the steps
  and opens the app info screen (⋮ → Allow restricted settings → SMS).
  F-Droid installs are not affected (session installer).
- "My location" now only centres the map; the zone under the user is just
  the default zone for Start (owner's feedback).

- Owner's first real Start from the app (0.1.2, red zone) went out over an
  order the owner had started by hand at 12:17; 1332 replied "Paslauga jau yra
  užsakyta …" and the app did not know. **0.1.3** reads 1332 replies
  (`RECEIVE_SMS`, sender filter `1332`, `ReplyParser` + `SmsReplyReceiver`):
  - "uzsakytas nuo" → session *confirmed* (green line on the card);
  - "jau yra užsakyta" → session marked *already running*, Stop is always sent
    at the end (even where the plan would let the paid period end it);
  - "sustabdyta" with no session → "1332 confirmed: parking stopped";
    with a session older than 1 min whose start is before the stop time →
    stopped outside the app, session ended, alarms cancelled;
  - reminder ignored; anything else shown as "Message from 1332" and on the card.
  Verified on the emulator with `adb emu sms send 1332 …` for every case;
  6 parser unit tests. Not yet seen on a real phone.

- 2026-12-20: looked at the UNIPARK app (docs/unipark-analysis.md); it already
  covers Vilnius zones with an account. Owner's choice: keep LT Parking small
  (no account, no PIN) and borrow only what fits. First pick: **parking
  history** (0.1.4) — every finished parking (stopped by user, automatic stop,
  end of paid hours, stopped outside the app) is saved on the phone with the
  estimated price (paid minutes × city tariff, no operator fee), plus this
  month's total; "already running" orders are marked because their real start
  is earlier. Up to 200 entries, "Clear" deletes them. 4 unit tests; checked
  on the emulator with injected 1332 replies.
  Other ideas offered but not chosen yet: address search (OpenStreetMap),
  quick start (repeat last / Quick Settings tile), prices on the map.

## Open questions

- Are the ArcGIS zone boundaries up to date with the latest boundary changes?
- White zone is not in layer 26 (it is "everything else") — how to show it?
- Zone data licence / terms of use — check before shipping data in the app.
- Other cities (Kaunas, Klaipėda, Trakai…): payment methods and zone sources.
- Can the app send the SMS itself, or only prefill it (Play SMS permission policy)?

## 2026-12-20: notification cost, SEO and website

- Ongoing notification: chronometer counts up from the start; text "Now ≈ X € ·
  until HH:MM ≈ Y €"; redrawn at each new 12-min billing step via a non-wake-up
  RTC alarm (`ACTION_REFRESH`). `LiveCost` + 6 tests. Verified on the emulator
  (0.70 € → 1.40 € after moving the clock 13 min). Goes into 0.1.5.
- SEO, owner's goal: people searching "m.parking" in Lithuanian should find the repo.
  Owner approved Lithuanian text in the repo as an exception: `README.lt.md` and
  a GitHub Pages site in `site/` (LT at `/`, EN at `/en/`, JSON-LD
  SoftwareApplication + FAQPage, hreflang, sitemap, robots), deployed by
  `.github/workflows/pages.yml`. Screenshots in `site/img/` come from the
  emulator (plate ABC123). Pages must be enabled once by the owner
  (Settings → Pages → Source: GitHub Actions). About text in `private/github-about.txt`.
