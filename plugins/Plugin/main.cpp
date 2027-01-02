#include <IApiUtils.h>

#include "protocol.hpp"

#include <map>
#include <string>
#include <vector>

namespace {

void SendJsonReply(RCONClientConnection* connection, RCONPacket* packet, const std::string& json) {
    if (connection == nullptr || packet == nullptr) {
        return;
    }
    FString reply(json.c_str());
    connection->SendMessageW(packet->Id, 0, &reply);
}

aasm::rcon::PlayerSnapshot SnapshotFromController(AShooterPlayerController* pc) {
    aasm::rcon::PlayerSnapshot snap;
    snap.eos_id = AsaApi::GetApiUtils().GetEOSIDFromController(pc).ToString();
    snap.character_name = AsaApi::GetApiUtils().GetCharacterName(pc).ToString();
    snap.player_id = pc->LinkedPlayerIDField();
    snap.tribe_id = pc->TargetingTeamField();

    const FVector loc = AsaApi::GetApiUtils().GetPosition(pc);
    snap.x = loc.X;
    snap.y = loc.Y;
    snap.z = loc.Z;
    return snap;
}

AShooterPlayerController* FindControllerByEosId(const std::string& eos_id) {
    UWorld* world = AsaApi::GetApiUtils().GetWorld();
    if (world == nullptr) {
        return nullptr;
    }
    for (TWeakObjectPtr<APlayerController> weak_pc : world->PlayerControllerListField()) {
        auto* pc = static_cast<AShooterPlayerController*>(weak_pc.Get());
        if (pc != nullptr && AsaApi::GetApiUtils().GetEOSIDFromController(pc).ToString() == eos_id) {
            return pc;
        }
    }
    return nullptr;
}

std::vector<aasm::rcon::PlayerSnapshot> CollectOnlinePlayers() {
    std::vector<aasm::rcon::PlayerSnapshot> snapshots;
    UWorld* world = AsaApi::GetApiUtils().GetWorld();
    if (world == nullptr) {
        return snapshots;
    }

    for (TWeakObjectPtr<APlayerController> weak_pc : world->PlayerControllerListField()) {
        auto* pc = static_cast<AShooterPlayerController*>(weak_pc.Get());
        if (pc == nullptr) {
            continue;
        }
        snapshots.push_back(SnapshotFromController(pc));
    }
    return snapshots;
}

void HandlePing(RCONClientConnection* connection, RCONPacket* packet, UWorld* /*unused*/) {
    SendJsonReply(connection, packet, aasm::rcon::BuildPingResponse());
}

void HandleServer(RCONClientConnection* connection, RCONPacket* packet, UWorld* /*unused*/) {
    aasm::rcon::ServerSnapshot snap;
    UWorld* world = AsaApi::GetApiUtils().GetWorld();
    if (world != nullptr) {
        snap.online_players = static_cast<std::int32_t>(CollectOnlinePlayers().size());
        if (AShooterGameMode* gm = AsaApi::GetApiUtils().GetShooterGameMode(); gm != nullptr) {
            FString map_name;
            gm->GetMapName(&map_name);
            snap.map_name = map_name.ToString();
            if (AGameSession* session = gm->GameSessionField(); session != nullptr) {
                snap.max_players = session->MaxPlayersField();
            }
        }
    }
    SendJsonReply(connection, packet, aasm::rcon::BuildServerResponse(snap));
}

void HandlePlayers(RCONClientConnection* connection, RCONPacket* packet, UWorld* /*unused*/) {
    SendJsonReply(connection, packet, aasm::rcon::BuildPlayersResponse(CollectOnlinePlayers()));
}

void HandlePlayer(RCONClientConnection* connection, RCONPacket* packet, UWorld* /*unused*/) {
    if (packet == nullptr) {
        return;
    }
    const auto req = aasm::rcon::ParseCommand(packet->Body.ToString());
    if (req.args.empty()) {
        SendJsonReply(connection, packet, aasm::rcon::BuildErrorResponse("missing_eos_id", "Usage: aasm.player <eosId>"));
        return;
    }
    if (!aasm::rcon::IsValidEosId(req.args[0])) {
        SendJsonReply(connection, packet, aasm::rcon::BuildErrorResponse("invalid_eos_id", "EOS ID must be 32 hex characters"));
        return;
    }
    if (AShooterPlayerController* pc = FindControllerByEosId(req.args[0]); pc != nullptr) {
        SendJsonReply(connection, packet, aasm::rcon::BuildPlayerResponse(SnapshotFromController(pc)));
        return;
    }
    SendJsonReply(connection, packet, aasm::rcon::BuildErrorResponse("not_found", "Player is not online"));
}

void HandleTribes(RCONClientConnection* connection, RCONPacket* packet, UWorld* /*unused*/) {
    std::map<std::int32_t, aasm::rcon::TribeSnapshot> by_id;
    for (const auto& player : CollectOnlinePlayers()) {
        if (player.tribe_id <= 0) {
            continue;
        }
        auto& tribe = by_id[player.tribe_id];
        tribe.tribe_id = player.tribe_id;
        if (tribe.tribe_name.empty()) {
            tribe.tribe_name = player.tribe_name;
        }
        tribe.online_members += 1;
    }
    std::vector<aasm::rcon::TribeSnapshot> list;
    list.reserve(by_id.size());
    for (auto& [_, tribe] : by_id) {
        list.push_back(std::move(tribe));
    }
    SendJsonReply(connection, packet, aasm::rcon::BuildTribesResponse(list));
}

void HandleBans(RCONClientConnection* connection, RCONPacket* packet, UWorld* /*unused*/) {
    SendJsonReply(connection, packet, aasm::rcon::BuildErrorResponse("not_implemented", "Server ban list query is not wired yet"));
}

void HandleWhisper(RCONClientConnection* connection, RCONPacket* packet, UWorld* /*unused*/) {
    if (packet == nullptr) {
        return;
    }
    const auto req = aasm::rcon::ParseCommand(packet->Body.ToString());
    if (req.args.size() < 2) {
        SendJsonReply(connection, packet, aasm::rcon::BuildErrorResponse("invalid_args", "Usage: aasm.whisper <eosId> <message>"));
        return;
    }
    if (!aasm::rcon::IsValidEosId(req.args[0])) {
        SendJsonReply(connection, packet, aasm::rcon::BuildErrorResponse("invalid_eos_id", "EOS ID must be 32 hex characters"));
        return;
    }
    AShooterPlayerController* pc = FindControllerByEosId(req.args[0]);
    if (pc == nullptr) {
        SendJsonReply(connection, packet, aasm::rcon::BuildErrorResponse("not_found", "Player is not online"));
        return;
    }
    const std::string msg = aasm::rcon::JoinArgsFrom(req.args, 1);
    FString text(msg.c_str());
    FString sender("Admin");
    pc->ClientServerChatDirectMessage(&text, FLinearColor(0.0f, 1.0f, 1.0f, 1.0f), false, &sender);
    SendJsonReply(connection, packet, aasm::rcon::BuildActionResponse("whisper", req.args[0], msg));
}

void HandleTeleport(RCONClientConnection* connection, RCONPacket* packet, UWorld* /*unused*/) {
    if (packet == nullptr) {
        return;
    }
    const auto req = aasm::rcon::ParseCommand(packet->Body.ToString());
    if (req.args.size() < 4) {
        SendJsonReply(connection, packet, aasm::rcon::BuildErrorResponse("invalid_args", "Usage: aasm.teleport <eosId> <x> <y> <z>"));
        return;
    }
    if (!aasm::rcon::IsValidEosId(req.args[0])) {
        SendJsonReply(connection, packet, aasm::rcon::BuildErrorResponse("invalid_eos_id", "EOS ID must be 32 hex characters"));
        return;
    }
    const auto x = aasm::rcon::ParseCoordinate(req.args[1]);
    const auto y = aasm::rcon::ParseCoordinate(req.args[2]);
    const auto z = aasm::rcon::ParseCoordinate(req.args[3]);
    if (!x || !y || !z) {
        SendJsonReply(connection, packet, aasm::rcon::BuildErrorResponse("invalid_coordinates", "Coordinates must be finite numbers"));
        return;
    }
    AShooterPlayerController* pc = FindControllerByEosId(req.args[0]);
    if (pc == nullptr) {
        SendJsonReply(connection, packet, aasm::rcon::BuildErrorResponse("not_found", "Player is not online"));
        return;
    }
    pc->SetPlayerPos(*x, *y, *z);
    SendJsonReply(connection, packet, aasm::rcon::BuildActionResponse("teleport", req.args[0]));
}

void HandleKillPlayer(RCONClientConnection* connection, RCONPacket* packet, UWorld* /*unused*/) {
    if (packet == nullptr) {
        return;
    }
    const auto req = aasm::rcon::ParseCommand(packet->Body.ToString());
    if (req.args.empty() || !aasm::rcon::IsValidEosId(req.args[0])) {
        SendJsonReply(connection, packet, aasm::rcon::BuildErrorResponse("invalid_eos_id", "Usage: aasm.killplayer <eosId>"));
        return;
    }
    AShooterPlayerController* pc = FindControllerByEosId(req.args[0]);
    if (pc == nullptr) {
        SendJsonReply(connection, packet, aasm::rcon::BuildErrorResponse("not_found", "Player is not online"));
        return;
    }
    if (AShooterCharacter* ch = pc->GetPlayerCharacter(); ch != nullptr) {
        ch->Suicide();
    }
    SendJsonReply(connection, packet, aasm::rcon::BuildActionResponse("killplayer", req.args[0]));
}

void HandleKick(RCONClientConnection* connection, RCONPacket* packet, UWorld* /*unused*/) {
    if (packet == nullptr) {
        return;
    }
    const auto req = aasm::rcon::ParseCommand(packet->Body.ToString());
    if (req.args.empty() || !aasm::rcon::IsValidEosId(req.args[0])) {
        SendJsonReply(connection, packet, aasm::rcon::BuildErrorResponse("invalid_eos_id", "Usage: aasm.kick <eosId> [reason]"));
        return;
    }
    AShooterPlayerController* pc = FindControllerByEosId(req.args[0]);
    if (pc == nullptr) {
        SendJsonReply(connection, packet, aasm::rcon::BuildErrorResponse("not_found", "Player is not online"));
        return;
    }
    const std::string reason = aasm::rcon::JoinArgsFrom(req.args, 1);
    FString rsn(reason.c_str());
    AsaApi::GetApiUtils().GetShooterGameMode()->KickPlayerController(pc, &rsn);
    SendJsonReply(connection, packet, aasm::rcon::BuildActionResponse("kick", req.args[0], reason));
}

void HandleBan(RCONClientConnection* connection, RCONPacket* packet, UWorld* /*unused*/) {
    if (packet == nullptr) {
        return;
    }
    const auto req = aasm::rcon::ParseCommand(packet->Body.ToString());
    if (req.args.empty() || !aasm::rcon::IsValidEosId(req.args[0])) {
        SendJsonReply(connection, packet, aasm::rcon::BuildErrorResponse("invalid_eos_id", "Usage: aasm.ban <eosId> [reason]"));
        return;
    }
    SendJsonReply(connection, packet, aasm::rcon::BuildErrorResponse("not_implemented", "Use vanilla BanPlayer RCON command for now"));
}

void HandleUnban(RCONClientConnection* connection, RCONPacket* packet, UWorld* /*unused*/) {
    if (packet == nullptr) {
        return;
    }
    const auto req = aasm::rcon::ParseCommand(packet->Body.ToString());
    if (req.args.empty() || !aasm::rcon::IsValidEosId(req.args[0])) {
        SendJsonReply(connection, packet, aasm::rcon::BuildErrorResponse("invalid_eos_id", "Usage: aasm.unban <eosId>"));
        return;
    }
    SendJsonReply(connection, packet, aasm::rcon::BuildErrorResponse("not_implemented", "Use vanilla UnbanPlayer RCON command for now"));
}

void HandleDestroyTribeDinos(RCONClientConnection* connection, RCONPacket* packet, UWorld* /*unused*/) {
    if (packet == nullptr) {
        return;
    }
    const auto req = aasm::rcon::ParseCommand(packet->Body.ToString());
    const auto tribe_id = req.args.empty() ? std::nullopt : aasm::rcon::ParseTribeId(req.args[0]);
    if (!tribe_id) {
        SendJsonReply(connection, packet, aasm::rcon::BuildErrorResponse("invalid_tribe_id", "Usage: aasm.destroy_tribe_dinos <tribeId>"));
        return;
    }
    SendJsonReply(connection, packet, aasm::rcon::BuildErrorResponse("not_implemented", "Tribe dino wipe is not wired yet"));
}

void HandleDestroyTribeStructures(RCONClientConnection* connection, RCONPacket* packet, UWorld* /*unused*/) {
    if (packet == nullptr) {
        return;
    }
    const auto req = aasm::rcon::ParseCommand(packet->Body.ToString());
    const auto tribe_id = req.args.empty() ? std::nullopt : aasm::rcon::ParseTribeId(req.args[0]);
    if (!tribe_id) {
        SendJsonReply(connection, packet, aasm::rcon::BuildErrorResponse("invalid_tribe_id", "Usage: aasm.destroy_tribe_structures <tribeId>"));
        return;
    }
    SendJsonReply(connection, packet, aasm::rcon::BuildErrorResponse("not_implemented", "Tribe structure wipe is not wired yet"));
}

} // namespace

