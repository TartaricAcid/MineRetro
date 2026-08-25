#ifndef NOMINMAX
#define NOMINMAX
#endif
#include <windows.h>
#include "libretro.h"
#include "mineretro.h"

#include <algorithm>
#include <cctype>
#include <cstdarg>
#include <cstdio>
#include <cstring>
#include <ctime>
#include <filesystem>
#include <fstream>
#include <string>
#include <vector>

namespace mineretro {
    struct OptionValue {
        std::string key;
        std::string value;
    };

    struct MineretroInstance {
        HMODULE module = nullptr;
        bool initialized = false;
        bool supports_no_game = false;
        bool game_loaded = false;
        bool shutdown_requested = false;
        bool variable_update = false;

        std::string core_path;
        std::string game_path;
        std::string system_dir;
        std::string save_dir;
        retro_system_info system_info = {};
        retro_system_av_info av_info = {};
        retro_game_geometry geometry = {};
        retro_pixel_format pixel_format = RETRO_PIXEL_FORMAT_0RGB1555;
        retro_audio_callback audio_callback = {};
        retro_keyboard_callback keyboard_callback = {};
        unsigned rotation = 0;
        std::vector<OptionValue> options;
        std::vector<OptionValue> pending_options;

        void (*retro_set_environment)(retro_environment_t) = nullptr;
        void (*retro_set_video_refresh)(retro_video_refresh_t) = nullptr;
        void (*retro_set_audio_sample)(retro_audio_sample_t) = nullptr;
        void (*retro_set_audio_sample_batch)(retro_audio_sample_batch_t) = nullptr;
        void (*retro_set_input_poll)(retro_input_poll_t) = nullptr;
        void (*retro_set_input_state)(retro_input_state_t) = nullptr;
        void (*retro_init)() = nullptr;
        void (*retro_deinit)() = nullptr;
        unsigned (*retro_api_version)() = nullptr;
        void (*retro_get_system_info)(retro_system_info *) = nullptr;
        void (*retro_get_system_av_info)(retro_system_av_info *) = nullptr;
        void (*retro_set_controller_port_device)(unsigned, unsigned) = nullptr;
        void (*retro_run)() = nullptr;
        bool (*retro_load_game)(const retro_game_info *) = nullptr;
        void (*retro_unload_game)() = nullptr;
        void *(*retro_get_memory_data)(unsigned) = nullptr;
        size_t (*retro_get_memory_size)(unsigned) = nullptr;

        retro_video_refresh_t video = nullptr;
        retro_audio_sample_t audio = nullptr;
        retro_audio_sample_batch_t audio_batch = nullptr;
        retro_input_poll_t input_poll = nullptr;
        retro_input_state_t input_state = nullptr;

        void clear_functions() {
            retro_set_environment = nullptr;
            retro_set_video_refresh = nullptr;
            retro_set_audio_sample = nullptr;
            retro_set_audio_sample_batch = nullptr;
            retro_set_input_poll = nullptr;
            retro_set_input_state = nullptr;
            retro_init = nullptr;
            retro_deinit = nullptr;
            retro_api_version = nullptr;
            retro_get_system_info = nullptr;
            retro_get_system_av_info = nullptr;
            retro_set_controller_port_device = nullptr;
            retro_run = nullptr;
            retro_load_game = nullptr;
            retro_unload_game = nullptr;
            retro_get_memory_data = nullptr;
            retro_get_memory_size = nullptr;
            keyboard_callback = {};
        }
    };

    thread_local MineretroInstance *active_instance = nullptr;

    class ActiveInstance {
    public:
        explicit ActiveInstance(MineretroInstance *instance) : previous(active_instance) {
            active_instance = instance;
        }

        ~ActiveInstance() {
            active_instance = previous;
        }

    private:
        MineretroInstance *previous;
    };

    template<typename Function>
    Function load_function(HMODULE module, const char *name) {
        return reinterpret_cast<Function>(GetProcAddress(module, name));
    }

