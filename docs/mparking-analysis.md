# m.Parking 2.4.4 — static analysis

Static analysis of the original app, done 2026-12-19. The APK is kept
locally only (never committed).

## Package

| | |
|---|---|
| Package | `lt.sisp.itero.parking.client` |
| Version | 2.4.4 (versionCode 4210001), targetSdk 34 |
| Signer | `OU=MAD, O=Itero`, cert SHA-256 `692befb1…3792ea24` |
| Stack | React Native (JavaScriptCore), logic in `assets/index.android.bundle` (plain JS, ~1.8 MB) |
| Maps | `react-native-maps`, Google provider |

`assets/ula.kml` is unrelated sample data (points in Brazil).

## Backend (static analysis)

Base URL `https://mtis2.m-transportas.lt`, `client_id=mparking`.
On 2026-12-19 the server still answers (`/` → `status: Healthy`,
version 5.0.0 built 2026-12-16) — it most likely serves the JUDU app now.

| Call | Endpoint |
|---|---|
| Token | `POST /api/token` (form-encoded), `GET /api/token?grant_type=mobileProvider` |
| Zones / cities / vehicle types / map | `GET /api/Parking/config` |
| Active parkings | `GET /api/Parking` |
| Start | `POST /api/Parking` |
| Stop | `POST /api/Parking/{id}/stop` |
| Auto-stop time | `POST /api/Parking/{id}/autostop` |
| Reminder | `POST /api/Parking/{id}/reminder` |
| Off-street price | `POST /api/parkingOffstreet/{id}/getPrice` |
| Cards | `GET /api/bankCard/UserBankCards`, `POST /api/bankCard/SetupDirect`, `PUT`/`DELETE /api/bankCard/{id}` |
| Other | `/api/Parking/userconfig`, `/api/device`, `/api/userPersonalData`, `/api/tutorialNews/seen/{id}`, `/api/reset`, `/api/debug` |

The bundle also contains a hard-coded test credential; it is deliberately
not reproduced and must not be used.

### Authentication (no registration)

- `mobileProvider`: the app gets a `mobileToken` from `/api/token` over
  mobile data — the operator identifies the subscriber (header enrichment) —
  then exchanges it, optionally with a PIN.
- `pinOnce`: phone number + PIN (`OperatorId: accountBased`).
- `refreshToken`.

Verified 2026-12-19: `/api/Parking/config` without a token → 401;
`/api/token?grant_type=mobileProvider` from a non-mobile network → error
UR008 "user must be authenticated by the mobile operator".

## Payment methods (static analysis)

| `paymentTypeId` | Method | Notes from UI strings |
|---|---|---|
| 1 | Mobile operator billing | "the operator charges an ADDITIONAL service fee" |
| 4 | Bank card | order fee free; not available in every zone |

The app could also remind by SMS before the end, set an auto-stop time,
handle several cars and vehicle types (EV), and several cities
(`locations`). UI text: a running order can be stopped by SMS to 1332 with
`STOP <plate>` (judu.lt documents plain `Stop`).

## How the zone map worked

1. `/api/Parking/config` returns `map.mapUrl`, `map.version`, a `zones`
   list (`id`, `color`, `sort`, …) and `locations` (cities).
2. If `map.version` changed, the app downloads `mapUrl` (a ZIP) and opens
   `ZONE_DATABASE_v<version>.sqlite` from it.
3. `SELECT * FROM COORDINATES` → rows `ZONEID, OBJECTID, ORDERVAL,
   LATITUDE, LONGITUDE` (decimal comma); grouped by `OBJECTID` into
   polygons, coloured by the zone's `color` at 50 % alpha.
4. Auto-detection: point-in-polygon of the GPS position against these
   polygons gives the current zone.

The zone polygons therefore came from the server at runtime; nothing is
bundled in the APK. The `mapUrl` itself was not obtained (needs a token).

## Consequences for LT Parking

- The m.Parking API needs an operator- or PIN-authenticated account and is a
  private, undocumented API — not a sound base for a public app.
- Same user experience is achievable with public sources: SMS to 1332 for
  payment, public ArcGIS layer for the Vilnius zone map, GPS
  point-in-polygon for zone auto-detection (as m.Parking did).
