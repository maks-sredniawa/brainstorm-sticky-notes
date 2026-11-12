# Phase 1 — A run of ideas is typing and Enter, on the Board itself

Sequence lives in [`PLAN.md`](PLAN.md); the live worklist lives in [`DOD.md`](DOD.md). This phase
builds ADR-0008 (the Chain) and the deletion half of ADR-0010 (undo instead of asking), on the
surface and board units of ADR-0009. It amends ADR-0008 once the gate's verdict is in.
[`CONTEXT.md`](../CONTEXT.md) is owed one term, **editing row**: three ADRs and this file use it, and
the code will name it.

**What closing this phase means.** Today the Board shows Notes that only the debug seeder can make.
After this phase a tap on the Board, or `+`, puts a Note there with the keyboard up. Enter keeps
opening the next Note beside it. A tap on a Note edits it, and a Note can be deleted, with *Undo*.
Asked of a device: twenty Notes typed in one run on each emulator and keyboard below, with the
keyboard never hidden between Notes, no window but the Board's at any point, and every Note in the
database with the text that was typed.

**`PLAN.md`'s paragraph took two changes, both applied.** "Zooms to at least 1× while a Note is
typed" (ADR-0008) moved to phase 2 with the pinch that makes it reachable, since nothing before then
can set a zoom other than 1. And the readings gained an API 26 emulator, because how the Chain
notices the keyboard going depends on what Compose sees below API 30 (sections 1 and 5).

---

## 0. What this phase inherits

- **A window that pads itself for the keyboard.** `MainActivity` sets `decorFitsSystemWindows = false`
  and, from API 30, `SOFT_INPUT_ADJUST_NOTHING`. `Modifier.imePadding()` in `Navigation.kt` shrinks
  the content above the keyboard. Below API 30 the activity's `adjustResize` is what makes the
  keyboard arrive as an inset. Phase 0 had that attribute on `<application>`, where Android ignores
  it, so below API 30 the window panned and Compose never saw the keyboard. The gate found and fixed
  it (section 1). **The Board's box now ends at the top of the keyboard on every supported version**,
  so "above the keyboard" means "inside the Board's box".
- **Schema 1 with every column this phase writes**: a Note's text, position, stacking order and
  `deletedAt`. No migration.
- **The purge at start (phase 0, R6)**, which already removes a soft-deleted row that missed its undo
  window. This phase is the first to set `deletedAt`.
- **`BoardViewport`**, the board-unit transform with its round-trip test. The Board's pan and zoom are
  stored but nothing changes them yet.
- **A read-only `NoteCard`**: 160 dp wide, at most 240 dp tall, text ellipsised.
- **The empty-state hint phase 0 refused**, because it would have promised a gesture that build did
  not have. It belongs here, beside that gesture.

## What is in, and what is deliberately not

**In:** tap on empty Board, and `+`, each place a Note with the keyboard up; typing on the Note
itself; Enter commits and opens the next Note in the Chain's next free Slot; Back or a hidden keyboard
ends the Chain; every keystroke saved; the Board pans so the typed Note and its editing row sit above
the keyboard; tap a Note to edit it; delete from the editing row, or by clearing a Note and leaving
it, with *Undo*; the empty-state hint; the readings, scenes and documents that go with them.

**Not in, and each with a reason rather than a phase:**

- **Zoom to 1× while typing.** Nothing can set a zoom other than 1 until phase 2's pinch, so the code
  could not be exercised by any reading here.
- **Panning by hand, and saving the pan.** The pan gesture is phase 2's (ADR-0009), with its gesture
  arbitration. The auto-pan here lives in memory and is not written to the Board. Saving a pan the
  user cannot undo would reopen the Board somewhere they cannot get back from.
- **Colour swatches in the editing row.** ADR-0009 gives them to phase 2. The row ships with delete
  only.
- **Moving a Note to the front when it is edited.** A Note's stacking order changes when it is
  dragged (phase 2), not when it is typed in.

**The tempting one: an "end of Chain" key or button** ("Done"). It looks like a clearer way out than
Back, but it is a second control for what Back and the keyboard's own hide key already do, and it is
a piece of permanent UI on the bare Board ADR-0008 argued for. If the readings show people cannot
find the way out, that is an ADR-0008 conversation, not an addition here.

---

## Checkpoints

