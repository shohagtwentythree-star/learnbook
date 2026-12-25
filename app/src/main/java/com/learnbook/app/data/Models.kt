package com.learnbook.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "subjects")
data class Subject(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "modules")
data class Module(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subjectId: Long,
    val title: String,
    val description: String = "",
    val position: Int = 0
)

@Entity(tableName = "lessons")
data class Lesson(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val moduleId: Long,
    val title: String,
    val content: String = "",
    val personalNotes: String = "",
    val completed: Boolean = false,
    val bookmarked: Boolean = false,
    val lastPosition: Int = 0,
    val attachments: String = "",
    val reviewAt: Long = 0,
    val updatedAt: Long = System.currentTimeMillis(),
    val position: Int = 0
)

@Entity(tableName = "quiz_questions")
data class QuizQuestion(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val lessonId: Long,
    val question: String,
    val answer: String
)
