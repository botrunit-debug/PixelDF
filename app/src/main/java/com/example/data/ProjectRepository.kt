package com.example.data

import com.example.model.VectorDocument
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ProjectRepository(private val dao: ProjectDao) {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val docAdapter = moshi.adapter(VectorDocument::class.java)

    val allDocuments: Flow<List<VectorDocument>> = dao.observeAllProjects().map { entities ->
        entities.mapNotNull { entity ->
            runCatching { docAdapter.fromJson(entity.documentJson) }.getOrNull()
        }
    }

    suspend fun ensureSeedTemplates() {
        if (dao.countProjects() == 0) {
            TemplateFactory.starterDocuments().forEach { doc ->
                saveDocument(doc)
            }
        }
    }

    suspend fun saveDocument(doc: VectorDocument) {
        val stamped = doc.copy(updatedAt = System.currentTimeMillis())
        val json = docAdapter.toJson(stamped)
        dao.upsertProject(
            ProjectEntity(
                id = stamped.id,
                title = stamped.title,
                artboardWidth = stamped.artboardWidth,
                artboardHeight = stamped.artboardHeight,
                elementCount = stamped.elements.size,
                documentJson = json,
                updatedAt = stamped.updatedAt
            )
        )
    }

    suspend fun getDocument(id: String): VectorDocument? {
        val entity = dao.getProjectById(id) ?: return null
        return runCatching { docAdapter.fromJson(entity.documentJson) }.getOrNull()
    }

    suspend fun deleteDocument(id: String) {
        dao.deleteProjectById(id)
    }
}
