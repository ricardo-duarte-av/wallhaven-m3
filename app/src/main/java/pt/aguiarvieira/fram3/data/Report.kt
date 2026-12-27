package pt.aguiarvieira.fram3.data

/** Why something should be taken down. [english] is for the email, as Wallhaven's staff read it. */
enum class ReportReason(val english: String) {
    WRONG_RATING("Wrong content rating"),
    HATEFUL("Hateful or violent content"),
    CHILDREN("Harms or sexualizes children"),
    COPYRIGHT("Copyright"),
    SPAM("Spam or misleading content"),
    OTHER("Something else"),
}

/**
 * An email to Wallhaven, which alone can remove uploads. Its API takes no reports. Without a
 * [wallpaperUrl] it is about the [uploader]. The text is in English whatever the language of the app.
 */
data class Report(val reason: ReportReason, val uploader: String?, val wallpaperUrl: String?) {
    /** From https://wallhaven.cc/contact. */
    val address: String
        get() = if (reason == ReportReason.COPYRIGHT) "copyright@wallhaven.cc" else "hello@wallhaven.cc"

    val subject: String
        get() = if (wallpaperUrl != null) {
            "Report of wallpaper ${wallpaperUrl.substringAfterLast('/')}"
        } else {
            "Report of user $uploader"
        }

    val text: String
        get() = listOfNotNull(
            wallpaperUrl?.let { "Wallpaper: $it" },
            uploader?.let { "Uploaded by: https://wallhaven.cc/user/$it" },
            "Reason: ${reason.english}",
            "",
            "Details: ",
        ).joinToString("\n")
}
