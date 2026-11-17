# Nothing asks for confirmation: every removal has undo instead

## Context

ADR-0008 removes the dialog from adding a Note. The same app asking "Delete this note?" or "Name your
new board" would put the pop-up straight back, one step later.

## Decision

- **No confirmation dialogs anywhere in the app.** The one exception is Play's purchase sheet for
  the Tip (ADR-0007): system UI the app cannot replace.
- **Deleting a Note or a Board** happens at once and shows a snackbar with *Undo*; the row stays
  recoverable until the snackbar is dismissed or the app goes to the background.
- **Settings' *Restore to default* resets at once** and shows a snackbar with *Undo*, in place of
  the template's confirmation dialog (phase 0).
- **A new Board needs no name to exist.** It opens straight onto an empty surface with a default name,
  and the name is edited in place in the Board's top bar, the same way a Note is typed.
- A snackbar is not a dialog for this purpose: it does not take focus, block input or need an answer.

## Alternatives

- **Confirm only Board deletion**, since it removes many Notes at once. Rejected: an undo covers the
  same mistake without asking every user every time, and the app would then have exactly one pop-up.
- **A trash that keeps deleted Notes for 30 days.** More forgiving, but a second place to look after,
  and more than a brainstorm needs. Undo plus Auto Backup is enough.

## Consequences

- Deletion is a soft delete until the undo window closes, which the DAOs and the Board's Flow must
  respect so an undone Note reappears where it was, in the same stacking order. Rows still marked
  deleted at the next app start are purged then, which covers a process death during the undo window.
- Any new feature that is tempted to ask a question has to find an in-place way to do it, or come
  back here with a new ADR.

## Amendment, 2026-11-17: Undo in the Editing row on a short window

While a Note is edited on a window under 480 dp tall (ADR-0008's second amendment), the snackbar's
*Undo* moves into the Editing row after *Delete note* for the rest of the same undo window, which
closes exactly as before.
