# Roadmap

Sequence and status only. The reasoning behind a decision lives in [`docs/adr/`](adr/); the words
live in [`CONTEXT.md`](../CONTEXT.md); commands, layout and house rules live in
[`CLAUDE.md`](../CLAUDE.md).

**This file is the record, not the worklist.** What is still open — the boxes to tick, with the
device state and the commands to read it — lives in [`DOD.md`](DOD.md), which stays short enough to
open every session. Read the phase you are in here; read `DOD.md` to know what to do next.

**A phase being planned or built gets its own file** — `phase-N.md` beside this one — so working on
it costs the phase rather than the whole history. This file stays deliberately thin: one paragraph
per phase, no task lists. The detail is written when the phase opens, not now. The app this template
was extracted from and the first app built from it settled on exactly this split independently.
[`phase-template.md`](phase-template.md) is the shape a phase file settled into; copy it on the day.

## Status

- [x] **Phase 0** — Skeleton: the template's Items, photos, reminders and backup export/restore
  stripped, the `BackupAgent` reduced to checkpointing the WAL; Room kept with the Board and Note
  tables and one default Board; the tip's ask moved to the Board; *Restore to default* made
  undoable; Brainstorm's palette and mark
- [ ] **Phase P** — The pipeline: repository setup, upload key, Play entry, secrets, a green internal upload
- [ ] **Phase 1** — The Chain on one Board (ADR-0008): tap or `+` to place a Note, type on it,
  Enter commits and opens the next, the Board pans above the keyboard, every keystroke saved, tap a
  Note to edit, delete it from its editing row or by clearing it, with undo (ADR-0010)
- [ ] **Phase 2** — Arranging (ADR-0009): pan, pinch zoom, long-press to drag, Colours
- [ ] **Phase 3** — Several Boards: the Board list from the Board's top bar, a new Board opens
  straight onto an empty surface, names edited in place, delete with undo ← **the door: closed
  testing opens after this phase**
- [ ] **Phase N** — Ship shape: listing, screenshots, the App content answers

---

## Rules that cut across every phase

### 1. Decide where the door is, early

**The door** is the first build a stranger installs — closed testing, for a new personal Play
account. Everything that reaches a tester's phone is harder to change afterwards: a stored key, a
permission, a `minSdk`, the `applicationId`. So name the phase the door sits after, and write down what
it freezes. The closed-test window is calendar time and other people's replies, so later phases can
run while it waits.

**Do not plan a decision on the testers' answers.** The first app built from this template left two
phases' open questions — defaults, whether a behaviour was too clever — to be asked of its closed-test
testers. The survey that did go out asked none of them, and both closed *unanswered, on the values
that shipped*. What carried
the decisions was the device readings. Decide on a reading, ship a default, and let the mail hand-off
(`ui/support/`, live from the door) tell you if it is wrong.

### 2. When the two halves of a phase cost wildly different amounts, they are two phases

The first app built from this template split every one of its middle phases along cost or along
kind, because in each case a bundle of a cheap item with an expensive one — or a feature with the
safety work it depends on — hid which half was blocking. However neatly one sentence describes both, two costs are two phases.

### 3. A phase proves itself on the phone, not in a test

Every phase ends with readings taken off a real device and written into its `phase-N.md`, with the
command that produced them. A green test run says the code does what the test asked; the phone says
what the ROM allowed. Vendor ROMs are where those two part company.

**But the rule has a second clause, and leaving it out is how a roadmap arrives at no tests at all.**
Most of the risk in an app this size is device behaviour, and none of that is reachable by a unit
test — but the pure functions that *compute or bound a safety value* are the exception, and each of
them fails in exactly the direction the app exists to prevent. So: device behaviour is proven by
measurement; a safety value is proven by test, and **the phase that introduces one introduces its
test**. For the first app built from this template that came to five tests across the whole roadmap
— a window that crosses midnight, two deadlines resolved against a clock, a ramp whose bottom end
turns the backlight off over a live touchscreen, the width of a window that swallows touches, and a
restored intent that had to be refused. Not a testing culture. Five tests standing in front of the
properties `CLAUDE.md` calls load-bearing.

⚠ **Reconcile the list when the roadmap closes, and expect the count to be wrong.** That app planned
four and shipped five: the fifth arrived because a device reading found a fault no test had been
written for. That is the rule working, not an exception to it — the top of a ramp is not visible on a
device until it strands somebody.

### 4. Ask for nothing before the feature that needs it

An app of this shape ends up asking the user for three or four things, and most of them are hand-offs
to settings screens whose result cannot be read back reliably — `appops` has been caught lying about
`SYSTEM_ALERT_WINDOW` on a real phone. So the sequence is a rule rather than a phase:

**Every ask waits for the moment the feature needing it is switched on. The phase that introduces an
ask owns its hand-off, its re-read, and what the user sees when the answer is no.**

