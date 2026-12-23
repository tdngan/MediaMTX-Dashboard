package vn.id.tdngan.mediamtxdashboard

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.id.tdngan.mediamtxdashboard.data.model.PathVisibility

/**
 * Unit test quy tắc show/hide path trong app (PathVisibility) — chạy trong CI (testDebugUnitTest).
 */
class PathVisibilityTest {
    @Test
    fun emptyRulesShowEverything() {
        assertTrue(PathVisibility.isVisible("114camtruoc", ""))
        assertTrue(PathVisibility.isVisible("any/path", "   \n \t "))
    }

    @Test
    fun prefixRuleFilters() {
        assertTrue(PathVisibility.isVisible("114camtruoc", "114cam"))
        assertFalse(PathVisibility.isVisible("114camsau", "114camtruoc"))
        assertTrue(PathVisibility.isVisible("114camsau", "114camtruoc\n114camsau"))
    }

    @Test
    fun regexRuleUsesPartialMatch() {
        assertTrue(PathVisibility.isVisible("114camtruoc", "~^114cam\\w+$"))
        assertFalse(PathVisibility.isVisible("x114camtruoc", "~^114cam\\w+$"))
        // Không neo = khớp một phần (giống regex path của MediaMTX)
        assertTrue(PathVisibility.isVisible("abc114camtruoc", "~114cam"))
    }

    @Test
    fun excludeTakesPriority() {
        assertFalse(PathVisibility.isVisible("114camsau", "114cam\n!114camsau"))
        assertTrue(PathVisibility.isVisible("114camtruoc", "114cam\n!114camsau"))
    }

    @Test
    fun excludeOnlyRulesShowRest() {
        assertTrue(PathVisibility.isVisible("khac", "!114camsau"))
        assertFalse(PathVisibility.isVisible("114camsau", "!114camsau"))
    }

    @Test
    fun invalidRegexIsIgnoredSafely() {
        assertFalse(PathVisibility.isVisible("batki", "~(unclosed"))
        assertTrue(PathVisibility.isVisible("114camtruoc", "~(unclosed\n114cam"))
    }

    @Test
    fun whitespaceIsTrimmed() {
        assertTrue(PathVisibility.isVisible("114camtruoc", "  114cam  \n\n"))
        assertFalse(PathVisibility.isVisible("114camtruoc", " 114cam \n ! 114camtruoc "))
    }
}