# ROADMAP-KIMI

Coordinator roadmap for work on branch `kimi`. Scope is the whole Nox Android browser repository
(see `README.md`, `.github/workflows/check.yml`). Work lands on `kimi` only, one reviewed unit per
merge, with build/test/lint gates and a security-audit diff review recorded in `PROGRESS-KIMI.md`.

## Ground rules

- Preserve app identity: package `com.onlasdan.nox` / applicationId `com.onlasdan.nox.rbplux`,
  minSdk 31, targetSdk/compileSdk 37, arm64-v8a, debug signing config, release-key guard.
- Large changes (new dependency, removed feature, UI identity change) need a note here before
  implementation. New test-only files and internal refactors do not.
- Unit = one branch `kimi/<unit>` in its own worktree under `/root/nox-worktrees/<unit>`,
  created from current `kimi`, touching a disjoint set of files where possible.
- Gate per unit (serialized under `flock /tmp/nox-gate.lock`, `--no-daemon`):
  `assembleDebug`, `testDebugUnitTest`, `lintDebug`, `ktlintCheck`, `detekt`, and
  `minifyReleaseWithR8` (secretless release compile, matching CI).
- Every merge needs a security-audit diff review by a different subagent using the installed
  `security-audit` skill (`DIFF-REVIEW.md` + `diff-review/build-packet.cjs` + `gate.cjs`).

## Survey findings (baseline 2026-12-25)

- `kimi` was at `dfee65c`, identical to `master`; no prior `ROADMAP-KIMI.md`/`PROGRESS-KIMI.md`.
- CI (`check.yml`): `assembleDebug`, `minifyReleaseWithR8`, `lintDebug`, `ktlintCheck`, `detekt`.
  Unit tests are not in CI; we add `testDebugUnitTest` as part of our stricter gate.
- No `.gitignore` existed. Build outputs, `local.properties`, and `debug.keystore` would show as
  untracked and could be auto-committed. Fixed in W6-01.
- `README.md` "Known Limitations" is stale relative to merged work: HTTPS-only now exists
  (opt-in, wave 5), Netscape HTML bookmark import/export and history JSON/CSV export exist
  (wave 4/5), recently closed tabs, downloads search/sort/actions, ad-block filter config
  transfer, translation privacy disclosure.
- History export exists (`HistoryExportFormatter`) but there is no history import path.
- Several pure-logic modules have no direct tests: `UrlHelper`, `RemoveParamStripper`,
  `RuleMatcher`, `PasswordCrypto`, `PasswordCsvImporter`, `SearchSuggestionService`,
  `DnsOverHttpsResolver`, `LocalDohProxyServer`, `HtmlEntities`, `CsvRecordParser`.
- 516 main Kotlin files, 102 test files; tests run under Robolectric/JUnit.

## Waves

### Wave 6 — documentation, hygiene, baseline tests, history import core

- [x] **W6-01 Repo hygiene**: add `.gitignore` for Gradle/Android outputs, IDE files,
  `local.properties`, and keystore files; keep local build prerequisites untracked.
- [x] **W6-02 README accuracy refresh**: update feature descriptions and Known Limitations to
  match merged behavior (HTTPS-only opt-in, bookmark HTML import/export, history export,
  recently closed tabs, downloads actions, filter config transfer, translation disclosure).
  Disjoint file: `README.md`. Merged as `fb15e45`.
- [x] **W6-03 UrlHelper unit tests**: cover address resolution (URL vs search, protocol schemes,
  IPv4/domain/localhost, whitespace), `extractDomain`, search engine selection/custom engines,
  shortcut suggestion targets, timestamp formatting. New test file(s) only. Merged `c8d6a84`.
- [x] **W6-04 RemoveParamStripper + RuleMatcher unit tests**: cover host/substring matching,
  exceptions, regex params, query rebuild preserving multi-values, host set matching. New test
  file(s) only. Merged `df4b4b7`.
- [x] **W6-05 History import core**: parser/validator for Nox history export JSON and CSV
  (`title,url,domain,visitedAt`), with bounds on entry counts/field lengths, URL scheme allowlist
  (http/https), safe handling of spreadsheet-escaped cells, malformed input rejection, and
  deterministic tests. New files + tests only; no UI wiring in this unit. Merged `f1a9eea`.
- [x] **W6-06 PasswordCrypto + PasswordCsvImporter unit tests**: round-trip encryption/decryption,
  tamper/wrong-key handling, CSV import bounds and header validation. New test file(s) only.
  Merged `d24fd52`.

### Wave 7 — history import wiring, further hardening, accessibility

- [x] **W7-01 History import UI wiring**: expose history import (JSON/CSV) in the History screen
  with file picker, ID/EN strings, additive dedupe/update into history store, tests. Depends on
  W6-05. Merged `277d018`.
- [x] **W7-02 SearchSuggestionService + HtmlEntities unit tests** (pure logic hardening).
  Merged `d840f48`.
- [ ] **W7-05 Password CSV import hardening** (`f5c716f`): apply consistent formula-guard
  decoding to three-column imports, enforce http/https URL allowlist via
  `sanitizeImportedBookmarkUrl`, exact normalized header-row matching, update/add tests.
  Security review PASS (0 findings); local full gate pending.
- [ ] **W7-06 CI runs unit tests** (`1286f31`): add `./gradlew testDebugUnitTest` steps to
  `.github/workflows/check.yml` and `ci.yml`, align README command. Security review PASS
  (0 findings); gate pending.
- [ ] **W7-07 Localhost/IPv4 address resolution fix** (`0433ab2`): keep bare localhost and IPv4
  inputs on `http://` with port/path instead of `URLUtil.guessUrl` expanding localhost to
  `www.localhost.com`; case-insensitive localhost regex; regression tests. Security review PASS
  (0 findings); gate pending.
- [ ] **W7-03 DoH resolver/proxy validation hardening + tests**: review policy for custom DoH
  URLs, response size limits, timeouts; add tests for malformed/oversized responses. Changes
  justified as security hardening of network boundary.
- [ ] **W7-04 Accessibility labels audit**: verify icon-only controls in browser chrome, dialogs,
  and lists have content descriptions or state descriptions; fix gaps in ID/EN strings and add
  tests for label mapping where pure.
- [ ] **W7-05 Full security-audit discovery pass** (read-only unit review or focused audit of
  WebView/backup/WebDAV/password/network code), produce prioritized findings and fix top
  confirmed issues as separate units.

### Wave 8+ — discovered work

- [ ] Extend with next highest-value features/fixes found during waves 6-7 (e.g., additional
  import/export completeness, settings search coverage, UI/UX gaps, performance of startup/DB,
  remaining test gaps). Add items here before starting them.

## Parked / blocked

- Colab offload: **authorized** (1 CPU session `nox-gate-1`, operated by Marley's sandbox).
  We cannot invoke it directly. To request a gate on a specific commit, add
  `COLAB-GATE-REQUEST: <commit>` to `PROGRESS-KIMI.md` and keep working; Marley reports back.
  Keep local gates under `/tmp/nox-gate.lock` serialization meanwhile and never block on Colab.
- Git ref constraint: branch `kimi` already exists, and git rejects `refs/heads/kimi/<unit>` while
  `refs/heads/kimi` exists (directory/file ref conflict). Unit branches therefore use
  `kimi-<unit>` (same naming, dash instead of slash) and are deleted after merge. Recorded here
  because the mission wording asked for `kimi/<unit>`.