**Brainstorm asks for nothing.** It needs no runtime permission, no settings hand-off and no
battery exemption: it stores Notes on the device and does no background work. A phase that wants
to add an ask adds a row here first, with the moment it is made and what the user sees on a no.

| Ask | Made when | Phase |
| --- | --- | --- |
| *(none)* | | |

**The third clause is the one that gets left out, and it is the one that generates support mail.**
These denials nearly all fail *silently*: a denied notification permission leaves a foreground
service running with no way to stop it, a denied autostart leaves reboot restore never firing, a
denied battery exemption leaves a schedule never firing. In each case the app knows and the user does
not. A re-read tells the app; **nothing tells the person holding the phone** unless a screen does.
`ui/common/Surfaces.kt`'s `WarningBanner` is the idiom for a state the app can re-read; a permanent
row that makes no claim is the idiom for one it cannot.

**Autostart is the case where even the re-read is out of reach.** It is not an appop and there is no
API for it, so no code of yours can tell a granted state from a denied one — only
`scripts/device-gate.py`, over `adb`, run by you. The clause survives it: the phase still owns the
hand-off and still owns saying what a denial costs, without claiming to know the answer. What changes
is only who can check.

**The same logic applies to side effects, not only to permissions.** A feature that makes one of the
phone's own controls go inert is a system control that appears broken, caused by you. The phase that
introduces the behaviour owns saying so.

---

## Phase 0 — Skeleton

The template's placeholder domain goes, with every module Brainstorm does not use: photos and the
media pipeline, reminders and WorkManager, and the backup export/restore screens with their
manifest. The custom `BackupAgent` stays, reduced to checkpointing the WAL before the platform backs
up the database. ADR-0002, 0003, 0005 and 0007 get their amendments as their modules go. ADR-0005's
records that the agent only checkpoints the WAL, that Auto Backup carries the database and the
preferences store, and that there is no manual export. ADR-0007's moves the tip's ask from the Items
screen to the Board, once 30 live Notes and 30 days are both reached, and asks once rather than once
per install, flipping its "asked once more after a move" consequence, since the answer now travels
with Auto Backup.

Settings' *Restore to default* loses its confirmation dialog: it resets at once with an *Undo*
snackbar (ADR-0010). Room stays, because Notes are read per Board and written one at a time
(ADR-0009). Schema 1 already holds every column phases 1–3 need: a Note's Colour, stacking order and
deleted-at; a Board's name, pan x/y, zoom and deleted-at. So later phases add screens rather than
migrations. The app opens on a single default Board. The palette and the mark are chosen here, as a
design question put to the owner with options. Built: [`phase-0.md`](phase-0.md).

## Phase P — The pipeline

`DOD.md`'s *Before the first upload*: the release-please token, the upload key and its off-machine
backup, the Play entry for `com.maksforge.brainstorm`, the service account, and one green internal
upload.

## Phase 1 — The Chain

The one mechanism the app exists for, on one Board, and nothing else. ADR-0008's "zoom to at least
1× while typing" moves to phase 2, the first phase that can set a zoom other than 1. Readings: a run
of twenty Notes typed with Enter on `pixel-api36` and `small-api30`, on Gboard and on the AOSP
keyboard, and on `urgent-api26`, where the gate first reads whether Compose sees the keyboard below
API 30; the typed Note never under the keyboard; hiding the keyboard, by the first Back or the
keyboard's own hide key, ends the Chain like Back; process death mid-Chain keeps the text and leaves
no blank Note; a kill during the undo window leaves no deleted Note after the next start; a rotation
keeps the text and an open undo window; no window but the Board's appears at any point
(`dumpsys window`). Tests: Slot placement never overlaps a Note and wraps under the Chain's first
Note at the row width it is given. Being built: [`phase-1.md`](phase-1.md).

## Phase 2 — Arranging

The gestures of ADR-0009, and the Colour swatches added to the editing row beside delete. With the
pinch comes ADR-0008's zoom to at least 1× while a Note is typed. Tests:
the board-to-screen transform round-trips at every zoom. Readings: the gesture table on the emulators, and frame timing while dragging on a
Board of 200 Notes on the test phone, since an emulator renders in software.

## Phase 3 — Several Boards

The Board list, reached from the Board's top bar; the app still opens on the last Board used. A
new Board with a default name edited in place; delete with undo. Then the door: closed testing.

## Not in this plan

- **Anything over the network**: no sync, no accounts, no sharing or collaboration, no analytics.
  Backup is the platform's Auto Backup.
- **Ads**, ever.
- **Images, drawings or attachments** on Notes, **arrows** between Notes, and **reminders**.
- **A pop-up of any kind** (ADR-0008, ADR-0010). Play's purchase sheet for the Tip is the one
  exception: system UI the app cannot replace.
