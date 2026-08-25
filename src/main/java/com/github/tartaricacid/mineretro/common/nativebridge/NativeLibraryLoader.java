package com.github.tartaricacid.mineretro.common.nativebridge;

import com.github.tartaricacid.mineretro.Mineretro;
import com.sun.jna.Native;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

final class NativeLibraryLoader {
    private NativeLibraryLoader() {
    }

    static MineretroNative load() {
        String resourceName = "/libMineretro.dll";
        try (InputStream input = NativeLibraryLoader.class.getResourceAsStream(resourceName)) {
            if (input != null) {
                Path extracted = Files.createTempFile("mineretro-native-", ".dll");
                Files.copy(input, extracted, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                extracted.toFile().deleteOnExit();
                return Native.load(extracted.toAbsolutePath().toString(), MineretroNative.class);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Unable to extract the bundled MineRetro native library: " + e.getMessage(), e);
        }

        try {
            return Native.load("libMineretro", MineretroNative.class);
        } catch (UnsatisfiedLinkError error) {
            throw new IllegalStateException("The bundled MineRetro native library could not be loaded: " + error.getMessage(), error);
        }
    }
}
