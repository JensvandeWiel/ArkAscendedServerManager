#pragma once

#include <array>
#include <cstdint>
#include <optional>
#include <string>
#include <string_view>
#include <vector>

namespace aasm::rcon {

inline constexpr std::string_view kPluginName = "AasmRcon";
inline constexpr std::string_view kPluginVersion = "0.2.0";
inline constexpr int kProtocolVersion = 1;

inline constexpr std::array<std::string_view, 14> kPluginCommands = {
    "aasm.ping",
    "aasm.server",
    "aasm.players",
    "aasm.player",
    "aasm.tribes",
    "aasm.bans",
    "aasm.whisper",
    "aasm.teleport",
    "aasm.killplayer",
    "aasm.kick",
    "aasm.ban",
    "aasm.unban",
    "aasm.destroy_tribe_dinos",
    "aasm.destroy_tribe_structures",
};

struct ServerSnapshot {
    std::string map_name;
    std::int32_t online_players = 0;
    std::int32_t max_players = 0;
    std::int32_t day_number = 0;
    double fps = 0.0;
};

struct PlayerSnapshot {
    std::string eos_id;
    std::string character_name;
    std::string platform_name;
    std::int64_t player_id = 0;
    std::int32_t tribe_id = 0;
    std::string tribe_name;
    double x = 0.0;
    double y = 0.0;
    double z = 0.0;
};

struct TribeSnapshot {
    std::int32_t tribe_id = 0;
    std::string tribe_name;
    std::int32_t online_members = 0;
};

struct BanEntry {
    std::string eos_id;
    std::string reason;
    std::string banned_at;
};

struct CommandRequest {
    std::string name;
    std::vector<std::string> args;
};

std::string EscapeJson(std::string_view input);

std::string BuildPingResponse();
std::string BuildErrorResponse(std::string_view code, std::string_view message);
std::string BuildServerResponse(const ServerSnapshot& server);
std::string BuildPlayersResponse(const std::vector<PlayerSnapshot>& players);
std::string BuildPlayerResponse(const PlayerSnapshot& player);
std::string BuildTribesResponse(const std::vector<TribeSnapshot>& tribes);
std::string BuildBansResponse(const std::vector<BanEntry>& bans);
std::string BuildActionResponse(std::string_view action, std::string_view target, std::string_view detail = "");

CommandRequest ParseCommand(std::string_view body);
std::string JoinArgsFrom(const std::vector<std::string>& args, std::size_t start);
bool IsValidEosId(std::string_view value);
std::optional<std::int32_t> ParseTribeId(std::string_view value);
std::optional<double> ParseCoordinate(std::string_view value);

} // namespace aasm::rcon
