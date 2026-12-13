package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface UserProfileDao {
    @Query("SELECT * FROM user_profiles WHERE userId = :userId LIMIT 1")
    fun observeProfile(userId: String): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profiles WHERE userId = :userId LIMIT 1")
    suspend fun getProfileOnce(userId: String): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: UserProfileEntity)

    @Query("DELETE FROM user_profiles WHERE userId = :userId")
    suspend fun deleteForUser(userId: String)
}

@Dao
interface SubjectDao {
    @Query("SELECT * FROM subjects WHERE userId = :userId ORDER BY name ASC")
    fun observeSubjects(userId: String): Flow<List<SubjectEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(subject: SubjectEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(subjects: List<SubjectEntity>)

    @Query("DELETE FROM subjects WHERE id = :id AND userId = :userId")
    suspend fun deleteById(id: String, userId: String)

    @Query("DELETE FROM subjects WHERE userId = :userId")
    suspend fun deleteForUser(userId: String)
}

@Dao
interface ChapterDao {
    @Query("SELECT * FROM chapters WHERE userId = :userId ORDER BY title ASC")
    fun observeChapters(userId: String): Flow<List<ChapterEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(chapter: ChapterEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(chapters: List<ChapterEntity>)

    @Query("DELETE FROM chapters WHERE id = :id AND userId = :userId")
    suspend fun deleteById(id: String, userId: String)

    @Query("DELETE FROM chapters WHERE subjectId = :subjectId AND userId = :userId")
    suspend fun deleteBySubject(subjectId: String, userId: String)

    @Query("DELETE FROM chapters WHERE userId = :userId")
    suspend fun deleteForUser(userId: String)
}

@Dao
interface StudySessionDao {
    @Query("SELECT * FROM study_sessions WHERE userId = :userId ORDER BY startTimeMillis DESC")
    fun observeSessions(userId: String): Flow<List<StudySessionEntity>>

    @Query("SELECT * FROM study_sessions WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): StudySessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(session: StudySessionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(sessions: List<StudySessionEntity>)

    @Query("DELETE FROM study_sessions WHERE id = :id AND userId = :userId")
    suspend fun deleteById(id: String, userId: String)

    @Query("DELETE FROM study_sessions WHERE userId = :userId")
    suspend fun deleteForUser(userId: String)
}

@Dao
interface StudyTaskDao {
    @Query("SELECT * FROM study_tasks WHERE userId = :userId ORDER BY completed ASC, dueDateMillis ASC")
    fun observeTasks(userId: String): Flow<List<StudyTaskEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(task: StudyTaskEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(tasks: List<StudyTaskEntity>)

    @Query("DELETE FROM study_tasks WHERE id = :id AND userId = :userId")
    suspend fun deleteById(id: String, userId: String)

    @Query("DELETE FROM study_tasks WHERE userId = :userId")
    suspend fun deleteForUser(userId: String)
}

@Dao
interface TimetableDao {
    @Query("SELECT * FROM timetable_slots WHERE userId = :userId ORDER BY dayOfWeek ASC, startMinuteOfDay ASC")
    fun observeSlots(userId: String): Flow<List<TimetableSlotEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(slot: TimetableSlotEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(slots: List<TimetableSlotEntity>)

    @Query("DELETE FROM timetable_slots WHERE id = :id AND userId = :userId")
    suspend fun deleteById(id: String, userId: String)

    @Query("DELETE FROM timetable_slots WHERE userId = :userId")
    suspend fun deleteForUser(userId: String)
}

@Dao
interface StudyNoteDao {
    @Query("SELECT * FROM study_notes WHERE userId = :userId ORDER BY pinned DESC, updatedAtMillis DESC")
    fun observeNotes(userId: String): Flow<List<StudyNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(note: StudyNoteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(notes: List<StudyNoteEntity>)

    @Query("DELETE FROM study_notes WHERE id = :id AND userId = :userId")
    suspend fun deleteById(id: String, userId: String)

    @Query("DELETE FROM study_notes WHERE userId = :userId")
    suspend fun deleteForUser(userId: String)
}

@Dao
interface ExamGoalDao {
    @Query("SELECT * FROM exam_goals WHERE userId = :userId ORDER BY examName ASC")
    fun observeExamGoals(userId: String): Flow<List<ExamGoalEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(goal: ExamGoalEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(goals: List<ExamGoalEntity>)

    @Query("DELETE FROM exam_goals WHERE id = :id AND userId = :userId")
    suspend fun deleteById(id: String, userId: String)

    @Query("DELETE FROM exam_goals WHERE userId = :userId")
    suspend fun deleteForUser(userId: String)
}

@Dao
interface QuizAttemptDao {
    @Query("SELECT * FROM quiz_attempts WHERE userId = :userId ORDER BY createdAtMillis DESC")
    fun observeAttempts(userId: String): Flow<List<QuizAttemptEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(attempt: QuizAttemptEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(attempts: List<QuizAttemptEntity>)

    @Query("DELETE FROM quiz_attempts WHERE userId = :userId")
    suspend fun deleteForUser(userId: String)
}
