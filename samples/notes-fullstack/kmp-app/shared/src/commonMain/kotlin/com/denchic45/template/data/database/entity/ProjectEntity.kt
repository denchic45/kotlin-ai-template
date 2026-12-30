package com.denchic45.template.data.database.entity

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import com.denchic45.template.api.project.model.ProjectId


@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey
    @ColumnInfo(name = "project_id")
    val projectId: ProjectId,
    val name: String,
    val description: String,
    @ColumnInfo(name = "global_index")
    val globalIndex: Int
)