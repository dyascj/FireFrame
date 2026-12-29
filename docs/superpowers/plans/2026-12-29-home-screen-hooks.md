# The fork's changes out of HomeScreen.java: implementation plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Take over FireFrame 1.5.0, then leave `HomeScreen.java` differing from the original only in marked one-line calls.

**Architecture:** A merge commit of `upstream/main` (1.5.0) on `v1_5_0_merge`. Then the fork's dock goes to `UaApps`
(plain Java, tested), and its Android-only home-screen code to a new `UaHome`. `HomeScreen.java` calls them in lines
marked `// Ukrainian home`, which `check-fork.sh` checks.

**Tech Stack:** Java (no Gradle; `build.sh`), POSIX sh checks.

**Spec:** `docs/superpowers/specs/2026-12-29-home-screen-hooks-design.md`

## Global Constraints

- `versionCode` = FireFrame's code × 100 + the fork's release (1.5.0.1 → 1501, if FireFrame 1.5.0 is code 15).
- Placeholders such as `%1$s` and `$(pn)` stay unchanged in translations.
- `sh test.sh` prints `All checks passed`; `./check-fork.sh` prints `The fork's identity is in order.`
- Commit messages: no mention of AI or a co-author.

## Review Focus

- A dock app in both lists (YouTube) shows once, in the fork's place: `UaApps.dock` test.
- 1.5.0's new texts (Inputs tile, French, Fire OS check) have Ukrainian ones in `Uk.java`: `test.sh` lists missing ones.
- A merge that drops one hook line: `check-fork.sh` names it.
- The 12/24-hour clock and the language still follow the TV, not English: `L.tv` set in both places of `HomeScreen`.
- FireFrame's own update still shows *Confirm on the TV* when Android asks.

---

### Task 1: Merge FireFrame 1.5.0

**Files:** whatever conflicts (`README.md`, `AndroidManifest.xml`, `HomeScreen`, `HomeService`, `L`, `MainActivity`, `SettingsPages`, ...).

- [ ] `git merge upstream/main`; resolve each conflict keeping the fork's identity and features, and FireFrame's
  version where it now does what the fork did.
- [ ] `sh test.sh`: add Ukrainian texts it lists as missing. `./check-fork.sh`: fix what it names. `sh build.sh` builds.
- [ ] Commit the merge.

### Task 2: The dock in UaApps

**Interfaces:** Produces `static final String[] UaApps.DOCK` and `static String[] UaApps.dock(String[] fireframe)`:
the fork's apps, then FireFrame's, without repeats.

- [ ] Test in `UaAppsTests`: `dock(new String[]{"com.netflix.ninja", "com.amazon.firetv.youtube"})` starts with
  megogo, kyivstar, sweet, firetv.youtube, youtube.tv, cloud9, then netflix, and has firetv.youtube once.
- [ ] Implement; `HomeScreen.dockApps` iterates `UaApps.dock(DEFAULT_DOCK)` (`// Ukrainian home`); `DEFAULT_DOCK`
  back to FireFrame's list. `check-fork.sh` reads the dock from `UaApps.java`.

### Task 3: UaHome and the hooks

**Interfaces:** `static Locale UaHome.tvLanguage()`, `static boolean UaHome.tv24Hours(Context)`,
`static void UaHome.installUpdate(HomeScreen, String version)`.

- [ ] Move `tvLanguage`, `tv24Hours` and the update action's body from `HomeScreen` to `UaHome`; one marked call each.
- [ ] `check-fork.sh` checks each marked line once; `docs/CONTRIBUTING.md` gets their table; README's file table names `UaHome.java`.
- [ ] `git diff upstream/main -- app/src/com/fireframe/home/HomeScreen.java` shows only marked lines.

### Task 4: Release

- [ ] Raise `versionName` / `versionCode`; `sh test.sh`, `./check-fork.sh`, `sh build.sh`; commit.
