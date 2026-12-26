package com.gumlaybeg.op.innertube.models.body

import com.gumlaybeg.op.innertube.models.Context
import kotlinx.serialization.Serializable

@Serializable
data class SearchBody(
    val context: Context,
    val query: String?,
    val params: String?,
)
