package com.music.ONEFLIX

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class AppNameAliasTest {

    @Test
    fun `all icon and name combinations produce unique manifest aliases`() {
        val aliases = mutableSetOf<String>()
        for (icon in AppIcon.entries) {
            for (name in AppName.entries) {
                val alias = AppIcon.aliasName(icon, name)
                assertTrue("Duplicate alias: $alias", aliases.add(alias))
            }
        }
        assertEquals(AppIcon.entries.size * AppName.entries.size, aliases.size)
    }

    @Test
    fun `default ONEFLIX name preserves original bare icon alias names`() {
        for (icon in AppIcon.entries) {
            assertEquals(icon.alias, AppIcon.aliasName(icon, AppName.ONEFLIX))
        }
    }

    @Test
    fun `every icon and name alias is declared in AndroidManifest`() {
        val root = File(".").canonicalFile
        val manifest = if (File(root, "app/src/main/AndroidManifest.xml").exists()) {
            File(root, "app/src/main/AndroidManifest.xml")
        } else {
            File(root, "src/main/AndroidManifest.xml")
        }
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(manifest)
        val aliasNodes = doc.getElementsByTagName("activity-alias")
        val declared = mutableSetOf<String>()
        for (i in 0 until aliasNodes.length) {
            val nameAttr = aliasNodes.item(i).attributes.getNamedItem("android:name")?.nodeValue
            if (nameAttr != null) declared.add(nameAttr.removePrefix("."))
        }

        for (icon in AppIcon.entries) {
            for (name in AppName.entries) {
                val expected = AppIcon.aliasName(icon, name)
                assertTrue("Missing <activity-alias android:name=\".$expected\"> in AndroidManifest.xml", expected in declared)
            }
        }
    }
}