    void log_message(retro_log_level level, const char *format, va_list arguments) {
        static const char *levels[] = {"Debug", "Info", "Warning", "Error"};
        if (level == RETRO_LOG_DEBUG) {
            return;
        }

        char message[4096] = {};
        vsnprintf(message, sizeof(message), format, arguments);
        const time_t now = time(nullptr);
        const tm *time_info = localtime(&now);
        char time_buffer[16] = {};
        if (time_info != nullptr) {
            strftime(time_buffer, sizeof(time_buffer), "%H:%M:%S", time_info);
        }
        const size_t length = strlen(message);
        const char *level_name = level <= RETRO_LOG_ERROR ? levels[level] : "Unknown";
        fprintf(stderr, "[%s] [%s] [MineRetro] %s%s", time_buffer, level_name, message,
                length > 0 && message[length - 1] == '\n' ? "" : "\n");
        fflush(stderr);
    }

    void CoreLog(retro_log_level level, const char *format, ...) {
        va_list arguments;
        va_start(arguments, format);
        log_message(level, format, arguments);
        va_end(arguments);
    }

    void add_option(MineretroInstance *instance, const char *key, const char *value) {
        if (instance == nullptr || key == nullptr || key[0] == '\0') {
            return;
        }
        for (mineretro::OptionValue &option : instance->options) {
            if (option.key == key) {
                if (value != nullptr) {
                    option.value = value;
                }
                return;
            }
        }
        for (auto pending = instance->pending_options.begin(); pending != instance->pending_options.end(); ++pending) {
            if (pending->key == key) {
                instance->options.push_back({key, pending->value});
                instance->pending_options.erase(pending);
                return;
            }
        }
        instance->options.push_back({key, value == nullptr ? "" : value});
    }

    void capture_legacy_options(MineretroInstance *instance, const retro_variable *variables) {
        if (variables == nullptr) {
            return;
        }
        for (const retro_variable *variable = variables; variable->key != nullptr; ++variable) {
            if (variable->value == nullptr) {
                add_option(instance, variable->key, "");
                continue;
            }
            const char *value = strchr(variable->value, ';');
            value = value == nullptr ? variable->value : value + 1;
            while (*value != '\0' && std::isspace(static_cast<unsigned char>(*value))) {
                ++value;
            }
            const char *separator = strchr(value, '|');
            std::string default_value = separator == nullptr ? value : std::string(value, separator - value);
            add_option(instance, variable->key, default_value.c_str());
        }
    }

    void capture_core_options(MineretroInstance *instance, const retro_core_option_definition *definitions) {
        if (definitions == nullptr) {
            return;
        }
        for (const retro_core_option_definition *definition = definitions; definition->key != nullptr; ++definition) {
            add_option(instance, definition->key, definition->default_value);
        }
    }

    void capture_core_options_v2(MineretroInstance *instance, const retro_core_option_v2_definition *definitions) {
        if (definitions == nullptr) {
            return;
        }
        for (const retro_core_option_v2_definition *definition = definitions; definition->key != nullptr; ++definition) {
            add_option(instance, definition->key, definition->default_value);
        }
    }

