package com.lhriskmanagementsecurity.data.remote.model

data class SiteIntelligenceResponse(
    val success: Boolean,
    val site_name: String,
    val location: String,
    val intelligence: String?,
    val generated_at: String?,
    val sources_note: String?,
    val error: String?,
    val message: String?
)
