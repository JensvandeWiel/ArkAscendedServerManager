// QA-only AsaApi verification probe.
//
// The plugin is completely inert unless the test runner launches the server with
// AASM_VERIFY_PROBE_NONCE set. When enabled it writes one JSON object per line to
// AASM_VERIFY_PROBE_OUT (default: <cwdir>/logs/aasm_probe.jsonl) and registers one
// RCON command:
//
//     aasm.probe <nonce> ping
//     aasm.probe <nonce> dump
//
// This first spike proves plugin loading, command registration and runtime config
// readout. Later phases add consumption hooks and behavior probes.

#include <API/ARK/Ark.h>
#include <ICommands.h>
#include <IHooks.h>
#include <Tools.h>
#include <json.hpp>

#include <array>
#include <chrono>
#include <cstdlib>
#include <cstring>
#include <filesystem>
#include <fstream>
#include <mutex>
#include <string>
#include <vector>

#include <windows.h>

namespace
{
	constexpr const char* kPluginName = "AasmVerificationProbe";
	constexpr const char* kPluginVersion = "0.1.0";
	constexpr int kSchemaVersion = 1;

	bool g_enabled = false;
	std::string g_nonce;
	std::filesystem::path g_output_path;
	std::mutex g_output_mutex;

	std::string get_env(const char* name)
	{
		char* buffer = nullptr;
		size_t size = 0;
		if (_dupenv_s(&buffer, &size, name) != 0 || buffer == nullptr)
			return {};
		std::string value(buffer);
		std::free(buffer);
		return value;
	}

	std::string redact_command_line(std::string command_line)
	{
		static const char* sensitive_keys[] = {
			"ServerAdminPassword=",
			"ServerPassword=",
			"AdminPassword=",
		};
		for (const char* key : sensitive_keys)
		{
			size_t search_from = 0;
			while (true)
			{
				const size_t position = command_line.find(key, search_from);
				if (position == std::string::npos)
					break;
				const size_t value_start = position + std::strlen(key);
				const size_t value_end = command_line.find_first_of("? \t\"", value_start);
				const size_t length = (value_end == std::string::npos ? command_line.size() : value_end) - value_start;
				command_line.replace(value_start, length, "***");
				search_from = value_start + 3;
			}
		}
		return command_line;
	}

	std::string command_line_utf8()
	{
		const wchar_t* wide = GetCommandLineW();
		if (wide == nullptr)
			return {};
		const int required = WideCharToMultiByte(CP_UTF8, 0, wide, -1, nullptr, 0, nullptr, nullptr);
		if (required <= 0)
			return {};
		std::string result(static_cast<size_t>(required - 1), '\0');
		WideCharToMultiByte(CP_UTF8, 0, wide, -1, result.data(), required, nullptr, nullptr);
		return redact_command_line(std::move(result));
	}

	long long now_ms()
	{
		using namespace std::chrono;
		return duration_cast<milliseconds>(system_clock::now().time_since_epoch()).count();
	}

	void write_event(const nlohmann::json& event)
	{
		if (!g_enabled || g_output_path.empty())
			return;

		std::lock_guard<std::mutex> lock(g_output_mutex);
		std::error_code error;
		const auto parent = g_output_path.parent_path();
		if (!parent.empty())
			std::filesystem::create_directories(parent, error);

		std::ofstream output(g_output_path, std::ios::app);
		if (!output)
			return;
		output << event.dump() << '\n';
		output.flush();
	}

	template <typename T, size_t N>
		std::array<T, N> read_field_array(const void* base, const char* field_name)
	{
		std::array<T, N> values{};
		const auto* pointer = reinterpret_cast<const T*>(GetAddress(base, field_name));
		for (size_t index = 0; index < N; ++index)
			values[index] = pointer[index];
		return values;
	}

