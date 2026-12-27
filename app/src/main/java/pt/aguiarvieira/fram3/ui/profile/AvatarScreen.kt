package pt.aguiarvieira.fram3.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import pt.aguiarvieira.fram3.R
import pt.aguiarvieira.fram3.ui.common.AvatarImage
import pt.aguiarvieira.fram3.ui.common.AvatarShape
import pt.aguiarvieira.fram3.ui.common.ScreenTitle
import pt.aguiarvieira.fram3.ui.common.avatarKey
import pt.aguiarvieira.fram3.ui.common.sharedImage

/** The whole profile picture. Wallhaven's largest is 200 px, so it isn't stretched to the screen. */
@Composable
fun AvatarScreen(username: String, url: String, onBack: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { ScreenTitle(username) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back))
                    }
                },
            )
        },
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = null,
                    indication = null,
                    onClickLabel = stringResource(R.string.back),
                    onClick = onBack,
                )
                .padding(padding)
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            AvatarImage(
                url = url,
                contentDescription = stringResource(R.string.avatar_description, username),
                modifier = Modifier
                    .sizeIn(maxWidth = 400.dp, maxHeight = 400.dp)
                    .aspectRatio(1f)
                    .sharedImage(avatarKey(username))
                    .clip(AvatarShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            )
        }
    }
}
