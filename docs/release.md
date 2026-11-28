# Releasing Downbeat

Releases are built and signed by GitHub Actions when a version tag is pushed. Nothing is published until the owner says "publish it".

## What runs

- `.github/workflows/ci.yml`: on every pull request and every push to `main` (the check "Build and test" is required to merge). Unit tests, a debug build, and a shrunk release build signed with the debug key (never published; it checks that shrinking does not break the build).
- `.github/workflows/release.yml`: only when a tag like `v1.0.0` is pushed. Restores the signing key from secrets, runs the tests, builds the signed APK as `downbeat-1.0.0.apk`, verifies the signature and checks it against the pinned certificate fingerprint (`EXPECTED_CERT_SHA256` in `release.yml`, public, SHA-256 `20:33:53:99:...:4A:77:40`), writes `SHA256SUMS.txt`, and creates the GitHub release with notes generated from the commits. The key is deleted from the runner at the end.

The version name comes from the tag (`v1.2.3` gives `1.2.3`) and the version code is `major*10000 + minor*100 + patch` (`1.2.3` gives `10203`). Never reuse a tag; a higher version code is what lets an update install.

## Day-to-day flow and limits

`main` is protected for everyone, including the owner: a pull request and a passing "Build and test" check are required, and there is no admin bypass. Force pushes and branch deletion are off. This is the same flow as the sibling app dockge-for-android.

Rules (for the owner and for every Claude instance on this repo):

- Never push to `main` directly and never use admin bypass. All work goes: branch, small commits, push, pull request, CI "Build and test" passes, squash-merge, then pull `main`. Merged branches are deleted automatically.
- Run `:app:testDebugUnitTest :app:assembleDebug` locally before opening the PR (the build command is in `CLAUDE.md`).
- Commit with `git commit -F <message file>` as `feerlessleadr <github@thecgkg.com>`.
- Tags and releases only when the owner says "publish it". Order: release notes committed and merged, CI green on `main`, then an annotated tag `vX.Y.Z` on `main` and push the tag. The release workflow runs the tests, builds the signed APK, verifies the pinned certificate and publishes it with a checksum file (about 3 to 4 minutes).

Limits an instance states plainly and never works around:

- It cannot watch CI or the release run: no polling, timers or loops of `gh`. After pushing or tagging it tells the owner the expected time and asks them to say "check again" or "check the release run". Then it looks once (`gh pr checks <n>`, or `gh run list --workflow release.yml --limit 1`) and reports pass or fail.
- Merging and tagging need a passing check first. If CI fails, read the log, fix on the same branch, push again, and say what failed.
- The signing key never changes and is never read or printed. Secrets live only in GitHub repo secrets.
- Changing branch protection, repo visibility, secrets, or the release workflow's pinned certificate needs the owner's explicit yes each time.
- The owner's say-so for one release does not carry over to the next.

## One-time setup (owner)

The signing key must never change once a release is out, or phones cannot update. Create it outside the repo and keep a backup (a password manager plus an offline copy). Run these in PowerShell yourself; Claude never handles the key or passwords.

The key lives at `C:\keystore\downbeat-release.jks` (outside any repo; the folder is not under `C:\dev`).

1. Make the folder (once):

   ```powershell
   New-Item -ItemType Directory -Force C:\keystore
   ```

2. Create the key. It asks for a password twice (save it in your password manager at once; the store and key use the same one). The name goes on the command line (`-dname`) so there are no name questions: the certificate is public inside every release APK, so it carries only the label `feerlessleadr`, never real details. (Without `-dname`, keytool asks for a name and then "correct? [no]", where pressing Enter means no and loops; you must type `yes`.)

   ```powershell
   & 'C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe' -genkeypair -v -keystore C:\keystore\downbeat-release.jks -alias downbeat -keyalg RSA -keysize 4096 -validity 36500 -dname "CN=feerlessleadr"
   ```

3. Check it (asks for the password, lists one entry called `downbeat`):

   ```powershell
   & 'C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe' -list -keystore C:\keystore\downbeat-release.jks
   ```

4. Back up `C:\keystore\downbeat-release.jks` and its password now, to somewhere that is not this PC.
5. Store four secrets in the GitHub repo. The commands read the values without printing them and nothing is saved in the repo. One per command:

   ```powershell
   [Convert]::ToBase64String([IO.File]::ReadAllBytes('C:\keystore\downbeat-release.jks')) | & 'C:\Program Files\GitHub CLI\gh.exe' secret set SIGNING_KEYSTORE_BASE64 --repo feerlessleadr/downbeat
   ```

   ```powershell
   & 'C:\Program Files\GitHub CLI\gh.exe' secret set SIGNING_KEY_ALIAS --repo feerlessleadr/downbeat --body downbeat
   ```

   ```powershell
   & 'C:\Program Files\GitHub CLI\gh.exe' secret set SIGNING_STORE_PASSWORD --repo feerlessleadr/downbeat
   ```

   ```powershell
   & 'C:\Program Files\GitHub CLI\gh.exe' secret set SIGNING_KEY_PASSWORD --repo feerlessleadr/downbeat
   ```

   (The last two ask you to paste the password; it does not show. Use the same password for both.)
6. Confirm all four exist (names and dates only):

   ```powershell
   & 'C:\Program Files\GitHub CLI\gh.exe' secret list --repo feerlessleadr/downbeat
   ```

## Publishing a release

When you say "publish it": the release notes are merged, CI is green on `main` (see the flow above), then tag `main` and push the tag.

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
