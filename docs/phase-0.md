# Phase 0 — The app opens on a Board, and nothing of the template is left in it

Sequence lives in [`PLAN.md`](PLAN.md); the live worklist lives in [`DOD.md`](DOD.md). This phase
relies on ADR-0001 (the schema gate), ADR-0009 (board units, Room for Boards and Notes) and ADR-0010
(no confirmation, undo instead), and amends ADR-0002, 0003, 0005 and 0007. [`CONTEXT.md`](../CONTEXT.md)
is owed no new term — Board, Note and Colour were already there — only the Tip row's "once per
install", which this phase makes honest.

**What closing this phase means.** Today the app is the template: an Items list, photos, reminders, a
backup screen. After this phase it opens on one Board, the Board shows its Notes where they lie, and
Settings is one tap away in the Board's top bar. Asked of a device: a fresh install lands on a screen
titled *My board* with no Items tab, no notification permission and no backup screen anywhere, and
the bundle carries three permissions.

**`PLAN.md`'s paragraph is right, but split across two branches.** The palette and the launcher mark
are a design question put to the owner, and they are built on their own branch beside this one. This
file covers everything else in the paragraph; the phase closes when both have merged.

---

## 0. What this phase inherits

- **The template's modules, every one of them wired in.** `docs/optional-modules.md` lists what each
  module reaches, including the five places around the code no compiler points at. That list was
  followed module by module; what it did not anticipate is recorded below.
- **A database that is still disposable** (ADR-0001). Nothing has been installed from Play, so
  schema 1 is rewritten in place rather than migrated: no `MIGRATION_1_2`, no version bump.
  ⚠ The launch gate compares **version numbers only**, so a development install still holding the
  template's schema 1 (`items`) passes the gate and Room then refuses the file on an identity-hash
  mismatch. Only phones that ran a template build have one: uninstall the debug build once.
- **A tip whose ask counted Items.** It has to move, and its measure of use has to change with it.
- **A *Restore to default* behind an `AlertDialog`**, which ADR-0010 forbids.

## What is in, and what is deliberately not

**In:** the strip; schema 1 with every column phases 1 to 3 need; the default Board, opened on first
start and remembered after; the Board rendering its Notes read-only at their positions; Settings
reached from the Board's top bar; *Restore to default* made immediate with *Undo*; the tip's ask on
the Board; the backup agent reduced to a WAL checkpoint; the scripts and documents the strip makes
wrong.

**Not in, and each with a reason rather than a phase:**

- **Adding, editing, moving or deleting Notes.** That is the Chain (ADR-0008), which is the whole of
  phase 1 and has its own readings. A half-built add button here would be tested twice.
- **Pan and zoom gestures.** ADR-0009's gesture table is phase 2's, with its own risk. The Board
  stores and honours a pan and zoom; nothing here changes them.
- **The Colour values.** ADR-0009 owns them and phase 2 builds the swatches. Here each Colour maps to
  a stand-in role of the Material scheme in one function (`ui/board/NoteColours.kt`), so phase 2
  changes one file.
- **The Board list.** Phase 3. The schema already holds as many Boards as the user makes.

**The tempting one: an empty-state hint on the Board** ("Tap anywhere to add a Note"). It reads like
free polish, but it promises a gesture this build does not have. It belongs to phase 1, beside the
gesture it describes.

---

## Checkpoints

Each checkpoint leaves the app building, testing and linting clean, with English and Polish complete.

| | Checkpoint | Merges | Depends on |
| --- | --- | --- | --- |
| **A** | **The strip** — Items, photos, reminders and WorkManager, the backup screens and sharing out | `refactor:`, not breaking: nothing shipped had them | — |
| **B** | **Schema 1 and the Board** — entities, DAOs, the repository, the default Board, the read-only surface, the purge at start | `feat:` | A |
| **C** | ***Restore to default* with Undo** | `feat:` | A |
| **D** | **The tip's ask on the Board** | `feat:` | B |
| **E** | **Scripts and documents** — SCENES, the allowlist, the ADR amendments, the policy pair | `docs:` / `chore:` | A–D |

There is no gate: nothing in this phase depends on a platform behaviour nobody has measured. The one
reading that could have surprised — whether the Undo state survives the Activity being recreated by
the language reset — was taken on the emulator (R5) rather than argued.

---

## 1. The strip

Followed `optional-modules.md` per module, deleting resources in every language.

