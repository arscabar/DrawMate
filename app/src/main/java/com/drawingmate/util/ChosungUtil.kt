package com.drawingmate.util

object ChosungUtil {
    private val CHOSUNG_LIST = arrayOf(
        'ㄱ', 'ㄲ', 'ㄴ', 'ㄷ', 'ㄸ', 'ㄹ', 'ㅁ', 'ㅂ', 'ㅃ', 'ㅅ', 'ㅆ', 'ㅇ', 'ㅈ', 'ㅉ', 'ㅊ', 'ㅋ', 'ㅌ', 'ㅍ', 'ㅎ'
    )

    fun getChosungHint(word: String): String {
        val result = StringBuilder()
        for (i in word.indices) {
            val ch = word[i]
            if (ch in '가'..'힣') {
                val baseCode = ch.code - '가'.code
                val chosungIndex = baseCode / (21 * 28)
                result.append(CHOSUNG_LIST[chosungIndex])
            } else {
                result.append(ch)
            }
        }
        return result.toString()
    }
}
