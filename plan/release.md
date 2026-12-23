# plan/release.md

Stage: Deploy (used at each release). Written 2026-11-21 in 38b step 5 (38b decision 3).
Source: intent/intent-cr-04-release-process.md (CR4), spec/spec.md v7 (C17, C21, C22, C23; section 8, "Releases and the format version"; AC-63, AC-64, AC-66). Step 10: intent/intent-cr-12-ac38-check-method.md (CR12), spec/spec.md v14 (AC-38, C34), iteration 50.
Version rules: CLAUDE.md section 4 (38a decisions 2, 2a to 2d). Commands that install, tag, release or build the release ask every time (the hook, 38b step 4).

## Contents
- [1. Who does what](#1-who-does-what)
- [2. A release's steps](#2-a-releases-steps)
- [3. Backup format and schema rule](#3-backup-format-and-schema-rule)
- [4. Rollback](#4-rollback)
- [5. Release notes template](#5-release-notes-template)
- [6. Rehearsal record (AC-66)](#6-rehearsal-record-ac-66)

## 1. Who does what
- A release happens when you decide, from any merge commit on main; it can bundle several iterations.
- Claude prepares: the Deploy review since the last release, the version raise, the tag message, the release notes, the commands.
- You authorize and do the release steps yourself: create and push the tag, sign the APK, install it, publish the record.
- CI never receives the release key (setup.md section 6; C21). The repo is public, so the signed APK is not attached to the GitHub Release; the record holds its SHA-256.

## 2. A release's steps
Each command is run one at a time, in PowerShell at the repo root unless named otherwise.

1. **Deploy review** of everything since the last release (the iteration files' Deploy findings and the commits since the previous `v*` tag), findings by severity, each with how it was handled.
2. **Version raise**, in app/build.gradle.kts, on a branch and pull request like any change:
   - versionName by CLAUDE.md section 4 (from 1.0.0 on, iteration 40: a milestone or breaking change raises MAJOR, a feature MINOR, a fix PATCH; before 1.0.0 each moved down one place);
   - versionCode higher than every build installed so far, the development app's included.
   - If the release raises the schema version or the backup format version: section 3 below first.
3. **Tag**, by you, on main's merge commit, annotated and GPG-signed, equal to `v<versionName>`:
   - `git checkout main`, `git pull`, `git log -1` (the merge commit);
   - `git tag -s v0.38.0 <the merge commit's full SHA> -m "<the tag message Claude drafted>"`; naming the commit tags it wherever HEAD is (48, your question; without it, git tags HEAD, which `git log -1` shows);
   - `git tag -v v0.38.0` (the signature checks; its `object` line names the commit);
   - `git push origin v0.38.0`.
4. **CI** (.github/workflows/release.yml) runs on the tag: the version check (tag equals `v<versionName>`, versionCode higher than the newest earlier `v*` tag's), the unsigned release APK built and kept, with R8's mapping.txt, as artifact `release-v0.38.0` for 90 days. Then mapping.txt's SHA-256.
   - `gh run list --workflow release.yml --limit 3`, then `gh run download <run id> -n release-v0.38.0 -D <a folder outside the repo>`.
   - A red run stops the release; the tag stays and the fix is a new version.
5. **Sign and verify**, on this PC, with the release key (never in the repo; 38c decisions 0, 2 and 5). From apksigner 0.9's own help (build-tools 36.0.0) and Android's app-signing page, 38c step 2. `<key folder>` is your folder outside the repo; `<download>` is where step 4's artifact went.
   - Once, the key, by you in your own terminal (38c only; later releases reuse it). keytool asks for the keystore password:
     `& "$env:JAVA_HOME\bin\keytool.exe" -genkeypair -keystore "<key folder>\ats-release.keystore" -storetype PKCS12 -alias ats-release -keyalg RSA -keysize 4096 -validity 10950 -dname "CN=ATS Asset System"`
     Then the password into your password manager and the keystore file into two backups.
   - Sign, by you in your own terminal; apksigner asks for the password. It aligns the APK itself (no zipalign before it), writes a new file and refuses a debuggable APK:
     `& "D:\AndroidSdk\build-tools\36.0.0\apksigner.bat" sign --ks "<key folder>\ats-release.keystore" --ks-key-alias ats-release --debuggable-apk-permitted false --in "<download>\apk\release\app-release-unsigned.apk" --out "<download>\ats-<versionName>.apk"`
   - Check, by Claude (no password): `apksigner verify --print-certs -Werr` on the signed APK (the certificate is `CN=ATS Asset System`, not the debug key's `CN=Android Debug`); `zipalign -c -P 16 -v 4`; `aapt2 dump badging` (id, versionCode, versionName, not debuggable); the signed APK's SHA-256 (`Get-FileHash -Algorithm SHA256`). From the second release on, the certificate's SHA-256 must equal the first release's.
6. **Backup** on the phone with the build now installed: More, Back up now, Save. Note the Cash balance and each portfolio's cost on Overall. With a schema or format raise (section 3), keep this backup until the next release.
7. **Install** over the previous release: `& "$env:ANDROID_HOME\platform-tools\adb.exe" install -r <signed APK>` (C17, AC-35). A refusal stops here; nothing is uninstalled to make it fit.
8. **Smoke check** (AC-64), on the phone, no data entered: unlock; the Cash balance and each portfolio's cost equal the figures of step 6; one holding opens; a price update completes; a backup export completes.
9. **Record**, by you: a GitHub Release on the tag with the notes of section 5 (`gh release create v0.38.0 --verify-tag --title "0.38.0" --notes-file <notes file>`, or in the browser). `--verify-tag` stops the command when the tag is not on GitHub; without it, gh would create an unsigned tag on main (40 Deploy review, finding 1). The signed APK and mapping.txt are kept outside the repo, next to the key's backups (mapping.txt turns a release's renamed classes in a crash back into their names).
10. **AC-38 check** (every release; CR12, iteration 50), on the phone with the new release, after step 8. Its traffic part is not checked here: the code, the request tests and CI show it (spec AC-38, C34). Its result goes into the release's notes (section 5), added to the published record if step 9 is already done.
    - Before: the price key is saved in Settings (the restore checks tickers online; open item 66). Nothing else is entered in the app from the first backup until the restore, or the restore loses it.
    - Claude: `& "$env:ANDROID_HOME\platform-tools\adb.exe" devices` (the phone is listed); `& "$env:ANDROID_HOME\platform-tools\adb.exe" shell pm list packages -U app.ghghorg.atsassets`, and the uid read on the line of the exact id `app.ghghorg.atsassets` (the `.debug` id matches too); then, as one background command, `& "$env:ANDROID_HOME\platform-tools\adb.exe" logcat -c` followed by the live capture `& "$env:ANDROID_HOME\platform-tools\adb.exe" logcat -v time --uid=<uid> > <a file in the scratchpad>`, started before your first backup and stopped after your last one. A background command ends after 10 minutes: finish within it, or start a second capture before it ends.
    - You, on the phone: More, Back up now, Save; a buy and a sell in any portfolio, each with a note; More, Restore, that backup (it replaces all data, so the test trades are gone); unlock; the Cash balance and each portfolio's cost equal the figures before the buy; More, Back up now, Save (the restore reset the last-backup line).
    - Claude stops the capture; the file stays in the scratchpad, never the repo. Not a dump afterwards (`logcat -d`): the phone's `main` buffer holds 256 KiB for every app, and in 49 step 6's first run it had dropped the app's lines of the first five minutes while the dump's first line still looked early enough (49 step 6). The capture must run until after the last backup, and it holds no "chatty", "expire" or "dropped" notice.
    - You write the scan's terms into a file outside the repo, one per line: the buy's and the sell's ticker, quantity, total and note; each portfolio's name; the price key's last 4 characters as Settings shows them. Claude counts each term's matches in the log (plain text, ignoring case) and prints only the term's line number and its count, never the term or a log line; then the count of crash lines (`FATAL EXCEPTION`, `AndroidRuntime`), the message tags present by count, the error-level lines' tags, and a self-test: a tag the counts show as present must also be found by the same search.
    - Pass: every term count is 0, and no crash line, or a crash whose lines hold no term. If no crash occurs, the record says "no crash occurred". The log file and the terms file are deleted after the counts are recorded.

The first release (38c) adds the move of your data from the debug build once: backup, uninstall debug, install the release, restore (AC-36); its steps are in the 38c file.

## 3. Backup format and schema rule
From spec section 8, "Releases and the format version", and C22:
- A release that raises the backup format version (today 2, since 2.0.0; 1 in 0.38.0 to 1.4.1) or the database schema version (today 18, since 2.1.0; 17 in 2.0.0; 16 in 1.4.0 and 1.4.1; 15 in 1.1.0 to 1.3.0; 14 in 0.38.0 and 1.0.0) says so in its record.
- Before it is installed, a backup is exported with the release already on the phone (step 6), and that backup is kept until the next release, so a rollback can restore it.
- Room has no destructive fallback, so a release must open every earlier released schema version: the first release that raises the schema above the first release's (14) gets a migration test from 14, and each later one a test from every released version. 1.1.0 (42) was that first raise, to 15, with two tests from 14 (MigrationFrom14Test and MigrationFrom14HelperTest, 41). 1.4.0 (48) raised it to 16: MigrationFrom14Test opens a version 14 file with the app's builder, so it runs 14 to 16, and MigrationFrom15Test covers 15 to 16. 2.0.0 (51) raised it to 17: MigrationFrom16Test covers 16 to 17, and the three tests' second half opens the file with the app's builder, so 14, 15 and 16 each reach 17. 2.1.0 (52) raised it to 18: MigrationFrom17Test covers 17 to 18, and the earlier tests' second half reaches 18 the same way. The next raise needs tests from 14, 15, 16, 17 and 18.
- An older release refuses a newer backup format: after a format raise, a rollback can restore only a backup taken before the raise.

## 4. Rollback
When a release is broken on the phone. Entries made after the kept backup are lost and must be entered again (C22). Run one command at a time; each `adb` command asks.

1. Have the previous release's signed APK (kept next to the key's backups) and the backup taken before the broken release was installed (step 6).
2. If the broken release still opens: More, Back up now, Save, as a record of what will be lost (it may not restore into the older release if the format rose).
3. `& "$env:ANDROID_HOME\platform-tools\adb.exe" devices`: the phone is listed.
4. `& "$env:ANDROID_HOME\platform-tools\adb.exe" uninstall app.ghghorg.atsassets`. This deletes the app's data on the phone.
5. `& "$env:ANDROID_HOME\platform-tools\adb.exe" install <previous release's signed APK>`.
6. On the phone: set up the lock, More, Restore, the backup of item 1; unlock; the Cash balance and each portfolio's cost equal the figures noted before the broken release; enter the Finnhub key again in Settings, Prices.
7. Record the rollback in the broken release's GitHub Release notes, and open a change request for the fix.

Not a rollback: `adb install -r` of the older APK over the newer one. Android refuses it (`INSTALL_FAILED_VERSION_DOWNGRADE`, seen in section 6), and nothing should be done to force it.

## 5. Release notes template
```
## <versionName> (versionCode <n>)

- Commit: <full SHA of the tagged merge commit>
- Since <previous tag, or "the first release">: iterations <list>, change requests <list>
- Deploy review: <findings by severity, each with how it was handled; or "no finding">
- Schema version: <n> (<changed from m / unchanged>)
- Backup format version: <n> (<changed from m / unchanged>)
- Signed APK SHA-256: <hash>
- mapping.txt SHA-256: <hash>
- Smoke check (AC-64): <unlock / figures / holding / price update / backup export: each passed or not>
- AC-38 (step 10): <log read for uid <n> during backup, buy, sell, restore and backup; terms found: 0 of <m>; crash: none occurred / <what>; traffic part: CI run <id> green>>
- Rollback target: <previous tag and versionCode, or "none: the first release; the debug build's backup of <date>">
```

## 6. Rehearsal record (AC-66)
2026-11-21, 38b step 5, on the development app "ATS Dev" (`app.ghghorg.atsassets.debug`) with test data; your app (uid 10454) not touched:
1. The 47 APK kept outside build/ (`0.38.0-dev.47`, 44,619,614 bytes); your figures noted on ATS Dev 47 and a backup saved.
2. versionCode raised to 48 (`0.38.0-dev.48`, the same dex sizes), installed over 47 with `adb install -r`: Success.
3. On 48 a cash deposit of 12.34 ("rehearsal 48"); the Cash balance rose by 12.34.
4. `adb install -r` of 47 over 48: `INSTALL_FAILED_VERSION_DOWNGRADE: Downgrade detected: Update version code 47 is older than current 48`; 48 stayed installed (C22's downgrade refusal seen).
5. `adb uninstall app.ghghorg.atsassets.debug`: Success. `adb install` of 47: Success; the app got a new uid (10448, was 10446).
6. On 47: the lock set up, the backup of item 1 restored; the Cash balance and each portfolio's cost matched the noted figures; the rehearsal entry was gone.
