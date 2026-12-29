# Repository Workflow & Release Rules (`AGENTS.md`)

Rules for every update to **Pixel Budget App** (`com.folio.app`, GitHub repo: `https://github.com/VinujaHerath/Pixel-Funds`).

## Mandatory Release & GitHub Sync Checklist

Every time the app is updated (new feature, UI/UX change, bug fix, or refactor):

1. **Increment Version**
   - Bump `versionCode` by `+1` and `versionName` in `0.0.x` format inside `app/build.gradle.kts`.
   - Do **not** bump to `1.0.0` until the user explicitly confirms nothing is left to fix.
2. **Keep Stable App Identity**
   - Keep `applicationId = "com.folio.app"` (preserves in-place upgrades and user data on devices).
   - Keep support email `herathvinuja@gmail.com`.
3. **Update Documentation for Visitors**
   - Update `CHANGELOG.md` with a concise, factual entry under the new version (`[0.0.x] — versionCode = N`).
   - Update `README.md` whenever user-facing features, supported formats, tech stack versions, project structure, or build instructions change.
   - Update `DESIGN.md` whenever colors, typography, layout patterns, icons, or motion tokens change.
4. **Verify Build & Tests**
   - Run `.\gradlew.bat testDebugUnitTest --no-daemon --console=plain` and verify **all unit tests pass with 0 failures and 0 errors**.
   - Build release APK (`.\gradlew.bat assembleRelease --no-daemon --console=plain`) when installing onto a phone or cutting a release.
5. **Privacy & Secret Hygiene (Public Repo)**
   - Never commit `local.properties`, keystores (`*.jks`, `*.keystore`, `key.properties`), APKs/AABs, build outputs (`build/`, `app/build/`, `.gradle/`, `.kotlin/`), or real personal financial exports/names/balances.
   - Use generic synthetic fixtures in tests and UI placeholders.
6. **Commit & Push to GitHub**
   - Review `git status` and staged diff, commit with a clear conventional commit message (`feat:`, `fix:`, `refactor:`, `docs:`, etc.) mentioning the new version when bumped, and run `git push origin main` (never force-push).
   - Report the commit link, version, test count, and a plain summary of what changed.
