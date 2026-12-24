package com.recordmusic.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.recordmusic.app.data.Album
import com.recordmusic.app.data.Song
import com.recordmusic.app.data.SortOrder
import com.recordmusic.app.data.UserPlaylist
import com.recordmusic.app.ui.components.AddToPlaylistDialog
import com.recordmusic.app.ui.components.CreatePlaylistDialog
import com.recordmusic.app.ui.components.SleeveThumbnail
import com.recordmusic.app.ui.components.formatDurationMs
import com.recordmusic.app.ui.theme.AccentCrimson
import com.recordmusic.app.ui.theme.CreamText
import com.recordmusic.app.ui.theme.MutedCreamText
import com.recordmusic.app.ui.theme.SubtleText
import com.recordmusic.app.ui.theme.VinylBorder
import com.recordmusic.app.ui.theme.VinylSurface
import com.recordmusic.app.ui.theme.VinylSurfaceVariant
import com.recordmusic.app.ui.theme.WarmGold
import com.recordmusic.app.viewmodel.MusicUiState

@Composable
fun SongsLibraryScreen(
    state: MusicUiState,
    onSearchChange: (String) -> Unit,
    onSortChange: (SortOrder) -> Unit,
    onPlaySong: (Song, List<Song>) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onAddSongToPlaylist: (String, Long) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onRequestArtwork: (Song) -> Unit,
    modifier: Modifier = Modifier
) {
    val songs = state.filteredSortedSongs
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var targetSongForPlaylist by remember { mutableStateOf<Song?>(null) }
    var showCreatePlaylist by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "すべての曲（${songs.size}）",
                style = MaterialTheme.typography.titleLarge,
                color = CreamText
            )
            Box {
                IconButton(onClick = { sortMenuExpanded = true }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Sort,
                        contentDescription = "並び替え",
                        tint = WarmGold
                    )
                }
                DropdownMenu(
                    expanded = sortMenuExpanded,
                    onDismissRequest = { sortMenuExpanded = false }
                ) {
                    SortOrder.entries.forEach { order ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = order.label,
                                    color = if (order == state.sortOrder) WarmGold else CreamText
                                )
                            },
                            onClick = {
                                onSortChange(order)
                                sortMenuExpanded = false
                            }
                        )
                    }
                }
            }
        }

        OutlinedTextField(
            value = state.searchQuery,
            onValueChange = onSearchChange,
            singleLine = true,
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = MutedCreamText) },
            trailingIcon = {
                if (state.searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(Icons.Rounded.Clear, contentDescription = "クリア", tint = MutedCreamText)
                    }
                }
            },
            placeholder = { Text("曲名・アーティスト・アルバムで検索") },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(10.dp))

        if (songs.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = if (state.searchQuery.isBlank()) "まだ曲がありません。" else "一致する曲が見つかりませんでした。",
                    color = MutedCreamText
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(songs, key = { it.id }) { song ->
                    LaunchedEffect(song.id) { onRequestArtwork(song) }
                    SongRowItem(
                        song = song,
                        artwork = state.artworkMap[song.id],
                        isCurrent = state.currentSong?.id == song.id,
                        isFavorite = state.favoriteIds.contains(song.id),
                        onClick = { onPlaySong(song, songs) },
                        onToggleFavorite = { onToggleFavorite(song.id) },
                        onAddToPlaylist = { targetSongForPlaylist = song }
                    )
                }
            }
        }
    }

    targetSongForPlaylist?.let { target ->
        AddToPlaylistDialog(
            song = target,
            playlists = state.playlists,
            onAddToPlaylist = { plId -> onAddSongToPlaylist(plId, target.id) },
            onCreateNew = { showCreatePlaylist = true },
            onDismiss = { targetSongForPlaylist = null }
        )
    }

    if (showCreatePlaylist) {
        CreatePlaylistDialog(
            onCreate = onCreatePlaylist,
            onDismiss = { showCreatePlaylist = false }
        )
    }
}

