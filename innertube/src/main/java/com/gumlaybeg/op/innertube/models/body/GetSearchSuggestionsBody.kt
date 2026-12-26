package com.gumlaybeg.op.innertube.models.body

import com.gumlaybeg.op.innertube.models.Context
import kotlinx.serialization.Serializable

@Serializable
data class GetSearchSuggestionsBody(
    val context: Context,
    val input: String,
)
