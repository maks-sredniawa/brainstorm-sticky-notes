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
  *Built in C:* `NewlineAsEnter` finds what was typed by comparing the edit's text with the text
  before it, because `TextFieldBuffer.changes` is still an experimental API; a run of line breaks
  becomes one space. The ViewModel posts the Enter on the non-immediate main dispatcher.
- **The travelling editor is `TravellingEditor`** (C): the one `TextFieldState` and the `ChainState`,
  held by the Board's ViewModel so both outlive a rotation. Every event first saves what the field
  holds, so an Enter that arrives before its last keystroke was reported neither loses it nor finds
  the Note empty; when the Chain moves to another Note the field is given that Note's text.
- **It looks like the Note.** The editor is drawn at the Note's place with the Note's width, colour,
  shape and shadow, and the Note's own `NoteCard` is not drawn while it is edited. The user is typing
  on the Note, as ADR-0008 says, and not in a field placed over it.
- **The 240 dp cap holds while editing.** Past it the editor scrolls inside the Note. A Note is short
  (ADR-0008); a cap that grows while typing would push the editing row under the keyboard.
- **The editing row** sits under the Note being edited: in this phase one icon button, *Delete note*
  (section 7). Phase 2 adds the Colour swatches beside it. On a window under 480 dp tall it sits
  beside the Note instead, and the app bar hides (*Owner's call*, decided 2026-11-13).

**A tap on a Note edits it** (E). The Board's tap target sits behind the Notes, so a tap on a Note,
on the editor or on the tip's card never reaches it; each `NoteCard` takes its own tap, with the same
rule as the Board's that a drag is not a tap, and an `onClick` for TalkBack. *Built in E:* the
editing row is a `FilledTonalIconButton` with the outlined delete icon, `Spacing.tight` under the
Note, drawn and scaled with it.

## 5. Keeping the Note above the keyboard, and seeing the keyboard go

**The auto-pan moves the Board as little as it can.** After each event that moves the edited Note,
and after the keyboard settles, the Note and its editing row are checked against the Board's box. If
they already fit, nothing moves. If not, the viewport pans by the smallest amount that brings them in,
with one spacing step of margin (`Spacing.base`). The pan is animated with a spring that does not
overshoot. ADR-0008's consequence asks for "steady rather than jumpy", and centring would move the
Board on every Enter. The pan is held in the ViewModel, in memory only (section *What is in*).
*As built in C and E:* the check covers the Note and, from E, its editing row: the row's measured
height is added under the Note. It runs after every Chain event, every change of the editor's or the
row's height and every change of the Board's box, which while the keyboard animates is every frame,
so the spring follows the keyboard up. A Note taller than the box keeps its bottom, where the typing
is, in view (`panToShow`, `AutoPanTest`).
*Since the short-window change:* while the app bar is hidden the row's measured width is added at
the Note's end and the taller of the two sets the height, the margin is `Spacing.tight`, and the pan
is held as if the bar were shown, so the bar hiding or returning moves nothing on screen and is not
sprung (`ShortWindowTest`, `BoardUiStateTest`). A Chain started there ends its rows the row's width
plus its gap early, so the last column's row fits without a sideways pan.

**The keyboard being hidden ends the Chain**, read as `WindowInsets.isImeVisible` going from true to
false, on every supported version: the gate read it going true on the keyboard's show and false on
its hide on `urgent-api26` as well as from API 30 (section 1). No height rule is used. A rotation or
a multi-window resize grows the Board's box too, and would end a Chain the user did not end.

The signal is an **edge, never a level**. A Chain with a hardware keyboard, where the soft keyboard
is never shown, does not end at its first keystroke.

**A hide is counted only when no show follows within 500 ms** (C, R10). A rotation on
`small-api30` blinks the keyboard: the new window reports `visible=true`, then `visible=false`,
then `visible=true` again 192–243 ms later, and an undelayed edge ended the Chain in that gap. Two
readings of the blink set the window; 500 ms leaves room for a slower phone and is still shorter than
the keyboard's own hide animation feels. Back and the hide key now end the Chain half a second after
the keyboard goes, which nobody sees, because the keyboard is still sliding away. A tap on the Board
inside that half second starts a new Chain on the still-open editor, so the editor shows the keyboard
whenever the edited Note changes, and that show cancels the pending hide (`KeyboardHidesTest`).
A tap in the window's last moments could still be lost, because the hide counted before the new
Note's keyboard had risen and ended the new Chain. *Since E* each hide carries the Note that was
edited when the keyboard went, and a hide that counts once another Note is edited does nothing
(`ChainTest`, `KeyboardHidesTest`).

**Back while editing** ends the Chain through a `BackHandler`. The first Back usually never reaches
it, because the keyboard consumes it to hide itself. The hidden-keyboard edge then ends the Chain,
exactly like Back (ADR-0008).

**Opening Settings mid-Chain ends the Chain first**, as Back would (C): the Board stays on the back
stack, and without it the Note would come back focused, keyboard and all, on return.

**The tip's card and `+` are hidden while a Note is edited.** Both sit at the bottom of the Board,
which while typing is just above the keyboard, where the Note being typed is.

## 6. Every keystroke saved

- **One writer.** The ViewModel sends every `NoteWrite` to a single coroutine that carries them out
  in order. A save can therefore never land after the deletion that followed it, and a Note's last
  character is never lost to a reordering. *Built in C* as `NoteWriter`, held by `AppContainer` in
  the application's scope rather than the ViewModel's, so writes queued as the screen goes are still
  carried out.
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
the live texts for `purgeBlank()` beside `purgeDeleted()` (both in `BoardRepository`), and the
Board's highest `stackOrder`, soft-deleted Notes included. Every query a screen reads already filters
`deletedAt IS NULL`, so a soft-deleted Note disappears from the Board the moment it is marked, and
reappears unchanged on *Undo*, with the same position and stacking order (ADR-0010's consequence).

## 7. Deleting, with Undo

- **Delete note** in the editing row soft-deletes the Note being edited and ends the Chain. **Leaving
  an existing Note empty** soft-deletes it too, with the text it had before the edit written back, so
  *Undo* returns the Note as it was and not the blank the keystrokes saved.
- **A snackbar, *Note deleted* / *Undo***, is shown at the Board's bottom, above the keyboard
  (where, *Built in E* below). *Undo* clears `deletedAt`, and the Note returns in its place and
  stacking order. It is not reopened for editing: the user undid a deletion, not a decision to stop
  typing.
- **The window closes** when the snackbar is dismissed without *Undo*, or when the app goes to the
  background (`ProcessLifecycleOwner`'s `ON_STOP`, ADR-0010). The row is then hard-deleted. Not the
  screen's own `ON_STOP`: a rotation or a theme switch recreates the Activity and stops it, and that
  is not leaving the app. The pending undo is held in the ViewModel, so it outlives a recreation and
  its snackbar is shown again; a `showSnackbar` cancelled by the recreation is not a dismissal. A
  process death in the window leaves the row marked, and the purge at the next start removes it
  (phase 0, section 4).
- **Back out of the app closes the window too.** Back on the Board finishes the Activity, which
  clears the ViewModel before the process's `ON_STOP` arrives (it comes 700 ms after the pause), so
  the ViewModel closes the window when it is cleared as well. A rotation never clears it.
- **One undo at a time.** A second deletion closes the first one's window (its row is hard-deleted)
  and shows its own snackbar. A stack of undos would be a trash by another name, which ADR-0010
  rejected.

*Built in E:* **Delete note** on a Note with text soft-deletes it as it stands, a new Note of this
Chain included. On an empty Note it does what leaving would: a new one is dropped without a word,
an existing one goes with its text from before the edit. The snackbar is `SnackbarDuration.Long`
(10 s). Its host is not the `Scaffold`'s but the top of the column that holds the tip's card and `+`
at the Board's bottom, so it sits above `+` rather than over it, and the Board's box already ends at
the keyboard. While it shows, the auto-pan treats the box as ending at the snackbar's top: on the
first build the snackbar covered the next edited Note's editing row (`urgent-api26`, S7). The
process lifecycle reaches the ViewModel through `BoardViewModel`'s constructor.

## 8. `+` and the empty-state hint

- **`+`** is a `FloatingActionButton` at the Board's bottom end, *Add a note*. It is the route for
  TalkBack and for one hand: a tap on empty Board is not reachable from TalkBack's focus order, and
  `+` is.
- **The hint**, centred on an empty Board while nothing is edited: *Tap anywhere to add a note*. It
  goes with the first Note and comes back if the Board is empty again.

*Built in D:* `+` asks `nearestFreeSlot` for the middle of the Board's box as it is when `+` is
tapped, before the keyboard rises; the auto-pan then brings the Note above the keyboard (section 5).
`+` and the tip's card share one column at the Board's bottom, the card above `+`, so neither covers
the other. Both wait for the Board's Notes to load: the hint so it never flashes over a Board that
has Notes, `+` so it never takes an unloaded Board for empty and lands on a held Slot.
Both are decided in `boardUiState` (`BoardUiStateTest`).
On a phone 411 dp wide the middle falls in the Slot at x 176, which leaves less than two Slots to
its right, so a Chain started with `+` has `rowSlots` 1 and runs down one column (R11). That is
section 2's rule, not a defect; a tap further left gives a wider row.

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
- **`TravellingEditorTest`** (C) — Enter saves what the field holds even before the keystroke was
  reported, then clears the field; Enter on an empty field does nothing; keystrokes are saved in
  order and the drop of an emptied new Note comes after them; a tap elsewhere keeps the typed Note.
  Fails towards a last keystroke lost, or a Note's text carried into the next one.
- **`AutoPanTest`** (C) — no move when the Note fits with its margin; the smallest pan up, down and
  sideways; the bottom kept for a Note taller than the box; the margin in screen dp at any zoom.
- **`NoteWriterTest`** (C) — writes are carried out in the order sent, however long each takes.
- **`BoardUiStateTest`** (D) — the hint and `+` on an empty Board with nothing edited; the hint gone
  and `+` kept once a Note exists; neither while a Note is edited; no hint before the Notes load and
  nothing before the Board does. `BoardViewportTest` gains the visible centre `+` places around.
  E adds the pending undo offered whether or not a Note is edited.
- **E's additions to `ChainTest` and `KeyboardHidesTest`** — Delete soft-deletes a Note with text,
  existing or new, with *Undo*; Delete on an emptied existing Note keeps its earlier text; Delete on a
  blank new Note drops it; Delete closes an open window first, and does nothing while nothing is
  edited. A hide that counts after the edited Note changed does nothing, and a hide carries what was
  marked when the keyboard went, not when the window passed.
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
- **A Chain does not survive a process death**, only its text (section 6). The restart also resets
  the pan, so the Note may be off screen until phase 2's pan (R4).
- ~~**A landscape phone with the undo snackbar up.**~~ Closed 2026-11-17. Hiding the app bar gave
  the typed Note its room (107 dp of Board on `pixel-api36`, 86 dp on `small-api30`), but the undo
  snackbar took 64 dp of it, and a Note opened while it showed was clipped above the Board's top.
  *Undo* now moves into the Editing row there (*Owner's call*, R15).
- **A Chain started while *Undo* is pending** sizes its rows before the row has been drawn with
  *Undo* in it, so its last column can pan sideways while *Undo* shows. A Chain started from an
  edited Note uses the row's measured width.
- **Undo is one deep** (section 7).
- **The Colour stand-ins** from phase 0 stay until phase 2.
- **The editing row beside the Note may cover the next Slot's edge**, or a Note already on its end
  side. Placement ignores it, as decided; the row is drawn over.
- **RTL taps land mirrored.** `onBoard` places a Note with `offset`, which mirrors x in a
  right-to-left layout, while `BoardTapTarget` reads the tap unmirrored, so in Arabic or Hebrew a tap
  on empty Board opens the Note on the other side. No shipped language is RTL; the fix belongs with
  the first one.
- **The selection toolbar is a separate window.** Long-pressing text in the editor opens the
  platform's copy-and-paste toolbar, which is a floating window of its own. It is system UI the user
  asked for, like Play's purchase sheet in ADR-0010, and R6 is taken without a long-press.

## Owner's call

- **Enter on an empty Note: nothing, or end the Chain?** Decided 2026-11-12: **nothing**, for every
  empty Note, a new blank one or an existing one the user emptied (section 3). Ending the Chain on a
  second Enter would give a one-key way out that list apps have taught people, but it is a new rule
  in ADR-0008, and a stray double Enter would close the keyboard mid-run. Revisit after the closed
  test if testers look for a way out.
- **Hide the app bar while typing on a short window?** Decided 2026-11-13: **yes.** While a Note is
  edited and the window is under 480 dp tall, the app bar hides and the editing row moves beside the
  Note, on its end side (ADR-0008's second amendment). The trigger is the window's height, never the
  keyboard. Read in R15.
- **A Note opened while the undo snackbar shows, on a landscape phone?** Decided 2026-11-17: **Undo
  moves into the Editing row.** While a Note is edited with the app bar hidden and a deletion can
  still be undone, an *Undo* text button (the snackbar's action detached: `inverseSurface` with an
  `inversePrimary` label) sits after *Delete note*, `Spacing.tight` apart, and the snackbar is not
  drawn. TalkBack reads it as "Note deleted, Undo", a polite live region. The `SnackbarHost` stays
  composed with a `snackbar` that draws nothing, because the host's own `LaunchedEffect` runs the
  undo window's timer whatever it draws; the button calls `performAction()` on the host's current
  snackbar, so the timer, a rotation and Home behave as before. When the edit ends the bar and the
  snackbar come back for the time that is left, and Enter carries *Undo* to the next Note's row.
  With nothing drawn, the snackbar's measured height is 0, so the auto-pan has the whole Board.
  ADR-0010's amendment.

## Readings

`PLAN.md` rule 3: filled in as the phase runs, from the device, with the command that read it.

Device state: a fresh debug install on each emulator, started for this phase with `-read-only`
except where a paragraph below says otherwise.
C's readings were taken 2026-11-12 on the C branch (R1–R4, R6, R9, R10; R5, R7 and R10's undo half
are E's), one emulator per subagent on ports 5692–5698. `$SCRATCH` is that session's scratchpad;
the evidence was not kept beyond it. Two fixes followed the readings and were re-read on the
emulator that found them: a drag on the Board no longer opens a Note (`aosp-api32`), and the
500 ms hide window (R10, `small-api30`).

D's readings were taken 2026-11-13 on the D branch (R11, R12), one emulator per subagent on ports
5720–5726, with Gboard. The first build had `+` at the bottom centre (the column holding it was
centred and, without the tip's card, only as wide as `+`); it was moved to the bottom end and R11's
placement half re-read on that build.

E's readings were taken 2026-11-13 on the E branch (R3's late tap, R4(c), R5, R7, R10's undo half,
R13, R14), one emulator per subagent on ports 5740–5748, with Gboard, on `c1e817e`. Both phones
found the snackbar covering the editing row of a Note edited while it showed; the fix (`fa80a0f`,
the auto-pan treats the box as ending at the snackbar) was re-read on `urgent-api26`, and R14's
background close and one undo at a time on the head's `refactor:` build. `pixel-api36` was not
started from its own AVD: another session held that AVD open without `-read-only`, which locks it,
so it ran from a copy of the AVD's `config.ini` in a scratch AVD home: the same image and hardware
profile, a fresh data partition, and `show_ime_with_hard_keyboard 1` because that profile has
`hw.keyboard=yes`. `$SCRATCH/e/` is that session's scratchpad. R14's Back half was read after
review on `urgent-api26` (`-read-only`, port 5752) on the build that closes the window in
`onCleared()`.

F's readings were taken 2026-11-13 on the F branch (R15) with `scripts/edge-to-edge.py`: on
`pixel-api36` (`-read-only`, port 5770) every configuration, and on `urgent-api26` the two
three-button ones, from a scratch copy of its AVD on port 5772 because another session held the AVD
open. Two driver faults surfaced and were fixed there: a cell's reseed tapped Settings' *Seed sample
notes*, whose coroutine a relaunch could kill before it wrote, so a landscape cell shot an empty
Board and called it clean (the reseed now goes through `SeedReceiver`, which answers once the rows
exist); and `tap`'s scroll fallback swiped over Gboard and glide-typed into the Note being edited
(it no longer swipes while the keyboard is up).

**`input text` leaves touch mode**, so after a Chain ended in a reading the Settings icon showed a
focus ring on `aosp-api32` and `small-api30`. Typed by tapping the keyboard, nothing is focused after
Back (`aosp-api32`); that is Android's keyboard-navigation focus, not the app's.
The keyboard is set per cell with `adb shell ime set …` and named in the result. `ANDROID_SERIAL`
names the emulator on every command.

| # | Reading | Command | Result |
| --- | --- | --- | --- |
| R1 | Twenty Notes in one run, keyboard never hidden: `pixel-api36`, `small-api30` and `urgent-api26` × Gboard, and `aosp-api32` × AOSP (section 1: the only image here that carries it) | `adb shell input tap` on the Board, then twenty rounds of `input text` and `input tap` on the keyboard's action key (located per keyboard from a screenshot, section 1); `adb logcat -s ImeProbe`; then pull `brainstorm.db` with `-wal` and count the rows | **Pass on all four.** `pixel-api36` × Gboard, `small-api30` × Gboard, `urgent-api26` × Gboard, `aosp-api32` × AOSP: **0 hides** in twenty action-key Enters on each (ImeProbe: one show, then nothing until the deliberate Back); **20 live rows** `Idea01`…`Idea20` exactly as typed, `stackOrder` 0–19, no blank row, no line break, and no row for the blank 21st Note. Action key: Gboard `→|` at (994,2203) on API 36, (662,1130) on API 30, (993,1703) on API 26; AOSP `>` at (998,2113). Evidence: `<phone>/r1-imeprobe*.txt`, `<phone>/db-r1/` |
| R2 | The Note being typed is never under the keyboard | after each Enter: the editor's bounds from `uiautomator dump` against the keyboard's frame from `dumpsys window windows` | **Pass in portrait on all four**: the focused editor's bottom against the keyboard's top after every Enter — `pixel-api36` 1510 < 1541 from Enter 3 on, `small-api30` 656 < 686, `urgent-api26` 1022 < 1053, `aosp-api32` 1395 < 1428 — and its top never above the Board's. **Fail in landscape on `small-api30`**: with Gboard up the Board is 48 px tall (1280 × 48), a Note does not fit, and the typed text cannot be seen. Not fixable inside the Board (see *Known gaps*). `pixel-api36` and `urgent-api26` landscape: the Note's bottom stays above the keyboard, its top under the app bar. Evidence: `<phone>/r*-per-enter.txt`, `small-api30/r10-4-landscape-rot03.png` |
| R3 | Hiding the keyboard ends the Chain, by Back and by the keyboard's hide key, on API 36 and on API 26 | `input keyevent KEYCODE_BACK` mid-Chain; then a new Chain ended with the hide key; `ImeProbe`, then `uiautomator dump` shows no focused field, and an empty Note left behind has no row | **Pass.** One Back ends the Chain on `pixel-api36`, `urgent-api26` and `aosp-api32`: `visible=false`, no `EditText` in the dump, `Back1` live, no row for the blank Note. The hide key: Gboard's ⌄ at (70,2361) on API 36 does the same, and an emptied Note (`x`, then Delete) leaves no row; Gboard 6.2 on API 26 and the AOSP keyboard have no hide key of their own, so the navigation bar's down chevron was read instead, with the same result. Re-read after the 500 ms hide window on `small-api30` (Back). A tap on the Board 132–286 ms after Back's hide (`input keyevent 4 & sleep 0.3; input tap …`) starts a new Chain with the keyboard back on `small-api30`; on the build before the keyboard-return fix the same tap was swallowed and no editor remained. **E: a tap late in the window** (`input keyevent 4; sleep d; input tap …` with d = 0.30, 0.38, 0.42, 0.46, 0.49 s, then `input text TapN`) opens a focused Note with the keyboard up in all five rounds on `pixel-api36` and `urgent-api26`, and `Late1`–`5` and `Tap1`–`5` are live. Evidence: `<phone>/r3*`, `thread1-small-api30/`, `$SCRATCH/e/<phone>/s11-*` |
| R4 | A process death mid-Chain keeps the text, and leaves no blank Note | type a Note, then `adb shell 'run-as <pkg> kill -9 $(pidof <pkg>)'`, start the app, pull the database with `-wal`; again after clearing a new Note and after clearing an existing one, without leaving it: no live row with blank text | **Pass (a) and (b) on `small-api30` and `urgent-api26`; (c) pass on `pixel-api36` and `urgent-api26` (E).** (a) `Keep01` typed, no Enter, killed: the row is live after the restart, keyboard down. (b) `Gone` typed (row written), emptied with four Deletes, killed: after the restart no live blank row and no row for that Note. (c) `Empty1` tapped and emptied with `MOVE_END` and ten Deletes, not left, killed: before the restart its row is live with blank text, after it no live blank row and no `Empty1` row (`$SCRATCH/e/<phone>/s10-*`). `run-as … kill -9` works on API 26 and on the E reading's `pixel-api36`; on the `small-api30` user build it prints `kill: unknown pid`, so `am force-stop` was the kill there. The restart resets the pan to the stored one, so a Note typed far down is off screen until phase 2's pan (*Known gaps*). Evidence: `<phone>/r4*`, `<phone>/db-r4*/` |
| R5 | A kill during the undo window leaves no deleted Note after the next start | delete a Note, kill as in R4 inside the snackbar's window, start, pull with `-wal`: no row with `deletedAt`, the Note gone | **Pass on `pixel-api36` and `urgent-api26`.** `KillMe` deleted from the editing row and killed with `run-as … kill -9` within 2 s, app in the foreground: pulled before the restart its row carries `deletedAt`, so the kill landed inside the window; after the restart no row has `deletedAt`, `KillMe` is gone and not on the Board. Evidence: `$SCRATCH/e/<phone>/s9-*` |
| R6 | No window but the Board's at any point | `dumpsys window windows` at each step of R1 and R3: only `MainActivity`, the keyboard and system bars | **Pass on all four**, at the start, after Enters 10 and 20, after Back, and at every step of R3, R4, R9 and R10: only `MainActivity`, `InputMethod` and system windows (status and navigation bars, screen decor, launcher, wallpaper). Evidence: `<phone>/*windows*.txt` |
| R7 | *Undo* returns a Note to its place and stacking order | delete a Note under another, *Undo*, `uiautomator dump` bounds and the row's `stackOrder` before and after | **Pass on `pixel-api36` and `urgent-api26`.** A Note overlapped by a later one, tapped on its uncovered part, deleted: the snackbar shows, the row has `deletedAt`, the Note above stays drawn. After *Undo* its bounds are the ones before (`pixel-api36` text [237,859][615,922]; `urgent-api26` [256,590][676,716]), it is drawn under the later Note again, and `x`, `y` and `stackOrder` are unchanged (82.29, 201.14, 0; 97.52, 140.57, 1). Leaving an emptied existing Note (section 7) shows the snackbar with the row marked and its text still the old one, and *Undo* returns it with that text. Evidence: `$SCRATCH/e/<phone>/s4*`, `s5*` |
| R8 | The instrumented and unit tests pass | `./gradlew test connectedDebugAndroidTest` | **C: pass.** `testDebugUnitTest` 100 tests, 0 failures (C adds `NewlineTransformationTest`, `TravellingEditorTest`, `AutoPanTest`, `NoteWriterTest`); `connectedDebugAndroidTest` on `pixel-api36` 11 tests, 0 failures. **E: pass.** `testDebugUnitTest` 121 tests, 0 failures (E adds to `ChainTest`, `KeyboardHidesTest`, `BoardUiStateTest` and `TravellingEditorTest`); `connectedDebugAndroidTest` on `pixel-api37` 11 tests, 0 failures |
| R9 | A hardware Enter chains through the newline fallback | ten rounds of `input text` and `input keyevent KEYCODE_ENTER` on `pixel-api36`; `uiautomator dump` and the pulled rows show ten Notes with no line breaks | **Pass on `pixel-api36` × Gboard and `aosp-api32` × AOSP**: ten `input text HardNN` + `input keyevent KEYCODE_ENTER`, 0 hides, `Hard01`…`Hard10` live, 0 rows with a line break. Evidence: `<phone>/r9-*`, `<phone>/db-r9/` |
| R10 | A rotation keeps the text, and an open undo window | mid-Chain: `adb shell settings put system accelerometer_rotation 0`, then `user_rotation 1`; `uiautomator dump` for the text and whether a field is focused, `ImeProbe` for the keyboard, and whether Enter still chains. Then delete a Note, rotate back inside the snackbar's window, *Undo*, pull with `-wal`: the row is live | **Text: pass on `pixel-api36`, `small-api30`, `urgent-api26`.** Mid-Chain (`Rot01`, Enter, `Rot02`), `user_rotation 1`: the editor comes back with `Rot02`, focused, keyboard up, and Enter keeps chaining (`Rot03`); rotating back keeps it going; `Rot01`–`Rot03` live after Back. On `small-api30` the first reading **failed**: the keyboard blinked during the rotation and the Chain ended (text kept). Fixed with the 500 ms window (section 5) and re-read on `small-api30`: Chain kept through both rotations, `Rot01`–`Rot03` live, no blank row. **Undo half: pass on `pixel-api36` and `urgent-api26` (E).** A Note deleted, `user_rotation 1` inside the window: the snackbar is shown again in landscape, *Undo* there makes the row live, and after rotating back a tap on the Board opens a Note that is typed and saved. Evidence: `<phone>/r10-*`, `dev/small/`, `$SCRATCH/e/<phone>/s6*` |
| R11 | `+` places a Note at the nearest free Slot with the keyboard up, and Enter chains from it, on an empty Board and on a crowded centre (D) | fresh install; tap *Add a note*, three rounds of `input text` and the action key, Back; then three times `+`, `input text`, Back; `uiautomator dump` after each step, `ImeProbe`, pull `brainstorm.db` with `-wal` | **Pass on `pixel-api36` and `urgent-api26`.** On the empty Board `Plus01` lands on the Slot holding the Board's centre before the keyboard rises: (176, 336) on `pixel-api36` (centre 205.7, 390.7 dp), (176, 224) on `urgent-api26` (205.7, 297.7). One keyboard show and no hide through two Enters; `Plus02` and `Plus03` follow down the same column, since a 411 dp Board leaves `rowSlots` 1 (section 8). With the centre taken, `Centre01`–`03` each open with the keyboard up on the free Slot nearest the visible centre, worked by hand from `nearestFreeSlot` against the in-memory pan, and no two Notes overlap. Six live rows exactly as typed, every `+` Note on the 176 × 112 grid, no blank row. On the first build `+` sat at the bottom centre; after the fix it is 16 dp from the Board's right and bottom edges on both (`pixel-api36` [891,2172][1038,2319], `urgent-api26` [891,1605][1038,1752]), and a tap on it still opens a Note with the keyboard up. Evidence: `<phone>/d3-*`, `<phone>/d4-*`, `<phone>/db-d5/`, `<phone>-fix/r-d1*`, `<phone>-fix/r-d2*` |
| R12 | The empty-state hint shows on an empty Board and goes once a Note exists; `+` is not shown while a Note is edited (D) | `uiautomator dump` on a fresh install, while editing a `+` Note, after Back from it left blank, and after Back from typed Notes; `pm clear` and `cmd locale set-app-locales … pl` for the Polish copy (API 33+) | **Pass on `pixel-api36` and `urgent-api26`.** *Tap anywhere to add a note* is centred on the empty Board; while a Note is edited neither the hint nor *Add a note* is in the dump, after every Enter too; Back from a blank `+` Note drops it and brings both back; once a Note exists `+` returns and the hint stays gone. Polish on `pixel-api36`: *Dotknij w dowolnym miejscu, aby dodać karteczkę* on two centred lines, unclipped, and *Dodaj karteczkę* on `+`. Evidence: `<phone>/d1-*`, `<phone>/d2-*`, `pixel-api36/d6-pl-empty.*` |
| R13 | A tap on a Note edits it, with the Note and its editing row above the keyboard, and Enter chains from it (E) | tap a Note low on the Board; `uiautomator dump` for the editor and *Delete note*, `dumpsys window windows` for the keyboard's top; `input text`, Back, pull with `-wal`; tap it again and the action key | **Pass on `pixel-api36` and `urgent-api26`.** The editor holds the Note's text, focused, keyboard up, *Delete note* under it: `pixel-api36` editor bottom 1363 and button bottom 1468 above the keyboard's 1541; `urgent-api26` 875 and 1001 above 1053; the editor's top below the app bar on both. A typed `X` saves `LowCX`. The action key opens the next Note in the Chain anchored at the edited one: to its right on `urgent-api26` (x + 176, same y); below it on `pixel-api36`, where the Note at x 82 dp leaves `rowSlots` 1 (section 2), and to the right from a Note at x 23 dp. **The first build failed one case on both:** a Note edited while a snackbar showed had its editing row under the snackbar, and *Delete note* left the dump. Fixed (the auto-pan stops at the snackbar's top) and re-read twice on `urgent-api26`: button bottom 769, snackbar top 853, keyboard top 1053, and a Note at y 936 panned up to 548. Evidence: `$SCRATCH/e/<phone>/s3*`, `$SCRATCH/e/<phone>/s7*`, `$SCRATCH/e/urgent-api26-fix/r*` |
| R14 | The undo window closes when the snackbar goes or the app goes to the background, and holds one deletion (E) | delete, wait 13 s; delete, Home within 2 s, wait 3 s; delete one Note, then another within 3 s; pull with `-wal` after each | **Pass on `pixel-api36` and `urgent-api26`.** The snackbar lasts about 10 s (present at 9.7 s, gone at 11.2 s on `urgent-api26`) and then the row is gone. Home inside the window: the row is gone 3 s later. A second deletion hard-deletes the first Note and marks the second, and *Undo* brings back only the second. Re-read on the head's build on `urgent-api26` (`HomeA` then `HomeB` deleted 2.5 s apart: `HomeA` gone, `HomeB` marked; Home: `HomeB` gone). **Back in place of Home: pass on `urgent-api26`**, after the ViewModel closes the window when it is cleared (section 7). `BackA` deleted, keyboard down, row marked; Back inside the window finishes the Activity, and 1.5 s later the row is gone. `BackB` the same, with the database copied inside the app 0.45 s after Back, before the process's `ON_STOP` is due: already gone. A rotation inside the window still keeps *Undo*: `RotB` deleted, `user_rotation 1`, the snackbar is back in landscape with the row marked, and *Undo* there makes it live. Evidence: `$SCRATCH/e/<phone>/s7*`, `s8*`, `$SCRATCH/e/self-4dd4697/`, `$SCRATCH/e/back-r14/` |
| R15 | The edge-to-edge scenes with the keyboard up: nothing drawn under the keyboard, the bars or the cutout (F) | `python3 scripts/edge-to-edge.py --out <dir> --scene board,board-editing,board-chain,board-deleted-typing` and `--suite empty`, per configuration; `ime` is now one of the checked insets, read from `InsetsSource` and, on API 26, from the `InputMethod` window's visible insets | **Pass on `pixel-api36` in all four configurations and on `urgent-api26` in both three-button ones, but one scene.** `drawn=0` everywhere; the `touch` hits are a seeded Note's edge or the editing row's 48 dp target reaching under the keyboard's top, not anything drawn there. **Unreached in `landscape-gesture` on `pixel-api36`: `board-deleted-typing`**, because the editing row of a Note tapped at the top of a short window sits under the keyboard, so *Delete note* cannot be tapped. `board-empty-add` reached the keyboard on every cell once the wait was ten seconds; Gboard's first start after a wipe can take longer than three. **Re-read 2026-11-13 after the short-window change** (app bar hidden and the row beside the Note under 480 dp), with Gboard, on a `-read-only` `pixel-api36` (location off: a cold boot otherwise restarted `system_server` every two minutes on a `SystemEmergencyHelper` watchdog) and a scratch copy of `small-api30`, whose own AVD another session held. `pixel-api36` `landscape-gesture`: **all four reached**, `board-deleted-typing` included, `drawn=0`; the app bar is gone while a Note is edited, the Board is 107 dp tall and *Delete note* sits beside the Note above the keyboard. Its `statusBars` `touch` hits are the new Note, pushed above the Board's top by the undo snackbar and clipped there (*Known gaps*); ten seconds later, the snackbar gone, the Note and row are in view. `landscape-threebutton`: all four, `drawn=0`, the new Note fits above the snackbar. `portrait-gesture`: unchanged, the bar shown and the row under the Note, all four clean but one `ime` touch. `small-api30` `landscape-gesture` and `landscape-threebutton`: `board`, `board-editing` and `board-chain` reached with `drawn=0`, and the typed Note and its row are now in view; **`board-deleted-typing` unreached in both**, because with the snackbar up the Board has no room for a Note. Not re-read then: `portrait-threebutton`, `small-api30` in portrait and the `empty` suite, stopped at the snackbar finding for the owner (*Owner's call*). Evidence: `$SCRATCH/sw/pixel36/`, `$SCRATCH/sw/small30/`. **Re-read 2026-11-17 with *Undo* in the Editing row**, on `-read-only` instances of `pixel-api36` (location off) and `small-api30`, every configuration: **all four Board scenes reached on both phones in all four configurations, `drawn=0` everywhere**, `board-deleted-typing` included. In landscape the app bar is hidden, *Undo* (`inverseSurface`) sits after *Delete note* and the snackbar is not drawn; in portrait nothing changed, the bar and the snackbar as before. The remaining `touch` hits are a seeded Note's edge clipped at the Board's top (`statusBars`) or bottom (`ime`). The `empty` suite: `board-empty` and `board-empty-add` clean in all four configurations on `pixel-api36`, and on `small-api30` (below). *Undo* by hand on `pixel-api36` `landscape-threebutton`: tapped in the row, the Note's row is live again (pulled with `-wal`), *Undo* leaves, and neither the edited Note nor *Delete note* moves (same bounds before and after); left alone, *Undo* leaves when the window closes, again with nothing moving. The first build let the dismissed snackbar draw while it faded out, and its height panned the Board; fixed, and re-read. `scripts/edge-to-edge.py` changed once: only the snackbar's text and action are nodes, so `tap_board` took the surface between them for empty Board on `small-api30` `landscape-threebutton` and its tap was swallowed; it now keeps out of the snackbar's band. Evidence: `$SCRATCH/sw2/pixel36/`, `$SCRATCH/sw2/pixel36-empty/`, `$SCRATCH/sw2/pixel36-undo/`, `$SCRATCH/sw2/small30/`, `$SCRATCH/sw2/small30-rerun/`, `$SCRATCH/sw2/small30-empty/` |