@Composable
fun AlbumsLibraryScreen(
    state: MusicUiState,
    onPlayAlbum: (Album) -> Unit,
    onPlaySong: (Song, List<Song>) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onRequestArtwork: (Song) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedAlbumId by remember { mutableStateOf<Long?>(null) }

    val activeAlbum = state.albums.firstOrNull { it.id == selectedAlbumId }
    if (activeAlbum != null) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { selectedAlbumId = null }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "戻る",
                        tint = CreamText
                    )
                }
                Text(
                    text = activeAlbum.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = CreamText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(VinylSurfaceVariant)
                    .border(1.dp, VinylBorder, RoundedCornerShape(16.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val leadSong = activeAlbum.songs.firstOrNull()
                if (leadSong != null) {
                    LaunchedEffect(leadSong.id) { onRequestArtwork(leadSong) }
                }
                SleeveThumbnail(
                    song = leadSong,
                    artwork = leadSong?.let { state.artworkMap[it.id] },
                    modifier = Modifier
                        .size(84.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(activeAlbum.title, style = MaterialTheme.typography.titleMedium, color = CreamText)
                    Text(activeAlbum.artist, style = MaterialTheme.typography.bodyMedium, color = MutedCreamText)
                    Text(
                        "${activeAlbum.songCount}曲 ・ ${formatDurationMs(activeAlbum.totalDurationMs)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SubtleText
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(onClick = { onPlayAlbum(activeAlbum) }) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("アルバムを再生")
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(activeAlbum.songs, key = { it.id }) { song ->
                    LaunchedEffect(song.id) { onRequestArtwork(song) }
                    SongRowItem(
                        song = song,
                        artwork = state.artworkMap[song.id],
                        isCurrent = state.currentSong?.id == song.id,
                        isFavorite = state.favoriteIds.contains(song.id),
                        onClick = { onPlaySong(song, activeAlbum.songs) },
                        onToggleFavorite = { onToggleFavorite(song.id) },
                        onAddToPlaylist = null
                    )
                }
            }
        }
        return
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(
            text = "アルバム棚（${state.albums.size}）",
            style = MaterialTheme.typography.titleLarge,
            color = CreamText,
            modifier = Modifier.padding(bottom = 12.dp)
        )
        if (state.albums.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("アルバムが見つかりませんでした。", color = MutedCreamText)
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(state.albums, key = { it.id }) { album ->
                    val coverSong = album.songs.firstOrNull()
                    if (coverSong != null) {
                        LaunchedEffect(coverSong.id) { onRequestArtwork(coverSong) }
                    }
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(VinylSurfaceVariant)
                            .border(1.dp, VinylBorder, RoundedCornerShape(16.dp))
                            .clickable { selectedAlbumId = album.id }
                            .padding(10.dp)
                    ) {
                        SleeveThumbnail(
                            song = coverSong,
                            artwork = coverSong?.let { state.artworkMap[it.id] },
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = album.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = CreamText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${album.artist} ・ ${album.songCount}曲",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedCreamText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PlaylistsLibraryScreen(
    state: MusicUiState,
    onCreatePlaylist: (String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onRemoveSongFromPlaylist: (String, Long) -> Unit,
    onPlaySong: (Song, List<Song>) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onRequestArtwork: (Song) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var selectedFavorites by remember { mutableStateOf(false) }
    var selectedPlaylistId by remember { mutableStateOf<String?>(null) }

    val selectedPlaylist: UserPlaylist? = state.playlists.firstOrNull { it.id == selectedPlaylistId }
    val songById = remember(state.allSongs) { state.allSongs.associateBy { it.id } }

    if (selectedFavorites) {
        val favs = state.favoriteSongs
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { selectedFavorites = false }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "戻る", tint = CreamText)
                }
                Text("お気に入り（${favs.size}曲）", style = MaterialTheme.typography.titleLarge, color = CreamText)
            }
            Spacer(modifier = Modifier.height(8.dp))
            if (favs.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("ハートを押した曲がここに表示されます。", color = MutedCreamText)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(favs, key = { it.id }) { song ->
                        LaunchedEffect(song.id) { onRequestArtwork(song) }
                        SongRowItem(
                            song = song,
                            artwork = state.artworkMap[song.id],
                            isCurrent = state.currentSong?.id == song.id,
                            isFavorite = true,
                            onClick = { onPlaySong(song, favs) },
                            onToggleFavorite = { onToggleFavorite(song.id) },
                            onAddToPlaylist = null
                        )
                    }
                }
            }
        }
        return
    }

    if (selectedPlaylist != null) {
        val playlistSongs = selectedPlaylist.songIds.mapNotNull { songById[it] }
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = { selectedPlaylistId = null }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "戻る", tint = CreamText)
                    }
                    Text(
                        text = selectedPlaylist.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = CreamText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = {
                    onDeletePlaylist(selectedPlaylist.id)
                    selectedPlaylistId = null
                }) {
                    Icon(Icons.Rounded.Delete, contentDescription = "プレイリスト削除", tint = AccentCrimson)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            if (playlistSongs.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("曲タブやプレイヤーの「追加」から曲を入れてください。", color = MutedCreamText)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(playlistSongs, key = { it.id }) { song ->
                        LaunchedEffect(song.id) { onRequestArtwork(song) }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(VinylSurfaceVariant)
                                .clickable { onPlaySong(song, playlistSongs) }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SleeveThumbnail(
                                song = song,
                                artwork = state.artworkMap[song.id],
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(song.title, color = CreamText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(song.artist, style = MaterialTheme.typography.bodyMedium, color = MutedCreamText, maxLines = 1)
                            }
                            IconButton(onClick = { onRemoveSongFromPlaylist(selectedPlaylist.id, song.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "除外", tint = MutedCreamText)
                            }
                        }
                    }
                }
            }
        }
        return
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("プレイリスト", style = MaterialTheme.typography.titleLarge, color = CreamText)
            IconButton(onClick = { showCreateDialog = true }) {
                Icon(Icons.Rounded.Add, contentDescription = "新規作成", tint = WarmGold)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Favorites special card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(VinylSurfaceVariant)
                .border(1.dp, VinylBorder, RoundedCornerShape(16.dp))
                .clickable { selectedFavorites = true }
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(AccentCrimson.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Favorite, contentDescription = null, tint = AccentCrimson)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("お気に入り", style = MaterialTheme.typography.titleMedium, color = CreamText)
                Text("${state.favoriteSongs.size}曲", style = MaterialTheme.typography.bodyMedium, color = MutedCreamText)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (state.playlists.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                OutlinedButton(onClick = { showCreateDialog = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("最初のプレイリストを作成")
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(state.playlists, key = { it.id }) { pl ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(VinylSurface)
                            .border(1.dp, VinylBorder, RoundedCornerShape(14.dp))
                            .clickable { selectedPlaylistId = pl.id }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.PlaylistPlay,
                            contentDescription = null,
                            tint = WarmGold,
                            modifier = Modifier.size(30.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(pl.name, style = MaterialTheme.typography.titleMedium, color = CreamText)
                            Text("${pl.songIds.size}曲", style = MaterialTheme.typography.bodyMedium, color = MutedCreamText)
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreatePlaylistDialog(
            onCreate = onCreatePlaylist,
            onDismiss = { showCreateDialog = false }
        )
    }
}

@Composable
private fun SongRowItem(
    song: Song,
    artwork: ImageBitmap?,
    isCurrent: Boolean,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: (() -> Unit)?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (isCurrent) VinylSurfaceVariant else VinylSurface)
            .border(
                width = 1.dp,
                color = if (isCurrent) WarmGold.copy(alpha = 0.5f) else VinylBorder.copy(alpha = 0.45f),
                shape = RoundedCornerShape(12.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SleeveThumbnail(
            song = song,
            artwork = artwork,
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(8.dp))
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (isCurrent) WarmGold else CreamText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${song.artist} ・ ${formatDurationMs(song.durationMs)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MutedCreamText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(onClick = onToggleFavorite) {
            Icon(
                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = "お気に入り",
                tint = if (isFavorite) AccentCrimson else MutedCreamText,
                modifier = Modifier.size(20.dp)
            )
        }
        if (onAddToPlaylist != null) {
            IconButton(onClick = onAddToPlaylist) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                    contentDescription = "プレイリストに追加",
                    tint = MutedCreamText,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
