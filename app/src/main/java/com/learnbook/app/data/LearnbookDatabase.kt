package com.learnbook.app.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface LearnbookDao {
    @Query("SELECT * FROM subjects ORDER BY createdAt DESC")
    fun subjects(): Flow<List<Subject>>
    @Query("SELECT * FROM modules ORDER BY position, id")
    fun modules(): Flow<List<Module>>
    @Query("SELECT * FROM lessons ORDER BY position, id")
    fun lessons(): Flow<List<Lesson>>
    @Query("SELECT * FROM quiz_questions ORDER BY id")
    fun questions(): Flow<List<QuizQuestion>>

    @Insert suspend fun addSubject(item: Subject): Long
    @Insert suspend fun addModule(item: Module): Long
    @Insert suspend fun addLesson(item: Lesson): Long
    @Insert suspend fun addQuestion(item: QuizQuestion): Long
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun restoreSubject(item: Subject)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun restoreModule(item: Module)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun restoreLesson(item: Lesson)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun restoreQuestion(item: QuizQuestion)
    @Update suspend fun updateSubject(item: Subject)
    @Update suspend fun updateModule(item: Module)
    @Update suspend fun updateLesson(item: Lesson)
    @Update suspend fun updateQuestion(item: QuizQuestion)
    @Delete suspend fun deleteSubject(item: Subject)
    @Delete suspend fun deleteModule(item: Module)
    @Delete suspend fun deleteLesson(item: Lesson)
    @Delete suspend fun deleteQuestion(item: QuizQuestion)

    @Query("DELETE FROM subjects") suspend fun clearSubjects()
    @Query("DELETE FROM modules") suspend fun clearModules()
    @Query("DELETE FROM lessons") suspend fun clearLessons()
    @Query("DELETE FROM quiz_questions") suspend fun clearQuestions()
    @Query("SELECT * FROM lessons WHERE id = :id LIMIT 1") suspend fun lessonById(id: Long): Lesson?
}

@Database(entities = [Subject::class, Module::class, Lesson::class, QuizQuestion::class], version = 1, exportSchema = true)
abstract class LearnbookDatabase : RoomDatabase() {
    abstract fun dao(): LearnbookDao
    companion object {
        @Volatile private var INSTANCE: LearnbookDatabase? = null
        fun get(context: android.content.Context): LearnbookDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext, LearnbookDatabase::class.java, "learnbook.db"
                ).build().also { INSTANCE = it }
            }
    }
}
