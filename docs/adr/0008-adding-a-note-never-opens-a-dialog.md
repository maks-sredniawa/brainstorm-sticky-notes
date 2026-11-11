# Adding a note never opens a dialog: the note is typed in place, and Enter starts the next one

## Context

Brainstorm exists because other sticky-note apps put a pop-up between the idea and the board: tap
*add*, a dialog asks for the text, confirm, the dialog closes, repeat. In a brainstorm the ideas come
in runs, and each dialog breaks the run. The owner's own lead was "tap the board and type in place".

On a phone the soft keyboard covers about half the screen, so wherever the note is typed, the board
has to make room for it.

## Decision

- **Tapping empty board** puts a blank **Note** at the tap point, focused, with the keyboard up. The
  user types on the Note itself; there is no separate text field.
- **The `+` button** does the same at the next free **Slot** nearest the middle of the part of the
  board the keyboard leaves visible, for one-handed use.
- **Enter commits and chains.** The keyboard's action key is *Next* (`ImeAction.Next`), not a line
  break. It commits the Note and opens a blank one in the next free Slot of the **Chain**: to the
  right, wrapping to a new row under the Chain's first Note. The keyboard stays up throughout.
- **Back, or a tap outside the Note, ends the Chain.** A Note left empty is dropped without a word.
- **The board pans itself** so the Note being typed sits just above the keyboard.
- **Tapping an existing Note** edits it in place the same way; clearing its text and leaving deletes
  it, with undo (ADR-0010).
- Every keystroke is saved, so process death mid-Chain loses at most the Note's last character.

A Slot is a cell of an invisible grid of Note-sized cells; a Slot is free when no Note overlaps it.
Placement is a pure function of the existing Notes and the Chain's start, and has its own unit tests.

## Alternatives

- **Tap and type, one Note per tap.** The most spatial control, but every Note costs a reach to the
  top half of the screen, the only part the keyboard leaves tappable. Slow for a run of ideas and poor
  one-handed. Tapping empty board still works this way; it is the first step of a Chain.
- **A chat-style input bar above the keyboard** that drops each line onto the board. The fastest
  capture, but the user types away from the Note, placement is entirely automatic, and the bar is a
  permanent piece of UI on an otherwise bare board.
- **A dialog or bottom sheet.** The thing the app exists to remove.

## Consequences

- A Note cannot contain a line break typed with Enter. Notes are short; the text wraps.
- Some keyboards ignore `ImeAction.Next` or show it as a plain Enter. The Chain must also trigger on
  a newline arriving in the text, and phase 1 reads it on Gboard and the AOSP keyboard.
- Auto-panning means the board moves under the user while they type, which phase 1 has to make feel
  steady rather than jumpy.
