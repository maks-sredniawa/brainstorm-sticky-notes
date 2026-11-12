package app.brainstorm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class SoftInputModeTest {
    private val manifest =
        DocumentBuilderFactory
            .newInstance()
            .apply { isNamespaceAware = true }
            .newDocumentBuilder()
            .parse(File("src/main/AndroidManifest.xml"))

    private fun Element.androidAttribute(name: String): String = getAttributeNS(ANDROID_NS, name)

    @Test
    fun `MainActivity resizes for the keyboard`() {
        val activities = manifest.getElementsByTagName("activity")
        val main =
            (0 until activities.length)
                .map { activities.item(it) as Element }
                .single { it.androidAttribute("name") == ".MainActivity" }
        assertEquals(
            "windowSoftInputMode=\"adjustResize\" must sit on the .MainActivity <activity>: without " +
                "it Compose sees no keyboard inset below API 30 and the Note being typed sits under it.",
            "adjustResize",
            main.androidAttribute("windowSoftInputMode"),
        )
    }

    @Test
    fun `the application element carries no windowSoftInputMode`() {
        val application = manifest.getElementsByTagName("application").item(0) as Element
        assertFalse(
            "<application> is not a valid home for windowSoftInputMode — Android ignores it there. " +
                "It belongs on the .MainActivity <activity>.",
            application.hasAttributeNS(ANDROID_NS, "windowSoftInputMode"),
        )
    }

    private companion object {
        const val ANDROID_NS = "http://schemas.android.com/apk/res/android"
    }
}
