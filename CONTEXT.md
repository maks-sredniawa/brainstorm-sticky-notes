# Vocabulary

The words this app uses, and the ones it does not.

**The rule this file exists to enforce: one concept, one word, everywhere.** The entity, the DAO, the
route key, the string resource and the sentence in the UI all use it. When the domain word and the
user-facing word genuinely differ, both are written here with the difference stated.

## The domain

| Term | Means | Not |
| --- | --- | --- |
| **Board** | one brainstorm: a named surface of Notes, with its own pan and zoom. Polish *tablica* | canvas, wall, project, page |
| **Note** | one idea on a Board: short text, a position and a Colour. Polish *karteczka* | card, sticky, post-it, item |
| **Chain** | the run of Notes typed one after another with Enter, from the first tap until Back or the keyboard is hidden (ADR-0008) | batch, session |
| **Slot** | a Note-sized cell of the invisible grid the Chain and `+` place new Notes on; free when no Note overlaps it | position, cell |
| **Editing row** | the strip that goes with the Note being edited, under it, or at its end side while the window is under 480 dp tall (ADR-0008's second amendment): *Delete note* now, and there *Undo* too while a deletion can be undone (ADR-0010); the Colour swatches from phase 2 (ADR-0008, ADR-0009) | toolbar, menu, actions |
| **Undo window** | the time a deleted Note can still come back: until its snackbar goes, the app goes to the background, or the next deletion (ADR-0010) | grace period, trash |
| **Colour** | one of the fixed set a Note can take, stored by name, yellow by default | theme, tag, label |
| **Tip** | a one-off payment to the developer through Google Play that **unlocks nothing** (ADR-0007). The Board mentions it once, after the 30th Note and 30 days, and Auto Backup carries the answer; Help and feedback offers it for good | donation, support the project, premium, supporter |

## Words we deliberately avoid

- **Pop-up, dialog** — Brainstorm has none (ADR-0008, ADR-0010); Play's purchase sheet for the Tip
  is system UI, the one exception. A snackbar with *Undo* is not one.
- **Post-it** is a trademark: never in code, copy or the listing. **Sticky note** appears only in
  store text, where people search for it; in the app it is a Note.
- **Delete** means gone once the undo snackbar is dismissed or the app goes to the background
  (ADR-0010). There is no archive or trash.

## Naming conventions in code

Some names in this codebase are deliberately generic — `AppDatabase`, `AppTheme`, `AppPreferences`,
`AppContainer`, `MainApplication`, `MainActivity`. They stay correct whatever the app is called, so
renaming the app is a package move rather than a repo-wide find-and-replace. Don't rename them to
match the product; name the *domain* types after the domain instead.
