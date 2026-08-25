#include "libretro.h"

#include <algorithm>
#include <array>
#include <cstdint>
#include <vector>

#ifdef _WIN32
#define COIN_TEST_EXPORT extern "C" __declspec(dllexport)
#else
#define COIN_TEST_EXPORT extern "C"
#endif

namespace {
    constexpr unsigned WIDTH = 320;
    constexpr unsigned HEIGHT = 240;

    retro_environment_t environment = nullptr;
    retro_video_refresh_t video = nullptr;
    retro_input_poll_t input_poll = nullptr;
    retro_input_state_t input_state = nullptr;
    std::vector<uint32_t> frame(WIDTH * HEIGHT);
    int credits = 0;
    bool coin_was_pressed = false;
    bool start_was_pressed = false;

    void fill(uint32_t color) {
        std::fill(frame.begin(), frame.end(), color);
    }

    void rectangle(int x, int y, int width, int height, uint32_t color) {
        for (int row = std::max(0, y); row < std::min<int>(HEIGHT, y + height); row++) {
            for (int column = std::max(0, x); column < std::min<int>(WIDTH, x + width); column++) {
                frame[row * WIDTH + column] = color;
            }
        }
    }

    void digit(int value, int x, int y, uint32_t color) {
        static constexpr std::array<std::array<bool, 7>, 10> segments = {{
                {{true, true, true, true, true, true, false}},
                {{false, true, true, false, false, false, false}},
                {{true, true, false, true, true, false, true}},
                {{true, true, true, true, false, false, true}},
                {{false, true, true, false, false, true, true}},
                {{true, false, true, true, false, true, true}},
                {{true, false, true, true, true, true, true}},
                {{true, true, true, false, false, false, false}},
                {{true, true, true, true, true, true, true}},
                {{true, true, true, true, false, true, true}}
        }};
        const auto &active = segments[std::clamp(value, 0, 9)];
        if (active[0]) rectangle(x + 4, y, 16, 4, color);
        if (active[1]) rectangle(x + 20, y + 4, 4, 16, color);
        if (active[2]) rectangle(x + 20, y + 24, 4, 16, color);
        if (active[3]) rectangle(x + 4, y + 40, 16, 4, color);
        if (active[4]) rectangle(x, y + 24, 4, 16, color);
        if (active[5]) rectangle(x, y + 4, 4, 16, color);
        if (active[6]) rectangle(x + 4, y + 20, 16, 4, color);
    }

    void render() {
        fill(0xff101820);
        rectangle(28, 28, 264, 4, 0xffc98a32);
        rectangle(28, 208, 264, 4, 0xffc98a32);
        int value = credits % 100;
        digit(value / 10, 120, 96, 0xff56e06f);
        digit(value % 10, 160, 96, 0xff56e06f);
    }
}

COIN_TEST_EXPORT void retro_set_environment(retro_environment_t callback) {
    environment = callback;
}

COIN_TEST_EXPORT void retro_set_video_refresh(retro_video_refresh_t callback) {
    video = callback;
}

COIN_TEST_EXPORT void retro_set_audio_sample(retro_audio_sample_t) {
}

COIN_TEST_EXPORT void retro_set_audio_sample_batch(retro_audio_sample_batch_t) {
}

COIN_TEST_EXPORT void retro_set_input_poll(retro_input_poll_t callback) {
    input_poll = callback;
}

COIN_TEST_EXPORT void retro_set_input_state(retro_input_state_t callback) {
    input_state = callback;
}

COIN_TEST_EXPORT void retro_init() {
    retro_pixel_format format = RETRO_PIXEL_FORMAT_XRGB8888;
    if (environment != nullptr) {
        environment(RETRO_ENVIRONMENT_SET_PIXEL_FORMAT, &format);
    }
}

COIN_TEST_EXPORT void retro_deinit() {
}

COIN_TEST_EXPORT unsigned retro_api_version() {
    return RETRO_API_VERSION;
}

COIN_TEST_EXPORT void retro_get_system_info(retro_system_info *info) {
    *info = {"MineRetro Coin Test", "1.0", "rom", false, false};
}

COIN_TEST_EXPORT void retro_get_system_av_info(retro_system_av_info *info) {
    info->geometry = {WIDTH, HEIGHT, WIDTH, HEIGHT, static_cast<float>(WIDTH) / static_cast<float>(HEIGHT)};
    info->timing = {60.0, 48'000.0};
}

COIN_TEST_EXPORT void retro_set_controller_port_device(unsigned, unsigned) {
}

COIN_TEST_EXPORT void retro_reset() {
    credits = 0;
}

COIN_TEST_EXPORT void retro_run() {
    if (input_poll != nullptr) {
        input_poll();
    }
    bool coin_pressed = input_state != nullptr && input_state(0, RETRO_DEVICE_KEYBOARD, 0, ::RETROK_5) != 0;
    if (coin_pressed && !coin_was_pressed) {
        credits = std::min(99, credits + 1);
    }
    coin_was_pressed = coin_pressed;

    bool start_pressed = input_state != nullptr && input_state(0, RETRO_DEVICE_JOYPAD, 0, RETRO_DEVICE_ID_JOYPAD_START) != 0;
    if (start_pressed && !start_was_pressed && credits > 0) {
        credits--;
    }
    start_was_pressed = start_pressed;

    render();
    if (video != nullptr) {
        video(frame.data(), WIDTH, HEIGHT, WIDTH * sizeof(uint32_t));
    }
}

COIN_TEST_EXPORT bool retro_load_game(const retro_game_info *game) {
    credits = 0;
    return game != nullptr;
}

COIN_TEST_EXPORT void retro_unload_game() {
}

COIN_TEST_EXPORT void *retro_get_memory_data(unsigned) {
    return nullptr;
}

COIN_TEST_EXPORT size_t retro_get_memory_size(unsigned) {
    return 0;
}
