# Vilnius zones and payment

Checked on 2026-12-19.

## Zone geometry (verified)

The public map at `https://map.sviesoforai.lt/map/` (embedded on judu.lt;
config in `map/config/config.js`, group `paidParkingArea`) uses this ArcGIS
MapServer:

    https://arcgis.sviesoforai.lt/arcgis/rest/services/VIS/Vilnius_sde_dynamic/MapServer

| Layer | Name | Geometry | Fields |
|---|---|---|---|
| 26 | Rinkliavos zonos (paid zones) | polygon | `zona` = `Melyna` / `Raudona` / `Geltona` / `Zalia` / `Aikstele` |
| 17 | Rinkliavos zonų taškai (zone label points) | point | `vardas`, `aprasymas` (e.g. hourly price) |
| 25 | Leidimų teritorijos (permit areas) | polygon | `id` only |

Query without authentication (maxRecordCount 1000), WGS84 GeoJSON:

    .../MapServer/26/query?where=1=1&outFields=*&outSR=4326&f=geojson

Result on 2026-12-19: layer 26 — 78 polygons (Raudona 29, Geltona 24,
Zalia 19, Aikstele 5, Melyna 1); layer 17 — 25 points; layer 25 — 44 polygons.
Server colours (RGB): blue 0,112,255; red 255,0,0; yellow 255,255,0;
green 76,230,0. Summer lake-side paid areas appear as thin yellow polygons.

## SMS payment (official source: judu.lt)

Source: https://judu.lt/en/for-drivers/by-sending-sms/

- Short number **1332**; Lithuanian mobile numbers only.
- Start: `Start X AAA000` — X = zone code: **M** blue, **R** red,
  **G** yellow, **Z** green; AAA000 = plate number. No code listed for white.
- Stop: `Stop`.
- Wait for the operator's confirmation; an hourly reminder is sent by default.
- No duration can be set: parking runs until `Stop` or the end of the paid
  period of the day.
- Other services: Litexpo `ON EXPO ABC123` to 1332; Park & Ride
  `SV AAA000` to +370 616 019 54.
- User guide (PDF): https://judu.lt/wp-content/uploads/2021/08/Parkingo-sms-naudotojo-gidas.pdf

### Real replies (owner's phone, 2026-11-24 and 2026-12-19, plate anonymised)

Observed by the owner with a real Lithuanian SIM:

| Sent | Reply (sender 1332) |
|---|---|
| `Start g abc123` (lower case works) | `ABC123 stovejimas Geltonoji 8-20h Vilnius uzsakytas nuo 2026-11-24 14:16:53 val. Paslaugai sustabdyti siuskite STOP trumpuoju numeriu 1332` |
| `Start r ABC123` | `ABC123 stovejimas Raudonoji 8-22h Vilnius uzsakytas nuo 2026-12-19 12:17:31 val. Paslaugai sustabdyti siuskite STOP trumpuoju numeriu 1332` |
| — (about 1 h after start) | `Primename, kad uzsakete ABC123 mokamo stovejimo paslauga. Noredami sustabdyti paslauga siuskite STOP trumpuoju numeriu 1332` |
| `Stop` | `ABC123 nuo 2026-11-24 15:55:59 mokamo stovėjimo paslauga sustabdyta.` |
| `Start R ABC123` while an order for the same plate is already running | `Paslauga jau yra užsakyta ABC123. Norėdami užsakyti paslaugą kitam automobiliui rinkite "Start R VN", kur R-rinkliavos zonos pirmoji raidė, VN-valst. nr.` — no new order; the running one continues (observed 2026-12-19 when LT Parking 0.1.2 sent Start over a manual order) |

- Zone code and plate are case-insensitive; the reply echoes the plate in
  upper case, the zone name and its paid hours.
- The confirmation arrives within seconds; `Stop` (mixed case) is accepted.
- The hourly reminder SMS is real (matches judu.lt).

## Tariffs (official source: https://judu.lt/en/?p=71977)

| Zone | Paid hours | Price |
|---|---|---|
| Blue | Mon–Sun 0–24 | €3.50 first hour, €4.00 each next hour (billed per 12 min: €0.70 / €0.80) |
| Red | Mon–Sat 8–22 | €2.50 / h (€0.50 / 12 min) |
| Yellow | Mon–Fri 8–20 | €1.00 / h (€0.20 / 12 min) |
| Green | Mon–Fri 8–18 | €0.50 / h (€0.10 / 12 min) |
| White | Mon–Sun 0–24 | €0.20 / h (€0.10 / 30 min) |

Summer (1 May – 30 Sep), Mon–Sun 8–20: paid near Karačiūnų, Žaliųjų Ežerų,
Balžio and Vaidilutės streets (lakes / beach).
Paying for a zone also allows parking in cheaper zones.

## Relation to m.Parking (hypothesis)

The m.Parking package was `lt.sisp.itero.parking.client`; "SISP" is
Susisiekimo paslaugos, which also runs the sviesoforai.lt map (its icon font
is `SISP.ttf`). m.Parking most likely used the same ArcGIS zones. Not
verifiable without the original APK.
