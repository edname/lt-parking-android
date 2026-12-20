# Research: how Vilnius parking apps work and what they collect

Before writing LT Parking we took apart the apps Vilnius drivers use to pay
for parking (and one more we found on Google Maps) — partly to learn how they work, partly out of curiosity, and to
be fully open about why this app looks the way it does. Everything here was
done in December 2026 on apps installed from Google Play.

| App | Version | Who | Report |
|---|---|---|---|
| m.Parking | 2.4.4 | SĮ „Susisiekimo paslaugos“ (built by Itero) — discontinued | [mparking-analysis.md](mparking-analysis.md) |
| JUDU | 1.11.0 | SĮ „Susisiekimo paslaugos“ — m.Parking's successor | [judu-analysis.md](judu-analysis.md) |
| UNIPARK | 4.20.1 | UAB „Stova“ (built by IT Girnos) | [unipark-analysis.md](unipark-analysis.md) |
| ParkavimasMieste | 1.0.14 | private car parks (ADC Parking platform) | [parkavimasmieste-analysis.md](parkavimasmieste-analysis.md) |

## How we looked

Static analysis only: we read the APK files, we did not run them against
their servers, log in, or use anyone's account.

1. **Is it genuine?** Package name, version and signing certificate
   (`apksigner verify --print-certs`), Google Play source stamp.
2. **What does it ask for?** Permissions, services and SDK settings from the
   manifest (`aapt2 dump badging`, `aapt2 dump xmltree`).
3. **What is inside?** Libraries and SDKs from the bundled metadata, class
   names and strings (`unzip`, `strings`, `jadx` for Kotlin/Java,
   the JS bundle for React Native).
4. **Who does it talk to?** Back-end hosts and API paths from strings and the
   HTTP interface definitions.
5. **What do they say?** The operator's published privacy policy.
6. Where useful, **one unauthenticated request** to a public endpoint to see
   whether data is open (all returned 401 / required an account).

Ground rules: the APKs and decompiled output stay on our own computer and are
never committed; no secrets found inside the apps are published (m.Parking's
JS bundle contained a test credential — left out on purpose); findings are
labelled with where they come from.

## What we found

### How payment works

| | m.Parking | JUDU | UNIPARK | LT Parking |
|---|---|---|---|---|
| Account | operator-verified phone number or phone + PIN | required (e-mail or Google/Apple) | required | **none** |
| Pay by | mobile operator, bank card | in-app payments (Swedbank as provider, per policy) | card, bank, Google Pay, BLIK, operator, contract | **SMS to 1332** (operator bill) |
| Zone map | from the server (SQLite in a ZIP) | from the server | from the server | public City of Vilnius ArcGIS layer |
| Auto-stop | yes (server) | — not checked | yes (server) | yes (the app sends `Stop`) |

m.Parking used a private API at `mtis2.m-transportas.lt`; the same server
still answered in December 2026, most likely serving JUDU now. Zone polygons
came as a SQLite file and the current zone was found by point-in-polygon on
the phone — LT Parking does the same with the city's open data.

### What else comes along

| | m.Parking 2.4.4 | JUDU 1.11.0 | UNIPARK 4.20.1 | LT Parking |
|---|---|---|---|---|
| Firebase Analytics | yes | yes, with a user ID; advertising-ID collection on | yes | no |
| Crash reporting | — | Firebase Crashlytics | Firebase Crashlytics + own logger | no |
| Meta (Facebook) SDK | no | yes (auto-logging and ad-ID collection off) | no | no |
| Marketing attribution | no | Singular | AppsFlyer | no |
| Session analytics | no | Microsoft Clarity | no | no |
| Advertising ID permission | no | yes (+ Privacy Sandbox ad APIs) | yes (+ ad attribution) | no |
| Background location | no | no | no¹ | no |
| SMS permissions | no | no | no | **yes** (the only way to pay) |

¹ UNIPARK declares a location foreground service and activity recognition;
class names point to Android Auto and "parked" detection. We did not check
when they run.

### In plain words

- **m.Parking** was simple: phone-number login through your operator, pay
  by operator or card, Firebase Analytics. It is gone.
- **JUDU** is not spyware — no background location, Facebook's automatic
  logging switched off, and its policy says analytics are not used for
  ads. But to pay for parking you now need an account inside a city-wide app
  that also carries Firebase Analytics with a user ID and the advertising
  ID, a marketing-attribution SDK (Singular, not named in the policy),
  Microsoft Clarity and the Meta SDK.
- **UNIPARK** is a capable commercial app (many cities, car parks, EV
  charging, Android Auto). It needs an account and carries Firebase and
  AppsFlyer.
- **ParkavimasMieste** is a different thing altogether: payment for private
  supermarket / shopping-centre car parks with plate cameras, card charged
  on exit. The app is a WebView around their web site, has no trackers of
  its own, and is rated 1.3★ mostly because plates were not found and
  people had to pay at the machine anyway.
- **LT Parking** does one thing. It needs the SMS permissions because SMS is
  its only way to pay — and that is also why it cannot be on Google Play.

Paying by SMS is not anonymous either: the 1332 service sees your phone
number, plate, zone and times. LT Parking does not hide the parking itself;
it only leaves out everything else.

## Not checked (yet)

- JUDU's Dart code (it is in the ABI split APK we did not have): what it does
  with the location, its API, how Clarity is configured.
- Network traffic of any app at run time.

If you know more, or something here is wrong, open an issue — we will
correct it.
