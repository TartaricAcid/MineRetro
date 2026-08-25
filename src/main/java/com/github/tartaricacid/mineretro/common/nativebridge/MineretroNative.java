package com.github.tartaricacid.mineretro.common.nativebridge;

import com.sun.jna.Callback;
import com.sun.jna.Library;
import com.sun.jna.Pointer;
import com.sun.jna.Structure;

public interface MineretroNative extends Library {
    int RETRO_PIXEL_FORMAT_0RGB1555 = 0;
    int RETRO_PIXEL_FORMAT_XRGB8888 = 1;
    int RETRO_PIXEL_FORMAT_RGB565 = 2;
    int RETRO_DEVICE_JOYPAD = 1;
    int RETRO_DEVICE_MOUSE = 2;
    int RETRO_DEVICE_KEYBOARD = 3;
    int RETRO_DEVICE_NONE = 0;
    int RETRO_DEVICE_ID_MOUSE_X = 0;
    int RETRO_DEVICE_ID_MOUSE_Y = 1;
    int RETRO_DEVICE_ID_MOUSE_LEFT = 2;
    int RETRO_DEVICE_ID_MOUSE_RIGHT = 3;
    int RETRO_DEVICE_ID_MOUSE_WHEELUP = 4;
    int RETRO_DEVICE_ID_MOUSE_WHEELDOWN = 5;
    int RETRO_DEVICE_ID_MOUSE_MIDDLE = 6;
    int RETRO_DEVICE_ID_MOUSE_BUTTON_4 = 9;
    int RETRO_DEVICE_ID_MOUSE_BUTTON_5 = 10;
    int RETRO_DEVICE_ID_JOYPAD_MASK = 256;
    int RETROK_5 = 53;

    static MineretroNative load() {
        return NativeLibraryLoader.load();
    }

    Pointer mineretro_create();

    void mineretro_destroy(Pointer instance);

    int mineretro_load_core(Pointer instance, String corePath);

    void mineretro_unload_core(Pointer instance);

    int mineretro_load_game(Pointer instance, String gamePath);

    void mineretro_unload_game(Pointer instance);

    void mineretro_set_controller_device(Pointer instance, int port, int device);

    void mineretro_run(Pointer instance);

    int mineretro_should_shutdown(Pointer instance);

    void mineretro_keyboard_event(Pointer instance, int keyCode, int pressed);

    void mineretro_set_video(Pointer instance, VideoRefresh callback);

    void mineretro_set_audio(Pointer instance, AudioSample callback);

    void mineretro_set_audio_batch(Pointer instance, AudioSampleBatch callback);

    void mineretro_set_input_poll(Pointer instance, InputPoll callback);

    void mineretro_set_input_state(Pointer instance, InputState callback);

    void mineretro_set_system_and_save_dir(Pointer instance, String systemDir, String saveDir);

    SystemInfo.ByValue mineretro_get_system_info(Pointer instance);

    SystemAvInfo.ByValue mineretro_get_system_av_info(Pointer instance);

    int mineretro_get_pixel_format(Pointer instance);

    int mineretro_get_rotation(Pointer instance);

    int mineretro_get_core_option_count(Pointer instance);

    String mineretro_get_core_option_key(Pointer instance, int index);

    String mineretro_get_core_option_value(Pointer instance, int index);

    int mineretro_set_core_option(Pointer instance, String key, String value);

    int mineretro_save(Pointer instance);

    interface VideoRefresh extends Callback {
        void invoke(Pointer data, int width, int height, long pitch);
    }

    interface AudioSample extends Callback {
        void invoke(short left, short right);
    }

    interface AudioSampleBatch extends Callback {
        long invoke(Pointer data, long frames);
    }

    interface InputPoll extends Callback {
        void invoke();
    }

    interface InputState extends Callback {
        short invoke(int port, int device, int index, int id);
    }

    @Structure.FieldOrder({"base_width", "base_height", "max_width", "max_height", "aspect_ratio"})
    class GameGeometry extends Structure {
        public int base_width;
        public int base_height;
        public int max_width;
        public int max_height;
        public float aspect_ratio;

        public static class ByValue extends GameGeometry implements Structure.ByValue {
        }
    }

    @Structure.FieldOrder({"fps", "sample_rate"})
    class SystemTiming extends Structure {
        public double fps;
        public double sample_rate;

        public static class ByValue extends SystemTiming implements Structure.ByValue {
        }
    }

    @Structure.FieldOrder({"geometry", "timing"})
    class SystemAvInfo extends Structure {
        public GameGeometry.ByValue geometry;
        public SystemTiming.ByValue timing;

        public static class ByValue extends SystemAvInfo implements Structure.ByValue {
        }
    }

    @Structure.FieldOrder({"library_name", "library_version", "valid_extensions", "need_fullpath", "block_extract"})
    class SystemInfo extends Structure {
        public String library_name;
        public String library_version;
        public String valid_extensions;
        public byte need_fullpath;
        public byte block_extract;

        public static class ByValue extends SystemInfo implements Structure.ByValue {
        }
    }
}
