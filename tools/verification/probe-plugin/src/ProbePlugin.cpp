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

	void send_rcon(RCONClientConnection* connection, int packet_id, const nlohmann::json& response)
	{
		FString reply = FString::FromStringUTF8(response.dump());
		connection->SendMessageW(packet_id, 0, &reply);
	}

	void remove_probe_commands()
	{
		if (!g_enabled)
			return;
		AsaApi::GetCommands().RemoveRconCommand("aasm.probe");
		AsaApi::GetHooks().DisableHook("AShooterGameMode.BeginPlay()", Hook_AShooterGameMode_BeginPlay);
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

				response["ok"] = false;
				response["error"] = "usage: aasm.probe <nonce> ping|dump";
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
	write_event(init);

	AsaApi::GetHooks().SetHook(
		"AShooterGameMode.BeginPlay()",
		Hook_AShooterGameMode_BeginPlay,
		&AShooterGameMode_BeginPlay_original);
	AsaApi::GetCommands().AddRconCommand("aasm.probe", &ProbeCommand::rcon);

	if (AsaApi::GetApiUtils().GetStatus() == AsaApi::ServerStatus::Ready)
		log_ready_once();
}

extern "C" __declspec(dllexport) void Plugin_Unload()
{
	remove_probe_commands();
}
