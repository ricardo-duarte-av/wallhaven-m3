package pt.aguiarvieira.fram3.ui.common

import android.text.BidiFormatter

/**
 * A size as people write it: "1600 × 2000" instead of Wallhaven's "1600x2000". Wrapped where the
 * language is written from right to left, which would otherwise swap the two numbers.
 */
fun String.asPixels(): String = replace("x", " × ").keptInOrder()

/** Keeps signs in place where the language is written from right to left: "@user", not "user@". */
fun String.keptInOrder(): String = BidiFormatter.getInstance().unicodeWrap(this)
