#include "protocol.hpp"

#include <cctype>
#include <charconv>
#include <cmath>
#include <cstdio>
#include <cstdlib>

namespace aasm::rcon {

namespace {

void AppendJsonString(std::string& out, std::string_view value) {
    out.push_back('"');
    out.append(EscapeJson(value));
    out.push_back('"');
}

void AppendPlayerJson(std::string& out, const PlayerSnapshot& player) {
    out.append("{\"eosId\":");
    AppendJsonString(out, player.eos_id);
    out.append(",\"characterName\":");
    AppendJsonString(out, player.character_name);
    out.append(",\"platformName\":");
    AppendJsonString(out, player.platform_name);
    out.append(",\"playerId\":");
    out.append(std::to_string(player.player_id));
    out.append(",\"tribeId\":");
    out.append(std::to_string(player.tribe_id));
    out.append(",\"tribeName\":");
    AppendJsonString(out, player.tribe_name);
    out.append(",\"position\":{\"x\":");
    out.append(std::to_string(player.x));
    out.append(",\"y\":");
    out.append(std::to_string(player.y));
    out.append(",\"z\":");
    out.append(std::to_string(player.z));
    out.append("}}");
}

} // namespace

std::string EscapeJson(std::string_view input) {
    std::string out;
    out.reserve(input.size());
    for (unsigned char ch : input) {
        switch (ch) {
            case '"':
                out.append("\\\"");
                break;
            case '\\':
                out.append("\\\\");
                break;
            case '\b':
                out.append("\\b");
                break;
            case '\f':
                out.append("\\f");
                break;
            case '\n':
                out.append("\\n");
                break;
            case '\r':
                out.append("\\r");
                break;
            case '\t':
                out.append("\\t");
                break;
            default:
                if (ch < 0x20) {
                    char buf[7];
                    std::snprintf(buf, sizeof(buf), "\\u%04x", ch);
                    out.append(buf);
                } else {
                    out.push_back(static_cast<char>(ch));
                }
                break;
        }
    }
    return out;
}

std::string BuildPingResponse() {
    std::string out;
    out.append("{\"ok\":true,\"plugin\":");
    AppendJsonString(out, kPluginName);
    out.append(",\"version\":");
    AppendJsonString(out, kPluginVersion);
    out.append(",\"protocol\":");
    out.append(std::to_string(kProtocolVersion));
    out.append(",\"commands\":[");
    for (std::size_t i = 0; i < kPluginCommands.size(); ++i) {
        if (i > 0) {
            out.push_back(',');
        }
        AppendJsonString(out, kPluginCommands[i]);
    }
    out.append("]}");
    return out;
}

std::string BuildErrorResponse(std::string_view code, std::string_view message) {
    std::string out;
    out.append("{\"ok\":false,\"error\":{\"code\":");
    AppendJsonString(out, code);
    out.append(",\"message\":");
    AppendJsonString(out, message);
    out.append("}}");
    return out;
}

std::string BuildServerResponse(const ServerSnapshot& server) {
    std::string out;
    out.append("{\"ok\":true,\"server\":{\"mapName\":");
    AppendJsonString(out, server.map_name);
    out.append(",\"onlinePlayers\":");
    out.append(std::to_string(server.online_players));
    out.append(",\"maxPlayers\":");
    out.append(std::to_string(server.max_players));
    out.append(",\"dayNumber\":");
    out.append(std::to_string(server.day_number));
    out.append(",\"fps\":");
    out.append(std::to_string(server.fps));
    out.append("}}");
    return out;
}

std::string BuildPlayersResponse(const std::vector<PlayerSnapshot>& players) {
    std::string out;
    out.append("{\"ok\":true,\"players\":[");
    for (std::size_t i = 0; i < players.size(); ++i) {
        if (i > 0) {
            out.push_back(',');
        }
        AppendPlayerJson(out, players[i]);
    }
    out.append("]}");
    return out;
}

std::string BuildPlayerResponse(const PlayerSnapshot& player) {
    std::string out;
    out.append("{\"ok\":true,\"player\":");
    AppendPlayerJson(out, player);
    out.push_back('}');
    return out;
}

std::string BuildTribesResponse(const std::vector<TribeSnapshot>& tribes) {
    std::string out;
    out.append("{\"ok\":true,\"tribes\":[");
    for (std::size_t i = 0; i < tribes.size(); ++i) {
        if (i > 0) {
            out.push_back(',');
        }
        out.append("{\"tribeId\":");
        out.append(std::to_string(tribes[i].tribe_id));
        out.append(",\"tribeName\":");
        AppendJsonString(out, tribes[i].tribe_name);
        out.append(",\"onlineMembers\":");
        out.append(std::to_string(tribes[i].online_members));
        out.push_back('}');
    }
    out.append("]}");
    return out;
}

std::string BuildBansResponse(const std::vector<BanEntry>& bans) {
    std::string out;
    out.append("{\"ok\":true,\"bans\":[");
    for (std::size_t i = 0; i < bans.size(); ++i) {
        if (i > 0) {
            out.push_back(',');
        }
        out.append("{\"eosId\":");
        AppendJsonString(out, bans[i].eos_id);
        out.append(",\"reason\":");
        AppendJsonString(out, bans[i].reason);
        out.append(",\"bannedAt\":");
        AppendJsonString(out, bans[i].banned_at);
        out.push_back('}');
    }
    out.append("]}");
    return out;
}

std::string BuildActionResponse(std::string_view action, std::string_view target, std::string_view detail) {
    std::string out;
    out.append("{\"ok\":true,\"action\":");
    AppendJsonString(out, action);
    out.append(",\"target\":");
    AppendJsonString(out, target);
    out.append(",\"detail\":");
    AppendJsonString(out, detail);
    out.push_back('}');
    return out;
}

CommandRequest ParseCommand(std::string_view body) {
    CommandRequest req;
    std::size_t i = 0;
    const std::size_t n = body.size();

    while (i < n) {
        while (i < n && std::isspace(static_cast<unsigned char>(body[i])) != 0) {
            ++i;
        }
        if (i >= n) {
            break;
        }

        std::string token;
        if (body[i] == '"') {
            ++i;
            while (i < n && body[i] != '"') {
                if (body[i] == '\\' && i + 1 < n) {
                    ++i;
                }
                token.push_back(body[i++]);
            }
            if (i < n && body[i] == '"') {
                ++i;
            }
        } else {
            while (i < n && std::isspace(static_cast<unsigned char>(body[i])) == 0) {
                token.push_back(body[i++]);
            }
        }

        if (req.name.empty()) {
            req.name = std::move(token);
        } else {
            req.args.push_back(std::move(token));
        }
    }

    return req;
}

std::string JoinArgsFrom(const std::vector<std::string>& args, std::size_t start) {
    std::string out;
    for (std::size_t i = start; i < args.size(); ++i) {
        if (i > start) {
            out.push_back(' ');
        }
        out.append(args[i]);
    }
    return out;
}

bool IsValidEosId(std::string_view value) {
    if (value.size() != 32) {
        return false;
    }
    for (unsigned char ch : value) {
        if (std::isxdigit(ch) == 0) {
            return false;
        }
    }
    return true;
}

std::optional<std::int32_t> ParseTribeId(std::string_view value) {
    if (value.empty()) {
        return std::nullopt;
    }
    std::int32_t parsed = 0;
    const char* begin = value.data();
    const char* end = begin + value.size();
    const auto [ptr, ec] = std::from_chars(begin, end, parsed);
    if (ec != std::errc{} || ptr != end || parsed <= 0) {
        return std::nullopt;
    }
    return parsed;
}

std::optional<double> ParseCoordinate(std::string_view value) {
    if (value.empty()) {
        return std::nullopt;
    }
    std::string copy(value);
    char* end = nullptr;
    const double parsed = std::strtod(copy.c_str(), &end);
    if (end != copy.c_str() + copy.size() || !std::isfinite(parsed)) {
        return std::nullopt;
    }
    return parsed;
}

} // namespace aasm::rcon