void Load() {
    Log::Get().Init("AasmRcon");
    auto& commands = AsaApi::GetCommands();
    commands.AddRconCommand("aasm.ping", &HandlePing);
    commands.AddRconCommand("aasm.server", &HandleServer);
    commands.AddRconCommand("aasm.players", &HandlePlayers);
    commands.AddRconCommand("aasm.player", &HandlePlayer);
    commands.AddRconCommand("aasm.tribes", &HandleTribes);
    commands.AddRconCommand("aasm.bans", &HandleBans);
    commands.AddRconCommand("aasm.whisper", &HandleWhisper);
    commands.AddRconCommand("aasm.teleport", &HandleTeleport);
    commands.AddRconCommand("aasm.killplayer", &HandleKillPlayer);
    commands.AddRconCommand("aasm.kick", &HandleKick);
    commands.AddRconCommand("aasm.ban", &HandleBan);
    commands.AddRconCommand("aasm.unban", &HandleUnban);
    commands.AddRconCommand("aasm.destroy_tribe_dinos", &HandleDestroyTribeDinos);
    commands.AddRconCommand("aasm.destroy_tribe_structures", &HandleDestroyTribeStructures);
    Log::GetLog()->info("AasmRcon {} loaded (protocol v{})", aasm::rcon::kPluginVersion, aasm::rcon::kProtocolVersion);
}

void Unload() {
    auto& commands = AsaApi::GetCommands();
    for (std::string_view name : aasm::rcon::kPluginCommands) {
        commands.RemoveRconCommand(name.data());
    }
}

BOOL APIENTRY DllMain(HMODULE /*hModule*/, DWORD ul_reason_for_call, LPVOID /*lpReserved*/) {
    switch (ul_reason_for_call) {
        case DLL_PROCESS_ATTACH:
            Load();
            break;
        case DLL_PROCESS_DETACH:
            Unload();
            break;
    }
    return TRUE;
}