	nlohmann::json build_snapshot(const char* event_name)
	{
		nlohmann::json snapshot;
		snapshot["schema_version"] = kSchemaVersion;
		snapshot["event"] = event_name;
		snapshot["plugin"] = kPluginName;
		snapshot["plugin_version"] = kPluginVersion;
		snapshot["pid"] = static_cast<unsigned long>(GetCurrentProcessId());
		snapshot["timestamp_ms"] = now_ms();
		snapshot["api_version"] = AsaApi::Tools::GetApiVersion();
		snapshot["command_line"] = command_line_utf8();
		snapshot["server_status"] =
			AsaApi::GetApiUtils().GetStatus() == AsaApi::ServerStatus::Ready ? "ready" : "loading";

		try
		{
			auto* game_mode = AsaApi::GetApiUtils().GetShooterGameMode();
			if (game_mode != nullptr)
			{
				nlohmann::json gm;
				gm["DifficultyValue"] = game_mode->DifficultyValueField();
				gm["DifficultyValueMin"] = game_mode->DifficultyValueMinField();
				gm["DifficultyValueMax"] = game_mode->DifficultyValueMaxField();
				gm["MaxDifficulty"] = game_mode->MaxDifficultyField();
				gm["OverrideOfficialDifficulty"] = game_mode->OverrideOfficialDifficultyField();

				gm["TamingSpeedMultiplier"] = game_mode->TamingSpeedMultiplierField();
				gm["HarvestAmountMultiplier"] = game_mode->HarvestAmountMultiplierField();
				gm["HarvestHealthMultiplier"] = game_mode->HarvestHealthMultiplierField();
				gm["XPMultiplier"] = game_mode->XPMultiplierField();
				gm["ItemStackSizeMultiplier"] = game_mode->ItemStackSizeMultiplierField();

				gm["LayEggIntervalMultiplier"] = game_mode->LayEggIntervalMultiplierField();
				gm["MatingIntervalMultiplier"] = game_mode->MatingIntervalMultiplierField();
				gm["MatingSpeedMultiplier"] = game_mode->MatingSpeedMultiplierField();
				gm["EggHatchSpeedMultiplier"] = game_mode->EggHatchSpeedMultiplierField();
				gm["BabyMatureSpeedMultiplier"] = game_mode->BabyMatureSpeedMultiplierField();
				gm["BabyFoodConsumptionSpeedMultiplier"] =
					game_mode->BabyFoodConsumptionSpeedMultiplierField();
				gm["BabyImprintAmountMultiplier"] = game_mode->BabyImprintAmountMultiplierField();
				gm["BabyImprintingStatScaleMultiplier"] =
					game_mode->BabyImprintingStatScaleMultiplierField();
				gm["BabyCuddleIntervalMultiplier"] = game_mode->BabyCuddleIntervalMultiplierField();
				gm["BabyCuddleGracePeriodMultiplier"] =
					game_mode->BabyCuddleGracePeriodMultiplierField();
				gm["BabyCuddleLoseImprintQualitySpeedMultiplier"] =
					game_mode->BabyCuddleLoseImprintQualitySpeedMultiplierField();

				gm["DestroyTamesOverLevelClamp"] = game_mode->DestroyTamesOverLevelClampField();
				gm["bAllowAnyoneBabyImprintCuddle"] = game_mode->bAllowAnyoneBabyImprintCuddleField();
				gm["bDisableImprintDinoBuff"] = game_mode->bDisableImprintDinoBuffField();
				gm["bUseDinoLevelUpAnimations"] = game_mode->bUseDinoLevelUpAnimationsField();
				gm["MaxTamedDinos"] = game_mode->MaxTamedDinosField();
				gm["MaxPersonalTamedDinos"] = game_mode->MaxPersonalTamedDinosField();
				gm["MaxTamedDinos_SoftTameLimit"] = game_mode->MaxTamedDinos_SoftTameLimitField();
				gm["MaxTamedDinos_SoftTameLimit_CountdownForDeletionDuration"] =
					game_mode->MaxTamedDinos_SoftTameLimit_CountdownForDeletionDurationField();
				gm["bEnableServerDestroyTamesAboveSoftTameLimit"] =
					game_mode->bEnableServerDestroyTamesAboveSoftTameLimitField();

#define DUMP_GM(key, field) gm[key] = game_mode->field##Field()
#include "GameModeFields.inc"
#undef DUMP_GM

				gm["PerLevelStatsMultiplier_Player"] = read_field_array<float, 12>(
					game_mode, "AShooterGameMode.PerLevelStatsMultiplier_Player");
				gm["PerLevelStatsMultiplier_DinoTamed"] = read_field_array<float, 12>(
					game_mode, "AShooterGameMode.PerLevelStatsMultiplier_DinoTamed");
				gm["PerLevelStatsMultiplier_DinoTamed_Add"] = read_field_array<float, 12>(
					game_mode, "AShooterGameMode.PerLevelStatsMultiplier_DinoTamed_Add");
				gm["PerLevelStatsMultiplier_DinoTamed_Affinity"] = read_field_array<float, 12>(
					game_mode, "AShooterGameMode.PerLevelStatsMultiplier_DinoTamed_Affinity");
				gm["PerLevelStatsMultiplier_DinoWild"] = read_field_array<float, 12>(
					game_mode, "AShooterGameMode.PerLevelStatsMultiplier_DinoWild");
				snapshot["game_mode"] = gm;
			}

			auto* world = AsaApi::GetApiUtils().GetWorld();
			if (world != nullptr)
			{
				auto* game_state =
					static_cast<AShooterGameState*>(world->GameStateField().Get());
				if (game_state != nullptr)
				{
					nlohmann::json gs;
					gs["DayNumber"] = game_state->DayNumberField();
					gs["DayTime"] = game_state->DayTimeField();
					gs["DayCycleSpeedScale"] = game_state->DayCycleSpeedScaleField();
					gs["DayTimeSpeedScale"] = game_state->DayTimeSpeedScaleField();
					gs["NightTimeSpeedScale"] = game_state->NightTimeSpeedScaleField();
					gs["StartTimeHour"] = game_state->StartTimeHourField();
					gs["EggHatchSpeedMultiplier"] = game_state->EggHatchSpeedMultiplierField();
					gs["OxygenSwimSpeedStatMultiplier"] =
						game_state->OxygenSwimSpeedStatMultiplierField();
					gs["DestroyTamesOverLevelClamp"] = game_state->DestroyTamesOverLevelClampField();
					gs["MaxTamedDinos"] = game_state->MaxTamedDinosField();
					gs["bAllowAnyoneBabyImprintCuddle"] =
						game_state->bAllowAnyoneBabyImprintCuddleField();
					gs["bDisableImprintDinoBuff"] = game_state->bDisableImprintDinoBuffField();
					snapshot["game_state"] = gs;
				}
			}
		}
		catch (const std::exception& error)
		{
			snapshot["error"] = error.what();
		}
		catch (...)
		{
			snapshot["error"] = "unknown native exception while reading config";
		}

		return snapshot;
	}

