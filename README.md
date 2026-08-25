# MineRetro middle layer

This directory builds the server-side libretro frontend. The exported API is
handle-based so each emulator session owns its callbacks, directories, core
options, and save RAM.

The Windows build requires MinGW or Visual C++:

```text
g++ -std=c++20 -O2 -shared -static-libgcc -static-libstdc++ -Isrc src/mineretro.cc -o build/libMineretro.dll
```

Copy the resulting library to the mod's `config/mineretro/native` directory or
let the mod use the bundled Windows library. The mod can also load matching
`.so` and `.dylib` files when a platform build is supplied.
