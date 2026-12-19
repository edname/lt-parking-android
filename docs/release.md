# Release

## Signing key

Releases are signed with the project's own key, kept outside this repository.

| | |
|---|---|
| Alias | `ltparking` |
| Certificate | `CN=LT Parking` |
| Certificate SHA-256 | `14:47:59:01:58:0C:2F:F4:00:6B:6D:B8:9E:B1:61:F0:B8:13:2B:D7:D5:38:4C:82:50:DF:4B:00:E2:8F:7B:C8` |

Losing the key means existing installs cannot be updated — keep an offline
backup.

## Steps

1. Bump `versionCode` and `versionName` in `app/build.gradle.kts`, commit.
2. Build and sign:

   ```sh
   LTPARKING_SIGNING=/path/to/lt-parking-release.properties scripts/release.sh
   ```

   Output: `dist/lt-parking-<version>.apk` and `.sha256`.
3. Tag and push: `git tag v<version> && git push origin main v<version>`.
4. Create the GitHub release for the tag and upload the APK and its `.sha256`.