	void log_ready_once()
	{
		static bool logged = false;
		if (logged)
			return;
		logged = true;
		write_event(build_snapshot("server_ready"));
	}

	DECLARE_HOOK(AShooterGameMode_BeginPlay, void, AShooterGameMode*);
	void Hook_AShooterGameMode_BeginPlay(AShooterGameMode* game_mode)
	{
		AShooterGameMode_BeginPlay_original(game_mode);
		if (g_enabled)
			log_ready_once();
	}

	struct BabyProbeState
	{
		std::mutex mutex;
		APrimalDinoCharacter* dino = nullptr;
		unsigned long long baseline_tick_ms = 0;
		float original_baby_age = 0.0f;
		float original_last_baby_age = 0.0f;
		long double original_last_updated = 0.0L;
		bool active = false;
		bool complete = false;
		nlohmann::json result;
	};

	BabyProbeState g_baby_probe;

	DECLARE_HOOK(APrimalDinoCharacter_ServerUpdateBabyAge, void, APrimalDinoCharacter*, float);

	float current_baby_mature_multiplier()
	{
		auto* game_mode = AsaApi::GetApiUtils().GetShooterGameMode();
		return game_mode != nullptr ? game_mode->BabyMatureSpeedMultiplierField() : 0.0f;
	}