Each checkpoint leaves the app building, testing and linting clean, with English and Polish complete.

| | Checkpoint | Merges | Depends on |
| --- | --- | --- | --- |
| **A** | **The gate: does the keyboard stay up from one Note to the next?** | the debug probe, and the `fix:` that moves `adjustResize` onto the activity (section 1); the verdict is a reading | — |
| **B** | **Placement and the Chain's rules**: the pure Slot functions, the Chain state machine, the DAO writes, with their tests | `feat:` | A |
| **C** | **The Chain on the Board**: tap, type, Enter, Back, a hidden keyboard, every keystroke saved, the auto-pan | `feat:` | B |
| **D** | **`+` and the empty-state hint** | `feat:` | C |
| **E** | **Editing and deleting with Undo** | `feat:` | C |
| **F** | **Scripts and documents**: the edge-to-edge scenes, the ADR-0008 amendment, `CONTEXT.md`, `DOD.md`, the release notes | `docs:` / `chore:` | B–E |

**The gate goes first** because its answer picks the editor's whole shape (section 1). If it came
second, C would be written on a guess and might have to be written again.

B is pure code with no screen, because both of its halves have tests that do not need a device: Slot
placement, and what each event does to a Chain. C is then wiring and pixels, read on the emulators.
D and E both depend only on C, and can be built in either order.

---

## 1. The gate: does the keyboard stay up from one Note to the next?

### The question, in the form that can be measured

When Enter commits a Note and the next one opens, **is the soft keyboard ever hidden, even for a
frame?** Read with Gboard on `pixel-api36`, `small-api30` and `urgent-api26`, and with the AOSP
keyboard on `aosp-api32`, the only image here that carries it. Ten Enters in a row, with each
candidate editor below.

There are two ways to build the editor, and the question decides between them:

- **The travelling editor.** One text field for the whole Board. When the Chain moves on, the field's
  text is cleared and it is drawn at the next Note's place. Focus and the keyboard's connection never
  change hands.
- **A field per Note.** Each Note being typed is its own text field. Enter moves focus to the next
  Note's field, which has just been composed.

The travelling editor is preferred because nothing in it ever hands focus over. The open question
is whether replacing its whole text makes a keyboard restart its input, and whether a restart shows
as a hide and a show.

**A second question, on `urgent-api26`: does Compose see the keyboard below API 30?** The probe logs
`WindowInsets.isImeVisible` and the keyboard's bottom inset at each show and hide there. The answer picks
section 5's signal below API 30, and is recorded with the verdict.

### The apparatus

`app/src/debug/…/ui/board/ImeProbe.kt` logs to logcat under the tag `ImeProbe`, on every API, what
Compose itself sees: `WindowInsets.isImeVisible`, the keyboard's bottom inset, the inset animation's
source and target, and every change of the Board box's size. It reads Compose's insets rather than
setting its own `ViewCompat.setWindowInsetsAnimationCallback`, because Compose registers that
callback on the same view and a second one would replace it and break `imePadding()`.
`app/src/release/` has the no-op half (`CLAUDE.md`: developer-only surface lives in `debug/`). The
probe stays after the gate, because readings R1 and R3 use it.

Read with `adb logcat -s ImeProbe`, ten rounds of `adb shell input text` and a tap on the keyboard's
own action key (`adb shell input tap` at the key, located from a screenshot of each keyboard on each
emulator and named in the reading), and `adb shell screenrecord` as a cross-check for a hide that
never reaches Compose's insets. The action key is what a user presses, and it reaches the editor as a keyboard
action, the path whose focus and restart behaviour the verdict is about. `adb shell input keyevent
KEYCODE_ENTER` is a hardware key that arrives as a typed newline and exercises only the newline
fallback (section 4), so it is read as a cell of its own (R9), never in place of the action key.
Switch keyboards with `adb shell ime list -s` and `adb shell ime set …`. If an image has no AOSP
keyboard, the reading says so and names the image that did.

### The verdicts, decided now rather than argued about later

1. **The travelling editor shows no hide in any cell** → C is built on it.
2. **The travelling editor hides in some cell and the field-per-Note does not** → C is built with a
   field per Note, and the next Note's field asks for focus before the old one leaves the composition.
3. **Both hide in some cell** → C is built on the travelling editor. A hide is not counted as the end
   of the Chain unless no show follows within 300 ms (section 5). ADR-0008's amendment records the
   flicker on the keyboards where it appears.

