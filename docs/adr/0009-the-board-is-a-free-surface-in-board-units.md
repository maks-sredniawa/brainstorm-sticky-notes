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

## Amendment, 2026-11-11: the Colour values, and dark Notes in the dark theme

The six Colours, in this order, with `onSurface` text on every one (each at least 4.5:1):

| Colour | Light | Dark |
| --- | --- | --- |
| yellow | `FFE87E` | `524610` |
| orange | `FFBE8D` | `8E500E` |
| pink | `FFCDE0` | `743B54` |
| green | `ABEFC3` | `1E5035` |
| blue | `ADD5FF` | `20537D` |
| grey | `F3F0F5` | `5E5E64` |

These twelve values are the one allowed set of colour literals outside the generated scheme, an
exception to [ADR-0006](0006-the-app-owns-its-palette-material-you-is-opt-in.md) and `CLAUDE.md`'s
no-literal rule. They live in one file, `ui/board/NoteColours.kt`, keyed by the stored `NoteColour`
name, and nowhere else.

Measured under a full-severity colour-vision simulation (Machado 2009), as CIE76 ΔE over all fifteen
pairs in each theme, the closest pair is:

| Theme | Protanopia | Deuteranopia |
| --- | --- | --- |
| light | pink / grey, 10.4 | pink / grey, 7.0 |
| dark | pink / grey, 11.3 | pink / grey, 6.1 |

Dark orange is lighter and more saturated than its neighbours so that it stays clear of dark yellow,
the default Colour, under protanopia (12.4; 18.6 under deuteranopia). Pink and grey, the weakest pair
for a deuteranope, also differ in brightness (1.23:1 light, 1.31:1 dark).

**Notes take the dark tone in the dark theme**, even though dark yellow reads as olive. The
alternative, paper-light Notes with a fixed dark ink in both themes, puts bright patches on a dark
screen and breaks the rule that Note text is `onSurface`. The owner chose the dark tones.

The Board itself is `surfaceContainer`, and a Note's colour barely differs from it (light yellow is
1.05:1), so every Note carries a shadow and an `outlineVariant` hairline to stand off the Board.
