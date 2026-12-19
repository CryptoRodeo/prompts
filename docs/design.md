# Prompts - design

Date: 2026-12-17
Tool label: Prompts
Tool id: com.cryptorodeo.prompts

## Intent

A LightOS tool that hands the user a writing prompt so they put the phone
down and write in a paper notebook. The tool is a small prompt picker, not a
writing app. Success is a short visit: open, get a prompt, close, write.

Inspiration: Natalie Goldberg, "Writing Down the Bones" - short, concrete
prompts and timed practice ("keep your hand moving").

## Goals

- Show a random prompt the moment the tool opens.
- Ship 100 built-in prompts.
- Let users add their own prompts, on the phone or from a computer.
- See all prompts in a list, search them, and draw one at random.
- Let users hide built-in prompts they do not like, and restore them.

## Non-goals

- No writing inside the tool, no saved entries, no history of what was written.
- No timer (the phone already has one).
- No streaks, reminders, notifications, or stats.
- No network access, no accounts, no analytics.

## Anti-goals (failure even if it works)

- Anything that makes the user come back to check the tool repeatedly
  (Light TOOL_GUIDELINES.md: intentionality, no feeds).
- Prompts copied from "Writing Down the Bones" or any other book. All 100
  must be original.

## Constraints

- Built in this repo's `tool` module with the Light SDK (`:sdk:client`),
  Kotlin, Compose, MVVM (`LightScreen` / `LightViewModel`), Light UI
  components (`LightText`, `LightTextField`, `lightClickable`, etc).
- Text entry via `editText(...)` (opens the keyboard app full screen).
- User data lives under `LightFileShare` (`files/shared`) so the Tool
  Manager and backups can see it.
- Plain ASCII in all source, prompt text, and docs.
- The user makes all git commits; the builder does not commit.

## Approaches considered

1. Plain files (chosen). Built-ins ship as a text file in the APK. User
   prompts and the hidden list are text files in the shared directory. One
   Kotlin class loads, merges, and edits them. Works with the Tool Manager
   and backups, no new dependencies.
2. Built-ins as a Kotlin list in code. Barely simpler; editing or adding
   built-in prompts means touching code instead of a text file. Rejected.
3. A database (Room). Easy search, but the Tool Manager cannot edit it,
   which breaks "add prompts from a computer", and it adds a dependency.
   Rejected.

## Decided design

### Tool setup

- `tool/lighttool.toml`: `id = "com.cryptorodeo.prompts"`,
  `label = "Prompts"`, `permissions = []` (drop INTERNET),
  `capabilities = ["tool-manager-provider"]`.
- Move the code to package `com.cryptorodeo.prompts`. Remove the sample
  `DetailScreen` (it uses the network) and the sample HomeScreen content.
- `ToolEntryPoint` keeps `onToolCreate` minimal and overrides
  `getToolManagerManifest()` (below). Push handling is not needed.

### Data

Built-in prompts: `tool/src/main/assets/prompts.txt`, one prompt per line,
format `ID|text`, e.g. `b001|Write about a door you never opened.`
IDs are fixed forever, so hiding survives future edits to the wording.
Blank lines and lines starting with `#` are ignored.

User data, in `LightFileShare` under folder `prompts/`:

- `prompts/my-prompts.txt` - the user's prompts, one per line, plain text
  (no IDs). Prompts added on the phone are appended here.
- `prompts/hidden.txt` - IDs of hidden built-in prompts, one per line.

Every `.txt` file in `prompts/` other than `hidden.txt` is read as user
prompts, so a user who uploads `fiction.txt` from a computer just gets
those prompts too. Blank lines are skipped; leading and trailing spaces are
trimmed. Duplicates are not merged: every line is its own prompt. (Builder
call, to keep delete simple.) Add ignores text that already exactly matches
an existing prompt, ignoring case, and says "Already in your prompts."

A user prompt's identity is its file plus its line number at load time.
Deleting it on the phone removes that one line from that file and rewrites
the file with `writeStream` (atomic). If the file changed since it was
loaded and that line no longer matches the text, reload and do nothing.
IDs in `hidden.txt` that match no built-in are ignored.

Files are re-read in `onScreenShow` of the home and list screens, so
changes from the Tool Manager show up the next time those screens appear.
Note that `onScreenShow` also fires when returning from another app or from
the keyboard, so reloading must not change the prompt the user is looking
at (see "Current prompt" below).

### Tool Manager and backups

