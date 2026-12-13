package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        UserProfileEntity::class,
        SubjectEntity::class,
        ChapterEntity::class,
        StudySessionEntity::class,
        StudyTaskEntity::class,
        TimetableSlotEntity::class,
        StudyNoteEntity::class,
        ExamGoalEntity::class,
        QuizAttemptEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(StudyFlowTypeConverters::class)
abstract class StudyFlowDatabase : RoomDatabase() {
    abstract fun userProfileDao(): UserProfileDao
    abstract fun subjectDao(): SubjectDao
    abstract fun chapterDao(): ChapterDao
    abstract fun studySessionDao(): StudySessionDao
    abstract fun studyTaskDao(): StudyTaskDao
    abstract fun timetableDao(): TimetableDao
    abstract fun studyNoteDao(): StudyNoteDao
    abstract fun examGoalDao(): ExamGoalDao
    abstract fun quizAttemptDao(): QuizAttemptDao

    companion object {
        @Volatile
        private var INSTANCE: StudyFlowDatabase? = null

        fun getInstance(context: Context): StudyFlowDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    StudyFlowDatabase::class.java,
                    "studyflow_offline.db"
                ).fallbackToDestructiveMigration(true).build().also { INSTANCE = it }
            }
        }
    }
}
