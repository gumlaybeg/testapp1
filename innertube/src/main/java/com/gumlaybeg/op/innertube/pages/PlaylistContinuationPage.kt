package com.gumlaybeg.op.innertube.pages

import com.gumlaybeg.op.innertube.models.SongItem

data class PlaylistContinuationPage(
    val songs: List<SongItem>,
    val continuation: String?,
)