    bool CoreEnvironment(unsigned command, void *data) {
        MineretroInstance *instance = active_instance;
        if (instance == nullptr) {
            return false;
        }

        switch (command) {
            case RETRO_ENVIRONMENT_SET_KEYBOARD_CALLBACK:
                if (data == nullptr) {
                    return false;
                }
                instance->keyboard_callback = *static_cast<const retro_keyboard_callback *>(data);
                return true;
            case RETRO_ENVIRONMENT_GET_INPUT_DEVICE_CAPABILITIES:
                if (data == nullptr) {
                    return false;
                }
                *static_cast<uint64_t *>(data) = (1ULL << RETRO_DEVICE_JOYPAD)
                        | (1ULL << RETRO_DEVICE_MOUSE) | (1ULL << RETRO_DEVICE_KEYBOARD);
                return true;
            case RETRO_ENVIRONMENT_GET_INPUT_BITMASKS:
                return true;
            case RETRO_ENVIRONMENT_SHUTDOWN:
                instance->shutdown_requested = true;
                return true;
            case RETRO_ENVIRONMENT_GET_VARIABLE_UPDATE:
                if (data == nullptr) {
                    return false;
                }
                *static_cast<bool *>(const_cast<void *>(data)) = instance->variable_update;
                instance->variable_update = false;
                return true;
            case RETRO_ENVIRONMENT_SET_VARIABLES:
                capture_legacy_options(instance, static_cast<const retro_variable *>(data));
                return true;
            case RETRO_ENVIRONMENT_GET_VARIABLE: {
                if (data == nullptr) {
                    return false;
                }
                auto *variable = static_cast<retro_variable *>(const_cast<void *>(data));
                variable->value = nullptr;
                if (variable->key == nullptr) {
                    return false;
                }
                for (const OptionValue &option : instance->options) {
                    if (option.key == variable->key) {
                        variable->value = option.value.c_str();
                        break;
                    }
                }
                return true;
            }
            case RETRO_ENVIRONMENT_GET_CORE_OPTIONS_VERSION:
                if (data == nullptr) {
                    return false;
                }
                *static_cast<unsigned *>(const_cast<void *>(data)) = 2;
                return true;
            case RETRO_ENVIRONMENT_SET_CORE_OPTIONS:
                capture_core_options(instance, static_cast<const retro_core_option_definition *>(data));
                return true;
            case RETRO_ENVIRONMENT_SET_CORE_OPTIONS_INTL: {
                const auto *intl = static_cast<const retro_core_options_intl *>(data);
                capture_core_options(instance, intl == nullptr ? nullptr : intl->us);
                return true;
            }
            case RETRO_ENVIRONMENT_SET_CORE_OPTIONS_V2:
                {
                    const auto *options = static_cast<const retro_core_options_v2 *>(data);
                    capture_core_options_v2(instance, options == nullptr ? nullptr : options->definitions);
                }
                return true;
            case RETRO_ENVIRONMENT_SET_CORE_OPTIONS_V2_INTL: {
                const auto *intl = static_cast<const retro_core_options_v2_intl *>(data);
                const retro_core_options_v2 *options = intl == nullptr ? nullptr : intl->us;
                capture_core_options_v2(instance, options == nullptr ? nullptr : options->definitions);
                return true;
            }
            case RETRO_ENVIRONMENT_SET_CORE_OPTIONS_DISPLAY:
            case RETRO_ENVIRONMENT_SET_CORE_OPTIONS_UPDATE_DISPLAY_CALLBACK:
                return true;
            case RETRO_ENVIRONMENT_GET_LOG_INTERFACE:
                if (data == nullptr) {
                    return false;
                }
                static_cast<retro_log_callback *>(const_cast<void *>(data))->log = CoreLog;
                return true;
            case RETRO_ENVIRONMENT_SET_ROTATION:
                if (data == nullptr) {
                    return false;
                }
                instance->rotation = *static_cast<const unsigned *>(data);
                return true;
            case RETRO_ENVIRONMENT_GET_CAN_DUPE:
                if (data == nullptr) {
                    return false;
                }
                *static_cast<bool *>(const_cast<void *>(data)) = true;
                return true;
            case RETRO_ENVIRONMENT_SET_PIXEL_FORMAT:
                if (data == nullptr) {
                    return false;
                }
                instance->pixel_format = *static_cast<const retro_pixel_format *>(data);
                return instance->pixel_format <= RETRO_PIXEL_FORMAT_RGB565;
            case RETRO_ENVIRONMENT_SET_AUDIO_CALLBACK:
                if (data == nullptr) {
                    return false;
                }
                instance->audio_callback = *static_cast<const retro_audio_callback *>(data);
                return true;
            case RETRO_ENVIRONMENT_GET_SAVE_DIRECTORY:
                if (data == nullptr) {
                    return false;
                }
                *static_cast<const char **>(const_cast<void *>(data)) = instance->save_dir.c_str();
                return true;
            case RETRO_ENVIRONMENT_GET_CONTENT_DIRECTORY:
                if (data == nullptr) {
                    return false;
                }
                *static_cast<const char **>(const_cast<void *>(data)) = instance->system_dir.c_str();
                return true;
            case RETRO_ENVIRONMENT_GET_SYSTEM_DIRECTORY:
                if (data == nullptr) {
                    return false;
                }
                *static_cast<const char **>(const_cast<void *>(data)) = instance->system_dir.c_str();
                return true;
            case RETRO_ENVIRONMENT_SET_GEOMETRY:
                if (data == nullptr) {
                    return false;
                }
                instance->geometry = *static_cast<const retro_game_geometry *>(data);
                return true;
            case RETRO_ENVIRONMENT_SET_SUPPORT_NO_GAME:
                if (data == nullptr) {
                    return false;
                }
                instance->supports_no_game = *static_cast<const bool *>(data);
                return true;
            case RETRO_ENVIRONMENT_GET_AUDIO_VIDEO_ENABLE:
                if (data == nullptr) {
                    return false;
                }
                *static_cast<int *>(const_cast<void *>(data)) = (1 << 0) | (1 << 1);
                return true;
            default:
                return false;
        }
    }

