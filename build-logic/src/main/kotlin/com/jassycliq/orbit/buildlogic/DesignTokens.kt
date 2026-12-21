package com.jassycliq.orbit.buildlogic

import groovy.json.JsonSlurper
import java.io.File
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Reads Orbit's W3C DTCG token file, validates it, and renders it for Compose and for DESIGN.md.
 *
 * Checks (each one fails the build):
 * - broken or circular `{alias}` references, in the token file and in DESIGN.md;
 * - orphaned primitives: a token in a non-exported group (the palette) that nothing references;
 * - WCAG 2.x contrast pairs declared on a token under `$extensions."com.jassycliq.orbit".contrast`;
 * - colors whose hex fallback doesn't match their OKLCH components, and tonal-palette tokens whose
 *   key isn't the color's tone (CIELAB L*);
 * - names that can't become Kotlin identifiers;
 * - DESIGN.md's generated front matter drifting from the token file.
 *
 * Group-level settings under `$extensions."com.jassycliq.orbit"` (inherited by children): `export: false`
 * keeps primitives out of the generated Kotlin, `unit: "sp"` maps dimensions to text units, `tonal: true`
 * marks palettes keyed by tone, and `kotlinType` turns sibling groups into instances of one class.
 */
class DesignTokens private constructor(val tokens: Map<String, Token>, private val groupTypes: Map<String, String>) {

    class Token(
        val path: String,
        val type: String,
        val rawValue: Any?,
        val description: String?,
        val unit: String,
        val exported: Boolean,
        val tonal: Boolean,
        val contrast: List<Map<*, *>>,
    )

    private val resolved = mutableMapOf<String, Any?>()

    /** The token's value with aliases followed to a literal. */
    fun resolve(path: String, seen: List<String> = emptyList()): Any? {
        resolved[path]?.let { return it }
        val token = tokens[path] ?: throw TokenError("Broken reference {$path}" + seen.lastOrNull().via())
        if (path in seen) throw TokenError("Circular reference: ${(seen + path).joinToString(" -> ")}")
        val raw = token.rawValue
        val value = aliasOf(raw)?.let { resolve(it, seen + path) } ?: raw
        resolved[path] = value
        return value
    }

    /** The token's color as an uppercase `#RRGGBB` sRGB hex. */
    fun hex(path: String): String {
        val value = resolve(path)
        val hex = (value as? Map<*, *>)?.get("hex") as? String ?: value as? String
        if (hex == null || !HEX.matches(hex)) throw TokenError("{$path} is not a color with a #RRGGBB hex fallback")
        return hex.uppercase()
    }

    /** Every problem in the file; empty means it passes. */
    fun lint(): List<String> {
        val problems = mutableListOf<String>()
        val referenced = mutableSetOf<String>()
        for (token in tokens.values) {
            token.path.split('.').filterNot(NAME::matches).forEach {
                problems += "${token.path}: '$it' can't become a Kotlin identifier (use letters and digits)"
            }
            if (token.unit !in UNITS) problems += "${token.path}: unit '${token.unit}' must be one of $UNITS"
            aliasOf(token.rawValue)?.let { referenced += it }
            try {
                resolve(token.path)
                if (token.type == "color") {
                    hex(token.path)
                    problems += literalColorProblems(token)
                }
            } catch (e: TokenError) {
                // One message per root cause: the contrast pairs below would only repeat it.
                problems += if (e.message!!.startsWith("{")) e.message!! else "${token.path}: ${e.message}"
                continue
            }
            for (pair in token.contrast) {
                val against = aliasOf(pair["against"])
                val min = (pair["min"] as? Number)?.toDouble()
                if (against == null || min == null) {
                    problems += "${token.path}: contrast entries need an {alias} 'against' and a numeric 'min'"
                    continue
                }
                referenced += against
                try {
                    val ratio = contrast(hex(token.path), hex(against))
                    if (ratio + 1e-9 < min) {
                        problems += String.format(Locale.ROOT, "%s on %s: contrast %.2f:1 is below %.1f:1", token.path, against, ratio, min)
                    }
                } catch (e: TokenError) {
                    problems += "${token.path}: contrast target: ${e.message}"
                }
            }
        }
        tokens.values.filter { !it.exported && it.path !in referenced }
            .forEach { problems += "${it.path}: orphaned primitive (nothing references it)" }
        return problems.distinct()
    }

