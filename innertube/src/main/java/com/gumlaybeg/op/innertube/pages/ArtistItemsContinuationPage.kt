package com.gumlaybeg.op.innertube.pages

import com.gumlaybeg.op.innertube.models.YTItem

data class ArtistItemsContinuationPage(
    val items: List<YTItem>,
    val continuation: String?,
)
