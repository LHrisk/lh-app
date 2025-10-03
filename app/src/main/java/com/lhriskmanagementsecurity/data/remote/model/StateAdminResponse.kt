package com.lhriskmanagementsecurity.data.remote

import retrofit2.http.GET

data class StateAdminResponse(
    val admins: List<StateAdmin>,
    val total: Int
)

data class StateAdmin(
    val id: String,
    val name: String,
    val email: String,
    val phone: String?,
    val state: String,
    val isActive: Boolean,
    val createdAt: String,
    val updatedAt: String,
    val lastLogin: String?,
    val createdBy: String
)

data class AddAdminRequest(
    val email: String,
    val name: String,
    val password: String,
    val phone: String,
    val state: String
)

data class AddAdminResponse(
    val message: String,
    val admin: AdminInfo
)

data class DeleteAdminResponse(
    val message: String,
    val admin_id: String,
    val name: String,
    val state: String,
    val deleted_by: String,
    val contact_used: String
)

data class AdminInfo(
    val id: String,
    val name: String,
    val state: String,
    val createdBy: String,
    val email: String,
    val phone: String
)