    void CoreVideoRefresh(const void *data, unsigned width, unsigned height, size_t pitch) {
        if (active_instance != nullptr && active_instance->video != nullptr && data != nullptr) {
            active_instance->video(data, width, height, pitch);
        }
    }

    void CoreAudioSample(int16_t left, int16_t right) {
        if (active_instance != nullptr && active_instance->audio != nullptr) {
            active_instance->audio(left, right);
        }
    }

    size_t CoreAudioSampleBatch(const int16_t *data, size_t frames) {
        if (active_instance != nullptr && active_instance->audio_batch != nullptr) {
            return active_instance->audio_batch(data, frames);
        }
        return frames;
    }

    void CoreInputPoll() {
        if (active_instance != nullptr && active_instance->input_poll != nullptr) {
            active_instance->input_poll();
        }
    }

    int16_t CoreInputState(unsigned port, unsigned device, unsigned index, unsigned id) {
        if (active_instance != nullptr && active_instance->input_state != nullptr) {
            return active_instance->input_state(port, device, index, id);
        }
        return 0;
    }

    std::string base_name(const std::string &path) {
        size_t separator = path.find_last_of("/\\");
        std::string name = separator == std::string::npos ? path : path.substr(separator + 1);
        size_t extension = name.find_last_of('.');
        if (extension != std::string::npos) {
            name.resize(extension);
        }
        return name.empty() ? "session" : name;
    }

    std::string memory_path(const MineretroInstance *instance, const char *extension) {
        std::string name = base_name(instance->game_path.empty() ? instance->core_path : instance->game_path);
        if (instance->save_dir.empty()) {
            return name + extension;
        }
        return instance->save_dir + "\\" + name + extension;
    }

    void load_memory_block(MineretroInstance *instance, unsigned id, const char *extension) {
        if (instance->retro_get_memory_data == nullptr || instance->retro_get_memory_size == nullptr) {
            return;
        }
        void *memory = instance->retro_get_memory_data(id);
        size_t size = instance->retro_get_memory_size(id);
        if (memory == nullptr || size == 0) {
            return;
        }
        std::ifstream input(memory_path(instance, extension), std::ios::binary);
        if (input.good()) {
            input.read(static_cast<char *>(memory), static_cast<std::streamsize>(size));
        }
    }

    int save_memory_block(MineretroInstance *instance, unsigned id, const char *extension) {
        if (instance == nullptr || instance->retro_get_memory_data == nullptr || instance->retro_get_memory_size == nullptr) {
            return 0;
        }
        void *memory = instance->retro_get_memory_data(id);
        size_t size = instance->retro_get_memory_size(id);
        if (memory == nullptr || size == 0) {
            return 0;
        }
        if (!instance->save_dir.empty()) {
            std::error_code error;
            std::filesystem::create_directories(instance->save_dir, error);
        }
        std::ofstream output(memory_path(instance, extension), std::ios::binary | std::ios::trunc);
        if (!output.good()) {
            return 0;
        }
        output.write(static_cast<const char *>(memory), static_cast<std::streamsize>(size));
        return output.good() ? 1 : 0;
    }

    void load_save_ram(MineretroInstance *instance) {
        load_memory_block(instance, RETRO_MEMORY_SAVE_RAM, ".srm");
        load_memory_block(instance, RETRO_MEMORY_RTC, ".rtc");
    }

    int save_memory(MineretroInstance *instance) {
        int result = save_memory_block(instance, RETRO_MEMORY_SAVE_RAM, ".srm");
        result = std::max(result, save_memory_block(instance, RETRO_MEMORY_RTC, ".rtc"));
        return result;
    }