	nlohmann::json baby_observation(
		APrimalDinoCharacter* dino,
		const char* event_name,
		const char* phase,
		float override_age_percent)
	{
		nlohmann::json event;
		event["schema_version"] = kSchemaVersion;
		event["event"] = event_name;
		event["phase"] = phase;
		event["pid"] = static_cast<unsigned long>(GetCurrentProcessId());
		event["timestamp_ms"] = now_ms();
		event["override_age_percent"] = override_age_percent;
		event["game_mode_baby_mature_speed_multiplier"] = current_baby_mature_multiplier();
		if (dino != nullptr)
		{
			event["baby_age"] = dino->BabyAgeField();
			event["last_baby_age"] = dino->LastBabyAgeField();
			event["baby_age_speed"] = dino->BabyAgeSpeedField();
			event["extra_baby_age_speed_multiplier"] = dino->ExtraBabyAgeSpeedMultiplierField();
			event["is_baby"] = dino->IsBaby();
			event["last_updated_baby_age_at_time"] = static_cast<double>(dino->LastUpdatedBabyAgeAtTimeField());
		}
		return event;
	}

	void Hook_APrimalDinoCharacter_ServerUpdateBabyAge(APrimalDinoCharacter* dino, float override_age_percent)
	{
		if (g_enabled)
			write_event(baby_observation(dino, "v2_baby_age_hook", "before", override_age_percent));
		APrimalDinoCharacter_ServerUpdateBabyAge_original(dino, override_age_percent);
		if (g_enabled)
			write_event(baby_observation(dino, "v2_baby_age_hook", "after", override_age_percent));
	}

	APrimalDinoCharacter* find_baby_dino(size_t& dino_count, size_t& baby_count)
	{
		dino_count = 0;
		baby_count = 0;
		auto* world = AsaApi::GetApiUtils().GetWorld();
		if (world == nullptr)
			return nullptr;
		auto* level = world->PersistentLevelField().Get();
		if (level == nullptr)
			return nullptr;
		APrimalDinoCharacter* first_baby = nullptr;
		const auto& actors = level->ActorsField();
		for (auto* actor : actors)
		{
			if (actor == nullptr || !actor->IsA(APrimalDinoCharacter::GetPrivateStaticClass()))
				continue;
			++dino_count;
			auto* dino = static_cast<APrimalDinoCharacter*>(actor);
			if (dino->IsBaby() || dino->BabyAgeField() < 1.0f)
			{
				++baby_count;
				if (first_baby == nullptr)
					first_baby = dino;
			}
		}
		return first_baby;
	}

	double baby_age_expected_delta(
		double elapsed_seconds,
		float baby_age_speed,
		float extra_baby_age_speed_multiplier,
		float baby_mature_multiplier);

	void on_baby_probe_timer()
	{
		APrimalDinoCharacter* dino = nullptr;
		float original_baby_age = 0.0f;
		float original_last_baby_age = 0.0f;
		long double original_last_updated = 0.0L;
		{
			std::lock_guard<std::mutex> lock(g_baby_probe.mutex);
			if (!g_baby_probe.active || g_baby_probe.complete)
				return;
			if (GetTickCount64() - g_baby_probe.baseline_tick_ms < 2000)
				return;
			dino = g_baby_probe.dino;
			original_baby_age = g_baby_probe.original_baby_age;
			original_last_baby_age = g_baby_probe.original_last_baby_age;
			original_last_updated = g_baby_probe.original_last_updated;
		}
		if (dino == nullptr)
			return;

		try
		{
			auto* world = AsaApi::GetApiUtils().GetWorld();
			const float before = dino->BabyAgeField();
			const long double last_updated_before = dino->LastUpdatedBabyAgeAtTimeField();
			const double persistent_time = world != nullptr
				? static_cast<double>(world->PersistentTimeField())
				: 0.0;
			const double raw_elapsed = persistent_time - static_cast<double>(last_updated_before);
			const double elapsed_for_expected = raw_elapsed > 0.0 ? raw_elapsed : 0.0;

			dino->ServerUpdateBabyAge(0.0f);
			const float after = dino->BabyAgeField();
			const double delta = static_cast<double>(after) - static_cast<double>(before);
			nlohmann::json result = baby_observation(dino, "v3_baby_probe_result", "result", 0.0f);
			result["baby_age_before"] = before;
			result["baby_age_after"] = after;
			result["baby_age_delta"] = delta;
			result["last_updated_before"] = static_cast<double>(last_updated_before);
			result["world_persistent_time"] = persistent_time;
			result["elapsed_for_expected_seconds"] = elapsed_for_expected;
			result["baby_mature_expected_delta"] = baby_age_expected_delta(
				elapsed_for_expected,
				dino->BabyAgeSpeedField(),
				dino->ExtraBabyAgeSpeedMultiplierField(),
				current_baby_mature_multiplier());
			result["native_call_advanced_age"] = delta != 0.0;
			write_event(result);

			try
			{
				dino->BabyAgeField() = original_baby_age;
				dino->LastBabyAgeField() = original_last_baby_age;
				dino->LastUpdatedBabyAgeAtTimeField() = original_last_updated;
			}
			catch (...)
			{
			}

			{
				std::lock_guard<std::mutex> lock(g_baby_probe.mutex);
				g_baby_probe.dino = nullptr;
				g_baby_probe.complete = true;
				g_baby_probe.result = result;
			}
		}
		catch (const std::exception& error)
		{
			nlohmann::json result;
			result["event"] = "v3_baby_probe_result";
			result["error"] = error.what();
			write_event(result);
			std::lock_guard<std::mutex> lock(g_baby_probe.mutex);
			g_baby_probe.complete = true;
			g_baby_probe.result = result;
		}
		AsaApi::GetCommands().RemoveOnTimerCallback("AasmVerificationProbe.BabyProbe");
	}

