package tn.pharmaciesdegarde.data.remote

import kotlinx.serialization.Serializable

@Serializable
data class RejetDto(val ligne: Int, val categorie: String, val motif: String)

@Serializable
data class ImportResultDto(val importees: Int, val rejets: List<RejetDto>)