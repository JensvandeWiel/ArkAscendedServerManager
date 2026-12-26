package eu.wynq.arkascendedservermanager.verification

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * Small CLI for manual probe spikes:
 *
 *   java ... ProbeClientMainKt --host 127.0.0.1 --port 27020 --nonce test-nonce dump
 *
 * Password is read from AASM_PROBE_PASSWORD (or --password).
 */
fun main(args: Array<String>) {
    var host = "127.0.0.1"
    var port = 27020
    var password = System.getenv("AASM_PROBE_PASSWORD").orEmpty()
    var nonce = System.getenv("AASM_VERIFY_PROBE_NONCE").orEmpty()
    var pretty = false
    val positional = mutableListOf<String>()
    var index = 0
    while (index < args.size) {
        when (val arg = args[index]) {
            "--host" -> host = args.getOrNull(++index) ?: error("--host needs a value")
            "--port" -> port = args.getOrNull(++index)?.toIntOrNull() ?: error("--port needs an integer")
            "--password" -> password = args.getOrNull(++index) ?: error("--password needs a value")
            "--nonce" -> nonce = args.getOrNull(++index) ?: error("--nonce needs a value")
            "--pretty" -> pretty = true
            else -> {
                if (arg.startsWith("--")) error("unknown argument: $arg")
                positional += arg
            }
        }
        index++
    }
    val action = positional.firstOrNull() ?: "dump"
    if (action !in setOf("ping", "dump", "reflect", "invoke")) {
        error("action must be ping, dump, reflect or invoke")
    }
    if (nonce.isBlank()) error("--nonce or AASM_VERIFY_PROBE_NONCE is required")
    if (password.isBlank()) error("AASM_PROBE_PASSWORD or --password is required")

    val client =
        SettingsProbeClient(
            SettingsProbeConfig(host = host, port = port, password = password, nonce = nonce),
        )
    val json =
        Json {
            prettyPrint = pretty
        }
    val result =
        runBlocking<JsonObject> {
            when (action) {
                "ping" -> client.ping()
                "dump" -> client.dump()
                "reflect" -> client.reflect(positional.drop(1))
                "invoke" -> {
                    val hookId = positional.getOrNull(1) ?: error("invoke requires <hook-id> <object-spec> [arg]")
                    val objectSpec = positional.getOrNull(2) ?: error("invoke requires <hook-id> <object-spec> [arg]")
                    client.invokeHook(hookId, objectSpec, positional.getOrNull(3))
                }
                else -> error("unsupported action $action")
            }
        }
    println(json.encodeToString(JsonElement.serializer(), result))
}