	double baby_age_expected_delta(
		double elapsed_seconds,
		float baby_age_speed,
		float extra_baby_age_speed_multiplier,
		float baby_mature_multiplier)
	{
		return elapsed_seconds *
			static_cast<double>(baby_age_speed) *
			static_cast<double>(extra_baby_age_speed_multiplier) *
			static_cast<double>(baby_mature_multiplier);
	}

	void start_baby_probe()
	{
		size_t dino_count = 0;
		size_t baby_count = 0;
		auto* baby = find_baby_dino(dino_count, baby_count);
		write_event({{"event", "v3_baby_probe_scan"}, {"dino_count", dino_count}, {"baby_count", baby_count}});
		if (baby == nullptr)
			throw std::runtime_error(
				"no existing baby dino actor found (scanned " + std::to_string(dino_count) + " dinos)");

		auto start_event = baby_observation(baby, "v3_baby_probe_start", "start", 0.0f);
		start_event["dino_count"] = dino_count;
		start_event["baby_count"] = baby_count;
		write_event(start_event);

		{
			std::lock_guard<std::mutex> lock(g_baby_probe.mutex);
			g_baby_probe.dino = baby;
			g_baby_probe.baseline_tick_ms = GetTickCount64();
			g_baby_probe.original_baby_age = baby->BabyAgeField();
			g_baby_probe.original_last_baby_age = baby->LastBabyAgeField();
			g_baby_probe.original_last_updated = baby->LastUpdatedBabyAgeAtTimeField();
			g_baby_probe.active = true;
			g_baby_probe.complete = false;
			g_baby_probe.result = nlohmann::json::object();
		}
		AsaApi::GetCommands().RemoveOnTimerCallback("AasmVerificationProbe.BabyProbe");
		AsaApi::GetCommands().AddOnTimerCallback("AasmVerificationProbe.BabyProbe", &on_baby_probe_timer);
	}

	void send_rcon(RCONClientConnection* connection, int packet_id, const nlohmann::json& response)
	{
		FString reply = FString::FromStringUTF8(response.dump());
		connection->SendMessageW(packet_id, 0, &reply);
	}

	void remove_probe_commands()
	{
		if (!g_enabled)
			return;
		AsaApi::GetCommands().RemoveOnTimerCallback("AasmVerificationProbe.BabyProbe");
		AsaApi::GetCommands().RemoveRconCommand("aasm.probe");
		AsaApi::GetHooks().DisableHook("AShooterGameMode.BeginPlay()", Hook_AShooterGameMode_BeginPlay);
		AsaApi::GetHooks().DisableHook(
			"APrimalDinoCharacter.ServerUpdateBabyAge(float)",
			Hook_APrimalDinoCharacter_ServerUpdateBabyAge);
	}

