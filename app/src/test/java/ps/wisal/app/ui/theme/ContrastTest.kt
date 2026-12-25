package ps.wisal.app.ui.theme

import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Numeric WCAG 2.1 contrast audit for the color pairs the UI actually uses as
 * text or controls. Threshold: 4.5:1 for normal text (AA).
 */
class ContrastTest {
    private fun luminance(hex: String): Double {
        val value = hex.removePrefix("#")
        val channels = listOf(0, 2, 4).map { index ->
            val c = value.substring(index, index + 2).toInt(16) / 255.0
            if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channels[0] + 0.7152 * channels[1] + 0.0722 * channels[2]
    }

    private fun ratio(foreground: String, background: String): Double {
        val a = luminance(foreground)
        val b = luminance(background)
        return (max(a, b) + 0.05) / (min(a, b) + 0.05)
    }

    private fun assertPairs(pairs: List<Triple<String, String, String>>) {
        val failures = pairs.filter { (_, fg, bg) -> ratio(fg, bg) < 4.5 }
            .map { (name, fg, bg) -> "$name: ${"%.2f".format(ratio(fg, bg))}:1 ($fg on $bg)" }
        assertTrue("contrast below 4.5:1 -> $failures", failures.isEmpty())
    }

    @Test
    fun `light theme text and control pairs reach WCAG AA`() {
        assertPairs(
            listOf(
                Triple("ink on sand", "#17201D", "#F5F1E8"),
                Triple("ink on paper", "#17201D", "#FFFCF5"),
                Triple("variant on paper", "#56544C", "#FFFCF5"),
                Triple("variant on sand", "#56544C", "#F5F1E8"),
                Triple("teal on paper", "#0D5C4F", "#FFFCF5"),
                Triple("teal on sand", "#0D5C4F", "#F5F1E8"),
                Triple("white on teal", "#FFFFFF", "#0D5C4F"),
                Triple("clay on paper", "#A3541F", "#FFFCF5"),
                Triple("clay on sand", "#A3541F", "#F5F1E8"),
                Triple("white on clay", "#FFFFFF", "#A3541F"),
                Triple("sky on paper", "#2F628C", "#FFFCF5"),
                Triple("danger on paper", "#A64035", "#FFFCF5"),
                Triple("on secondary container", "#4A2410", "#F3DFCE"),
                Triple("variant on nested tile", "#56544C", "#F0EBDF"),
                Triple("primary on nested tile", "#0D5C4F", "#F0EBDF"),
                Triple("on primary container", "#073B33", "#D2E8E0"),
                Triple("on tertiary container", "#17344A", "#D7E4F0"),
                Triple("on error container", "#5A1712", "#F6DAD7"),
                Triple("status green on paper", "#1E7A4B", "#FFFCF5"),
                Triple("status blue on paper", "#1F5F8B", "#FFFCF5"),
                Triple("status amber on paper", "#8A560D", "#FFFCF5"),
                Triple("status red on paper", "#B23A30", "#FFFCF5"),
            ),
        )
    }

    @Test
    fun `dark theme text and control pairs reach WCAG AA`() {
        assertPairs(
            listOf(
                Triple("ink on background", "#EDE8DD", "#111815"),
                Triple("ink on surface", "#EDE8DD", "#1B2521"),
                Triple("variant on surface", "#C3C7BC", "#1B2521"),
                Triple("variant on surface container", "#C3C7BC", "#25312C"),
                Triple("variant on nested tile", "#C3C7BC", "#2B3A34"),
                Triple("variant on surface variant", "#C3C7BC", "#2A3832"),
                Triple("variant on background", "#C3C7BC", "#111815"),
                Triple("primary on surface", "#8FD3C3", "#1B2521"),
                Triple("primary on nested tile", "#8FD3C3", "#2B3A34"),
                Triple("primary on background", "#8FD3C3", "#111815"),
                Triple("on primary", "#00382F", "#8FD3C3"),
                Triple("secondary on surface", "#E7B183", "#1B2521"),
                Triple("error on surface", "#FFB4AB", "#1B2521"),
                Triple("status green on surface", "#7ED9AB", "#1B2521"),
                Triple("status green on nested tile", "#7ED9AB", "#2B3A34"),
                Triple("status blue on surface", "#8FC9F2", "#1B2521"),
                Triple("status amber on surface", "#F0C27A", "#1B2521"),
                Triple("status red on surface", "#F3A49C", "#1B2521"),
                Triple("on primary container", "#D6F4EC", "#0F5247"),
                Triple("on secondary container", "#FFDCC2", "#63391D"),
                Triple("on tertiary container", "#D3E6F7", "#23465F"),
                Triple("on error container", "#FFDAD6", "#93000A"),
            ),
        )
    }
}
