# The Board is a free surface: Notes keep their own position in board units

## Context

A board for brainstorming has two halves: getting ideas down (ADR-0008), then moving them around
until groups appear. A fixed grid or list makes the second half impossible; a free surface makes the
gestures compete with each other.

## Decision

- Each **Note** stores its position (`x`, `y`) and a stacking order, in **board units**: dp at zoom 1.
  Screen position is a transform of board units by the **Board**'s pan and zoom, kept in one pure
  function with a round-trip unit test.
- Notes have a fixed width; height grows with the text up to a cap.
- The **Board** pans with one finger on empty board and zooms with a pinch, between 0.25× and 2×.
  The pan and zoom are saved per Board, so it reopens where it was left.
- The gestures are split by where they start and how long they are held:

  | Gesture | On empty board | On a Note |
  | --- | --- | --- |
  | Tap | new Note; during a Chain, commits the current one and starts a new Chain here (ADR-0008) | edit it; during a Chain, commits the current one first |
  | Drag | pan | pan |
  | Long-press, then drag | — | move it, brought to the front |
  | Pinch | zoom | zoom |

- A Note's **Colour** is one of a short fixed set, stored by name, defaulting to yellow. It is chosen
  from a row of swatches shown with the Note being edited, beside its delete button (ADR-0008), never
  from a picker dialog.
- Notes and Boards are Room tables: Notes are read per Board and written one at a time as they move,
  which is the template's test for a table (`docs/optional-modules.md`, *How to decide*). Boards are a
  table because Notes reference them.

## Alternatives

- **A fixed grid that reflows.** Simple, no gestures to arbitrate, and nothing to store but order —
  but it is a list app, and grouping ideas by placing them is the point of a board.
- **Free placement without zoom.** Less gesture code, but a board of fifty Notes no longer fits on a
  phone, and adding zoom later would mean revisiting every gesture anyway.
- **Positions in screen pixels.** Breaks on rotation, density and every zoom level.

## Consequences

- Gesture arbitration is the riskiest code in the app, and it lives in phase 2 with its own readings.
- Long-press is the only way to move a Note. It is the platform's convention for picking something up,
  but it has to be discoverable: phase 2 decides how a first-time user finds it.
