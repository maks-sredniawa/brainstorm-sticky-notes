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
