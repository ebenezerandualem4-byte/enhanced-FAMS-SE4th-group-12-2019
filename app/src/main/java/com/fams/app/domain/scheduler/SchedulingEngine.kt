package com.fams.app.domain.scheduler

import com.fams.app.domain.model.*

/**
 * Constraint-based greedy scheduler with conflict detection.
 *
 * Input:
 *   - sections, subjects, teachers, rooms, timeSlots
 *   - teacherSubjects: which teacher can teach which subject
 *   - unavailabilities: blocked slots per teacher
 *   - maxClassesPerDay: max sessions a section can have in one day
 *   - maxConsecutivePerTeacher: max back-to-back sessions for a teacher
 *
 * Output:
 *   - List<ScheduleEntry> or SchedulingResult with conflicts listed
 */

data class SchedulingInput(
    val sections: List<Section>,
    val subjects: List<Subject>,
    val teachers: List<User>,
    val rooms: List<Room>,
    val timeSlots: List<TimeSlot>,
    val teacherSubjects: List<TeacherSubject>,
    val unavailabilities: List<TeacherUnavailability>,
    val streams: List<AcademicStream> = emptyList(),
    val maxClassesPerDay: Int = 4,
    val maxConsecutivePerTeacher: Int = 3,
    val maxTeacherCreditHoursPerWeek: Int = 12
)

data class SchedulingResult(
    val entries: List<ScheduleEntry>,
    val unscheduled: List<String>,  // descriptions of what couldn't be scheduled
    val success: Boolean
)

object SchedulingEngine {

