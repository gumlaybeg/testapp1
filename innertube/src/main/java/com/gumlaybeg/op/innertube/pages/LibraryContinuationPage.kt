package com.gumlaybeg.op.innertube.pages

import com.gumlaybeg.op.innertube.models.YTItem

data class LibraryContinuationPage(
    val items: List<YTItem>,
    val continuation: String?,
)
