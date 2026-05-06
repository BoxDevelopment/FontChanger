# FontChanger (Forge 1.8.9)

Font changer for strings that begin with a prefix

## What this mod includes
- In-game commands:
  - `/fontchange` (or `/fontname`) to open the in-game config UI
  - `/fontchange open` (or `/fontname open`) to open the in-game config UI
  - `/fontchange list` (or `/fontname list`) to show available fonts
  - `/fontchange change <font>` (or `/fontname change <font>`) to switch the global HUD custom font
  - `/fontchange toggle` to globally enable/disable all custom font behavior
  - `/fontchange save` to persist current global toggle + selected font + font scale to disk
  - `/fontchange status` to view current global toggle + selected font + font scale
  - `change` and `toggle` also auto-save, and saved values are auto-loaded on relaunch
- In-game config UI:
  - Open with `/fontchange`
  - Change global enable/disable and font scale
  - Manage custom prefixes in a left-side prefix list
  - Add new prefixes from the UI and assign each prefix to a font
  - Font selection list is populated from `.minecraft\FontChanger\fonts`
  - Each list entry is previewed using its own native font renderer when available

## Custom font HUD text
- Put your `.ttf` or `.otf` files in `.minecraft\FontChanger\fonts`
- The selected font can override global HUD text rendering (including other mods) via `Minecraft.fontRendererObj`
- Chat rendering is excluded (chat HUD + chat screen keep vanilla font, (unless you are typing?? then it appears in that chatbox)
- Any configured prefix can use custom font rendering (prefix is stripped before rendering)
- Default legacy prefix `{f}` is still present and configurable
- Width behavior: only strings with configured prefixes use custom font metrics; all unprefixed text keeps vanilla width handling


Contribute if you want, I'll accept useful pull requests

Coded with Claude
Skidded from Raven BS (with consent!)

<img width="728" height="211" alt="consent" src="https://github.com/user-attachments/assets/fecd2d41-0f9b-43c0-a809-94c5bd502975" />
