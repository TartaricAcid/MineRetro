# MineRetro server configuration

The emulator runs in the server JVM. Clients do not need cores or ROM files.

After the first server start, MineRetro creates these directories:

```text
config/mineretro/
  cores/       core definition JSON files
  games/       game definition JSON files
  core/        native libretro core files
  game/        ROM files
  native/      libMineretro.dll, libMineretro.so, or libMineretro.dylib
  system/      BIOS and core system files
  save/        SRAM and other frontend save data
```

A core definition maps a stable id to a native core and its options:

```json
{
  "id": "nes",
  "path": "core/fceumm_libretro.dll",
  "supportsNoGame": false,
  "options": {
    "fceumm_region": "Auto"
  }
}
```

A game definition maps a cartridge id to a core and ROM. The `rom` field may
be empty for a core that supports `retro_load_game(nullptr)`:

```json
{
  "id": "super_mario_bros",
  "title": "Super Mario Bros.",
  "core": "nes",
  "rom": "game/super_mario_bros.nes",
  "players": 2
}
```

Paths are relative to `config/mineretro` unless they are absolute. JSON files
are read on server start and can be refreshed with `/mineretro reload`. New
cartridges can be given with `/mineretro cartridge <game_id>`.

Right-click an empty arcade machine with a cartridge to insert it. Right-click
again with an empty hand to join. Sneak-right-click with an empty hand to stop
the session and eject the cartridge.
