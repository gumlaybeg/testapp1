package com.gumlaybeg.op.models

import com.gumlaybeg.op.innertube.models.YTItem

data class ItemsPage(
    val items: List<YTItem>,
    val continuation: String?,
)
