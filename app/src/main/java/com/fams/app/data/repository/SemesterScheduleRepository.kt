package com.fams.app.data.repository

import com.fams.app.di.FirebaseModule
import com.fams.app.domain.model.SemesterSchedule
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class SemesterScheduleRepository(
    private val firestore: FirebaseFirestore = FirebaseModule.firestore
) {
    private val schedules = firestore.collection("semesterSchedules")

    suspend fun getForPeriod(academicPeriodId: String): Result<SemesterSchedule?> = try {
        val doc = schedules.document(academicPeriodId).get().await()
        Result.success(if (doc.exists()) docToSchedule(doc) else null)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun getPublishedForPeriod(academicPeriodId: String): Result<SemesterSchedule?> = try {
        val doc = schedules.document(academicPeriodId).get().await()
        val parsed = if (doc.exists()) docToSchedule(doc) else null
        Result.success(parsed?.takeIf { it.isPublished })
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun save(schedule: SemesterSchedule): Result<SemesterSchedule> = try {
        val docId = schedule.academicPeriodId.ifBlank {
            schedule.id.ifBlank { error("Academic period ID is required.") }
        }
        val now = System.currentTimeMillis()
        val data = mapOf(
            "academicPeriodId" to schedule.academicPeriodId,
            "academicYear" to schedule.academicYear,
            "isPublished" to schedule.isPublished,
            "sem1ClassStart" to schedule.sem1ClassStart.trim(),
            "sem1MidExam" to schedule.sem1MidExam.trim(),
            "sem1AssessmentEnd" to schedule.sem1AssessmentEnd.trim(),
            "sem1FinalExam" to schedule.sem1FinalExam.trim(),
            "sem1PlacementChoice" to schedule.sem1PlacementChoice.trim(),
            "sem1QuotaAnnouncement" to schedule.sem1QuotaAnnouncement.trim(),
            "sem1RequiredMark" to schedule.sem1RequiredMark.trim(),
            "sem1QuotaNote" to schedule.sem1QuotaNote.trim(),
            "sem1PlacementResult" to schedule.sem1PlacementResult.trim(),
            "sem1Break" to schedule.sem1Break.trim(),
            "sem2ClassStart" to schedule.sem2ClassStart.trim(),
            "sem2MidExam" to schedule.sem2MidExam.trim(),
            "sem2AssessmentEnd" to schedule.sem2AssessmentEnd.trim(),
            "sem2FinalExam" to schedule.sem2FinalExam.trim(),
            "sem2PlacementChoice" to schedule.sem2PlacementChoice.trim(),
            "sem2QuotaAnnouncement" to schedule.sem2QuotaAnnouncement.trim(),
            "sem2RequiredMark" to schedule.sem2RequiredMark.trim(),
            "sem2QuotaNote" to schedule.sem2QuotaNote.trim(),
            "sem2PlacementResult" to schedule.sem2PlacementResult.trim(),
            "sem2DeptDistribution" to schedule.sem2DeptDistribution.trim(),
            "updatedAt" to now
        )
        schedules.document(docId).set(data).await()
        Result.success(schedule.copy(id = docId, updatedAt = now))
    } catch (e: Exception) {
        Result.failure(e)
    }

    private fun docToSchedule(doc: DocumentSnapshot): SemesterSchedule = SemesterSchedule(
        id = doc.id,
        academicPeriodId = doc.getString("academicPeriodId") ?: doc.id,
        academicYear = doc.getString("academicYear") ?: "",
        isPublished = doc.getBoolean("isPublished") ?: false,
        sem1ClassStart = doc.getString("sem1ClassStart") ?: "",
        sem1MidExam = doc.getString("sem1MidExam") ?: "",
        sem1AssessmentEnd = doc.getString("sem1AssessmentEnd") ?: "",
        sem1FinalExam = doc.getString("sem1FinalExam") ?: "",
        sem1PlacementChoice = doc.getString("sem1PlacementChoice") ?: "",
        sem1QuotaAnnouncement = doc.getString("sem1QuotaAnnouncement") ?: "",
        sem1RequiredMark = doc.getString("sem1RequiredMark") ?: "",
        sem1QuotaNote = doc.getString("sem1QuotaNote") ?: "",
        sem1PlacementResult = doc.getString("sem1PlacementResult") ?: "",
        sem1Break = doc.getString("sem1Break") ?: "",
        sem2ClassStart = doc.getString("sem2ClassStart") ?: "",
        sem2MidExam = doc.getString("sem2MidExam") ?: "",
        sem2AssessmentEnd = doc.getString("sem2AssessmentEnd") ?: "",
        sem2FinalExam = doc.getString("sem2FinalExam") ?: "",
        sem2PlacementChoice = doc.getString("sem2PlacementChoice") ?: "",
        sem2QuotaAnnouncement = doc.getString("sem2QuotaAnnouncement") ?: "",
        sem2RequiredMark = doc.getString("sem2RequiredMark") ?: "",
        sem2QuotaNote = doc.getString("sem2QuotaNote") ?: "",
        sem2PlacementResult = doc.getString("sem2PlacementResult") ?: "",
        sem2DeptDistribution = doc.getString("sem2DeptDistribution") ?: "",
        updatedAt = doc.getLong("updatedAt") ?: 0L
    )
}
