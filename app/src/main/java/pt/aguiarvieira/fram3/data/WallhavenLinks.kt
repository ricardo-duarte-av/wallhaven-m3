package pt.aguiarvieira.fram3.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.verify.domain.DomainVerificationManager
import android.content.pm.verify.domain.DomainVerificationUserState
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.annotation.RequiresApi

/** Pages, short links, and the addresses of full images and thumbnails. */
private val wallpaperLinks = listOf(
    """(?:www\.)?wallhaven\.cc/w/([a-z0-9]+)""",
    """whvn\.cc/([a-z0-9]+)""",
    """w\.wallhaven\.cc/full/[a-z0-9]+/wallhaven-([a-z0-9]+)\.""",
    """th\.wallhaven\.cc/[a-z]+/[a-z0-9]+/([a-z0-9]+)\.""",
).map { Regex("""(?<![\w.-])$it""", RegexOption.IGNORE_CASE) }

/** The ID of the first wallpaper linked to in [text], which may say more than that. */
fun wallpaperIdIn(text: String): String? =
    wallpaperLinks.mapNotNull { it.find(text) }.minByOrNull { it.range.first }?.groupValues?.get(1)?.lowercase()

/** The link in an [intent] that opened or was shared with the app, or null if it is about something else. */
fun linkIn(intent: Intent): String? = when (intent.action) {
    Intent.ACTION_VIEW -> intent.dataString.orEmpty()
    Intent.ACTION_SEND -> intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString().orEmpty()
    else -> null
}

/** Opens [url] in the browser even if the user has chosen this app for such links. */
fun browserIntent(url: Uri): Intent = Intent(Intent.ACTION_VIEW, url).apply {
    // Finds an app that opens any website, which is then given the real address.
    selector = Intent(Intent.ACTION_VIEW, Uri.fromParts("https", "", null)).addCategory(Intent.CATEGORY_BROWSABLE)
}

/**
 * Whether links to wallpapers open in this app without asking. Android lets only a website's owner
 * arrange that, so here it is up to the user. Each address in the manifest is chosen apart, and one
 * left out, such as those of full images added in an update, sends some links to the browser. Null
 * before Android 12, which asks each time instead.
 */
fun Context.opensWallhavenLinks(): Boolean? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
    val state = try {
        getSystemService(DomainVerificationManager::class.java)?.getDomainVerificationUserState(packageName)
    } catch (_: PackageManager.NameNotFoundException) {
        null
    } ?: return null
    val hosts = state.hostToStateMap.values
    return state.isLinkHandlingAllowed && hosts.isNotEmpty() &&
        hosts.none { it == DomainVerificationUserState.DOMAIN_STATE_NONE }
}

/** Android's page where the user chooses which links this app opens. */
@RequiresApi(Build.VERSION_CODES.S)
fun Context.linkSettingsIntent() =
    Intent(Settings.ACTION_APP_OPEN_BY_DEFAULT_SETTINGS, Uri.fromParts("package", packageName, null))
