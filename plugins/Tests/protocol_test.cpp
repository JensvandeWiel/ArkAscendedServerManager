#include "protocol.hpp"

#include <cstdlib>
#include <iostream>
#include <string>
#include <vector>

namespace {

int g_failures = 0;

void Expect(bool condition, const char* label) {
    if (!condition) {
        std::cerr << "FAIL: " << label << "\n";
        ++g_failures;
    }
}

void ExpectContains(const std::string& haystack, const std::string& needle, const char* label) {
    if (haystack.find(needle) == std::string::npos) {
        std::cerr << "FAIL: " << label << " (expected substring '" << needle << "' in '" << haystack << "')\n";
        ++g_failures;
    }
}

} // namespace

int main() {
    Expect(aasm::rcon::IsValidEosId("0002456789abcdef0123456789abcdef"), "valid 32-char lowercase EOS ID");
    Expect(aasm::rcon::IsValidEosId("0002456789ABCDEF0123456789ABCDEF"), "valid 32-char uppercase EOS ID");
    Expect(!aasm::rcon::IsValidEosId("short"), "reject short EOS ID");
    Expect(!aasm::rcon::IsValidEosId("0002456789abcdef0123456789abcdeg"), "reject non-hex EOS ID");
    Expect(!aasm::rcon::IsValidEosId("0002456789abcdef0123456789abcdef0"), "reject 33-char EOS ID");

    Expect(aasm::rcon::ParseTribeId("1001") == 1001, "parse valid tribe id");
    Expect(!aasm::rcon::ParseTribeId("0").has_value(), "reject zero tribe id");
    Expect(!aasm::rcon::ParseTribeId("-5").has_value(), "reject negative tribe id");
    Expect(!aasm::rcon::ParseTribeId("12abc").has_value(), "reject trailing chars tribe id");

    Expect(aasm::rcon::ParseCoordinate("-123.5") == -123.5, "parse valid coordinate");
    Expect(!aasm::rcon::ParseCoordinate("nan").has_value(), "reject nan coordinate");
    Expect(!aasm::rcon::ParseCoordinate("12x").has_value(), "reject invalid coordinate");

    const auto escaped = aasm::rcon::EscapeJson("Bob \"The\\Builder\"\nLine2");
    Expect(escaped == "Bob \\\"The\\\\Builder\\\"\\nLine2", "escape quotes, backslash, newline");

    const auto ping = aasm::rcon::BuildPingResponse();
    ExpectContains(ping, "\"ok\":true", "ping ok");
    ExpectContains(ping, "\"protocol\":1", "ping protocol");
    ExpectContains(ping, "\"aasm.server\"", "ping lists aasm.server");
    ExpectContains(ping, "\"aasm.players\"", "ping lists aasm.players");
    ExpectContains(ping, "\"aasm.tribes\"", "ping lists aasm.tribes");
    ExpectContains(ping, "\"aasm.teleport\"", "ping lists aasm.teleport");
    ExpectContains(ping, "\"aasm.destroy_tribe_dinos\"", "ping lists aasm.destroy_tribe_dinos");

    const auto cmd = aasm::rcon::ParseCommand("aasm.whisper \"0002456789abcdef0123456789abcdef\" hello world");
    Expect(cmd.name == "aasm.whisper", "parsed command name");
    Expect(cmd.args.size() == 3, "parsed 3 arguments");
    Expect(cmd.args[0] == "0002456789abcdef0123456789abcdef", "parsed quoted EOS ID arg");
    Expect(aasm::rcon::JoinArgsFrom(cmd.args, 1) == "hello world", "joined remaining args");

    const auto server = aasm::rcon::BuildServerResponse({
        .map_name = "TheIsland_WP",
        .online_players = 5,
        .max_players = 70,
        .day_number = 42,
        .fps = 30.0,
    });
    ExpectContains(server, "\"mapName\":\"TheIsland_WP\"", "server mapName");
    ExpectContains(server, "\"onlinePlayers\":5", "server onlinePlayers");
    ExpectContains(server, "\"maxPlayers\":70", "server maxPlayers");

    const std::vector<aasm::rcon::PlayerSnapshot> players = {
        {
            .eos_id = "0002456789abcdef0123456789abcdef",
            .character_name = "Survivor \"A\"",
            .platform_name = "Steam",
            .player_id = 42,
            .tribe_id = 1001,
            .tribe_name = "Alpha",
            .x = 1.5,
            .y = -2.0,
            .z = 3.25,
        },
    };
    const auto list = aasm::rcon::BuildPlayersResponse(players);
    ExpectContains(list, "\"ok\":true", "players list ok");
    ExpectContains(list, "\"characterName\":\"Survivor \\\"A\\\"\"", "players list escapes characterName");
    ExpectContains(list, "\"playerId\":42", "players list playerId");
    ExpectContains(list, "\"tribeId\":1001", "players list tribeId");

    const auto tribes = aasm::rcon::BuildTribesResponse({
        {.tribe_id = 1001, .tribe_name = "Alpha", .online_members = 3},
    });
    ExpectContains(tribes, "\"tribeId\":1001", "tribes id");
    ExpectContains(tribes, "\"onlineMembers\":3", "tribes member count");

    const auto bans = aasm::rcon::BuildBansResponse({
        {.eos_id = "0002456789abcdef0123456789abcdef", .reason = "Griefing", .banned_at = "2027-01-02T12:00:00Z"},
    });
    ExpectContains(bans, "\"reason\":\"Griefing\"", "bans reason");

    const auto action = aasm::rcon::BuildActionResponse("kick", "0002456789abcdef0123456789abcdef", "AFK");
    ExpectContains(action, "\"action\":\"kick\"", "action name");
    ExpectContains(action, "\"detail\":\"AFK\"", "action detail");

    const auto err = aasm::rcon::BuildErrorResponse("invalid_eos_id", "Bad ID");
    ExpectContains(err, "\"ok\":false", "error ok=false");
    ExpectContains(err, "\"code\":\"invalid_eos_id\"", "error code");

    if (g_failures > 0) {
        std::cerr << g_failures << " test(s) failed.\n";
        return EXIT_FAILURE;
    }
    std::cout << "All aasm_rcon_core tests passed.\n";
    return EXIT_SUCCESS;
}