	class ProbeCommand
	{
	public:
		static void rcon(RCONClientConnection* connection, RCONPacket* packet, UWorld* /*world*/)
		{
			nlohmann::json response;
			response["schema_version"] = kSchemaVersion;

			try
			{
				TArray<FString> tokens;
				packet->Body.ParseIntoArray(tokens, L" ", true);
				if (tokens.IsValidIndex(0))
					tokens.RemoveAt(0);

				if (tokens.IsValidIndex(0) && tokens[0].ToStringUTF8() != g_nonce) // nonce still required
				{
					response["ok"] = false;
					response["error"] = "invalid probe nonce";
					send_rcon(connection, packet->Id, response);
					return;
				}

				const std::string action =
					tokens.IsValidIndex(1) ? tokens[1].ToStringUTF8() : std::string();
				if (action == "ping")
				{
					response["ok"] = true;
					response["plugin"] = kPluginName;
					response["plugin_version"] = kPluginVersion;
					send_rcon(connection, packet->Id, response);
					return;
				}

				if (action == "dump")
				{
					response["ok"] = true;
					nlohmann::json snapshot = build_snapshot("probe_dump");
					write_event(snapshot);
					// The full dump can exceed the Source RCON packet budget (4096 bytes).
					// Keep the command reply small and let clients read the JSONL artifact;
					// tiny dumps still include the snapshot inline for simple manual pings.
					response["snapshot_event"] = "probe_dump";
					response["snapshot_file"] = g_output_path.string();
					if (snapshot.dump().size() <= 3000)
						response["snapshot"] = std::move(snapshot);
					send_rcon(connection, packet->Id, response);
					return;
				}

				if (action == "baby_probe")
				{
					start_baby_probe();
					response["ok"] = true;
					response["started"] = true;
					send_rcon(connection, packet->Id, response);
					return;
				}

				if (action == "baby_result")
				{
					std::lock_guard<std::mutex> lock(g_baby_probe.mutex);
					response["ok"] = true;
					response["ready"] = g_baby_probe.complete;
					if (g_baby_probe.complete)
						response["result"] = g_baby_probe.result;
					send_rcon(connection, packet->Id, response);
					return;
				}

				response["ok"] = false;
				response["error"] = "usage: aasm.probe <nonce> ping|dump|baby_probe|baby_result";
			}
			catch (const std::exception& error)
			{
				response["ok"] = false;
				response["error"] = error.what();
			}
			catch (...)
			{
				response["ok"] = false;
				response["error"] = "unknown probe failure";
			}

			send_rcon(connection, packet->Id, response);
		}
	};
}

extern "C" __declspec(dllexport) void Plugin_Init()
{
	g_nonce = get_env("AASM_VERIFY_PROBE_NONCE");
	if (g_nonce.empty())
		return; // QA-only: stay completely inert in normal server runs.

	const std::string output_override = get_env("AASM_VERIFY_PROBE_OUT");
	if (!output_override.empty())
	{
		g_output_path = std::filesystem::u8path(output_override);
	}
	else
	{
		const std::string current_dir = AsaApi::Tools::GetCurrentDir();
		g_output_path = std::filesystem::u8path(current_dir) / "logs" / "aasm_probe.jsonl";
	}

	g_enabled = true;

	nlohmann::json init;
	init["schema_version"] = kSchemaVersion;
	init["event"] = "plugin_init";
	init["plugin"] = kPluginName;
	init["plugin_version"] = kPluginVersion;
	init["pid"] = static_cast<unsigned long>(GetCurrentProcessId());
	init["timestamp_ms"] = now_ms();
	init["api_version"] = AsaApi::Tools::GetApiVersion();
	init["command_line"] = command_line_utf8();
	init["output_path"] = g_output_path.string();

	AsaApi::GetHooks().SetHook(
		"AShooterGameMode.BeginPlay()",
		Hook_AShooterGameMode_BeginPlay,
		&AShooterGameMode_BeginPlay_original);
	init["v2_baby_age_hook_installed"] = AsaApi::GetHooks().SetHook(
		"APrimalDinoCharacter.ServerUpdateBabyAge(float)",
		Hook_APrimalDinoCharacter_ServerUpdateBabyAge,
		&APrimalDinoCharacter_ServerUpdateBabyAge_original);
	write_event(init);
	AsaApi::GetCommands().AddRconCommand("aasm.probe", &ProbeCommand::rcon);

	if (AsaApi::GetApiUtils().GetStatus() == AsaApi::ServerStatus::Ready)
		log_ready_once();
}

extern "C" __declspec(dllexport) void Plugin_Unload()
{
	remove_probe_commands();
}
