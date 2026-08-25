# MineRetro

MineRetro is a Forge 1.20.1 mod that runs libretro games in the server
process and streams video, audio, and controller input to connected clients.

See [CONFIGURATION.md](CONFIGURATION.md) for server-side core, ROM, cartridge,
core option, and save-data configuration.

Build the mod with:

```text
gradlew.bat build
```

The bundled native library is a Windows build. Other platforms require a
matching native build in `config/mineretro/native`.
