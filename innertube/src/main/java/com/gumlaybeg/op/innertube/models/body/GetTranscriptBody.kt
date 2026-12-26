package com.gumlaybeg.op.innertube.models.body

import com.gumlaybeg.op.innertube.models.Context
import kotlinx.serialization.Serializable

@Serializable
data class GetTranscriptBody(
    val context: Context,
    val params: String,
)