`getToolManagerManifest()` returns one leaf:
`ClientLeafNode(FileBrowserSpec(label = "Prompts", path = "prompts",
headerText = "Your prompts. One prompt per line in any .txt file. hidden.txt
lists built-in prompts you have hidden."), canBeBackedUp = true)`.

From a computer the user downloads `my-prompts.txt`, edits it, and uploads
it again (or uploads new .txt files). `onToolManagerDataUpdate()` does
nothing; the next foreground re-read picks up changes.

### PromptRepository (plain Kotlin, unit tested)

One class owns all prompt logic. It takes the built-in text and a small
file-access interface (so tests can use an in-memory fake instead of
`LightFileShare`).

- `all(): List<Prompt>` - visible built-ins plus user prompts.
  `Prompt(id, text, isUser, sourceFile?)`.
- `hidden(): List<Prompt>` - hidden built-ins.
- `search(query)` - case-insensitive substring match on text; empty query
  returns `all()`.
- `next()` - random draw with a shuffle bag: no prompt repeats until every
  visible prompt has been drawn once; the bag refills when the visible set
  changes. Bag is in memory only (resets when the tool is closed).
- `add(text)` - appends to `my-prompts.txt`; ignores blank text.
- `delete(prompt)` - user prompts only.
- `hide(prompt)` / `restore(prompt)` - built-ins only, edits `hidden.txt`.
- If every prompt is hidden and there are no user prompts, `next()` returns
  null and Home shows "All prompts are hidden. Restore some in All."

### Current prompt (builder call)

The prompt on Home stays put until the user taps "Another" or the tool's
process is gone. Returning from another app, the keyboard, or the list
keeps the same prompt, because the user may come back mid-write to re-read
it. The Home view model holds the current prompt separately from the
loaded list. A draw happens only on first show (no current prompt), on
"Another", or when the current prompt no longer exists after a reload
(hidden, deleted, or removed from a file). The shuffle bag refills only
when it is empty or the set of visible prompt texts changed, not on every
reload.

Picking a prompt from the list opens its detail screen, and that screen is
where the user reads it while writing; there is no "use this on Home"
action. LightOS keeps the screen stack, so coming back returns to it.

### Screens

```
+---------------------------+    +---------------------------+
| Prompt                    |    | All prompts (112)  Search |
|                           |    |                           |
|  Write about a door you   |    | A smell that takes you... |
|  never opened.            |    | Write about a door you... |
|                           |    | * My: the last time I ... |
|  Write for 10 minutes.    |    | ...                       |
|  Keep your hand moving.   |    | Hidden (3)                |
|  Another    All    Add    |    |                           |
+---------------------------+    +---------------------------+
```

- Home: shows `next()` immediately on open. "Another" draws again. "All"
  opens the list. "Add" opens `editText(title = "New prompt")`; on submit,
  the prompt is saved and shown on Home as the current prompt. Under every
  prompt, a small fixed line: "Write for 10 minutes. Keep your hand moving."
- All prompts: scrolling list of every visible prompt, user prompts marked
  as the user's own. Count in the header. "Search" opens `editText`; the
  submitted query filters the list and is shown with a way to clear it. A
  "Hidden (n)" entry at the bottom opens the list of hidden built-ins.
- Prompt detail (tap any prompt): the prompt full screen with the same
  "10 minutes" line. Actions: "Hide" for built-ins, "Delete" for user
  prompts (with a confirm), "Restore" for hidden ones. Back returns to the
  list.

### The 100 prompts

Original, in Goldberg's style (revised 2026-12-18): about 90 short, plain
prompts about the writer's own life (everyday objects, food, places, people,
weather, what is in front of you) and about 10 gentle "imagine" prompts. No
plot setups, mysteries, secrets or strangers. Users add their own fiction
prompts. Plain ASCII, IDs b001-b100.

### Testing

- Unit tests for `PromptRepository`: parsing (comments, blanks, IDs,
  trimming, duplicates), multiple user files, add, delete, hide, restore,
  search, shuffle bag never repeats within a cycle, all-hidden case.
- A unit test that `prompts.txt` has exactly 100 lines with unique IDs,
  non-empty text, and ASCII only.
- Manual check on the LightOS emulator: open, draw, search, add, hide,
  restore, delete, and edit `my-prompts.txt` via the Tool Manager.

## Left to the builder

- Exact Compose layout, typography, and which Light UI components to use,
  following the `examples/ui-demo` patterns.
- Whether the repository is shared through the entry point or created per
  view model.
- Wording of buttons and empty states beyond what is stated above.
