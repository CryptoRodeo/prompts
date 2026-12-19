# Prompts - notes for developers and coding agents

Prompts is a Light Phone III tool that gives you a writing prompt, so you put the
phone down and write in a notebook. A good visit is a short one: open, read, close,
write. The README explains it for users. The design and the reasons behind it are in
[docs/design.md](docs/design.md).

## What it must never become

- Something that pulls people back: no streaks, stats, reminders or notifications.
- Something that needs the internet: no network, accounts, analytics or tracking.
- A writing app: the writing happens on paper.

Light's [tool guidelines](https://github.com/lightphone/light-sdk/blob/main/TOOL_GUIDELINES.md)
apply too.

## Build and test

This repo is only the tool. It builds inside a
[light-sdk](https://github.com/lightphone/light-sdk) checkout at the version in
`gradle.properties`, with that checkout's `tool` folder linked to this repo's `tool`.
The README has the one-time setup. From the `light-sdk` folder:

```bash
./gradlew :tool:testDebugUnitTest --rerun   # unit tests
./gradlew :tool:assembleDebug               # build
./gradlew :tool:installDebug                # install on a device or emulator
```

Use `--rerun` after editing only `prompts.txt`. Otherwise Gradle may skip the tests,
because it doesn't count that file as a test input.

## Code map

All code is in `tool/src/main/kotlin/com/cryptorodeo/prompts/`.

- `PromptRepository` - all prompt logic: built-ins, the user's files, search, hide,
  delete, random draws. Plain Kotlin with no Android code; most tests target it.
- `ShuffleBag` - random order with no repeats until every prompt has been shown.
- `TextLines` - reads and edits prompt files line by line.
- `PromptStore` - the user's prompts folder, which the Tool Manager shows and backs up.
- `PromptsViewModel` - base for every screen's logic. It holds the shared state and
  error handling.
- `PromptsUi` - the shared layout and all on-screen messages.
- `HomeScreen`, `AllPromptsScreen`, `HiddenPromptsScreen`, `PromptDetailScreen` - the screens.
- `ToolEntryPoint` - registers the prompts folder with the Tool Manager.

The built-in prompts are in `tool/src/main/assets/prompts.txt`.

## Rules the code depends on

- **Built-in prompt IDs never change.** `hidden.txt` stores IDs, so renumbering would
  hide the wrong prompts. Reword a prompt in place instead.
- **Only one thread touches the repository.** It isn't thread-safe. Reach it only
  through `PromptsViewModel.withRepository`.
- **The Home prompt stays put.** It changes only on Another, or when that prompt is gone.
  Home reloads every time it appears, including on return from the keyboard, so a reload
  must never pick a new prompt.
- **Users' files are edited with care.** They may come from any computer. Keep their
  line endings and byte order mark, change only the line being edited, and check that a
  line still holds the expected text before deleting it.
- **Everything is plain ASCII:** code, prompts and docs. Use straight quotes and
  hyphens, no typographic characters.

## Writing built-in prompts

Write in the spirit of Natalie Goldberg's *Writing Down the Bones*. Prompts are short
and plain, about the writer's own life and ordinary, concrete things. A few are gentle
"imagine" prompts. Avoid plot setups, mysteries, secrets, strangers, and anything heavy
or creepy; users add their own fiction prompts. Every prompt must be original, never
copied from a book. `BuiltinPromptsTest` checks there are exactly 100, with IDs in
order, unique, short and ASCII.

## Before a release

Unit tests don't cover the screens. On an emulator or phone, check:

1. Home shows a prompt. Another changes it.
2. Back, then reopen: the same prompt is still there.
3. Add a prompt. Adding it again shows "Already in your prompts."
4. Search, then clear the search.
5. Hide a prompt, then restore it from Hidden.
6. Delete one of your own prompts. No cancels; Yes removes it.
7. Change a file through the Tool Manager, reopen, and see the change.

Then raise `versionCode` in `tool/lighttool.toml`.