    void unload_game(MineretroInstance *instance) {
        if (instance == nullptr || !instance->game_loaded) {
            return;
        }
        save_memory(instance);
        if (instance->retro_unload_game != nullptr) {
            ActiveInstance active(instance);
            instance->retro_unload_game();
        }
        instance->game_loaded = false;
    }

    void unload_core(MineretroInstance *instance) {
        if (instance == nullptr) {
            return;
        }
        unload_game(instance);
        if (instance->initialized && instance->retro_deinit != nullptr) {
            ActiveInstance active(instance);
            instance->retro_deinit();
        }
        instance->initialized = false;
        if (instance->module != nullptr) {
            FreeLibrary(instance->module);
            instance->module = nullptr;
        }
        instance->clear_functions();
        instance->options.clear();
        instance->pending_options.clear();
        instance->system_info = {};
        instance->av_info = {};
        instance->geometry = {};
        instance->game_path.clear();
        instance->core_path.clear();
    }

    int load_core(MineretroInstance *instance, const char *core_file) {
        if (instance == nullptr || core_file == nullptr || core_file[0] == '\0') {
            return 0;
        }
        unload_core(instance);
        instance->module = LoadLibraryA(core_file);
        if (instance->module == nullptr) {
            CoreLog(RETRO_LOG_ERROR, "Unable to load core: %s", core_file);
            return 0;
        }

        instance->retro_set_environment = load_function<decltype(instance->retro_set_environment)>(instance->module, "retro_set_environment");
        instance->retro_set_video_refresh = load_function<decltype(instance->retro_set_video_refresh)>(instance->module, "retro_set_video_refresh");
        instance->retro_set_audio_sample = load_function<decltype(instance->retro_set_audio_sample)>(instance->module, "retro_set_audio_sample");
        instance->retro_set_audio_sample_batch = load_function<decltype(instance->retro_set_audio_sample_batch)>(instance->module, "retro_set_audio_sample_batch");
        instance->retro_set_input_poll = load_function<decltype(instance->retro_set_input_poll)>(instance->module, "retro_set_input_poll");
        instance->retro_set_input_state = load_function<decltype(instance->retro_set_input_state)>(instance->module, "retro_set_input_state");
        instance->retro_init = load_function<decltype(instance->retro_init)>(instance->module, "retro_init");
        instance->retro_deinit = load_function<decltype(instance->retro_deinit)>(instance->module, "retro_deinit");
        instance->retro_api_version = load_function<decltype(instance->retro_api_version)>(instance->module, "retro_api_version");
        instance->retro_get_system_info = load_function<decltype(instance->retro_get_system_info)>(instance->module, "retro_get_system_info");
        instance->retro_get_system_av_info = load_function<decltype(instance->retro_get_system_av_info)>(instance->module, "retro_get_system_av_info");
        instance->retro_set_controller_port_device = load_function<decltype(instance->retro_set_controller_port_device)>(instance->module, "retro_set_controller_port_device");
        instance->retro_run = load_function<decltype(instance->retro_run)>(instance->module, "retro_run");
        instance->retro_load_game = load_function<decltype(instance->retro_load_game)>(instance->module, "retro_load_game");
        instance->retro_unload_game = load_function<decltype(instance->retro_unload_game)>(instance->module, "retro_unload_game");
        instance->retro_get_memory_data = load_function<decltype(instance->retro_get_memory_data)>(instance->module, "retro_get_memory_data");
        instance->retro_get_memory_size = load_function<decltype(instance->retro_get_memory_size)>(instance->module, "retro_get_memory_size");

        if (instance->retro_set_environment == nullptr || instance->retro_init == nullptr ||
            instance->retro_get_system_info == nullptr || instance->retro_run == nullptr ||
            instance->retro_load_game == nullptr || instance->retro_unload_game == nullptr) {
            unload_core(instance);
            return 0;
        }

        instance->core_path = core_file;
        instance->shutdown_requested = false;
        {
            ActiveInstance active(instance);
            instance->retro_set_environment(CoreEnvironment);
            if (instance->retro_set_video_refresh != nullptr) {
                instance->retro_set_video_refresh(CoreVideoRefresh);
            }
            if (instance->retro_set_audio_sample != nullptr) {
                instance->retro_set_audio_sample(CoreAudioSample);
            }
            if (instance->retro_set_audio_sample_batch != nullptr) {
                instance->retro_set_audio_sample_batch(CoreAudioSampleBatch);
            }
            if (instance->retro_set_input_poll != nullptr) {
                instance->retro_set_input_poll(CoreInputPoll);
            }
            if (instance->retro_set_input_state != nullptr) {
                instance->retro_set_input_state(CoreInputState);
            }
            instance->retro_init();
            instance->initialized = true;
            instance->retro_get_system_info(&instance->system_info);
        }
        CoreLog(RETRO_LOG_INFO, "Core loaded: %s", core_file);
        return 1;
    }

