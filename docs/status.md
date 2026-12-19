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

## Open questions

- Are the ArcGIS zone boundaries up to date with the latest boundary changes?
- White zone is not in layer 26 (it is "everything else") — how to show it?
- Zone data licence / terms of use — check before shipping data in the app.
- Other cities (Kaunas, Klaipėda, Trakai…): payment methods and zone sources.
- Can the app send the SMS itself, or only prefill it (Play SMS permission policy)?
