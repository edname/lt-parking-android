#!/bin/sh
# Download Vilnius paid parking zone layers as WGS84 GeoJSON into data/.
set -eu
BASE="https://arcgis.sviesoforai.lt/arcgis/rest/services/VIS/Vilnius_sde_dynamic/MapServer"
OUT="$(cd "$(dirname "$0")/.." && pwd)/data"
mkdir -p "$OUT"
fetch() {
  curl -fsS -m 60 -G "$BASE/$1/query" \
    --data-urlencode "where=1=1" \
    --data-urlencode "outFields=*" \
    --data-urlencode "outSR=4326" \
    --data-urlencode "f=geojson" \
    -o "$OUT/$2.geojson"
  echo "layer $1 -> data/$2.geojson"
}
fetch 26 vilnius-zones
fetch 17 vilnius-zone-points
fetch 25 vilnius-permit-areas