    int load_game(MineretroInstance *instance, const char *game_file) {
        if (instance == nullptr || !instance->initialized || instance->retro_load_game == nullptr) {
            return 0;
        }
        unload_game(instance);

        retro_game_info info = {};
        std::vector<unsigned char> content;
        const char *path = game_file == nullptr || game_file[0] == '\0' ? nullptr : game_file;
        if (path != nullptr) {
            info.path = path;
            info.meta = "";
            if (!instance->system_info.need_fullpath) {
                std::ifstream input(path, std::ios::binary | std::ios::ate);
                if (!input.good()) {
                    return 0;
                }
                std::streamsize size = input.tellg();
                input.seekg(0, std::ios::beg);
                if (size < 0) {
                    return 0;
                }
                content.resize(static_cast<size_t>(size));
                if (!content.empty()) {
                    input.read(reinterpret_cast<char *>(content.data()), size);
                }
                info.data = content.data();
                info.size = content.size();
            }
        }

        bool loaded;
        {
            ActiveInstance active(instance);
            loaded = instance->retro_load_game(path == nullptr ? nullptr : &info);
        }
        if (!loaded) {
            return 0;
        }

        instance->game_loaded = true;
        instance->game_path = path == nullptr ? "" : path;
        if (instance->retro_get_system_av_info != nullptr) {
            ActiveInstance active(instance);
            instance->retro_get_system_av_info(&instance->av_info);
        }
        instance->geometry = instance->av_info.geometry;
        load_save_ram(instance);
        if (instance->retro_set_controller_port_device != nullptr) {
            for (unsigned port = 0; port < 8; ++port) {
                instance->retro_set_controller_port_device(port, RETRO_DEVICE_NONE);
            }
        }
        CoreLog(RETRO_LOG_INFO, "Game loaded");
        return 1;
    }

    void run(MineretroInstance *instance) {
        if (instance == nullptr || !instance->game_loaded || instance->retro_run == nullptr) {
            return;
        }
        ActiveInstance active(instance);
        instance->retro_run();
    }
}

