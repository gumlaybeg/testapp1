package com.gumlaybeg.op.models

import com.gumlaybeg.op.innertube.models.YTItem
import com.gumlaybeg.op.db.entities.LocalItem

data class SimilarRecommendation(
    val title: LocalItem,
    val items: List<YTItem>,
)