    fun generate(input: SchedulingInput): SchedulingResult {
        val entries = mutableListOf<ScheduleEntry>()
        val unscheduled = mutableListOf<String>()

        // Tracking sets for conflict detection
        val teacherSlotUsed = mutableSetOf<String>()
        val roomSlotUsed = mutableSetOf<String>()
        val sectionSlotUsed = mutableSetOf<String>()
        val sectionDayCount = mutableMapOf<String, Int>()
        // Track total credit hours assigned per teacher across all subjects
        val teacherCreditHoursUsed = mutableMapOf<String, Int>()

        // Build lookup maps
        val subjectTeachers = buildSubjectTeacherMap(input)
        val streamById = input.streams.associateBy { it.id }
        val unavailableSet = input.unavailabilities
            .map { "${it.teacherId}_${it.timeSlotId}" }.toSet()

        // Sort time slots by day then start time for balanced distribution
        val sortedSlots = input.timeSlots.sortedWith(
            Comparator { a, b ->
                val dayCompare = dayIndex(a.day).compareTo(dayIndex(b.day))
                if (dayCompare != 0) dayCompare else a.startTime.compareTo(b.startTime)
            }
        )

        // For each section, schedule all subjects applicable to its stream/section
        for (section in input.sections.sortedWith(compareBy<Section> { it.streamName }.thenBy { it.name })) {
            val sectionStream = streamById[section.streamId]
            val sectionSubjects = input.subjects
                .filter { it.appliesTo(section, sectionStream) }
                .sortedByDescending { it.creditHours }

            if (sectionSubjects.isEmpty()) {
                unscheduled.add("${section.name}: no courses assigned to its stream or section.")
                continue
            }

            for (subject in sectionSubjects) {
                val sessionsNeeded = subject.creditHours.coerceAtLeast(1)
                var sessionsScheduled = 0
                val availableTeachers = subjectTeachers[subject.id].orEmpty()
                if (availableTeachers.isEmpty()) {
                    unscheduled.add("${section.name} — ${subject.name}: no teacher assigned.")
                    continue
                }

                // Prefer one consistent teacher for this (section, subject) pair, least-loaded first
                val preferredTeacher = availableTeachers
                    .filter { (teacherCreditHoursUsed[it.uid] ?: 0) + sessionsNeeded <= input.maxTeacherCreditHoursPerWeek }
                    .minByOrNull { teacherCreditHoursUsed[it.uid] ?: 0 }

                val scheduledDaysForSubject = mutableSetOf<String>()

                // Two passes: Pass 1 spreads sessions across distinct days; Pass 2 fills remaining slots if needed
                for (distinctDayOnly in listOf(true, false)) {
                    if (sessionsScheduled >= sessionsNeeded) break
                    val candidateSlots = sortedSlots.shuffled()

                    for (slot in candidateSlots) {
                        if (sessionsScheduled >= sessionsNeeded) break

                        if (distinctDayOnly && slot.day in scheduledDaysForSubject) continue

                        val sectionSlotKey = "${section.id}_${slot.id}"
                        val sectionDayKey = "${section.id}_${slot.day}"

                        if (sectionSlotKey in sectionSlotUsed) continue

                        val dayCount = sectionDayCount[sectionDayKey] ?: 0
                        if (dayCount >= input.maxClassesPerDay) continue

                        val teacherOrder = if (preferredTeacher != null) {
                            listOf(preferredTeacher) + availableTeachers.filter { it.uid != preferredTeacher.uid }
                                .sortedBy { teacherCreditHoursUsed[it.uid] ?: 0 }
                        } else {
                            availableTeachers.sortedBy { teacherCreditHoursUsed[it.uid] ?: 0 }
                        }

                        // Each session is 1 credit hour of weekly teaching load
                        val teacher = teacherOrder.firstOrNull { t ->
                            val teacherSlotKey = "${t.uid}_${slot.id}"
                            val usedHours = teacherCreditHoursUsed[t.uid] ?: 0
                            teacherSlotKey !in teacherSlotUsed &&
                                teacherSlotKey !in unavailableSet &&
                                (usedHours + 1) <= input.maxTeacherCreditHoursPerWeek
                        } ?: continue

                        val room = input.rooms.firstOrNull { r ->
                            "${r.id}_${slot.id}" !in roomSlotUsed &&
                                r.capacity >= section.maxCapacity
                        } ?: input.rooms.firstOrNull { r ->
                            "${r.id}_${slot.id}" !in roomSlotUsed
                        } ?: continue

                        entries.add(
                            ScheduleEntry(
                                id = "",
                                scheduleId = "",
                                sectionId = section.id,
                                subjectId = subject.id,
                                teacherId = teacher.uid,
                                roomId = room.id,
                                timeSlotId = slot.id,
                                sectionName = if (section.streamName.isBlank()) {
                                    section.name
                                } else {
                                    "${section.streamName} - ${section.name}"
                                },
                                subjectName = subject.name,
                                teacherName = teacher.fullName,
                                roomName = room.name,
                                day = slot.day,
                                startTime = slot.startTime,
                                endTime = slot.endTime
                            )
                        )

                        teacherSlotUsed.add("${teacher.uid}_${slot.id}")
                        roomSlotUsed.add("${room.id}_${slot.id}")
                        sectionSlotUsed.add(sectionSlotKey)
                        sectionDayCount[sectionDayKey] = dayCount + 1
                        scheduledDaysForSubject.add(slot.day)
                        teacherCreditHoursUsed[teacher.uid] = (teacherCreditHoursUsed[teacher.uid] ?: 0) + 1
                        sessionsScheduled++
                    }
                }

                if (sessionsScheduled < sessionsNeeded) {
                    unscheduled.add(
                        "${section.name} — ${subject.name}: " +
                            "scheduled $sessionsScheduled/$sessionsNeeded sessions"
                    )
                }
            }
        }

        return SchedulingResult(
            entries = entries,
            unscheduled = unscheduled,
            success = unscheduled.isEmpty()
        )
    }

    /** Builds a map of subjectId -> list of teachers who can teach it */
    private fun buildSubjectTeacherMap(input: SchedulingInput): Map<String, List<User>> {
        val map = mutableMapOf<String, MutableList<User>>()
        val teacherById = input.teachers.associateBy { it.uid }
        for (ts in input.teacherSubjects) {
            val teacher = teacherById[ts.teacherId] ?: continue
            map.getOrPut(ts.subjectId) { mutableListOf() }.add(teacher)
        }
        return map
    }

    private fun dayIndex(day: String) = when (day) {
        "Monday" -> 0; "Tuesday" -> 1; "Wednesday" -> 2
        "Thursday" -> 3; "Friday" -> 4; "Saturday" -> 5
        else -> 6
    }
}