Under every verdict the gate also records **which action key each keyboard shows** for a multi-line
field asked for `ImeAction.Next`. That decides nothing, because the newline fallback (section 4)
carries the Chain on a keyboard that shows plain Enter. It is still the first thing a reader of
ADR-0008's consequences will want to know.

### The verdict, taken 2026-11-12

**Verdict 1: the travelling editor showed no hide in any cell, and C is built on it.** Every cell
was ten rounds of `input text` and a tap on the keyboard's action key, read from `ImeProbe`, except
the `urgent-api26` cells before the manifest fix: there the probe logged nothing after `chain start`,
and the `screenrecord` frames were the reading. A hide counts as any `visible=false`, `ime.bottom=0`
or animation target of 0 after the keyboard first showed, or a frame without the keyboard.

| Emulator | Keyboard | Travelling editor | Field per Note |
| --- | --- | --- | --- |
| `pixel-api36` | Gboard | no hide, 10 Enters (two runs) | **hid once**: after Enter 3 the keyboard closed for 4.4 s and the next four Notes ran together; a second run had no hide |
| `small-api30` | Gboard | no hide, 10 Enters | no hide, 10 Enters |
| `urgent-api26` | Gboard | no hide, 10 Enters (with and without the manifest fix) | no hide, 10 Enters (with and without the fix) |
| `aosp-api32` | AOSP | no hide, 10 Enters (two runs) | no hide, 10 Enters (two runs) |

- **The AOSP keyboard was read on `aosp-api32`, an AVD made for this reading.** The images of the
  other three, `urgent-api26`'s `google_apis` included, list only Gboard and Google's voice input
  under `ime list -s`. The SDK's `system-images;android-32;default;x86_64` image (Android 12L,
  1080 × 2340) carries the AOSP keyboard: `ime list -s` lists only
  `com.android.inputmethod.latin/.LatinIME`, and the probe logged it as the keyboard. In all four
  runs the keyboard rose once (`animation source=0 target=912`, `visible=true`, `ime.bottom` 912)
  and nothing moved through the ten Enters. A keyboard that restarts its input on a cleared field is
  still possible on a phone with a third-party or vendor keyboard, which no emulator here can show.
- **The action key** for the multi-line field asked for `ImeAction.Next`: Gboard shows its Next key
  (→|) on API 36, 30 and 26, and the AOSP keyboard a teal round key with a `>` chevron. Either tap
  reaches the editor as a keyboard action: no `newline fallback` line in any action-key cell.
