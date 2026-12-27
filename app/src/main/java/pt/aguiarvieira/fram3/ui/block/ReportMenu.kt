package pt.aguiarvieira.fram3.ui.block

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import pt.aguiarvieira.fram3.R
import pt.aguiarvieira.fram3.data.Report
import pt.aguiarvieira.fram3.data.ReportReason

/** What the user can do about a wallpaper, or on the page of an uploader about them. */
@Composable
fun ReportMenu(
    /** Null while it isn't known yet. */
    uploader: String?,
    /** Whether the report is about the uploader and not about one wallpaper. */
    aboutUploader: Boolean,
    /** Called with whether to hide the wallpaper, or block the uploader, as well. */
    onReport: (ReportReason, Boolean) -> Unit,
    onBlock: () -> Unit,
    /** Null where there is no wallpaper to hide. */
    onHide: (() -> Unit)? = null,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    var reporting by rememberSaveable { mutableStateOf(false) }
    var blocking by rememberSaveable { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) { Icon(Icons.Rounded.MoreVert, stringResource(R.string.more)) }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(if (aboutUploader) R.string.report_uploader else R.string.report_wallpaper)) },
                leadingIcon = { Icon(Icons.Rounded.Flag, null) },
                onClick = {
                    open = false
                    reporting = true
                },
            )
            if (onHide != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.hide_wallpaper)) },
                    leadingIcon = { Icon(Icons.Rounded.VisibilityOff, null) },
                    onClick = {
                        open = false
                        onHide()
                    },
                )
            }
            if (uploader != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.block_name, uploader)) },
                    leadingIcon = { Icon(Icons.Rounded.Block, null) },
                    onClick = {
                        open = false
                        blocking = true
                    },
                )
            }
        }
    }
    if (reporting) {
        ReportDialog(
            title = if (aboutUploader) R.string.report_uploader else R.string.report_wallpaper,
            also = when {
                aboutUploader -> R.string.report_also_block
                onHide != null -> R.string.report_also_hide
                else -> null
            },
            // Blocking does more than hiding one wallpaper, so that is up to the user.
            alsoAtFirst = !aboutUploader,
            onReport = { reason, also ->
                reporting = false
                onReport(reason, also)
            },
            onDismiss = { reporting = false },
        )
    }
    if (blocking && uploader != null) {
        BlockDialog(
            uploader = uploader,
            onBlock = {
                blocking = false
                onBlock()
            },
            onDismiss = { blocking = false },
        )
    }
}

@Composable
private fun ReportDialog(
    @StringRes title: Int,
    /** The text of what else can be done, or null for nothing. */
    @StringRes also: Int?,
    alsoAtFirst: Boolean,
    onReport: (ReportReason, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var reason by rememberSaveable { mutableStateOf<ReportReason?>(null) }
    var alsoOn by rememberSaveable { mutableStateOf(alsoAtFirst) }
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Flag, null) },
        title = { Text(stringResource(title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(stringResource(R.string.report_body), Modifier.padding(bottom = 8.dp))
                Column(Modifier.selectableGroup()) {
                    ReportReason.entries.forEach { option ->
                        Option(
                            text = stringResource(option.label),
                            modifier = Modifier.selectable(reason == option, role = Role.RadioButton) { reason = option },
                        ) { RadioButton(reason == option, onClick = null) }
                    }
                }
                if (also != null) {
                    Option(
                        text = stringResource(also),
                        modifier = Modifier.toggleable(alsoOn, role = Role.Checkbox) { alsoOn = it },
                    ) { Checkbox(alsoOn, onCheckedChange = null) }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { reason?.let { onReport(it, also != null && alsoOn) } },
                enabled = reason != null,
            ) { Text(stringResource(R.string.report_write)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun Option(text: String, modifier: Modifier, control: @Composable () -> Unit) = Row(
    modifier.fillMaxWidth().heightIn(min = 48.dp),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    control()
    Text(text)
}

@Composable
private fun BlockDialog(uploader: String, onBlock: () -> Unit, onDismiss: () -> Unit) = AlertDialog(
    onDismissRequest = onDismiss,
    icon = { Icon(Icons.Rounded.Block, null) },
    title = { Text(stringResource(R.string.block_title, uploader)) },
    text = { Text(stringResource(R.string.block_body), Modifier.verticalScroll(rememberScrollState())) },
    confirmButton = { Button(onClick = onBlock) { Text(stringResource(R.string.block)) } },
    dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
)

@get:StringRes
private val ReportReason.label: Int
    get() = when (this) {
        ReportReason.WRONG_RATING -> R.string.report_wrong_rating
        ReportReason.HATEFUL -> R.string.report_hateful
        ReportReason.CHILDREN -> R.string.report_children
        ReportReason.COPYRIGHT -> R.string.report_copyright
        ReportReason.SPAM -> R.string.report_spam
        ReportReason.OTHER -> R.string.report_other
    }

fun reportIntent(report: Report): Intent = Intent(
    Intent.ACTION_SENDTO,
    "mailto:${report.address}?subject=${Uri.encode(report.subject)}&body=${Uri.encode(report.text)}".toUri(),
)

/** Opens the user's email app with [report] written, and returns whether there is one. */
fun Context.write(report: Report): Boolean = try {
    startActivity(reportIntent(report))
    true
} catch (_: ActivityNotFoundException) {
    false
}
