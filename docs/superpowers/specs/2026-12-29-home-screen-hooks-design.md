# The fork's changes out of HomeScreen.java: design

Written 2026-12-29.

## Intent

`HomeScreen.java` is where merges of a new FireFrame release hurt most. Taking over a release should cost little:
the fork's own code should live in classes of its own, and FireFrame's file should differ from the original only in
a few marked one-line calls.

## Goals

1. Merge FireFrame 1.5.0 first, on `v1_5_0_merge`, as its own commit. Where 1.5.0 does what the fork did (the top
   button remembered, the waiting overlay, the clock drawn only when it changes), take FireFrame's version.
2. A new `UaHome.java` holds what the fork still adds to the home screen: its apps in front of the dock, the TV's
   language and its 12/24-hour clock, and the caption of FireFrame's own one-step update.
3. `HomeScreen.java` keeps about five one-line calls to `UaHome`, each marked `// Ukrainian home`, besides the two
   lines marked `// App updates`. FireFrame's own code and its dock list stay as the original has them.
4. `docs/CONTRIBUTING.md` lists those lines, and `check-fork.sh` names each one a merge has lost. Its dock check reads
   `UaHome.java`.

## Non-goals

- Splitting FireFrame's own code into classes. Every later change of the original to moved code would conflict.
- The same work in `HomeService`, `L`, `SettingsPages` or `MainActivity`. They conflict in the merge too; that can
  follow later.

## Approaches

- **Split HomeScreen.java into smaller classes** (the idea as written): a shorter file, but the original's changes
  would land on code the fork moved. Dropped.
- **Fork code in its own class, one-line hooks** (picked): the pattern App updates and the payment hint already use,
  checked by `check-fork.sh`.
- **Hooks before the merge:** would move lines that 1.5.0 replaces. Dropped; the merge comes first.

## Left to the builder

The exact hook lines, the name of the marker, and how the dock list is joined to FireFrame's.
