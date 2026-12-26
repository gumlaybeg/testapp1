package com.gumlaybeg.op.innertube.models.body

import com.gumlaybeg.op.innertube.models.Context
import com.gumlaybeg.op.innertube.models.Continuation
import kotlinx.serialization.Serializable

@Serializable
data class BrowseBody(
    val context: Context,
    val browseId: String?,
    val params: String?,
    val continuation: String?
)
