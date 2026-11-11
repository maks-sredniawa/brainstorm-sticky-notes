# Nothing asks for confirmation: every removal has undo instead

## Context

ADR-0008 removes the dialog from adding a Note. The same app asking "Delete this note?" or "Name your
new board" would put the pop-up straight back, one step later.

## Decision

- **No confirmation dialogs anywhere in the app.** Deleting a Note or a Board happens at once and
  shows a snackbar with *Undo*; the row stays recoverable until the snackbar is dismissed or the
  app goes to the background.
- **A new Board needs no name to exist.** It opens straight onto its empty canvas with a default name,
  and the name is edited in place in the Board's top bar, the same way a Note is typed.
- A snackbar is not a dialog for this purpose: it does not take focus, block input or need an answer.

## Alternatives

- **Confirm only Board deletion**, since it removes many Notes at once. Rejected: an undo covers the
  same mistake without asking every user every time, and the app would then have exactly one pop-up.
- **A trash that keeps deleted Notes for 30 days.** More forgiving, but a second place to look after,
  and more than a brainstorm needs. Undo plus Auto Backup is enough.

## Consequences

- Deletion is a soft delete until the undo window closes, which the DAOs and the Board's Flow must
  respect so an undone Note reappears where it was, in the same stacking order.
- Any new feature that is tempted to ask a question has to find an in-place way to do it, or come
  back here with a new ADR.
