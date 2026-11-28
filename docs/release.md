# Releasing Downbeat

Releases are built and signed by GitHub Actions when a version tag is pushed. Nothing is published until the owner says "publish it".

## What runs

- `.github/workflows/ci.yml`: on every push to `main` and every pull request. Unit tests, a debug build, and a shrunk release build signed with the debug key (never published; it checks that shrinking does not break the build).
- `.github/workflows/release.yml`: only when a tag like `v1.0.0` is pushed. Restores the signing key from secrets, runs the tests, builds the signed APK as `downbeat-1.0.0.apk`, verifies the signature, writes `SHA256SUMS.txt`, and creates the GitHub release with notes generated from the commits. The key is deleted from the runner at the end.

The version name comes from the tag (`v1.2.3` gives `1.2.3`) and the version code is `major*10000 + minor*100 + patch` (`1.2.3` gives `10203`). Never reuse a tag; a higher version code is what lets an update install.

## One-time setup (owner)

The signing key must never change once a release is out, or phones cannot update. Create it outside the repo and keep a backup (a password manager plus an offline copy). Run these in PowerShell yourself; Claude never handles the key or passwords.

1. Create the key (you will be asked for passwords and a name; use the same password for the store and the key to keep it simple):

   ```powershell
   & 'C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe' -genkeypair -v -keystore "$env:USERPROFILE\downbeat-release.jks" -alias downbeat -keyalg RSA -keysize 4096 -validity 36500
   ```

2. Back up `downbeat-release.jks` and its password now.
3. Store four secrets in the GitHub repo (the `gh` commands read the values from a prompt or a file, so nothing is printed or saved in the repo):

   ```powershell
   $gh = 'C:\Program Files\GitHub CLI\gh.exe'
   [Convert]::ToBase64String([IO.File]::ReadAllBytes("$env:USERPROFILE\downbeat-release.jks")) | & $gh secret set SIGNING_KEYSTORE_BASE64 --repo feerlessleadr/downbeat
   & $gh secret set SIGNING_STORE_PASSWORD --repo feerlessleadr/downbeat
   & $gh secret set SIGNING_KEY_ALIAS --repo feerlessleadr/downbeat
   & $gh secret set SIGNING_KEY_PASSWORD --repo feerlessleadr/downbeat
   ```

   (Each of the last three asks you to type the value. The alias is `downbeat`.)

## Publishing a release

When you are ready and say "publish it": make sure `main` is green, then tag and push.

```powershell
git tag v1.0.0
git push origin v1.0.0
```

Watch the run on the Actions tab. The release appears on the releases page, and Obtainium offers it as an update.

## Local test of the shrunk release build

```powershell
$env:JAVA_HOME='C:\Program Files\Android\Android Studio\jbr'; .\gradlew.bat :app:assembleRelease -PallowDebugSigning
```

This builds a debug-signed `.rtest` app that installs beside the real one. Never publish it. It is the way to check on a phone that shrinking (R8) did not break anything before the first real release.
