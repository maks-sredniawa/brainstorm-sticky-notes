# Brainstorm

A sticky-notes board for brainstorming. Tap the board and type straight onto a note — no pop-up in
the way — and Enter starts the next note beside it, so you can get a run of ideas down as fast as
you think of them. Then drag them into groups.

Everything stays on the phone. Free, no ads, no account.

## Status

In development. The app opens on a Board and shows its Notes; typing them in place comes next
([docs/PLAN.md](docs/PLAN.md)). Nothing is on Play yet.

## Contributing

Brainstorm is source-available, not open source: read it, verify it, file issues. Pull requests are not
accepted — see [LICENSE](LICENSE).

## Build

```bash
./gradlew assembleDebug          # build
./gradlew installDebug           # build + install on the connected phone
./gradlew test                   # JVM unit tests
./gradlew connectedAndroidTest   # instrumented tests — needs a device
./gradlew spotlessApply          # format (the CI gate is spotlessCheck)
python3 scripts/project.py       # what the toolchain thinks this app is called
```

Commit subjects are [Conventional Commits](https://www.conventionalcommits.org); release-please
derives the version and `CHANGELOG.md` from them. See [docs/RELEASING.md](docs/RELEASING.md).
