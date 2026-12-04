package com.tatav.iwt.ui.k

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

/**
 * Checks the translation files by reading the XML directly: every translatable string and plural in
 * values/ exists in values-hi, values-te and values-ja, with the same format placeholders (%1$d, %s ...).
 */
class TranslationsTest {

    private val resDir: File = listOf("app/src/main/res", "src/main/res").map(::File).first { it.isDirectory }
    private val fileNames = listOf("strings.xml", "strings_accessibility.xml")
    private val languages = listOf("hi", "te", "ja")

    private data class Entry(val isPlural: Boolean, val values: Map<String, String>) // quantity ("" for strings) -> text

    private fun load(folder: String): Map<String, Entry> {
        val out = LinkedHashMap<String, Entry>()
        for (name in fileNames) {
            val f = File(resDir, "$folder/$name")
            if (!f.exists()) continue
            val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(f)
            val nodes = doc.documentElement.childNodes
            for (i in 0 until nodes.length) {
                val el = nodes.item(i) as? Element ?: continue
                val key = el.getAttribute("name")
                if (el.getAttribute("translatable") == "false") continue
                when (el.tagName) {
                    "string" -> out[key] = Entry(false, mapOf("" to el.textContent))
                    "plurals" -> {
                        val items = el.getElementsByTagName("item")
                        out[key] = Entry(true, (0 until items.length).associate {
                            val item = items.item(it) as Element
                            item.getAttribute("quantity") to item.textContent
                        })
                    }
                }
            }
        }
        return out
    }

    private fun placeholders(s: String): List<String> =
        Regex("%(\\d+\\$)?[-#+ 0,(]*\\d*(\\.\\d+)?[a-zA-Z%]").findAll(s).map { it.value }.filter { it != "%%" }.sorted().toList()

    private val english = load("values")

    @Test fun englishHasStrings() {
        assertTrue(english.size > 200)
    }

    @Test fun everyKeyExistsInEveryLanguage() {
        for (lang in languages) {
            val tr = load("values-$lang")
            val missing = english.keys - tr.keys
            assertTrue("values-$lang is missing: $missing", missing.isEmpty())
            val extra = tr.keys - english.keys
            assertTrue("values-$lang has keys English does not: $extra", extra.isEmpty())
        }
    }

    @Test fun placeholdersMatchEnglish() {
        for (lang in languages) {
            val tr = load("values-$lang")
            for ((key, en) in english) {
                val t = tr[key] ?: continue
                assertEquals("$lang/$key: string vs plural", en.isPlural, t.isPlural)
                if (!en.isPlural) {
                    assertEquals("$lang/$key placeholders", placeholders(en.values[""]!!), placeholders(t.values[""]!!))
                } else {
                    // every quantity the language uses must carry the same placeholders as English "other"
                    val reference = placeholders(en.values["other"]!!)
                    for ((q, text) in t.values) assertEquals("$lang/$key[$q] placeholders", reference, placeholders(text))
                    assertTrue("$lang/$key needs an 'other' item", "other" in t.values)
                }
            }
        }
    }

    @Test fun noEmptyTranslations() {
        for (lang in languages) {
            for ((key, e) in load("values-$lang")) for ((q, text) in e.values) {
                assertTrue("$lang/$key[$q] is blank", text.isNotBlank())
            }
        }
    }
}
