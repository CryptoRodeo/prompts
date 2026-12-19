# Prompts

A writing prompt picker for the Light Phone III.

Open Prompts, get a prompt, put the phone down, and write in your notebook.
That's the whole idea: less time on the phone, more time writing.

Inspired by Natalie Goldberg's *Writing Down the Bones*: short, concrete prompts
and timed practice. Every prompt says "Write for 10 minutes. Keep your hand moving."

<p>
  <img src="docs/screenshots/home.png" alt="Home screen showing the prompt Write about apples." width="320">
  <img src="docs/screenshots/all-prompts.png" alt="All prompts list with a search option" width="320">
  <img src="docs/screenshots/prompt-detail.png" alt="A single prompt, Describe the light in the room you are in, with a Hide option" width="320">
</p>

## What it does

- **A prompt the moment you open it.** No menus to get through first.
- **Another** gives you a new one. You won't see a repeat until you've seen them all.
- **Your prompt stays put.** Close the tool to write, open it again to re-read the
  same prompt. It only changes when you tap Another.
- **100 built-in prompts**, short and plain, mostly about your own life, all original.
  Want fiction? Add your own story prompts.
- **All prompts** lists everything, with **Search** to find a prompt by any word in it.
- **Add your own** prompts, on the phone or from your computer.
- **Hide** built-in prompts you don't like. Restore them any time from the Hidden list.

No internet, no accounts, no tracking, no notifications. Everything stays on your phone.

## Adding your own prompts

**On the phone:** tap Add, type your prompt, and submit.

**From your computer:** open the Light Tool Manager in your browser and go to
Prompts. Your prompts live in plain text files there:

- `my-prompts.txt` holds the prompts you add on the phone. One prompt per line.
- Any other `.txt` file you upload works too, for example `fiction.txt`.
- `hidden.txt` lists the built-in prompts you've hidden. Delete a line to bring one back.

Download a file, edit it in any text editor, and upload it again. Your changes
show up the next time you open Prompts. These files are included in your phone's backups.

## Building it

This repo holds only the tool. It builds inside a checkout of the
[Light SDK](https://github.com/lightphone/light-sdk), at the version pinned in
`gradle.properties` (`sdkVersion`), with this repo's `tool/` in place of the SDK's.

One-time setup, with both folders side by side:

```bash
git clone https://github.com/lightphone/light-sdk
cd light-sdk
git checkout v0.4.6                 # match sdkVersion in gradle.properties
rm -rf tool && ln -s ../prompts/tool tool
```

Then, from `light-sdk`:

```bash
./gradlew :tool:testDebugUnitTest   # run the tests
./gradlew :tool:installDebug        # install on a connected device or emulator
```

Or open `light-sdk` in Android Studio and run the `tool` configuration. Edits
land in this repo, because `tool` is a link to it. To test on an emulator set up
like a Light Phone, see the SDK's
[LightOS emulator guide](https://github.com/lightphone/light-sdk/tree/main/docs/system_app).

The built-in prompts are in `tool/src/main/assets/prompts.txt`, one per line as
`ID|text`. IDs never change, so hidden prompts stay hidden when wording is edited.
How the tool is designed, and why, is in [docs/design.md](docs/design.md).

## About

Prompts is a community tool. It is not made or endorsed by Light.
