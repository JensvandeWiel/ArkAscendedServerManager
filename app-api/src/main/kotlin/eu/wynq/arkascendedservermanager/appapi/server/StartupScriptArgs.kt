package eu.wynq.arkascendedservermanager.appapi.server

import java.lang.reflect.Field
import kotlin.reflect.KParameter
import kotlin.reflect.full.primaryConstructor

/**
 * Serializes any class carrying [ArgOption] fields into launch arguments.
 * Shared by [Administration] and [Options], so every [ArgKind] works in both.
 */
internal fun buildStartupArguments(instance: Any): List<String> {
    val head = StringBuilder()
    val trailingArguments = mutableListOf<String>()

    startupArgFields(instance).forEach { field ->
        val argOption = field.argOptionOrNull() ?: return@forEach
        val value =
            runCatching {
                field.isAccessible = true
                field.get(instance)
            }.getOrNull() ?: return@forEach
        appendStartupArg(argOption, value, head, trailingArguments)
    }

    return buildList {
        if (head.isNotEmpty()) {
            add(head.toString())
        }
        addAll(trailingArguments)
    }
}

private fun appendStartupArg(
    argOption: ArgOption,
    value: Any,
    head: StringBuilder,
    trailingArguments: MutableList<String>,
) {
    when (argOption.kind) {
        ArgKind.RAW -> (value as? String)?.takeIf { it.isNotBlank() }?.let(head::append)
        ArgKind.QUERY -> formatQueryArg(argOption.name, value)?.let(head::append)
        ArgKind.BOOLEAN_QUERY ->
            (value as? Boolean)?.let {
                head.append(
                    "?${argOption.name}=${if (it) "True" else "False"}",
                )
            }
        ArgKind.FLAG_VALUE -> formatFlagValueArg(argOption.name, value)?.let(trailingArguments::add)
        ArgKind.FLAG -> if (argOption.force || value == true) trailingArguments.add("-${argOption.name}")
        ArgKind.LIST -> formatListArg(argOption.name, value)?.let(trailingArguments::add)
    }
}

private fun formatQueryArg(
    name: String,
    value: Any,
): String? =
    when (value) {
        is String -> value.takeIf { it.isNotBlank() }?.let { "?$name=$it" }
        else -> "?$name=$value"
    }

private fun formatFlagValueArg(
    name: String,
    value: Any,
): String? =
    when (value) {
        // A path with a space would otherwise end at the space.
        is String -> value.takeIf { it.isNotBlank() }?.let { if (" " in it) "-$name=\"$it\"" else "-$name=$it" }
        else -> "-$name=$value"
    }

private fun formatListArg(
    name: String,
    value: Any,
): String? {
    val sanitized =
        (value as? List<*>)
            .orEmpty()
            .filterIsInstance<String>()
            .mapNotNull { item -> item.trim().takeIf { it.isNotEmpty() && it.isNumeric() } }
    return sanitized.takeIf { it.isNotEmpty() }?.let { "-$name=${it.joinToString(",")}" }
}

private fun startupArgFields(instance: Any): List<Field> =
    instance.javaClass.declaredFields
        .asSequence()
        .filter { field -> field.argOptionOrNull() != null }
        .sortedBy { field -> field.argOptionOrNull()?.order ?: Int.MAX_VALUE }
        .toList()

private fun Field.argOptionOrNull(): ArgOption? = annotations.filterIsInstance<ArgOption>().firstOrNull()

internal inline fun <reified T : Any> parseByArgOptions(
    parsed: ParsedStartupScript,
    forcedValues: Map<String, Any?> = emptyMap(),
    customValues: Map<String, () -> Any?> = emptyMap(),
): T {
    val constructor = T::class.primaryConstructor ?: error("Missing primary constructor for ${T::class.simpleName}")
    val fieldByName = T::class.java.declaredFields.associateBy { it.name }
    val values = mutableMapOf<KParameter, Any?>()

    constructor.parameters.forEach { parameter ->
        val parameterName = parameter.name ?: return@forEach

        if (forcedValues.containsKey(parameterName)) {
            values[parameter] = forcedValues[parameterName]
            return@forEach
        }

        val customValueProvider = customValues[parameterName]
        if (customValueProvider != null) {
            values[parameter] = customValueProvider()
            return@forEach
        }

        val field = fieldByName[parameterName] ?: return@forEach
        val argOption = field.argOptionOrNull() ?: return@forEach
        val parsedValue = parseArgOptionValue(parsed, argOption, parameter)
        if (parsedValue !== MissingParsedValue) {
            values[parameter] = parsedValue
        }
    }

    return constructor.callBy(values)
}

internal fun parseArgOptionValue(
    parsed: ParsedStartupScript,
    argOption: ArgOption,
    parameter: KParameter,
): Any? =
    when (argOption.kind) {
        ArgKind.RAW -> parsed.map?.takeIf { it.isNotBlank() } ?: MissingParsedValue
        ArgKind.QUERY ->
            parsed.queryValues[argOption.name]?.let { parseScalarValue(it, parameter) }
                ?: MissingParsedValue
        ArgKind.BOOLEAN_QUERY -> parsed.queryValues[argOption.name]?.toBooleanOrNull() ?: MissingParsedValue
        ArgKind.FLAG_VALUE ->
            parsed.dashValues[argOption.name]?.let { parseScalarValue(it, parameter) }
                ?: MissingParsedValue
        ArgKind.FLAG -> argOption.force || parsed.flags.contains(argOption.name)
        ArgKind.LIST -> parseNumericList(parsed.dashValues[argOption.name])
    }

private fun parseNumericList(raw: String?): Any =
    raw
        ?.split(',')
        ?.mapNotNull { value -> value.trim().takeIf { it.isNotEmpty() && it.isNumeric() } }
        ?: MissingParsedValue

private fun parseScalarValue(
    raw: String,
    parameter: KParameter,
): Any? =
    when (parameter.type.classifier) {
        Int::class -> raw.toIntOrNull() ?: MissingParsedValue
        Float::class -> raw.toFloatOrNull() ?: MissingParsedValue
        String::class -> if (parameter.type.isMarkedNullable) raw.takeIf { it.isNotBlank() } else raw
        Boolean::class -> raw.toBooleanOrNull() ?: MissingParsedValue
        else -> raw
    }
