package pt.aguiarvieira.fram3.ui.common

/** A size as people write it: "1600 × 2000" instead of Wallhaven's "1600x2000". */
fun String.asPixels(): String = replace("x", " × ")
