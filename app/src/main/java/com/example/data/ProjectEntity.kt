package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "vector_projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artboardWidth: Float,
    val artboardHeight: Float,
    val elementCount: Int,
    val documentJson: String,
    val updatedAt: Long
)
