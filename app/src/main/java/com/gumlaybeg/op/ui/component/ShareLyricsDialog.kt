package com.gumlaybeg.op.ui.component

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.gumlaybeg.op.R
import com.gumlaybeg.op.models.MediaMetadata
import com.gumlaybeg.op.utils.ComposeToImage
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareLyricsDialog(
    lyricsText: String,
    mediaMetadata: MediaMetadata,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedPreset by remember { mutableStateOf(colorPresets.first()) }
    var customization by remember { mutableStateOf(selectedPreset.customization) }
    var isSaving by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            LyricsImageCardPreview(
                lyricText = lyricsText,
                mediaMetadata = mediaMetadata,
                customization = customization,
            )

            ColorPresetSelector(
                selectedPreset = selectedPreset,
                onPresetChange = { preset ->
                    selectedPreset = preset
                    customization = preset.customization
                },
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(R.string.cancel))
                }

                FilledTonalButton(
                    enabled = !isSaving,
                    onClick = {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "$lyricsText\n\n— ${mediaMetadata.title} (${mediaMetadata.artists.joinToString { it.name }})",
                            )
                        }
                        context.startActivity(Intent.createChooser(shareIntent, null))
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(painterResource(R.drawable.share), contentDescription = null)
                    Spacer(Modifier.padding(4.dp))
                    Text(stringResource(R.string.share))
                }

                Button(
                    enabled = !isSaving,
                    onClick = {
                        isSaving = true
                        coroutineScope.launch {
                            runCatching {
                                val bitmap = ComposeToImage.createLyricsImage(
                                    context = context,
                                    coverArtUrl = mediaMetadata.thumbnailUrl,
                                    songTitle = mediaMetadata.title,
                                    artistName = mediaMetadata.artists.joinToString { it.name },
                                    lyrics = lyricsText,
                                    width = 1080,
                                    height = 1080,
                                    backgroundColor = customization.backgroundColor.toArgb(),
                                    textColor = customization.textColor.toArgb(),
                                    secondaryTextColor = customization.secondaryTextColor.toArgb(),
                                    showCoverArt = customization.showCoverArt,
                                    showLogo = customization.showLogo,
                                    backgroundStyle = customization.backgroundStyle.name,
                                    gradientColors = customization.gradientColors?.map { it.toArgb() }?.toIntArray(),
                                    fontStyle = customization.fontStyle.name,
                                    logoPosition = customization.logoPosition.name,
                                    cornerRadius = customization.cornerRadius,
                                    patternOpacity = customization.patternOpacity,
                                    textAlignment = customization.textAlignment.name,
                                    padding = customization.padding,
                                    showArtistName = customization.showArtistName,
                                    showSongTitle = customization.showSongTitle,
                                    textShadowEnabled = customization.textShadowEnabled,
                                    borderEnabled = customization.borderEnabled,
                                    borderColor = customization.borderColor.toArgb(),
                                    borderWidth = customization.borderWidth,
                                    logoSize = customization.logoSize.name,
                                )
                                val uri = ComposeToImage.saveBitmapAsFile(
                                    context = context,
                                    bitmap = bitmap,
                                    fileName = "yinle_lyrics_${System.currentTimeMillis()}",
                                )
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "image/png"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(shareIntent, null))
                            }.onFailure {
                                Toast.makeText(context, R.string.error_saving_image, Toast.LENGTH_SHORT).show()
                            }
                            isSaving = false
                            onDismiss()
                        }
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(painterResource(R.drawable.image), contentDescription = null)
                    Spacer(Modifier.padding(4.dp))
                    Text(stringResource(R.string.save))
                }
            }
        }
    }
}
