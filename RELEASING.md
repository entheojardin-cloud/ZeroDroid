# Releasing ZeroDroid

Release APKs must be built with the `release` build type, signed with a stable,
version-controlled-outside-of-git keystore. Never ship `assembleDebug` output as a release —
Android Studio's debug keystore is machine-specific and regenerates on reset, so any two debug
builds can carry different signing identities. Installing a new debug build over an old one (or
onto a device that already has a differently-signed build) fails with "App not installed as
package conflicts with an existing package." A stable release key is what makes updates, and
tools like Obtainium that track them by signature, work at all.

## One-time setup: generate the release keystore

Do this once, on your own machine, and never commit the resulting file:

```
keytool -genkeypair -v -keystore release.jks -alias zerodroid \
  -keyalg RSA -keysize 2048 -validity 10000
```

Keep `release.jks` and its passwords somewhere safe (password manager, not the repo). Losing this
keystore means you can never sign an update to the existing app identity again — anyone who
already installed a prior release would have to fully uninstall before installing the new one.

## Local release builds

Create `keystore.properties` in the project root (already gitignored):

```
RELEASE_STORE_FILE=/absolute/path/to/release.jks
RELEASE_STORE_PASSWORD=...
RELEASE_KEY_ALIAS=zerodroid
RELEASE_KEY_PASSWORD=...
```

Then:

```
./gradlew assembleRelease
```

The signed APK lands at `app/build/outputs/apk/release/app-release.apk`.

If `keystore.properties` is absent and none of the `RELEASE_*` environment variables are set,
`assembleRelease` still produces an APK, but it's **unsigned** and unsuitable for distribution —
that's intentional, so a contributor without the keystore can still build locally without a hard
failure, but nobody accidentally ships an unsigned or debug-signed artifact by mistake.

## CI releases

`.github/workflows/release.yml` builds and signs `assembleRelease` from these repository secrets,
then attaches the APK to the GitHub Release for the pushed tag:

- `RELEASE_STORE_FILE_BASE64` — `base64 -i release.jks | pbcopy` (macOS) or `base64 -w0 release.jks`
  (Linux), pasted as the secret value
- `RELEASE_STORE_PASSWORD`
- `RELEASE_KEY_ALIAS`
- `RELEASE_KEY_PASSWORD`

Cut a release by pushing a `v*` tag (e.g. `git tag v1.2.0 && git push origin v1.2.0`).

## ZeroDroid 2.0 in-app updates (alpha channel)

The zerodroid-2.0 branch uses .github/workflows/zerodroid-updates.yml. After a version bump, it tests, signs, verifies and publishes a direct APK plus update.json to GitHub Releases. It skips publication if any signing secret is missing or the version already exists. Do not reuse an existing release version or rotate the key casually. The alpha channel uses GitHub's latest published release (not a GitHub prerelease), clearly marked experimental in its title/notes.

Configure the four repository Actions secrets listed above using GitHub Settings > Secrets and variables > Actions. Keep a separate offline backup of the original keystore and credentials. Never paste passwords or keystore contents into chat or commit them to Git. Use the same key for every update. After setup, run the signed-updates workflow on zerodroid-2.0 (or push a version bump). A debug installation may be signed differently: export important records before any uninstall, and only migrate once the signed APK is available. Android may require approval for each install. No silent installs, automatic background downloads, or device administrator permissions are used.

Settings > Updates checks the public release endpoint, downloads the APK, checks SHA-256, application ID, increasing version code and the installed signing identity, and opens Android's installer. No GitHub account/token is needed on the device. The install source permission is requested only when the user taps Download and install. The auto-check preference is off by default and checks when Settings opens. If no release exists, a network error occurs, or the signing identity differs, the updater does not install anything.

If GitHub CLI cannot manually dispatch a workflow that exists only on the development branch, a normal push to zerodroid-2.0 also triggers the signed-update workflow. Inspect the signing gate and publishing step separately: a green workflow with skipped publication is not a signed release.