extern "C" {
    MINERETRO_EXPORT mineretro::MineretroInstance *mineretro_create() {
        return new mineretro::MineretroInstance();
    }

    MINERETRO_EXPORT void mineretro_destroy(mineretro::MineretroInstance *instance) {
        if (instance != nullptr) {
            mineretro::unload_core(instance);
            delete instance;
        }
    }

    MINERETRO_EXPORT int mineretro_load_core(mineretro::MineretroInstance *instance, const char *core_file) {
        return mineretro::load_core(instance, core_file);
    }

    MINERETRO_EXPORT void mineretro_unload_core(mineretro::MineretroInstance *instance) {
        mineretro::unload_core(instance);
    }

    MINERETRO_EXPORT int mineretro_load_game(mineretro::MineretroInstance *instance, const char *game_file) {
        return mineretro::load_game(instance, game_file);
    }

    MINERETRO_EXPORT void mineretro_unload_game(mineretro::MineretroInstance *instance) {
        mineretro::unload_game(instance);
    }

    MINERETRO_EXPORT void mineretro_set_controller_device(mineretro::MineretroInstance *instance, unsigned port, unsigned device) {
        if (instance == nullptr || !instance->game_loaded || instance->retro_set_controller_port_device == nullptr) {
            return;
        }
        mineretro::ActiveInstance active(instance);
        instance->retro_set_controller_port_device(port, device);
    }

    MINERETRO_EXPORT void mineretro_run(mineretro::MineretroInstance *instance) {
        mineretro::run(instance);
    }

    MINERETRO_EXPORT int mineretro_should_shutdown(mineretro::MineretroInstance *instance) {
        return instance != nullptr && instance->shutdown_requested ? 1 : 0;
    }

    MINERETRO_EXPORT void mineretro_keyboard_event(mineretro::MineretroInstance *instance, unsigned keycode, int pressed) {
        if (instance == nullptr || instance->keyboard_callback.callback == nullptr) {
            return;
        }
        mineretro::ActiveInstance active(instance);
        instance->keyboard_callback.callback(pressed != 0, keycode, 0, 0);
    }

    MINERETRO_EXPORT void mineretro_set_video(mineretro::MineretroInstance *instance, retro_video_refresh_t video) {
        if (instance != nullptr) {
            instance->video = video;
        }
    }

    MINERETRO_EXPORT void mineretro_set_audio(mineretro::MineretroInstance *instance, retro_audio_sample_t audio) {
        if (instance != nullptr) {
            instance->audio = audio;
        }
    }

    MINERETRO_EXPORT void mineretro_set_audio_batch(mineretro::MineretroInstance *instance, retro_audio_sample_batch_t audio) {
        if (instance != nullptr) {
            instance->audio_batch = audio;
        }
    }

    MINERETRO_EXPORT void mineretro_set_input_poll(mineretro::MineretroInstance *instance, retro_input_poll_t input_poll) {
        if (instance != nullptr) {
            instance->input_poll = input_poll;
        }
    }

    MINERETRO_EXPORT void mineretro_set_input_state(mineretro::MineretroInstance *instance, retro_input_state_t input_state) {
        if (instance != nullptr) {
            instance->input_state = input_state;
        }
    }

    MINERETRO_EXPORT void mineretro_set_system_and_save_dir(mineretro::MineretroInstance *instance, const char *system, const char *save) {
        if (instance != nullptr) {
            instance->system_dir = system == nullptr ? "" : system;
            instance->save_dir = save == nullptr ? "" : save;
            if (!instance->system_dir.empty()) {
                std::error_code error;
                std::filesystem::create_directories(instance->system_dir, error);
            }
            if (!instance->save_dir.empty()) {
                std::error_code error;
                std::filesystem::create_directories(instance->save_dir, error);
            }
        }
    }

    retro_system_info mineretro_get_system_info(mineretro::MineretroInstance *instance) {
        return instance == nullptr ? retro_system_info{} : instance->system_info;
    }

    retro_system_av_info mineretro_get_system_av_info(mineretro::MineretroInstance *instance) {
        return instance == nullptr ? retro_system_av_info{} : instance->av_info;
    }

    int mineretro_get_pixel_format(mineretro::MineretroInstance *instance) {
        return instance == nullptr ? RETRO_PIXEL_FORMAT_0RGB1555 : instance->pixel_format;
    }

    unsigned mineretro_get_rotation(mineretro::MineretroInstance *instance) {
        return instance == nullptr ? 0 : instance->rotation;
    }

    int mineretro_get_core_option_count(mineretro::MineretroInstance *instance) {
        return instance == nullptr ? 0 : static_cast<int>(instance->options.size());
    }

    const char *mineretro_get_core_option_key(mineretro::MineretroInstance *instance, int index) {
        if (instance == nullptr || index < 0 || index >= static_cast<int>(instance->options.size())) {
            return nullptr;
        }
        return instance->options[index].key.c_str();
    }

    const char *mineretro_get_core_option_value(mineretro::MineretroInstance *instance, int index) {
        if (instance == nullptr || index < 0 || index >= static_cast<int>(instance->options.size())) {
            return nullptr;
        }
        return instance->options[index].value.c_str();
    }

    int mineretro_set_core_option(mineretro::MineretroInstance *instance, const char *key, const char *value) {
        if (instance == nullptr || key == nullptr || value == nullptr) {
            return 0;
        }
        for (mineretro::OptionValue &option : instance->options) {
            if (option.key == key) {
                option.value = value;
                instance->variable_update = true;
                return 1;
            }
        }
        for (mineretro::OptionValue &option : instance->pending_options) {
            if (option.key == key) {
                option.value = value;
                instance->variable_update = true;
                return 1;
            }
        }
        instance->pending_options.push_back({key, value});
        instance->variable_update = true;
        return 1;
    }

    int mineretro_save(mineretro::MineretroInstance *instance) {
        return mineretro::save_memory(instance);
    }
}
