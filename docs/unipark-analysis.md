# UNIPARK app (comparison)

Looked at on 2026-12-20 to answer: is there already an app that does what
LT Parking does? Evidence labels: **APK** = read from the Play build,
**web** = public pages, **probe** = one unauthenticated request.
The APK and decompiled output stay on the owner's computer (`apk/`, `work/`,
both gitignored); only this summary is published.

## Build

- Package `lt.itgirnos.uniparkparking.prod`, version 4.20.1 (40167),
  target SDK 36. Signer `CN=Jarek Skuder, O=IT GIRNOS, L=Vilnius`,
  cert SHA-256 `f220432e…2bd2`; Google Play source stamp. (APK)
- Native Kotlin + Jetpack Compose, Mapbox maps, Android Auto (car app). (APK)
- Trackers/analytics: Firebase Analytics + Messaging + Crashlytics, AppsFlyer,
  `AD_ID` and ad-services attribution permissions. (APK)
- Brand owner UAB „Stova“; accepted for Vilnius street zones (blue, red,
  yellow, green) since 2021 after a tender by SĮ „Susisiekimo paslaugos“. (web)

## How it works

- Backend `https://mobileapp-api.unipark.lt/v1/`, logger
  `mobileapp-logger.unipark.lt`. Everything needs an account: without a
  token the zone catalogue returns 401, and `static-content/configuration`
  wants an `AppVersion` header. (APK, probe)
- Sign-in: Google, Facebook, e-mail, SMS code; PIN / biometrics. (APK)
- Payment methods: card, bank (init-link), Google Pay, BLIK, **GSM
  (mobile operator)** with a confirmation step, contract/agreement. (APK)
- Zones and prices come from the server (`service-catalog/compressed`,
  `parking/tenants/{tenantId}/parking-zone/{parkingZoneId}/working-hours`);
  no zone data in the APK. (APK)
- Parking: `POST parking/tenants/{tenantId}/parking-zone/{parkingZoneId}/start`,
  `active-services`, `PATCH parking/sessions/{id}/auto-stop` — the server
  can stop a session at a set time. Service types: on-street, off-street,
  hybrid, pay-after-exit, tickets, Kaunas pollution tax, EV charging,
  car wash, tolls. (APK)
- Countries/languages: LT, LV, EE, PL. (APK)

## Compared with LT Parking

| | UNIPARK | LT Parking |
|---|---|---|
| Vilnius street zones | yes | yes |
| Account | required | none |
| Pays through | card, bank, operator, contract | operator (SMS 1332) |
| Automatic stop | yes (server side) | yes (app sends Stop) |
| Zone map / prices | yes, from server | yes, public city data + built-in tariffs |
| Trackers | Firebase, AppsFlyer | none |
| Source | closed, Google Play | GPL-3.0, GitHub |

So UNIPARK already covers the use case for anyone happy with an account.
LT Parking's reason to exist is narrower: no account, no trackers, open
source, works with only the 1332 SMS service.
