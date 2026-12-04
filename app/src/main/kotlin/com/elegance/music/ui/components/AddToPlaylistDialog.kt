package com.elegance.music.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.elegance.innertube.models.SongItem
import com.elegance.music.data.db.PlaylistWithSongs
import com.elegance.music.ui.theme.LocalMonochrome

@Composable
fun AddToPlaylistDialog(
    song: SongItem,
    playlists: List<PlaylistWithSongs>,
    onDismiss: () -> Unit,
    onSelectPlaylist: (String) -> Unit,
    onCreateAndAdd: (String) -> Unit,
) {
    val mono = LocalMonochrome.current
    var newName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = mono.surfaceElevated,
        shape = RoundedCornerShape(16.dp),
        title = {
            Text(
                text = "Add to Playlist",
                style = MaterialTheme.typography.titleLarge,
                color = mono.inkPrimary,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = mono.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = mono.inkPrimary),
                        placeholder = {
                            Text(
                                text = "New playlist…",
                                style = MaterialTheme.typography.bodyLarge,
                                color = mono.inkMuted,
                            )
                        },
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    MonochromePillButton("Create", filled = true) {
                        if (newName.isNotBlank()) {
                            onCreateAndAdd(newName)
                            onDismiss()
                        }
                    }
                }
                if (playlists.isNotEmpty()) {
                    Spacer(Modifier.height(2.dp))
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 200.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        items(playlists, key = { it.playlist.id }) { pl ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = mono.surface,
                                border = BorderStroke(0.6.dp, mono.hairline),
                                modifier = Modifier.fillMaxWidth().clickable {
                                    onSelectPlaylist(pl.playlist.id)
                                    onDismiss()
                                },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = pl.playlist.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = mono.inkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "${pl.songs.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = mono.inkSecondary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", style = MaterialTheme.typography.labelLarge, color = mono.inkSecondary)
            }
        },
    )
}
