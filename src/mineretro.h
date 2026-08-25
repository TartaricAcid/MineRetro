#ifndef MINERETRO_MINERETRO_H
#define MINERETRO_MINERETRO_H

#ifndef NOMINMAX
#define NOMINMAX
#endif
#include <windows.h>
#include "libretro.h"

namespace mineretro {
    struct MineretroInstance;
}

#ifdef _WIN32
#define MINERETRO_EXPORT __declspec(dllexport)
#else
#define MINERETRO_EXPORT
#endif

extern "C" {
MINERETRO_EXPORT mineretro::MineretroInstance *mineretro_create();
MINERETRO_EXPORT void mineretro_destroy(mineretro::MineretroInstance *instance);
MINERETRO_EXPORT int mineretro_load_core(mineretro::MineretroInstance *instance, const char *core_file);
MINERETRO_EXPORT void mineretro_unload_core(mineretro::MineretroInstance *instance);
MINERETRO_EXPORT int mineretro_load_game(mineretro::MineretroInstance *instance, const char *game_file);
MINERETRO_EXPORT void mineretro_unload_game(mineretro::MineretroInstance *instance);
MINERETRO_EXPORT void mineretro_set_controller_device(mineretro::MineretroInstance *instance, unsigned port, unsigned device);
MINERETRO_EXPORT void mineretro_run(mineretro::MineretroInstance *instance);
MINERETRO_EXPORT int mineretro_should_shutdown(mineretro::MineretroInstance *instance);
MINERETRO_EXPORT void mineretro_keyboard_event(mineretro::MineretroInstance *instance, unsigned keycode, int pressed);
MINERETRO_EXPORT void mineretro_set_video(mineretro::MineretroInstance *instance, retro_video_refresh_t video);
MINERETRO_EXPORT void mineretro_set_audio(mineretro::MineretroInstance *instance, retro_audio_sample_t audio);
MINERETRO_EXPORT void mineretro_set_audio_batch(mineretro::MineretroInstance *instance, retro_audio_sample_batch_t audio);
MINERETRO_EXPORT void mineretro_set_input_poll(mineretro::MineretroInstance *instance, retro_input_poll_t input_poll);
MINERETRO_EXPORT void mineretro_set_input_state(mineretro::MineretroInstance *instance, retro_input_state_t input_state);
MINERETRO_EXPORT void mineretro_set_system_and_save_dir(mineretro::MineretroInstance *instance, const char *system, const char *save);
MINERETRO_EXPORT retro_system_info mineretro_get_system_info(mineretro::MineretroInstance *instance);
MINERETRO_EXPORT retro_system_av_info mineretro_get_system_av_info(mineretro::MineretroInstance *instance);
MINERETRO_EXPORT int mineretro_get_pixel_format(mineretro::MineretroInstance *instance);
MINERETRO_EXPORT unsigned mineretro_get_rotation(mineretro::MineretroInstance *instance);
MINERETRO_EXPORT int mineretro_get_core_option_count(mineretro::MineretroInstance *instance);
MINERETRO_EXPORT const char *mineretro_get_core_option_key(mineretro::MineretroInstance *instance, int index);
MINERETRO_EXPORT const char *mineretro_get_core_option_value(mineretro::MineretroInstance *instance, int index);
MINERETRO_EXPORT int mineretro_set_core_option(mineretro::MineretroInstance *instance, const char *key, const char *value);
MINERETRO_EXPORT int mineretro_save(mineretro::MineretroInstance *instance);
}

#endif
