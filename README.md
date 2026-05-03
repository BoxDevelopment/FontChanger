# FontChanger (Forge 1.8.9)

Custom HUD font changer mod for Minecraft 1.8.9 (Forge).

## What this mod includes

- ForgeGradle setup for 1.8.9
- A minimal `@Mod` entry class (`Main.java`)
- `mcmod.info` metadata wiring
- Custom font renderer pipeline for HUD text (`font` + `hud` packages)

## Reuse steps

1. Update `group` and `archivesBaseName` in `build.gradle`
2. Update `MOD_ID`, `MOD_NAME`, and `VERSION` in `Main.java`
3. Update fields in `src/main/resources/mcmod.info`
4. Add your own features/events/commands under `src/main/java`

## Custom font override

- Put your `.ttf` or `.otf` files in `.minecraft\FontChanger\fonts`
- Set `HudTextFeature.FONT_FAMILY` to the font file name without extension
- The selected font overrides existing text rendering via `Minecraft.fontRendererObj`
- Chat rendering is excluded (chat HUD + chat screen keep vanilla font)
- Only strings that start with `{f}` use the custom font (the prefix is stripped before rendering)
- Width behavior: only strings with a `{f}` prefix use custom font metrics; all unprefixed text keeps vanilla width handling
- In-game commands:
  - `/fontchange list` (or `/fontname list`) to show available fonts
  - `/fontchange change <font>` (or `/fontname change <font>`) to switch the global HUD custom font
  - `/fontchange toggle` to globally enable/disable all custom font behavior
  - `/fontchange save` to persist current global toggle + selected font to disk
  - `/fontchange status` to view current global toggle + selected font
  - `change` and `toggle` also auto-save, and saved values are auto-loaded on relaunch
