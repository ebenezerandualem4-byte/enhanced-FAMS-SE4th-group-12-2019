package com.fams.app.domain.model

data class SemesterSchedule(
    val id: String = "",
    val academicPeriodId: String = "",
    val academicYear: String = "",
    val isPublished: Boolean = false,
    // Semester 1 Milestones
    val sem1ClassStart: String = "",
    val sem1MidExam: String = "",
    val sem1AssessmentEnd: String = "",
    val sem1FinalExam: String = "",
    val sem1PlacementChoice: String = "",
    val sem1QuotaAnnouncement: String = "",
    val sem1RequiredMark: String = "",
    val sem1QuotaNote: String = "",
    val sem1PlacementResult: String = "",
    val sem1Break: String = "",
    // Semester 2 Milestones
    val sem2ClassStart: String = "",
    val sem2MidExam: String = "",
    val sem2AssessmentEnd: String = "",
    val sem2FinalExam: String = "",
    val sem2PlacementChoice: String = "",
    val sem2QuotaAnnouncement: String = "",
    val sem2RequiredMark: String = "",
    val sem2QuotaNote: String = "",
    val sem2PlacementResult: String = "",
    val sem2DeptDistribution: String = "",
    val updatedAt: Long = 0L
) {
    fun configuredCount(): Int = listOf(
        sem1ClassStart,
        sem1MidExam,
        sem1AssessmentEnd,
        sem1FinalExam,
        sem1PlacementChoice,
        sem1QuotaAnnouncement,
        sem1PlacementResult,
        sem1Break,
        sem2ClassStart,
        sem2MidExam,
        sem2AssessmentEnd,
        sem2FinalExam,
        sem2PlacementChoice,
        sem2QuotaAnnouncement,
        sem2PlacementResult,
        sem2DeptDistribution
    ).count { it.isNotBlank() }
}
