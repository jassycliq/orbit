package com.jassycliq.orbit.buildlogic

import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DesignTokensTest {

    /** A small but complete file: a tonal palette, light and dark roles, and one of each exported type. */
    private fun tokens(
        primary: String = "{color.palette.violet.40}",
        onPrimary: String = "{color.palette.neutral.98}",
        violet40Hex: String = "#6D47B8",
        extraPalette: String = "",
        extraRoles: String = "",
        extraGroups: String = "",
    ) = """
        {
          "color": {
            "${'$'}type": "color",
            "palette": {
              "${'$'}extensions": { "com.jassycliq.orbit": { "export": false, "tonal": true } },
              "violet": {
                "40": { "${'$'}value": { "colorSpace": "oklch", "components": [0.5005, 0.17, 295], "hex": "$violet40Hex" } },
                "80": { "${'$'}value": { "colorSpace": "oklch", "components": [0.8346, 0.092, 295], "hex": "#CDBDFF" } }
              },
              "neutral": {
                "10": { "${'$'}value": { "colorSpace": "oklch", "components": [0.2247, 0.008, 295], "hex": "#1C1B1F" } },
                "98": { "${'$'}value": { "colorSpace": "oklch", "components": [0.9833, 0.008, 295], "hex": "#FAF9FF" } }
                $extraPalette
              }
            },
            "scheme": {
              "light": {
                "${'$'}extensions": { "com.jassycliq.orbit": { "kotlinType": "Scheme" } },
                "primary": { "${'$'}value": "$primary", "${'$'}description": "Brand." },
                "onPrimary": {
                  "${'$'}value": "$onPrimary",
                  "${'$'}extensions": { "com.jassycliq.orbit": { "contrast": [ { "against": "{color.scheme.light.primary}", "min": 4.5 } ] } }
                }
                $extraRoles
              },
              "dark": {
                "${'$'}extensions": { "com.jassycliq.orbit": { "kotlinType": "Scheme" } },
                "primary": { "${'$'}value": "{color.palette.violet.80}" },
                "onPrimary": { "${'$'}value": "{color.palette.neutral.10}" }
              }
            }
          },
          "space": {
            "${'$'}type": "dimension",
            "x16": { "${'$'}value": { "value": 16, "unit": "px" } },
            "page": { "${'$'}value": "{space.x16}" }
          },
          "shape": { "corner": { "${'$'}type": "dimension", "full": { "${'$'}value": { "value": 9999, "unit": "px" } } } },
          "typescale": {
            "${'$'}extensions": { "com.jassycliq.orbit": { "unit": "sp" } },
            "bodyLarge": {
              "${'$'}extensions": { "com.jassycliq.orbit": { "kotlinType": "TypeStyle" } },
              "size": { "${'$'}type": "dimension", "${'$'}value": { "value": 16, "unit": "px" } },
              "lineHeight": { "${'$'}type": "dimension", "${'$'}value": { "value": 24, "unit": "px" } },
              "tracking": { "${'$'}type": "dimension", "${'$'}value": { "value": 0.5, "unit": "px" } },
              "weight": { "${'$'}type": "fontWeight", "${'$'}value": 400 }
            }
          }
          $extraGroups
        }
    """.trimIndent()

    private fun lint(json: String) = DesignTokens.parse(json).lint()

    private fun assertProblem(problems: List<String>, fragment: String) =
        assertTrue(problems.any { fragment in it }, "Expected a problem containing \"$fragment\" in $problems")

    @Test
    fun aValidFilePassesAndResolvesAliasChains() {
        val parsed = DesignTokens.parse(tokens())
        assertEquals(emptyList(), parsed.lint())
        assertEquals("#6D47B8", parsed.hex("color.scheme.light.primary"))
        assertEquals(mapOf("value" to 16, "unit" to "px"), parsed.resolve("space.page"))
    }

    @Test
    fun brokenReferencesAreReportedOnce() {
        val problems = lint(tokens(primary = "{color.palette.violet.41}"))
        assertProblem(problems, "color.scheme.light.primary: Broken reference {color.palette.violet.41}")
        // onPrimary's contrast pair points at the broken token and says so instead of passing silently.
        assertProblem(problems, "color.scheme.light.onPrimary: contrast target: Broken reference")
        // violet.40 lost its only reference, which is worth knowing too.
        assertProblem(problems, "color.palette.violet.40: orphaned primitive")
        assertEquals(3, problems.size, problems.toString())
    }

    @Test
    fun circularReferencesAreReported() {
        val problems = lint(
            tokens(extraGroups = """, "loop": { "${'$'}type": "dimension", "a": { "${'$'}value": "{loop.b}" }, "b": { "${'$'}value": "{loop.a}" } }"""),
        )
        assertProblem(problems, "loop.a: Circular reference: loop.a -> loop.b -> loop.a")
    }

    @Test
    fun unreferencedPrimitivesAreOrphans() {
        val unused = """, "50": { "${'$'}value": { "colorSpace": "oklch", "components": [0.5695, 0.008, 295], "hex": "#77767C" } }"""
        assertEquals(listOf("color.palette.neutral.50: orphaned primitive (nothing references it)"), lint(tokens(extraPalette = unused)))
    }

    @Test
    fun contrastPairsBelowTheirMinimumFail() {
        // Violet 80 text on violet 40 is 3.8:1, enough for an icon but not for text.
        val problems = lint(tokens(onPrimary = "{color.palette.violet.80}"))
        assertProblem(problems, "color.scheme.light.onPrimary on color.scheme.light.primary: contrast 3.80:1 is below 4.5:1")
    }

    @Test
    fun hexMustMatchItsOklchComponents() {
        val problems = lint(tokens(violet40Hex = "#6D47C8"))
        assertProblem(problems, "color.palette.violet.40: hex #6D47C8 doesn't match its OKLCH components, which convert to #6D47B8")
    }

    @Test
    fun tonalKeysMustMatchTheColorsLightness() {
        // Neutral 98's color filed under tone 90.
        val mislabeled = """, "90": { "${'$'}value": { "colorSpace": "oklch", "components": [0.9833, 0.008, 295], "hex": "#FAF9FF" } }"""
        val problems = lint(tokens(extraPalette = mislabeled, extraRoles = """, "surface": { "${'$'}value": "{color.palette.neutral.90}" }"""))
        assertProblem(problems, "color.palette.neutral.90: keyed as tone 90 but the color's L* is 98.")
    }

    @Test
    fun namesMustBeUsableAsKotlinIdentifiers() {
        val problems = lint(tokens(extraGroups = """, "size": { "${'$'}type": "dimension", "touch-target": { "${'$'}value": { "value": 48, "unit": "px" } } }"""))
        assertProblem(problems, "size.touch-target: 'touch-target' can't become a Kotlin identifier")
    }

    @Test
    fun aTokenWithoutATypeIsRejected() {
        val error = assertFailsWith<DesignTokens.TokenError> {
            DesignTokens.parse("""{ "size": { "icon": { "${'$'}value": { "value": 24, "unit": "px" } } } }""")
        }
        assertContains(error.message!!, "size.icon has no \$type")
    }

    @Test
    fun kotlinSourceExportsRolesButNotPrimitives() {
        val source = DesignTokens.parse(tokens()).kotlinSource("com.example.tokens")
        assertContains(source, "package com.example.tokens")
        assertContains(source, "val light = Scheme(")
        assertContains(source, "primary = androidx.compose.ui.graphics.Color(0xFF6D47B8),")
        assertContains(source, "val dark = Scheme(")
        assertContains(source, "class Scheme internal constructor(")
        assertContains(source, "val x16 = (16).dp")
        assertContains(source, "val page = (16).dp")
        assertContains(source, "tracking = (0.5).sp,")
        assertContains(source, "weight = androidx.compose.ui.text.font.FontWeight(400),")
        assertContains(source, "val tracking: androidx.compose.ui.unit.TextUnit,")
        assertFalse("Palette" in source, "Primitives are not exported:\n$source")
    }

    @Test
    fun groupsSharingAKotlinTypeMustHaveTheSameTokens() {
        val lightOnly = """, "tertiary": { "${'$'}value": "{color.palette.violet.40}" }"""
        val error = assertFailsWith<DesignTokens.TokenError> {
            DesignTokens.parse(tokens(extraRoles = lightOnly)).kotlinSource("com.example.tokens")
        }
        assertContains(error.message!!, "color.scheme.dark doesn't match the other Scheme groups: [tertiary]")
    }

    @Test
    fun designMdFrontMatterIsGeneratedFromTheTokens() {
        val parsed = DesignTokens.parse(tokens())
        val stale = designMd(generated = "colors:\n  light:\n    primary: \"#000000\"\n", body = "Buttons use {colors.light.primary} and {space.x16}.")
        val synced = parsed.syncDesignMd(stale)
        assertContains(synced, "colors:\n  light:\n    primary: \"#6D47B8\"\n    on-primary: \"#FAF9FF\"\n  dark:\n    primary: \"#CDBDFF\"\n")
        assertContains(synced, "typography:\n  body-large: { fontFamily: Roboto, fontSize: 16px, fontWeight: 400, lineHeight: 24px, letterSpacing: 0.5px }\n")
        assertContains(synced, "rounded:\n  full: 9999px\nspacing:\n  x16: 16px\n  page: 16px\n")
        assertContains(synced, "Buttons use {colors.light.primary} and {space.x16}.")
        assertEquals(synced, parsed.syncDesignMd(synced), "Syncing twice changes nothing")
    }

    @Test
    fun designMdReferencesMustExist() {
        val parsed = DesignTokens.parse(tokens())
        val error = assertFailsWith<DesignTokens.TokenError> {
            parsed.syncDesignMd(designMd(body = "Use {colors.dark.primary}, {components.button-primary} and {space.x20}."))
        }
        assertEquals("DESIGN.md has broken token references: {space.x20}", error.message)
    }

    @Test
    fun designMdNeedsItsMarkers() {
        assertFailsWith<DesignTokens.TokenError> { DesignTokens.parse(tokens()).syncDesignMd("# Orbit\n") }
    }

    @Test
    fun contrastFollowsWcag() {
        assertEquals(21.0, DesignTokens.contrast("#000000", "#FFFFFF"), 1e-9)
        assertEquals(1.0, DesignTokens.contrast("#6D47B8", "#6D47B8"), 1e-9)
        // #767676 is the well-known lightest gray that passes AA on white.
        assertEquals(4.54, DesignTokens.contrast("#767676", "#FFFFFF"), 0.005)
        assertEquals(DesignTokens.contrast("#FFFFFF", "#767676"), DesignTokens.contrast("#767676", "#FFFFFF"), 1e-9)
    }

    @Test
    fun colorMathMatchesKnownValues() {
        assertEquals("#FFFFFF", DesignTokens.oklchToHex(1.0, 0.0, 0.0))
        assertEquals("#000000", DesignTokens.oklchToHex(0.0, 0.0, 0.0))
        // CSS Color 4: sRGB red is oklch(62.8% 0.2577 29.23).
        assertEquals("#FF0000", DesignTokens.oklchToHex(0.62796, 0.25768, 29.2339))
        assertEquals(100.0, DesignTokens.lstar("#FFFFFF"), 1e-6)
        assertEquals(0.0, DesignTokens.lstar("#000000"), 1e-6)
        // Mid gray #777777 is L* 50 by definition of the 18% gray card neighborhood.
        assertEquals(50.0, DesignTokens.lstar("#777777"), 0.1)
    }

    private fun designMd(generated: String = "", body: String = "") = buildString {
        appendLine("---")
        appendLine("name: Test")
        appendLine(DesignTokens.BEGIN)
        append(generated)
        appendLine(DesignTokens.END)
        appendLine("components:")
        appendLine("  button-primary:")
        appendLine("    backgroundColor: \"{colors.light.primary}\"")
        appendLine("---")
        appendLine()
        appendLine(body)
    }
}
