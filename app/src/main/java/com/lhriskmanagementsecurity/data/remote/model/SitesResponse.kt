package com.lhriskmanagementsecurity.data.remote.model

import com.google.gson.annotations.SerializedName

data class SitesResponse(
    val sites: List<SiteWrapper> // Change this to a list of the new wrapper class
)

// This new data class reflects the single object in the sites array
data class SiteWrapper(
    @SerializedName("qr_locations_count")
    val qrLocationsCount: Int,
    @SerializedName("sites_count")
    val sitesCount: Int,
    val sites: List<String>
)