    /** Checks on a color given as a literal (aliases are checked at their target). */
    private fun literalColorProblems(token: Token): List<String> {
        val value = token.rawValue as? Map<*, *> ?: return emptyList()
        val problems = mutableListOf<String>()
        val hex = hex(token.path)
        val components = (value["components"] as? List<*>)?.map { (it as? Number)?.toDouble() }
        if (value["colorSpace"] == "oklch") {
            if (components == null || components.size != 3 || components.any { it == null }) {
                problems += "${token.path}: an oklch color needs three numeric components [L, C, H]"
            } else {
                val expected = oklchToHex(components[0]!!, components[1]!!, components[2]!!)
                if (channelDistance(hex, expected) > 1) {
                    problems += "${token.path}: hex $hex doesn't match its OKLCH components, which convert to $expected"
                }
            }
        }
        if (token.tonal) {
            val tone = token.path.substringAfterLast('.').toIntOrNull()
            val lightness = lstar(hex)
            if (tone == null || tone !in 0..100) {
                problems += "${token.path}: tonal palettes are keyed by tone, a whole number from 0 to 100"
            } else if (abs(lightness - tone) > TONE_TOLERANCE) {
                problems += String.format(Locale.ROOT, "%s: keyed as tone %d but the color's L* is %.1f", token.path, tone, lightness)
            }
        }
        return problems
    }

    /** Kotlin source exposing every exported token as `OrbitTokens.Group.Sub.name`. */
    fun kotlinSource(packageName: String): String = buildString {
        appendLine("// GENERATED from design/orbit.tokens.json by :core:designsystem:generateDesignTokens. Do not edit.")
        appendLine("package $packageName")
        appendLine()
        appendLine("import androidx.compose.ui.unit.dp")
        appendLine("import androidx.compose.ui.unit.sp")
        appendLine()
        appendLine("/** Orbit design tokens. Read roles through `MaterialTheme` / `OrbitTheme` in UI code; see design/DESIGN.md. */")
        appendLine("@Suppress(\"ktlint\", \"MagicNumber\")")
        append("object OrbitTokens ")
        val classes = linkedMapOf<String, Map<String, String>>()
        renderGroup(tree(tokens.values.filter { it.exported }), "", "", classes)
        // Groups tagged with a kotlinType become instances of one shared class, so themes can map
        // light/dark sets with a single function.
        for ((type, fields) in classes) {
            appendLine()
            appendLine("@androidx.compose.runtime.Immutable")
            appendLine("class $type internal constructor(")
            fields.forEach { (name, kotlinType) -> appendLine("    val ${identifier(name)}: $kotlinType,") }
            appendLine(")")
        }
    }

