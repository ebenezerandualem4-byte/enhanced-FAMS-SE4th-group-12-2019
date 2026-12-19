package com.fams.app.data.repository

import com.fams.app.di.FirebaseModule
import com.fams.app.domain.model.AcademicStream
import com.fams.app.domain.model.AcademicTrack
import com.fams.app.domain.model.CocExam
import com.fams.app.domain.model.CocQuestion
import com.fams.app.domain.model.PlacementApplication
import com.fams.app.domain.model.PlacementCycle
import com.fams.app.domain.model.PlacementCycleStatus
import com.fams.app.domain.model.PlacementOption
import com.fams.app.domain.model.PlacementStage
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class PlacementRepository(
    private val firestore: FirebaseFirestore = FirebaseModule.firestore
) {
    private val cycles = firestore.collection("placementCycles")
    private val applications = firestore.collection("placementApplications")
    private val placementScores = firestore.collection("placementScores")
    private val cocExams = firestore.collection("cocExams")

    suspend fun getCycles(academicPeriodId: String? = null): Result<List<PlacementCycle>> = try {
        val snap = if (academicPeriodId.isNullOrBlank()) {
            cycles.get().await()
        } else {
            cycles.whereEqualTo("academicPeriodId", academicPeriodId).get().await()
        }
        Result.success(
            snap.documents.mapNotNull(::docToCycle).sortedByDescending { it.createdAt }
        )
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun getActiveCycle(): Result<PlacementCycle?> = try {
        val snap = cycles.get().await()
        val list = snap.documents.mapNotNull(::docToCycle).sortedByDescending { it.createdAt }
        val active = list.firstOrNull { it.status != PlacementCycleStatus.PUBLISHED } ?: list.firstOrNull()
        Result.success(active)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun createCycle(
        academicPeriodId: String,
        title: String,
        stage: PlacementStage,
        deadline: String,
        options: List<PlacementOption>
    ): Result<PlacementCycle> = try {
        val now = System.currentTimeMillis()
        val data = mapOf(
            "academicPeriodId" to academicPeriodId,
            "title" to title.trim(),
            "stage" to stage.value,
            "deadline" to deadline.trim(),
            "status" to PlacementCycleStatus.OPEN.value,
            "options" to options.map(::optionToMap),
            "createdAt" to now
        )
        val ref = cycles.add(data).await()
        Result.success(
            PlacementCycle(
                id = ref.id,
                academicPeriodId = academicPeriodId,
                title = title.trim(),
                stage = stage,
                deadline = deadline.trim(),
                status = PlacementCycleStatus.OPEN,
                options = options,
                createdAt = now
            )
        )
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun updateCycleStatus(cycleId: String, status: PlacementCycleStatus): Result<Unit> = try {
        cycles.document(cycleId).update("status", status.value).await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun updateCycleOptions(cycleId: String, options: List<PlacementOption>): Result<Unit> = try {
        cycles.document(cycleId).update("options", options.map(::optionToMap)).await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun getApplications(cycleId: String): Result<List<PlacementApplication>> = try {
        val snap = applications.whereEqualTo("cycleId", cycleId).get().await()
        Result.success(
            snap.documents.mapNotNull(::docToApplication).sortedBy { it.studentName.lowercase() }
        )
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun getStudentApplication(cycleId: String, studentId: String): Result<PlacementApplication?> = try {
        val docId = "${cycleId}_${studentId}"
        val doc = applications.document(docId).get().await()
        Result.success(if (doc.exists()) docToApplication(doc) else null)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun submitApplication(application: PlacementApplication): Result<PlacementApplication> = try {
        val now = System.currentTimeMillis()
        val docId = "${application.cycleId}_${application.studentId}"
        val data = mapOf(
            "cycleId" to application.cycleId,
            "studentId" to application.studentId,
            "studentName" to application.studentName,
            "studentNumber" to application.studentNumber,
            "parentTrack" to application.parentTrack.value,
            "rankedChoices" to application.rankedChoices,
            "academicMark" to application.academicMark,
            "cocScore" to application.cocScore,
            "assignedOption" to application.assignedOption,
            "status" to "submitted",
            "updatedAt" to now
        )
        applications.document(docId).set(data).await()
        placementScores.document(docId).set(
            mapOf(
                "cycleId" to application.cycleId,
                "rankedChoices" to application.rankedChoices,
                "academicMark" to application.academicMark,
                "cocScore" to application.cocScore,
                "updatedAt" to now
            )
        ).await()
        Result.success(application.copy(id = docId, status = "submitted", updatedAt = now))
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun updateApplicantScores(
        applicationId: String,
        academicMark: Double,
        cocScore: Double?
    ): Result<Unit> = try {
        val now = System.currentTimeMillis()
        applications.document(applicationId).update(
            mapOf(
                "academicMark" to academicMark,
                "cocScore" to cocScore,
                "updatedAt" to now
            )
        ).await()
        placementScores.document(applicationId).set(
            mapOf(
                "academicMark" to academicMark,
                "cocScore" to cocScore,
                "updatedAt" to now
            ),
            com.google.firebase.firestore.SetOptions.merge()
        ).await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    /**
     * Computes live anonymized choice ranks & applicant totals for [application]
     * from `placementScores` so students see up-to-date standings automatically.
     */
    suspend fun withLiveRanks(
        cycle: PlacementCycle,
        application: PlacementApplication
    ): PlacementApplication = try {
        val snap = placementScores.whereEqualTo("cycleId", cycle.id).get().await()
        data class ScoreEntry(
            val id: String,
            val rankedChoices: List<String>,
            val academicMark: Double,
            val cocScore: Double?
        )

        val entriesById = linkedMapOf<String, ScoreEntry>()
        for (doc in snap.documents) {
            val choices = (doc.get("rankedChoices") as? List<*>)
                ?.mapNotNull { it?.toString()?.trim()?.takeIf(String::isNotBlank) }
                ?: emptyList()
            entriesById[doc.id] = ScoreEntry(
                id = doc.id,
                rankedChoices = choices,
                academicMark = (doc.get("academicMark") as? Number)?.toDouble() ?: 0.0,
                cocScore = (doc.get("cocScore") as? Number)?.toDouble()
            )
        }
        val myDocId = "${cycle.id}_${application.studentId}"
        entriesById[myDocId] = ScoreEntry(
            id = myDocId,
            rankedChoices = application.rankedChoices,
            academicMark = application.academicMark,
            cocScore = application.cocScore
        )

        val ranks = linkedMapOf<String, Int>()
        val totals = linkedMapOf<String, Int>()

        for (option in cycle.options) {
            val optionName = option.streamName.trim()
            if (optionName.isBlank()) continue
            val applicants = entriesById.values.filter { entry ->
                entry.rankedChoices.any { it.equals(optionName, ignoreCase = true) }
            }.sortedByDescending { entry ->
                if (option.requiresCoc) {
                    (entry.academicMark * 0.5) + ((entry.cocScore ?: 0.0) * 0.5)
                } else {
                    entry.academicMark
                }
            }
            val total = applicants.size
            val myIndex = applicants.indexOfFirst { it.id == myDocId }
            if (myIndex >= 0) {
                val matchedChoice = application.rankedChoices.firstOrNull {
                    it.equals(optionName, ignoreCase = true)
                } ?: optionName
                ranks[matchedChoice] = myIndex + 1
                totals[matchedChoice] = total
            }
        }

        if (ranks.isNotEmpty()) {
            application.copy(choiceRanks = ranks, choiceTotals = totals)
        } else {
            application
        }
    } catch (_: Exception) {
        application
    }

    suspend fun syncChoiceRanks(updatedApplications: List<PlacementApplication>): Result<Unit> = try {
        val batch = firestore.batch()
        val now = System.currentTimeMillis()
        for (app in updatedApplications) {
            batch.update(
                applications.document(app.id),
                mapOf(
                    "choiceRanks" to app.choiceRanks,
                    "choiceTotals" to app.choiceTotals,
                    "updatedAt" to now
                )
            )
        }
        batch.commit().await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun publishPlacements(
        cycle: PlacementCycle,
        updatedApplications: List<PlacementApplication>,
        streamsByName: Map<String, AcademicStream>
    ): Result<Int> = try {
        val now = System.currentTimeMillis()
        val periodId = cycle.academicPeriodId
        val mutableStreams = streamsByName.toMutableMap()

        // Load existing sections in this academic period
        val existingSectionDocs = if (periodId.isNotBlank()) {
            firestore.collection("sections")
                .whereEqualTo("academicPeriodId", periodId)
                .get()
                .await()
                .documents
        } else emptyList()

        data class TargetSection(
            val id: String,
            val name: String,
            val streamId: String,
            var assignedCount: Int
        )

        val existingByStreamId = mutableMapOf<String, MutableList<TargetSection>>()
        val existingByStreamName = mutableMapOf<String, MutableList<TargetSection>>()
        for (doc in existingSectionDocs) {
            val sec = TargetSection(
                id = doc.id,
                name = doc.getString("name") ?: "",
                streamId = doc.getString("streamId") ?: "",
                assignedCount = 0
            )
            if (sec.streamId.isNotBlank()) {
                existingByStreamId.getOrPut(sec.streamId) { mutableListOf() }.add(sec)
            }
            val sName = (doc.getString("streamName") ?: "").trim().lowercase()
            if (sName.isNotBlank()) {
                existingByStreamName.getOrPut(sName) { mutableListOf() }.add(sec)
            }
        }

        val optionByName = cycle.options.associateBy { it.streamName.trim().lowercase() }
        val placedByDept = updatedApplications
            .filter { it.assignedOption.isNotBlank() }
            .groupBy { it.assignedOption.trim() }

        val userAssignments = mutableMapOf<String, Pair<String, String>>() // studentId -> (streamId, sectionId)
        val sectionsToUpdateCount = mutableListOf<TargetSection>()
        var createdSectionsCount = 0

        for ((deptName, deptApps) in placedByDept) {
            val deptKey = deptName.lowercase()
            val option = optionByName[deptKey]

            // 1. Ensure AcademicStream exists for this department/stream in the active period
            var stream = mutableStreams[deptKey]
            if (stream == null && periodId.isNotBlank()) {
                val track = option?.parentTrack ?: AcademicTrack.SHARED
                val stageNum = if (cycle.stage == PlacementStage.SEM2_STREAM) 2 else 3
                val streamData = mutableMapOf<String, Any>(
                    "academicPeriodId" to periodId,
                    "name" to deptName,
                    "parentTrack" to track.value,
                    "stage" to stageNum,
                    "requiresCoc" to (option?.requiresCoc ?: false),
                    "subjectIds" to emptyList<String>(),
                    "createdAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()
                )
                option?.quota?.let { streamData["quota"] = it }
                val ref = firestore.collection("academicStreams").add(streamData).await()
                stream = AcademicStream(
                    id = ref.id,
                    academicPeriodId = periodId,
                    name = deptName,
                    parentTrack = track,
                    stage = stageNum,
                    requiresCoc = option?.requiresCoc ?: false,
                    quota = option?.quota
                )
                mutableStreams[deptKey] = stream
            }

            val resolvedStreamId = stream?.id.orEmpty()
            val targetSections = (
                existingByStreamId[resolvedStreamId]
                    ?: existingByStreamName[deptKey]
                    ?: mutableListOf()
                ).toMutableList()

            // 2. Ensure enough sections exist for the placed students (up to 50 per section)
            val perSectionCap = 50
            val neededCount = maxOf(1, (deptApps.size + perSectionCap - 1) / perSectionCap)
            while (targetSections.size < neededCount && periodId.isNotBlank()) {
                val letter = ('A' + targetSections.size)
                val secName = "$deptName - Sec $letter"
                val secCap = maxOf(perSectionCap, (deptApps.size + neededCount - 1) / neededCount)
                val secData = mapOf(
                    "name" to secName,
                    "maxCapacity" to secCap,
                    "studentCount" to 0,
                    "academicPeriodId" to periodId,
                    "streamId" to resolvedStreamId,
                    "streamName" to deptName,
                    "subjectIds" to (stream?.subjectIds ?: emptyList<String>()),
                    "createdAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()
                )
                val secRef = firestore.collection("sections").add(secData).await()
                targetSections.add(TargetSection(secRef.id, secName, resolvedStreamId, 0))
                createdSectionsCount++
            }

            // 3. Assign each placed student to a section in this department
            if (targetSections.isNotEmpty()) {
                deptApps.forEachIndexed { idx, app ->
                    val sec = targetSections[idx % targetSections.size]
                    sec.assignedCount++
                    if (app.studentId.isNotBlank()) {
                        userAssignments[app.studentId] = resolvedStreamId to sec.id
                    }
                }
                sectionsToUpdateCount.addAll(targetSections)
            }
        }

        // Collect all Firestore updates and commit in safe <= 450-op batches
        val writeOps = mutableListOf<(com.google.firebase.firestore.WriteBatch) -> Unit>()

        for (app in updatedApplications) {
            val appRef = applications.document(app.id)
            writeOps.add { batch ->
                batch.update(
                    appRef,
                    mapOf(
                        "assignedOption" to app.assignedOption,
                        "choiceRanks" to app.choiceRanks,
                        "choiceTotals" to app.choiceTotals,
                        "status" to app.status,
                        "updatedAt" to now
                    )
                )
            }
        }

        for ((studentId, pair) in userAssignments) {
            val (streamId, sectionId) = pair
            val userRef = firestore.collection("users").document(studentId)
            writeOps.add { batch ->
                batch.update(
                    userRef,
                    mapOf(
                        "streamId" to streamId,
                        "sectionId" to sectionId
                    )
                )
            }
        }

        for (sec in sectionsToUpdateCount.distinctBy { it.id }) {
            val secRef = firestore.collection("sections").document(sec.id)
            writeOps.add { batch ->
                batch.update(secRef, "studentCount", sec.assignedCount)
            }
        }

        writeOps.add { batch ->
            batch.update(cycles.document(cycle.id), "status", PlacementCycleStatus.PUBLISHED.value)
        }

        writeOps.chunked(450).forEach { chunk ->
            val batch = firestore.batch()
            chunk.forEach { op -> op(batch) }
            batch.commit().await()
        }

        Result.success(createdSectionsCount)
    } catch (e: Exception) {
        Result.failure(e)
    }

    private fun optionToMap(option: PlacementOption): Map<String, Any?> = mapOf(
        "streamName" to option.streamName,
        "parentTrack" to option.parentTrack.value,
        "requiresCoc" to option.requiresCoc,
        "quota" to option.quota
    )

    private fun docToCycle(doc: DocumentSnapshot): PlacementCycle {
        val rawOptions = (doc.get("options") as? List<*>)?.mapNotNull { entry ->
            val map = entry as? Map<*, *> ?: return@mapNotNull null
            PlacementOption(
                streamName = map["streamName"] as? String ?: "",
                parentTrack = AcademicTrack.fromString(map["parentTrack"] as? String),
                requiresCoc = map["requiresCoc"] as? Boolean ?: false,
                quota = (map["quota"] as? Number)?.toInt()
            )
        }.orEmpty()
        return PlacementCycle(
            id = doc.id,
            academicPeriodId = doc.getString("academicPeriodId") ?: "",
            title = doc.getString("title") ?: "",
            stage = PlacementStage.fromString(doc.getString("stage")),
            deadline = doc.getString("deadline") ?: "",
            status = PlacementCycleStatus.fromString(doc.getString("status")),
            options = rawOptions,
            createdAt = doc.getLong("createdAt") ?: 0L
        )
    }

    private fun docToApplication(doc: DocumentSnapshot): PlacementApplication {
        val choices = (doc.get("rankedChoices") as? List<*>)
            ?.mapNotNull { it as? String }
            .orEmpty()
        val rawRanks = (doc.get("choiceRanks") as? Map<*, *>)
            ?.mapNotNull { (k, v) -> (k as? String)?.let { key -> key to ((v as? Number)?.toInt() ?: 0) } }
            ?.toMap()
            .orEmpty()
        val rawTotals = (doc.get("choiceTotals") as? Map<*, *>)
            ?.mapNotNull { (k, v) -> (k as? String)?.let { key -> key to ((v as? Number)?.toInt() ?: 0) } }
            ?.toMap()
            .orEmpty()
        return PlacementApplication(
            id = doc.id,
            cycleId = doc.getString("cycleId") ?: "",
            studentId = doc.getString("studentId") ?: "",
            studentName = doc.getString("studentName") ?: "",
            studentNumber = doc.getString("studentNumber") ?: "",
            parentTrack = AcademicTrack.fromString(doc.getString("parentTrack")),
            rankedChoices = choices,
            academicMark = doc.getDouble("academicMark") ?: 0.0,
            cocScore = doc.getDouble("cocScore"),
            cocTabSwitches = (doc.getLong("cocTabSwitches") ?: 0L).toInt(),
            choiceRanks = rawRanks,
            choiceTotals = rawTotals,
            assignedOption = doc.getString("assignedOption") ?: "",
            status = doc.getString("status") ?: "submitted",
            updatedAt = doc.getLong("updatedAt") ?: 0L
        )
    }

    suspend fun getCocExam(cycleId: String): Result<CocExam?> = try {
        val doc = cocExams.document(cycleId).get().await()
        if (!doc.exists()) {
            Result.success(null)
        } else {
            val rawQuestions = (doc.get("questions") as? List<*>)?.mapIndexedNotNull { idx, entry ->
                val map = entry as? Map<*, *> ?: return@mapIndexedNotNull null
                val opts = (map["options"] as? List<*>)?.mapNotNull { it as? String }.orEmpty()
                CocQuestion(
                    id = map["id"] as? String ?: "q_$idx",
                    question = map["question"] as? String ?: "",
                    options = opts,
                    correctIndex = (map["correctIndex"] as? Number)?.toInt() ?: 0,
                    points = (map["points"] as? Number)?.toInt() ?: 1
                )
            }.orEmpty()
            Result.success(
                CocExam(
                    cycleId = doc.id,
                    title = doc.getString("title") ?: "",
                    roomPin = doc.getString("roomPin") ?: "",
                    durationMinutes = (doc.getLong("durationMinutes") ?: 45L).toInt(),
                    isActive = doc.getBoolean("isActive") ?: false,
                    questions = rawQuestions,
                    updatedAt = doc.getLong("updatedAt") ?: 0L
                )
            )
        }
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun saveCocExam(exam: CocExam): Result<Unit> = try {
        val data = mapOf(
            "cycleId" to exam.cycleId,
            "title" to exam.title.trim(),
            "roomPin" to exam.roomPin.trim(),
            "durationMinutes" to exam.durationMinutes,
            "isActive" to exam.isActive,
            "questions" to exam.questions.map { q ->
                mapOf(
                    "id" to q.id,
                    "question" to q.question.trim(),
                    "options" to q.options.map { it.trim() },
                    "correctIndex" to q.correctIndex,
                    "points" to q.points
                )
            },
            "updatedAt" to System.currentTimeMillis()
        )
        cocExams.document(exam.cycleId).set(data).await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }
}
