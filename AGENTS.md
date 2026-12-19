# Rules for AI coding agents

## Before starting

- Read [`docs/README.md`](docs/README.md) and [`docs/status.md`](docs/status.md) first, then the documents relevant to the task.

## Public repository

- This repository is public. Everything committed — code, comments, docs, commit messages — is **English only**. The app UI is Lithuanian with an English translation.
- Never commit:
  - third-party APKs, their decompiled code, or code extracted from them;
  - downloaded zone data (`data/*.geojson`) — fetch it with `scripts/fetch-zones.sh`;
  - signing keys, keystores or certificates;
  - personal data: real licence plates, phone numbers, names, e-mail addresses, home paths. Use `ABC123` as an example plate.
- Do not use other apps' names (e.g. m.Parking) as store keywords; a factual mention in the README is fine.

## Evidence

- Label claims in the docs as **verified** (checked here, with date), **official source** (operator / municipality page) or **hypothesis**.
- Prices, zone codes and SMS numbers change: always record the source URL and the date checked.