- **A hardware Enter takes the newline fallback** on all four, chains, and leaves the keyboard up
  (3 rounds per emulator, the travelling editor on `aosp-api32`; R9's ten rounds come with C).
- **The second question: below API 30 Compose saw nothing, because of a phase 0 defect.** On
  `urgent-api26` the keyboard opened with no `visible`, inset, animation or Board size change in the
  log, and the window panned the top app bar off the screen. `windowSoftInputMode="adjustResize"`
  sat on `<application>`, where Android does not read it, so no API level ever had `adjustResize`.
  Moved to `<activity>`, the same emulator logs `animation source=0 target=867`, `ime.bottom=867`,
  `visible=true` and a Board of 822 px instead of 1563 on the show, all back to 0, `false` and
  1563 on Back, and the app bar stays put. `isImeVisible` is therefore the signal on every
  supported version (section 5).
- **Spike:** the two candidates are on the unmerged branch `spike/phase-1-gate`, picked by
  `--es editor travel|field`; the logs and recordings were not kept beyond the session.

## 2. Slots and placement

A **Slot** is a cell of an invisible grid, **176 × 112 board units**: a Note's 160 dp width plus a
16 dp gutter, and a short Note's height plus the same gutter. A Note taller than one Slot occupies
every Slot its rectangle overlaps. **A Slot is free when no live Note's rectangle overlaps it.**

Two pure functions in `ui/board/Slots.kt`, neither of which knows about Compose:

- **`nextChainSlot(occupied, chainStart, rowSlots, after)`**: the next free Slot of the grid anchored
  at the Chain's first Note. Scan right from `after` along the row. After `rowSlots` Slots, wrap to
  the next row, starting under the Chain's first Note. Skip any Slot that is not free. This one rule
  covers a tall Note above, a seeded Note in the way, and a Chain that wraps.
- **`nearestFreeSlot(occupied, centre)`**: for `+`. The free Slot of the grid anchored at the board
  origin whose centre is nearest `centre`, searched in rings outward. Ties go to the upper one, then
  the left one, so the result does not depend on the order of the list.

**`rowSlots`** is fixed when the Chain starts: the visible width to the right of the Chain's first
Note, in board units at the current zoom, divided by the Slot width and **never less than 1**
(ADR-0008). A rotation during a Chain does not change it. The row stays as long as it was.

**Occupied rectangles use measured heights.** A Note's height depends on its text and the font, so
it is known only after layout. The screen reports each Note's measured height, in board units, to
the ViewModel, which keeps a map by Note id. A Note not yet measured counts as one Slot tall. The
pure functions take plain rectangles, so their tests need no layout.

**A tap places the Note's top-left corner at the tap point**, not snapped to the grid. The user chose
the spot, and it may overlap another Note. The Chain's grid is anchored there.

## 3. The Chain as a state machine

`ui/board/Chain.kt` is a pure reducer: `(ChainState, ChainEvent) -> (ChainState, List<NoteWrite>)`.
The ViewModel holds the state and carries out the writes. Every rule in ADR-0008 is a row of this
table, and each row is a unit test (section *Tests*).

| Event | Not editing | Editing a Note |
| --- | --- | --- |
| **Tap on empty Board** | start a Chain at the tap point, with a new blank Note | leave the current Note, then start a new Chain at the tap point |
| **`+`** | start a Chain with a new blank Note at `nearestFreeSlot` | (hidden while editing) |
| **Tap on a Note** | edit it; a Chain anchored at it starts on Enter | leave the current Note, then edit the tapped one |
| **Text changed** | — | save the text (section 6) |
| **Enter** | — | if the Note has text: leave it, and open a new blank Note at `nextChainSlot`. If it is empty, new or emptied by the user: nothing |
| **Back / keyboard hidden** | — | leave the current Note; the Chain ends |

**Leaving a Note** depends on whether it was new in this edit and whether it is empty:

| | Has text | Empty |
| --- | --- | --- |
| **New in this Chain** | kept as typed | **dropped without a word**: hard-deleted if it was ever written (ADR-0008) |
| **Existed before this edit** | kept as typed | **soft-deleted with *Undo*** (ADR-0008, ADR-0010) |

**Enter on an empty Note does nothing**, whether it is a new blank Note or an existing one the user
has emptied. Either is left by a tap elsewhere, Back or a hidden keyboard, and the table above says
what then happens to it. The alternative, ending the Chain on a second Enter as list apps do with an
empty bullet, is a behaviour ADR-0008 does not describe; the owner chose *nothing* (*Owner's call*).

**Editing a Note outside a Chain** (a tap on an existing Note) still chains: Enter after editing it
opens a new Note at `nextChainSlot`, with the Chain anchored at the edited Note. ADR-0008 gives Enter
one meaning everywhere, and a second meaning only for edits would be a second rule to learn.

## 4. The editor

- **`BasicTextField` with a `TextFieldState`**, multi-line so the text wraps,
  `KeyboardOptions(imeAction = ImeAction.Next, capitalization = Sentences, autoCorrectEnabled = true)`,
  and `onKeyboardAction` raising **Enter**.
- **The newline fallback.** An `InputTransformation` drops a lone `"\n"` typed at the cursor and
  records that Enter was typed; the ViewModel raises the **Enter** event after the edit has
  committed, as a posted event. It cannot be raised from inside the transformation: `transformInput`
  runs within the `TextFieldState`'s own edit, and Enter clears that same state when the travelling
  editor moves on, which Compose rejects as a nested edit. That covers keyboards that ignore
  `ImeAction.Next`, and a hardware keyboard's Enter, which arrives as a newline. A pasted run of text
  has its line breaks turned into spaces and does not chain: a paste is one Note.
- **It looks like the Note.** The editor is drawn at the Note's place with the Note's width, colour,
  shape and shadow, and the Note's own `NoteCard` is not drawn while it is edited. The user is typing
  on the Note, as ADR-0008 says, and not in a field placed over it.
- **The 240 dp cap holds while editing.** Past it the editor scrolls inside the Note. A Note is short
  (ADR-0008); a cap that grows while typing would push the editing row under the keyboard.
- **The editing row** sits under the Note being edited: in this phase one icon button, *Delete note*
  (section 7). Phase 2 adds the Colour swatches beside it.

The verdict of section 1 may replace the travelling editor with a field per Note. Everything above
holds for either.

## 5. Keeping the Note above the keyboard, and seeing the keyboard go

**The auto-pan moves the Board as little as it can.** After each event that moves the edited Note,
and after the keyboard settles, the Note and its editing row are checked against the Board's box. If
they already fit, nothing moves. If not, the viewport pans by the smallest amount that brings them in,
with one spacing step of margin (`Spacing.base`). The pan is animated with a spring that does not
overshoot. ADR-0008's consequence asks for "steady rather than jumpy", and centring would move the
Board on every Enter. The pan is held in the ViewModel, in memory only (section *What is in*).

**The keyboard being hidden ends the Chain**, read as `WindowInsets.isImeVisible` going from true to
false, on every supported version: the gate read it going true on the keyboard's show and false on
its hide on `urgent-api26` as well as from API 30 (section 1). No height rule is used. A rotation or
a multi-window resize grows the Board's box too, and would end a Chain the user did not end.

The signal is an **edge, never a level**. A Chain with a hardware keyboard, where the soft keyboard
is never shown, does not end at its first keystroke.

**Back while editing** ends the Chain through a `BackHandler`. The first Back usually never reaches
it, because the keyboard consumes it to hide itself. The hidden-keyboard edge then ends the Chain,
exactly like Back (ADR-0008).

**The tip's card and `+` are hidden while a Note is edited.** Both sit at the bottom of the Board,
which while typing is just above the keyboard, where the Note being typed is.

## 6. Every keystroke saved

- **One writer.** The ViewModel sends every `NoteWrite` to a single coroutine that carries them out
  in order. A save can therefore never land after the deletion that followed it, and a Note's last
  character is never lost to a reordering.
- **A new Note's row is written at its first non-empty text**, with `@Upsert`: id, Board, position,
  `stackOrder` one above the Board's highest, text and `updatedAt`. Every later keystroke upserts the
  same row. A Note that never had text never reaches the database.
- **A Note emptied and not yet left** is a live row with blank text, because the keystroke that
  empties it is saved like any other. If the process dies before the Note is left, the purge at
  start removes live Notes whose text is empty beside the soft-deleted ones, so
  the Board never reopens with the blank Note ADR-0008 says cannot exist. An existing Note emptied
  this way goes without *Undo*, like one whose undo window a process death cut short (section 7).
- **Process death** keeps the text, because it is already in Room. It does not keep the Chain or
  which Note was being edited. The Board reopens with the Note on it and the keyboard down. Keeping a
  Chain across a process death would mean restoring focus into a window the system has just rebuilt,
  for a case the user caused by leaving.
- **A rotation** recreates the Activity, since the manifest declares no `configChanges`. The text,
  the Chain and a pending undo are held in the ViewModel, which survives it. Whether the editor comes
  back focused with the keyboard up, and whether the Chain is still going, is read (R10) rather than
  assumed.

**Empty** means whitespace only, by one Kotlin test (`String.isEmptyNoteText()`) that both leaving a
Note and the purge use. SQLite's `trim()` strips only spaces, so the purge reads the live texts and
tests them in Kotlin rather than in SQL.

DAO additions: `upsert(note)`, `find(id)`, `softDelete(id, at)`, `restore(id)`, `hardDelete(ids)`,
the live texts for `purgeBlank()` beside `purgeDeleted()` (both in `BoardRepository`), and the Board's highest
`stackOrder`, soft-deleted Notes included. Every query a screen reads already filters `deletedAt IS NULL`, so a
soft-deleted Note disappears from the Board the moment it is marked, and reappears unchanged on
*Undo*, with the same position and stacking order (ADR-0010's consequence).

## 7. Deleting, with Undo

- **Delete note** in the editing row soft-deletes the Note being edited and ends the Chain. **Leaving
  an existing Note empty** soft-deletes it too, with the text it had before the edit written back, so
  *Undo* returns the Note as it was and not the blank the keystrokes saved.
- **A snackbar, *Note deleted* / *Undo***, is shown in the Board's `Scaffold` and padded above the
  keyboard. *Undo* clears `deletedAt`, and the Note returns in its place and stacking order. It is
  not reopened for editing: the user undid a deletion, not a decision to stop typing.
- **The window closes** when the snackbar is dismissed without *Undo*, or when the app goes to the
  background (`ProcessLifecycleOwner`'s `ON_STOP`, ADR-0010). The row is then hard-deleted. Not the
  screen's own `ON_STOP`: a rotation or a theme switch recreates the Activity and stops it, and that
  is not leaving the app. The pending undo is held in the ViewModel, so it outlives a recreation and
  its snackbar is shown again; a `showSnackbar` cancelled by the recreation is not a dismissal. A
  process death in the window leaves the row marked, and the purge at the next start removes it
  (phase 0, section 4).
- **One undo at a time.** A second deletion closes the first one's window (its row is hard-deleted)
  and shows its own snackbar. A stack of undos would be a trash by another name, which ADR-0010
  rejected.

## 8. `+` and the empty-state hint

- **`+`** is a `FloatingActionButton` at the Board's bottom end, *Add a note*. It is the route for
  TalkBack and for one hand: a tap on empty Board is not reachable from TalkBack's focus order, and
  `+` is.
- **The hint**, centred on an empty Board while nothing is edited: *Tap anywhere to add a note*. It
  goes with the first Note and comes back if the Board is empty again.

**Copy** (English; Polish from it per `docs/translator-brief.md`): `board_add_note` *Add a note*;
`board_empty_hint` *Tap anywhere to add a note*; `note_text` *Note text*, the editor's accessibility
label; `note_delete` *Delete note*; `note_deleted` *Note deleted*; `action_undo` *Undo*, which
already exists.

---

## Tests

- **`SlotsTest`** — `nextChainSlot` never returns an occupied Slot, wraps under the Chain's first Note
  after `rowSlots`, gives every row at least one Slot, and steps over a tall Note and over seeded Notes
  in the way. `nearestFreeSlot` returns the centre Slot on an empty Board and the nearest free one on a
  full centre, and breaks ties the same way whatever the list order. Fails towards Notes typed on top
  of each other.
- **`ChainTest`** — one test per row of section 3's two tables: Enter on text opens the next Slot;
  Enter on empty does nothing, on a new Note and on an emptied existing one; a tapped Note's Enter
  starts a Chain anchored at it; a new empty Note is dropped with no undo and no write if it never had
  text; an existing Note left empty is soft-deleted with *Undo*; a tap during a Chain leaves the
  current Note first; a hidden keyboard ends the Chain. Fails towards losing a Note or keeping a
  blank one.
- **`NewlineTransformationTest`** — a lone typed `"\n"` becomes Enter and is not inserted; a paste
  with line breaks becomes one line with spaces and does not chain. Fails towards Notes with line
  breaks that ADR-0008 rules out.
- **`BoardRepositoryTest`** (instrumented, extended) — upsert inserts and then updates the same row;
  soft delete hides a Note from `observeNotes` and restore brings it back with its position and
  stacking order; hard delete removes it; the highest `stackOrder` counts a Note waiting for *Undo*,
  so a Note placed meanwhile goes above it and the undone one keeps its place (ADR-0010);
  `purgeBlank` removes live Notes whose text is only whitespace, tab and no-break space included,
  and keeps every other.

## Documents this phase amends

- **ADR-0008**: a dated amendment with the gate's verdict, the editor it chose, the action key each
  keyboard showed, Enter on an empty Note, and the move of "zoom to 1×" to phase 2.
- **`CONTEXT.md`**: **editing row**, the strip under the Note being edited: delete now, the Colour
  swatches in phase 2. *Not* toolbar, menu, actions.
- **`PLAN.md`**: phase 1's paragraph (zoom to phase 2, the API 26 reading), and its status line.
- **`DOD.md`**: the phase's items ticked as their readings land.
- **`scripts/edge-to-edge.py`**: scenes for the Chain with the keyboard up (a Note typed at the
  bottom of the Board, the editing row, the snackbar above the keyboard), and the empty-state hint.
- **`docs/store-listing.md`**: the release notes. While release PR #5 (0.2.0) is unmerged,
  release-please folds this phase into 0.2.0, and its note is rewritten to lead with the Chain. Once
  0.2.0 has shipped, this phase is 0.3.0's.
- **Nothing in the privacy policy or the App content answers**: no permission, no new stored key, no
  data leaving the phone.

## Known gaps, deliberately

- **The Board cannot be panned by hand.** After a long Chain the first Notes may be above the top of
  the screen, out of reach until the app is reopened (the pan is not saved) or phase 2 lands. Phase 1
  never reaches a user: closed testing opens after phase 3.
- **A Chain does not survive a process death**, only its text (section 6).
- **Undo is one deep** (section 7).
- **The Colour stand-ins** from phase 0 stay until phase 2.
- **The selection toolbar is a separate window.** Long-pressing text in the editor opens the
  platform's copy-and-paste toolbar, which is a floating window of its own. It is system UI the user
  asked for, like Play's purchase sheet in ADR-0010, and R6 is taken without a long-press.

## Owner's call

- **Enter on an empty Note: nothing, or end the Chain?** Decided 2026-11-12: **nothing**, for every
  empty Note, a new blank one or an existing one the user emptied (section 3). Ending the Chain on a
  second Enter would give a one-key way out that list apps have taught people, but it is a new rule
  in ADR-0008, and a stray double Enter would close the keyboard mid-run. Revisit after the closed
  test if testers look for a way out.

## Readings

`PLAN.md` rule 3: filled in as the phase runs, from the device, with the command that read it.

Device state: a fresh debug install on each emulator, started for this phase with `-read-only`.
The keyboard is set per cell with `adb shell ime set …` and named in the result. `ANDROID_SERIAL`
names the emulator on every command.

| # | Reading | Command | Result |
| --- | --- | --- | --- |
| R1 | Twenty Notes in one run, keyboard never hidden: `pixel-api36`, `small-api30` and `urgent-api26` × Gboard, and `aosp-api32` × AOSP (section 1: the only image here that carries it) | `adb shell input tap` on the Board, then twenty rounds of `input text` and `input tap` on the keyboard's action key (located per keyboard from a screenshot, section 1); `adb logcat -s ImeProbe`; then pull `brainstorm.db` with `-wal` and count the rows | *(per cell: hides seen, rows written, texts as typed)* |
| R2 | The Note being typed is never under the keyboard | after each Enter: the editor's bounds from `uiautomator dump` against the keyboard's frame from `dumpsys window windows` | *(…)* |
| R3 | Hiding the keyboard ends the Chain, by Back and by the keyboard's hide key, on API 36 and on API 26 | `input keyevent KEYCODE_BACK` mid-Chain; then a new Chain ended with the hide key; `ImeProbe`, then `uiautomator dump` shows no focused field, and an empty Note left behind has no row | *(…)* |
| R4 | A process death mid-Chain keeps the text, and leaves no blank Note | type a Note, then `adb shell 'run-as <pkg> kill -9 $(pidof <pkg>)'`, start the app, pull the database with `-wal`; again after clearing a new Note and after clearing an existing one, without leaving it: no live row with blank text | *(…)* |
| R5 | A kill during the undo window leaves no deleted Note after the next start | delete a Note, kill as in R4 inside the snackbar's window, start, pull with `-wal`: no row with `deletedAt`, the Note gone | *(…)* |
| R6 | No window but the Board's at any point | `dumpsys window windows` at each step of R1 and R3: only `MainActivity`, the keyboard and system bars | *(…)* |
| R7 | *Undo* returns a Note to its place and stacking order | delete a Note under another, *Undo*, `uiautomator dump` bounds and the row's `stackOrder` before and after | *(…)* |
| R8 | The instrumented and unit tests pass | `./gradlew test connectedDebugAndroidTest` | *(…)* |
| R9 | A hardware Enter chains through the newline fallback | ten rounds of `input text` and `input keyevent KEYCODE_ENTER` on `pixel-api36`; `uiautomator dump` and the pulled rows show ten Notes with no line breaks | *(…)* |
| R10 | A rotation keeps the text, and an open undo window | mid-Chain: `adb shell settings put system accelerometer_rotation 0`, then `user_rotation 1`; `uiautomator dump` for the text and whether a field is focused, `ImeProbe` for the keyboard, and whether Enter still chains. Then delete a Note, rotate back inside the snackbar's window, *Undo*, pull with `-wal`: the row is live | *(…)* |
