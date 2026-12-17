package cn.com.qlutch.app.shell

import cn.com.qlutch.app.ui.phosphorTokens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// 2026-12-14 真机闪退回归：分享到图标的稿件路径带 V/H 命令，
// phosphorTokens 会把非 M/L/C/Z 的字母并进数字 token，toFloat() 抛
// NumberFormatException 崩溃。这里对四个字形全部路径段做同样的 token 解析。
class ShareIconPathTest {
    @Test
    fun everyShareGlyphPathUsesOnlySupportedCommandsAndNumbers() {
        for (glyph in ShareIconGlyph.entries) {
            val pieces = shareIconPieces(glyph)
            assertTrue("$glyph has no pieces", pieces.isNotEmpty())
            for (piece in pieces) {
                val commands = piece.d.filter { it.isLetter() }
                assertTrue(
                    "$glyph contains unsupported path command: ${piece.d}",
                    commands.all { it == 'M' || it == 'L' || it == 'C' || it == 'Z' },
                )
                val tokens = phosphorTokens(piece.d)
                assertTrue("$glyph path has no tokens", tokens.isNotEmpty())
                for (token in tokens) {
                    if (token == "M" || token == "L" || token == "C" || token == "Z") continue
                    // 与 phosphorOutline 的 number() 同样的解析；不支持的命令字母会在这里炸。
                    token.toFloat()
                }
            }
        }
    }

    @Test
    fun scientificExponentStaysOneNumberAndAdjacentMinusStillSplits() {
        val scientific = phosphorTokens("C 6.28666e-05 9.39154")
        assertEquals(listOf("C", "6.28666e-05", "9.39154"), scientific)
        assertEquals(6.28666e-05f, scientific[1].toFloat(), 1e-9f)
        assertEquals(listOf("M", "10", "-5"), phosphorTokens("M 10-5"))
    }

    @Test
    fun shareToHasThreePiecesLikeTheFigmaGlyph() {
        val pieces = shareIconPieces(ShareIconGlyph.ShareTo)
        assertTrue(pieces.size == 3)
        assertTrue(pieces.any { it.d.startsWith("M0.75 16.5833L0.75 0.75") })
    }
}
