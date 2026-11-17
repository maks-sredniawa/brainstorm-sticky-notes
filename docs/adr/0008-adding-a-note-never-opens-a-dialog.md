# Adding a Note never opens a dialog: the Note is typed in place, and Enter starts the next one

## Context

Brainstorm exists because other sticky-note apps put a pop-up between the idea and the board: tap
*add*, a dialog asks for the text, confirm, the dialog closes, repeat. In a brainstorm the ideas come
in runs, and each dialog breaks the run. The owner's own lead was "tap the board and type in place".

On a phone the soft keyboard covers about half the screen, so wherever the Note is typed, the Board
has to make room for it.

## Decision

- **Tapping empty Board** puts a blank **Note** at the tap point, focused, with the keyboard up. The
  user types on the Note itself; there is no separate text field.
- **The `+` button** puts it at the free **Slot** nearest the middle of the visible Board, for
  one-handed use; the Board then pans it above the keyboard as the keyboard rises.
- **Enter commits and chains.** The keyboard's action key is *Next* (`ImeAction.Next`), not a line
  break. It commits the Note and opens a blank one in the next free Slot of the **Chain**: to the
  right, wrapping to a new row under the Chain's first Note. A row ends at the right edge of the
  Board area visible when the Chain starts: that width in board units at the current zoom, at least
  one Slot. The keyboard stays up throughout.
- **A tap during a Chain keeps typing.** A tap on empty Board commits the current Note and starts a
  new Chain at the tap point; a tap on an existing Note commits and switches to editing that Note.
  The keyboard stays up.
- **Back, or the keyboard being hidden, ends the Chain.** The first Back often only hides the
  keyboard, as does the keyboard's own hide key; either ends the Chain exactly like Back. A Note left
  empty is dropped without a word.
- **The Board pans itself** so the Note being typed sits just above the keyboard, and zooms to at
  least 1× while a Note is typed so the text is legible.
- **Tapping an existing Note** edits it in place the same way. The editing row under it has a delete
  button, and clearing the text and leaving also deletes it, both with undo (ADR-0010). Phase 1 ships
  the row with delete only; phase 2 adds the Colour swatches (ADR-0009).
- Every keystroke is saved, so process death mid-Chain loses at most the Note's last character.

A Slot is a cell of an invisible grid of Note-sized cells; a Slot is free when no Note overlaps it.
Placement is a pure function of the existing Notes, the Chain's start and its row width, and has its
own unit tests.

## Alternatives

- **Tap and type, one Note per tap.** The most spatial control, but every Note costs a reach to the
  top half of the screen, the only part the keyboard leaves tappable. Slow for a run of ideas and poor
  one-handed. Tapping empty Board still works this way; it is the first step of a Chain.
- **A chat-style input bar above the keyboard** that drops each line onto the Board. The fastest
  capture, but the user types away from the Note, placement is entirely automatic, and the bar is a
  permanent piece of UI on an otherwise bare Board.
- **A dialog or bottom sheet.** The thing the app exists to remove.

## Consequences

- A Note cannot contain a line break typed with Enter. Notes are short; the text wraps.
- Some keyboards ignore `ImeAction.Next` or show it as a plain Enter. The Chain must also trigger on
  a newline arriving in the text, and phase 1 reads it on Gboard and the AOSP keyboard.
- Auto-panning means the Board moves under the user while they type, which phase 1 has to make feel
  steady rather than jumpy.

## Amendment, 2026-11-13: what phase 1 settled

Built and read in [`phase-1.md`](../phase-1.md); the readings and their commands are there.

- **The editor travels.** One text field serves the whole Board: when Enter moves the Chain on, the
  field is cleared and drawn at the next Note's place, so focus never changes hands. The gate's
  verdict 1: in ten Enters it never hid the keyboard on Gboard (API 36, 30 and 26) or on the AOSP
  keyboard (API 32), where a field per Note hid it once on API 36 (section 1).
- **The action key each keyboard shows** for `ImeAction.Next`: Gboard its Next key (→|), the AOSP
  keyboard a round key with a `>` chevron. Both reach the editor as a keyboard action. **A hardware
  Enter** arrives as a typed line break, and the newline fallback chains on it with the keyboard up.
  A third-party or vendor keyboard that restarts its input on a cleared field is still possible;
  no emulator carries one.
- **Enter on an empty Note does nothing**, a new blank one or an existing one the user emptied; the
  Note is left by a tap elsewhere, Back or a hidden keyboard. The owner's call: a second Enter
  ending the Chain would be a new rule, and a stray double Enter would close the keyboard mid-run.
- **A hidden keyboard ends the Chain only when no show follows within 500 ms.** A rotation blinks
  the keyboard (`small-api30`), and without the window it ended a Chain nobody ended. The window
  is shorter than the keyboard's own slide away, so Back still feels immediate.
- **"Zooms to at least 1× while a Note is typed" moves to phase 2**, with the pinch: until then
  nothing can set a zoom other than 1, so no phase 1 reading could exercise it. The Board's auto-pan
  stands, moving by the least that brings the Note and its editing row above the keyboard.
- **Tap a Note to edit it**: it opens with its text and the keyboard up, and Enter chains from it,
  the Chain anchored at that Note. **Delete note** in the editing row soft-deletes it with *Undo*
  (ADR-0010), as leaving an existing Note empty does, with the text it had before the edit.

**Still open, and not decided here:** the editing row's styling, and whether a Chain's grid extends
to the left of its first Note. Each waits on the owner and gets its own change (*Owner's call* and
*Known gaps* in `phase-1.md`). The app bar and the editing row's place in a short window were
decided the same day (below).

## Amendment, 2026-11-13: a short window gives the app bar's room to the Note

The owner's call, after a design review. In landscape on a phone the keyboard leaves too little of
the Board for a Note and the row under it: on `pixel-api36` a Note tapped near the top had its
*Delete note* under the keyboard, and on `small-api30` the typed Note could not be seen at all.

- **While a Note is edited and the window is under 480 dp tall, the top app bar hides** and the
  Board takes its room. The trigger is the window's height, not the kind of device, and not the
  keyboard: a hardware keyboard keeps the edit with no soft keyboard, and the layout does not change
  mid-edit. The bar hides and returns at once, and the Board under the finger does not move when it
  does. There is no stand-in for Settings or the Board's name; one Back ends the edit and the bar
  returns.
- **In that window the editing row moves beside the Note**, on its end side, the way the Chain
  grows, top-aligned and scaled with it. It does not flip at the screen's edge: the auto-pan brings
  the Note and the row in together, and a Chain's rows end early enough that the last column's row
  fits without a sideways pan. The row may overlap the next Slot's edge and an existing Note
  beside it; placement ignores it.
- Everywhere else, portrait included, nothing changes: the bar stays and the row sits under the
  Note.

- **The undo snackbar gives way there too** (decided 2026-11-17): while a deletion can be undone,
  its *Undo* sits in the Editing row after *Delete note*, and the snackbar is not drawn (ADR-0010's
  amendment). In the shortest landscape windows the snackbar left no room for the Note.

Read on the emulators in `phase-1.md` (R15 and *Known gaps*).
