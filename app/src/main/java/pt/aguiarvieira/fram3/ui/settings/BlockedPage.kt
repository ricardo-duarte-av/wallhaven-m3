package pt.aguiarvieira.fram3.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pt.aguiarvieira.fram3.AppContainer
import pt.aguiarvieira.fram3.R
import pt.aguiarvieira.fram3.data.BlockedUser
import pt.aguiarvieira.fram3.ui.common.Avatar

@Composable
fun BlockedScreen(container: AppContainer, onBack: () -> Unit) {
    val users by container.blocking.users.collectAsStateWithLifecycle()
    val hidden by container.blocks.hiddenCount.collectAsStateWithLifecycle(0)
    BlockedPage(users, hidden, container.blocking::unblock, container.blocking::showAll, onBack)
}

/** The uploaders and wallpapers the user doesn't want to see, to change their mind about. */
@Composable
fun BlockedPage(
    users: List<BlockedUser>,
    /** How many wallpapers were hidden one by one. */
    hiddenCount: Int,
    onUnblock: (String) -> Unit,
    onShowAll: () -> Unit,
    onBack: () -> Unit,
) = SettingsScaffold(R.string.blocked, onBack) {
    if (users.isEmpty() && hiddenCount == 0) {
        OptionCard(R.string.blocked_none, stringResource(R.string.blocked_none_body)) {}
    }
    if (users.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(R.string.blocked_uploaders),
                Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleMediumEmphasized,
            )
            Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                users.forEachIndexed { index, user -> BlockedEntry(user, index, users.size) { onUnblock(user.username) } }
            }
        }
    }
    if (hiddenCount > 0) {
        OptionCard(R.string.hidden_wallpapers, pluralStringResource(R.plurals.hidden_count, hiddenCount, hiddenCount)) {
            FilledTonalButton(onClick = onShowAll) { Text(stringResource(R.string.hidden_show_all)) }
        }
    }
}

@Composable
private fun BlockedEntry(user: BlockedUser, index: Int, count: Int, onUnblock: () -> Unit) {
    val unblock = stringResource(R.string.unblock_name, user.username)
    Surface(
        Modifier.fillMaxWidth(),
        shape = ListItemDefaults.segmentedShapes(index, count).shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Avatar(user.username, user.avatarUrl, size = 40.dp)
            Text(user.username, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            TextButton(onClick = onUnblock, Modifier.semantics { contentDescription = unblock }) {
                Text(stringResource(R.string.unblock))
            }
        }
    }
}
