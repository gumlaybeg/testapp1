package com.gumlaybeg.op.innertube.pages

import com.gumlaybeg.op.innertube.models.AlbumItem

data class ExplorePage(
    val newReleaseAlbums: List<AlbumItem>,
    val moodAndGenres: List<MoodAndGenres.Item>,
)