| Module | Went | Stayed, and why |
| --- | --- | --- |
| Placeholder domain | `ui/items/`, `ItemEntity`, `ItemDao`, `ItemRepository`, the Items route and tab, `tab_items`, `item_*`, `items_*`, `action_save/edit/delete/cancel`, `ItemDaoTest` | The debug seeding seam, pointed at Notes (`SampleData`, `SeedReceiver`, Settings' debug rows) |
| Photos | `media/MediaFiles.kt` and its test, the `FileProvider`, `file_paths.xml`, Coil, ExifInterface | — |
| Reminders and WorkManager | all of `work/`, `ReminderChannelsTest`, `ic_notification.xml`, `raw/keep.xml`, the receivers, the startup `tools:node="remove"`, the `com.miui.securitycenter` query, `Configuration.Provider`, `settings_reminders*`, `channel_*`, `remindersEnabled`, `doze-capture.sh`, `device-gate.py`'s alarm, channel and reboot readings | `device-gate.py`'s autostart half, for the debug seed receiver on HyperOS |
| Backup export and restore | `data/backup/`, `ui/backup/`, `backup_*`, `backupFolderUri`, `upgrade-diff.py`, the Backup route and row | `AppBackupAgent`, reduced (section 6) |
| Sharing a file | `Share.kt`, `ShareBook.kt`, both share tests, `ManifestWiringTest`, the `SEND` queries, `revokeUnpickedShare()` | The mail, Play and browser queries, which Help and feedback uses |
| Background schema guard | `data/BackgroundSchemaGuard.kt` | The launch gate and `SchemaGate.kt` unchanged: no background entry point opens Room any more |

**Kept whole:** Room and the schema gate, the tip, Settings, the language switcher, Help and
feedback, the licences screens.

**What the module list did not say.** `Context.inAppLanguage()` existed only for strings built by a
worker, and went with the workers. The bottom navigation bar went with the Items tab: with one root,
Settings is a pushed screen with a back arrow, reached from the Board's top bar, and
`MainNavigation` lost its outer `Scaffold`.

## 2. Schema 1

Version **1**, rewritten in place (section 0). Every column phases 1 to 3 need is here, so those
phases add screens rather than migrations.

**`boards`** — `id` TEXT primary key (a UUID); `name` TEXT, empty for a Board nobody has named;
`panX`, `panY` REAL, the board-unit point at the top-left of the visible area; `zoom` REAL, 1 by
default; `createdAt` INTEGER epoch millis; `deletedAt` INTEGER, null unless soft-deleted.

**`notes`** — `id` TEXT primary key; `boardId` TEXT, a foreign key onto `boards.id` with
`ON DELETE CASCADE` and its own index; `text` TEXT; `x`, `y` REAL in board units; `stackOrder`
INTEGER, higher drawn later; `colour` TEXT, a `NoteColour` stored by name (`YELLOW`, `ORANGE`, `PINK`,
`GREEN`, `BLUE`, `GREY`; `YELLOW` by default); `createdAt`, `updatedAt` INTEGER epoch millis;
`deletedAt` INTEGER, nullable.

Decided here, and why:

- **UUID text ids**, the template's convention: a Board restored onto a phone that already has
  Boards never collides.
- **An empty name rather than a stored default.** The top bar shows `board_name_default` (*My board*,
  *Moja tablica*) for an empty name, in whatever language the app is in at the time. A stored default
  would freeze the language of the day the Board was made. Phase 3's in-place naming writes over it.
- **Timestamps made at millisecond precision** (`storedNow()`), the precision the column keeps, so a
  row reads back equal to the one written.
- **DAOs return `Flow`** for everything a screen shows: the Board, its Notes in stacking order, and
  the live Note count the tip reads.

`app/schemas/app.brainstorm.data.AppDatabase/1.json` is re-exported. `schema-gate.py` reads
*schema unchanged at 1*; `SchemaGateTest`'s "schema 1 has nothing to migrate from" stays true; and
`MigrationTest` still proves the exported JSON is readable on a device, with its worked example now
written against `boards`.

## 3. Which Board opens

`BoardRepository.boardToOpen()`, behind a mutex so two callers at first start make one Board:

1. the Board whose id is in `AppPreferences.lastBoardId`, if it exists and is not deleted;
2. else the oldest live Board;
3. else a new default Board.

Whichever it is, its id is written back. **The last-used id is a plain preference key**
(`last_board_id`), not a column: it is state about this phone's session, not about the Board, and a
stale one falls through to rule 2 rather than failing. It is in `Keys.KEPT`, so *Restore to default*
leaves it alone, and Auto Backup carries it with the database it points into.

## 4. Purging at start

ADR-0010: a row still marked deleted at the next start missed its undo window. `MainApplication`
calls `BoardRepository.purgeDeleted()` once the launch gate has passed: in one transaction, every Note
with a `deletedAt` or on a Board with one, then every Board with one. Nothing deletes yet; phase 1 is
the first to set `deletedAt`, and finds the purge already proven (R6).

## 5. *Restore to default*, at once, with Undo

The row resets immediately and a snackbar offers *Undo* (ADR-0010). Two facts shape it:

- `AppPreferences.restoreDefaults()` **removes keys without reading them**, so the old values are
  read first: `settingsSnapshot()` takes the store as it stands, unset keys included, and
  `restoreSettings()` puts each `Keys.SETTINGS` key back exactly — set if it was set, absent if it was
  absent.
- `setAppLanguage(null)` **recreates the Activity**, so the old language is read first
  (`currentAppLanguage()`), and the pending undo lives in `SettingsViewModel`, which survives the
  recreation, not in the composition, which does not.

| Moment | Preferences | Language | Snackbar |
| --- | --- | --- | --- |
| Tap *Restore default settings* | snapshot taken, then the settings keys removed | old one held, then reset to the phone's | shown |
| The Activity is recreated, or the language changes under it | — | — | shown again, in the new language (keyed on its message) |
| *Undo* | the snapshot put back | the held one applied | gone, nothing pending |
| Timeout, swipe, Back | — | — | gone; the reset stands |

The theme's window half is reapplied after both the reset and the undo (`theme/NightMode.kt`).

**Copy:** `settings_restore_hint` *Theme, colours and language*; `settings_restored` *Settings
restored to default*; `action_undo` *Undo*.

## 6. The backup agent

`AppBackupAgent.onFullBackup` checkpoints the WAL into `brainstorm.db` (`data/WalCheckpoint.kt`,
`TRUNCATE`) and then calls `super.onFullBackup`, which backs up the platform's default file set:
the database and the preferences store. `backup_rules.xml` (Android 11 and below) and
`data_extraction_rules.xml` (12 and up) exclude the `-wal` and `-shm` sidecars, which the checkpoint
has already emptied. There is no staging copy and no install-on-restore step. ADR-0005's amendment
records this.

## 7. The tip's ask on the Board

`tipAskDue(asked, notes, installedAt, now)`: not answered, **at least 30 live Notes on the device**
across every Board, **and 30 days** since `firstInstallTime`. Both conditions stay: 30 Notes can be a
single afternoon, and the ask is for someone who has come back to the app. The count is read from the
database rather than kept as a counter, so phase 1 owes it nothing. The card sits at the bottom of the
Board, never over the top bar, and only where Play returns products.

**"Once per install" was not true any more, so it is not said.** The answer is a preference and Auto
Backup now carries the preference store: a user restored onto a new phone is not asked again. A new
install without a restore is asked once more, after its own 30 days. The copy says *the app will not
ask again*, without *on this phone*.

**Copy:** `board_tip_ask_title` *This app is free, and stays free*; `board_tip_ask_body` *If it is
useful to you, you can leave the developer a tip. It unlocks nothing, and the app will not ask
again.*; `board_tip_ask_accept` *Leave a tip*; `board_tip_ask_decline` *No thanks*.

---

## Tests

- **`BoardViewportTest`** — board units to screen and back is the identity at every zoom from 0.25×
  to 2×, and the pan point sits at the top-left. ADR-0009 gives this test to phase 2; it arrives here
  because the read-only Board already draws through the transform. Fails towards Notes drawn
  somewhere other than where they are stored.
- **`TipAskTest`** — due at 30 Notes and 30 days, not one Note or one millisecond short, never once
  answered. Fails towards asking a first-day user.
- **`AppPreferencesTest`** — *Restore to default* keeps the last Board and the tip's answer, and an
  undo puts back what was set and leaves unset what was not. Fails towards an undo that writes a
  default to disk, which a later version could then not change.
- **`BoardRepositoryTest`** (instrumented) — one default Board however often the app opens, a stale
  last Board falling back to the oldest, the purge taking soft-deleted Notes and Boards and the Notes
  on them while keeping the rest, Notes back in stacking order with their Colour. The CI instrumented
  job would refuse a run with no tests; this and `MigrationTest` are what it runs.

## Documents this phase amends

- ADR-0002, 0003, 0005, 0007: dated amendments, appended.
- `privacy-policy.md` and `play-app-content.md`, together: photos, camera, notifications, exported
  backups and the WorkManager permissions gone; Auto Backup's contents named.
- `CLAUDE.md`: the stack table, the house rules about media, the layout block.
- `CONTEXT.md`: the Tip row.
- `README.md`: the status line.
- `DOD.md`: the strip, the placeholder domain, SCENES and the tip's keep-or-delete ticked.
- `scripts/aab-permissions.py`: EXPECTED down to three rows; `POST_NOTIFICATIONS` forbidden.
- `scripts/edge-to-edge.py`: SCENES, the home check and the seed walk; `screenshots.py`'s examples.

## Known gaps, deliberately

- **The Colour stand-ins do not look like their names.** `YELLOW` is the scheme's tertiary container,
  which is pink in the template palette. Phase 2 gives each Colour its ADR-0009 value; until then
  the six only need to be told apart.
- **The language does not travel with Auto Backup.** It is held by the platform, not the preference
  store (ADR-0004). A restored phone opens in its own language until the user picks one.
- **The snackbar restarts its full duration when the language reset recreates the screen.** It is the
  same undo, shown again; the cost is a few more seconds of an offer, not a lost one.
- **The four `aab-*.py` checks were read on a release-shaped debug bundle, not a `bundleRelease`.**
  A release bundle refuses to build without the upload key, which is phase P's. `DOD.md` keeps the
  item open for the release bundle.

## Readings

Taken 2026-11-11 on the `pixel-api36` emulator started for this phase (`emulator-5640`), with
`ANDROID_SERIAL=emulator-5640`. A debug build, on an emulator with no earlier build of the app.

| # | Reading | Command | Result |
| --- | --- | --- | --- |
| R1 | A fresh install opens on the default Board | `adb install -r -t app/build/outputs/apk/debug/app-debug.apk`, `adb shell am start -W -n com.maksforge.brainstorm.debug/app.brainstorm.MainActivity`, `adb exec-out screencap -p` | **Top bar *My board* and the Settings icon over an empty surface; no crash in logcat** |
| R2 | Seeded Notes render at their positions, light and dark | `adb shell am broadcast -n com.maksforge.brainstorm.debug/app.brainstorm.debug.SeedReceiver -f 0x00000020 --es variant '""'`, then `adb shell cmd uimode night yes` | **`result=0, data="seeded"`; six Notes in their places and colours in both themes; `FATAL EXCEPTION` count 0** |
| R3 | Settings opens from the Board | tap the Settings icon (uiautomator dump, `input tap`) | **Settings with a back arrow; no Reminders, no Backup row** |
| R4 | *Restore to default* resets at once | with Polish and Dark chosen: `cmd locale get-app-locales …` and the preference file before and after the tap | **before `[pl]`, `theme_mode DARK`; after `[]`, no `theme_mode`; snackbar *Settings restored to default / Undo*, no dialog** |
| R5 | *Undo* puts the language and theme back across the recreation | tap *Undo* within the snackbar, then the same two reads | **`[pl]`, `theme_mode DARK`; Settings in Polish, dark** |
| R6 | A Note still marked deleted at start is purged | pull `brainstorm.db` with its `-wal`, `UPDATE notes SET deletedAt = 1 WHERE text = 'Budget'` on the host, push it back, start the app, pull again | **6 Notes before, 5 after, *Budget* gone, none left marked** |
| R7 | Auto Backup carries the database and preferences, without the sidecars | `bmgr enable true`, `bmgr transport com.android.localtransport/.LocalTransport`, `bmgr backupnow …`, `pm clear …`, `bmgr restore 1 …`, `run-as … ls -l databases files/datastore` | **backup `Success`; after restore `brainstorm.db` with no `-wal`/`-shm`, the preference file with `theme_mode DARK` and the last Board id; the Board reopened with its 5 Notes** |
| R8 | The instrumented tests pass on a device | `./gradlew connectedDebugAndroidTest` | **5 tests, 0 failures** |
| R9 | The artifact carries exactly the expected permissions | `./gradlew bundleDebug -PreleaseShapedDebug`, then `python3 scripts/aab-permissions.py app/build/outputs/bundle/debug/app-debug.aab` (and `aab-locale`, `aab-reflection`, `aab-version`) | **3 permissions, all accounted for; none of the 7 forbidden; `pl` complete; 4 reflected classes present; versionCode matches** |

`bmgr` was enabled and switched to the local transport on the phase's own emulator only, started
`-read-only`, so the AVD itself is unchanged.