    private fun StringBuilder.renderGroup(
        node: Map<String, Any>,
        path: String,
        indent: String,
        classes: MutableMap<String, Map<String, String>>,
    ) {
        appendLine("{")
        for ((name, child) in node) {
            val childPath = path.dot(name)
            if (child is Token) {
                child.description?.let { appendLine("$indent    /** ${it.replace("*/", "*&#47;")} */") }
                appendLine("$indent    val ${identifier(name)} = ${kotlinLiteral(child)}")
                continue
            }
            @Suppress("UNCHECKED_CAST")
            child as Map<String, Any>
            val type = groupTypes[childPath]
            if (type == null) {
                append("$indent    object ${identifier(name).replaceFirstChar(Char::uppercase)} ")
                renderGroup(child, childPath, "$indent    ", classes)
                continue
            }
            val fields = child.mapValues { (key, value) ->
                val token = value as? Token ?: throw TokenError("$childPath.$key: kotlinType groups hold tokens only")
                kotlinType(token)
            }
            val existing = classes.putIfAbsent(type, fields)
            if (existing != null && existing != fields) {
                throw TokenError("$childPath doesn't match the other $type groups: ${(existing.keys - fields.keys) + (fields.keys - existing.keys)}")
            }
            appendLine("$indent    val ${identifier(name)} = $type(")
            child.forEach { (key, value) -> appendLine("$indent        ${identifier(key)} = ${kotlinLiteral(value as Token)},") }
            appendLine("$indent    )")
        }
        appendLine("$indent}")
    }

    private fun kotlinType(token: Token): String = when (token.type) {
        "color" -> "androidx.compose.ui.graphics.Color"
        "dimension" -> if (token.unit == "sp") "androidx.compose.ui.unit.TextUnit" else "androidx.compose.ui.unit.Dp"
        "fontWeight" -> "androidx.compose.ui.text.font.FontWeight"
        "number" -> "Double"
        else -> throw TokenError("${token.path}: no Compose mapping for \$type '${token.type}'")
    }

    private fun kotlinLiteral(token: Token): String {
        val value = resolve(token.path)
        return when (token.type) {
            "color" -> "androidx.compose.ui.graphics.Color(0xFF${hex(token.path).removePrefix("#")})"
            "dimension" -> {
                val dim = value as? Map<*, *> ?: throw TokenError("${token.path}: dimension must be {value, unit}")
                if (dim["unit"] != "px") throw TokenError("${token.path}: only px dimensions map to Compose (1px = 1dp/sp)")
                "(${number(dim["value"])}).${token.unit}"
            }
            "fontWeight" -> "androidx.compose.ui.text.font.FontWeight(${number(value)})"
            "number" -> "${number(value)}.toDouble()"
            else -> throw TokenError("${token.path}: no Compose mapping for \$type '${token.type}'")
        }
    }

    /**
     * The design.md front matter tokens (colors, typography, rounded, spacing), derived from the token
     * file so DESIGN.md can't drift. Colors use the format's theme mode groups: `colors.light.<role>` and
     * `colors.dark.<role>`.
     */
    fun designMdTokens(): Map<String, String> {
        val out = linkedMapOf<String, String>()
        for (mode in listOf("light", "dark")) {
            tokens.values.filter { it.path.startsWith("color.scheme.$mode.") }
                .forEach { out["colors.$mode.${it.path.substringAfterLast('.').kebab()}"] = "\"${hex(it.path)}\"" }
        }
        val styles = tokens.keys.filter { it.startsWith("typescale.") }.map { it.split('.')[1] }.distinct()
        for (style in styles) {
            fun px(part: String) = "${number((resolve("typescale.$style.$part") as Map<*, *>)["value"])}px"
            out["typography.${style.kebab()}"] = "{ fontFamily: Roboto, fontSize: ${px("size")}, fontWeight: " +
                "${number(resolve("typescale.$style.weight"))}, lineHeight: ${px("lineHeight")}, letterSpacing: ${px("tracking")} }"
        }
        for (group in listOf("shape.corner" to "rounded", "space" to "spacing")) {
            tokens.values.filter { it.path.startsWith(group.first + ".") && it.path.count { c -> c == '.' } == group.first.count { c -> c == '.' } + 1 }
                .forEach { out["${group.second}.${it.path.substringAfterLast('.').kebab()}"] = "${number((resolve(it.path) as Map<*, *>)["value"])}px" }
        }
        return out
    }

    fun designMdYaml(): String = buildString {
        var openGroups = emptyList<String>()
        for ((path, value) in designMdTokens()) {
            val parts = path.split('.')
            val groups = parts.dropLast(1)
            val common = openGroups.zip(groups).takeWhile { it.first == it.second }.size
            for (i in common until groups.size) appendLine("  ".repeat(i) + groups[i] + ":")
            openGroups = groups
            appendLine("  ".repeat(groups.size) + parts.last() + ": " + value)
        }
    }

    /**
     * Replaces the generated block of DESIGN.md's front matter and validates every `{alias}` in the file
     * against both the DTCG paths and the design.md paths. Returns the updated text.
     */
    fun syncDesignMd(text: String): String {
        val start = text.indexOf(BEGIN)
        val end = text.indexOf(END)
        if (start < 0 || end < start) throw TokenError("DESIGN.md needs '$BEGIN' and '$END' lines in its front matter")
        val updated = text.substring(0, start + BEGIN.length) + "\n" + designMdYaml() + text.substring(end)
        val known = tokens.keys + designMdTokens().keys + designMdComponentPaths(updated)
        val broken = ALIAS_IN_TEXT.findAll(updated).map { it.groupValues[1] }.filter { it !in known }.toSet()
        if (broken.isNotEmpty()) throw TokenError("DESIGN.md has broken token references: ${broken.joinToString { "{$it}" }}")
        return updated
    }

    private fun designMdComponentPaths(text: String): Set<String> {
        val frontMatter = text.substringAfter("---\n").substringBefore("\n---")
        val components = frontMatter.substringAfter("\ncomponents:\n", "").lineSequence()
            .takeWhile { it.isBlank() || it.startsWith(" ") }
        return components.mapNotNull { line -> Regex("^  ([\\w-]+):").find(line)?.groupValues?.get(1) }
            .map { "components.$it" }.toSet()
    }

    class TokenError(message: String) : RuntimeException(message)

    companion object {
        const val EXTENSION = "com.jassycliq.orbit"
        const val BEGIN = "# BEGIN GENERATED from design/orbit.tokens.json (./gradlew :core:designsystem:updateDesignMd)"
        const val END = "# END GENERATED"
        private val HEX = Regex("^#[0-9A-Fa-f]{6}$")
        private val NAME = Regex("^([A-Za-z][A-Za-z0-9]*|[0-9]+)$")
        private val UNITS = setOf("dp", "sp")
        private val KOTLIN_KEYWORDS = setOf(
            "as", "break", "class", "continue", "do", "else", "false", "for", "fun", "if", "in", "interface", "is",
            "null", "object", "package", "return", "super", "this", "throw", "true", "try", "typealias", "typeof",
            "val", "var", "when", "while",
        )

        /** How far a tonal token's L* may sit from its key: 8-bit rounding moves dark tones by up to ~0.5. */
        private const val TONE_TOLERANCE = 0.75
        private val ALIAS = Regex("^\\{([^{}]+)\\}$")
        private val ALIAS_IN_TEXT = Regex("\\{([a-z][\\w-]*(?:\\.[\\w-]+)+)\\}")

        fun parse(file: File): DesignTokens = parse(file.readText(Charsets.UTF_8))

        fun parse(json: String): DesignTokens {
            val root = JsonSlurper().parseText(json) as? Map<*, *> ?: throw TokenError("The token file must be a JSON object")
            val tokens = linkedMapOf<String, Token>()
            val groupTypes = linkedMapOf<String, String>()
            walk(root, "", null, Inherited(), tokens, groupTypes)
            return DesignTokens(tokens, groupTypes)
        }

        private data class Inherited(val unit: String = "dp", val exported: Boolean = true, val tonal: Boolean = false)

        private fun walk(
            node: Map<*, *>,
            path: String,
            type: String?,
            inherited: Inherited,
            out: MutableMap<String, Token>,
            groupTypes: MutableMap<String, String>,
        ) {
            val ext = (node["\$extensions"] as? Map<*, *>)?.get(EXTENSION) as? Map<*, *>
            val here = inherited.copy(
                unit = ext?.get("unit") as? String ?: inherited.unit,
                exported = (ext?.get("export") as? Boolean) ?: inherited.exported,
                tonal = (ext?.get("tonal") as? Boolean) ?: inherited.tonal,
            )
            val nodeType = node["\$type"] as? String ?: type
            if ("\$value" in node) {
                @Suppress("UNCHECKED_CAST")
                out[path] = Token(
                    path = path,
                    type = nodeType ?: throw TokenError("$path has no \$type (set it here or on a parent group)"),
                    rawValue = node["\$value"],
                    description = node["\$description"] as? String,
                    unit = here.unit,
                    exported = here.exported,
                    tonal = here.tonal,
                    contrast = (ext?.get("contrast") as? List<Map<*, *>>).orEmpty(),
                )
                return
            }
            (ext?.get("kotlinType") as? String)?.let { groupTypes[path] = it }
            for ((key, child) in node) {
                key as String
                if (key.startsWith("$")) continue
                if (child !is Map<*, *>) throw TokenError("${path.dot(key)} must be a group or a token")
                walk(child, path.dot(key), nodeType, here, out, groupTypes)
            }
        }

        private fun tree(tokens: List<Token>): Map<String, Any> {
            val root = linkedMapOf<String, Any>()
            for (token in tokens) {
                var node = root
                val parts = token.path.split('.')
                for (part in parts.dropLast(1)) {
                    @Suppress("UNCHECKED_CAST")
                    node = node.getOrPut(part) { linkedMapOf<String, Any>() } as LinkedHashMap<String, Any>
                }
                node[parts.last()] = token
            }
            return root
        }

        /** WCAG 2.x contrast ratio of two sRGB hex colors. */
        fun contrast(a: String, b: String): Double {
            val la = luminance(a)
            val lb = luminance(b)
            return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
        }

        private fun channels(hex: String): List<Int> = hex.removePrefix("#").chunked(2).map { it.toInt(16) }

        private fun luminance(hex: String): Double {
            val rgb = channels(hex).map { it / 255.0 }
                .map { if (it <= 0.04045) it / 12.92 else ((it + 0.055) / 1.055).pow(2.4) }
            return 0.2126 * rgb[0] + 0.7152 * rgb[1] + 0.0722 * rgb[2]
        }

        /** CIELAB lightness (the "tone" of Material's HCT) of an sRGB hex color, 0 to 100. */
        fun lstar(hex: String): Double {
            val y = luminance(hex)
            return if (y > 216.0 / 24389.0) 116.0 * cbrt(y) - 16.0 else y * 24389.0 / 27.0
        }

        /** OKLCH (lightness 0..1, chroma, hue in degrees) as an sRGB hex, clipped to the sRGB gamut. */
        fun oklchToHex(lightness: Double, chroma: Double, hue: Double): String {
            val a = chroma * cos(Math.toRadians(hue))
            val b = chroma * sin(Math.toRadians(hue))
            fun cube(x: Double) = x * x * x
            val l = cube(lightness + 0.3963377774 * a + 0.2158037573 * b)
            val m = cube(lightness - 0.1055613458 * a - 0.0638541728 * b)
            val s = cube(lightness - 0.0894841775 * a - 1.2914855480 * b)
            val linear = listOf(
                4.0767416621 * l - 3.3077115913 * m + 0.2309699292 * s,
                -1.2684380046 * l + 2.6097574011 * m - 0.3413193965 * s,
                -0.0041960863 * l - 0.7034186147 * m + 1.7076147010 * s,
            )
            return linear.joinToString("", prefix = "#") { channel ->
                val c = channel.coerceIn(0.0, 1.0)
                val encoded = if (c <= 0.0031308) 12.92 * c else 1.055 * c.pow(1 / 2.4) - 0.055
                String.format(Locale.ROOT, "%02X", (encoded * 255).roundToInt())
            }
        }

        /** Largest per-channel difference between two hex colors, in 8-bit steps. */
        private fun channelDistance(a: String, b: String): Int = channels(a).zip(channels(b)).maxOf { (x, y) -> abs(x - y) }

        private fun aliasOf(value: Any?): String? = (value as? String)?.let { ALIAS.find(it)?.groupValues?.get(1) }
        private fun String.dot(key: String) = if (isEmpty()) key else "$this.$key"
        private fun String?.via() = if (this == null) "" else " (from {$this})"
        private fun String.kebab() = replace(Regex("([a-z0-9])([A-Z])"), "$1-$2").lowercase()
        private fun identifier(name: String) = when {
            name.first().isDigit() -> "_$name"
            name in KOTLIN_KEYWORDS -> "`$name`"
            else -> name
        }
        private fun number(value: Any?): String {
            val n = value as? Number ?: throw TokenError("Expected a number, got $value")
            val d = n.toDouble()
            return if (d == Math.rint(d)) d.toLong().toString() else d.toString()
        }
    }
}
