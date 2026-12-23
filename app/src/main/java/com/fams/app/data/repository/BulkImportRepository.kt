package com.fams.app.data.repository

import android.content.Context
import android.net.Uri
import com.fams.app.domain.model.Section
import com.fams.app.domain.model.UserRole
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.apache.poi.ss.usermodel.CellType
import org.apache.poi.ss.usermodel.WorkbookFactory

data class ImportRow(
    val fullName: String,
    val email: String,
    val phone: String,
    val studentId: String = "",
    val teacherId: String = "",
    val specialization: String = "",
    val sourceRowNumber: Int = 0
)

data class CreatedCredential(
    val fullName: String,
    val email: String,
    val temporaryPassword: String
)

data class ImportResult(
    val successCount: Int,
    val failedRows: List<String>,
    val createdCredentials: List<CreatedCredential> = emptyList()
)

data class ImportProgress(
    val processed: Int = 0,
    val total: Int = 0,
    val succeeded: Int = 0,
    val failed: Int = 0
)

class BulkImportRepository(
    private val userRepository: UserRepository = UserRepository(),
    private val sectionRepository: SectionRepository = SectionRepository()
) {

    suspend fun importStudents(
        context: Context,
        uri: Uri,
        sectionId: String,
        onProgress: (ImportProgress) -> Unit = {}
    ): ImportResult {
        val rows = withContext(Dispatchers.IO) {
            parseExcel(context, uri, isStudent = true)
        }.filter { row ->
            row.studentId.isNotBlank() || row.fullName.isNotBlank() ||
                row.email.isNotBlank() || row.phone.isNotBlank()
        }.sortedBy { it.fullName.lowercase() }

        if (rows.isEmpty()) {
            return ImportResult(0, listOf("No student data rows were found in the spreadsheet."))
        }

        onProgress(ImportProgress(total = rows.size))

        val processedCount = java.util.concurrent.atomic.AtomicInteger(0)
        val successCount = java.util.concurrent.atomic.AtomicInteger(0)
        val failedCount = java.util.concurrent.atomic.AtomicInteger(0)

        val specs = rows.map { row ->
            UserRepository.BulkUserSpec(
                fullName = row.fullName,
                email = row.email,
                phone = row.phone,
                studentId = row.studentId
            )
        }

        val itemResults = userRepository.createUsersBulk(
            specs = specs,
            role = UserRole.STUDENT,
            sectionId = sectionId,
            onItemCompleted = { res ->
                if (res.temporaryPassword != null) successCount.incrementAndGet()
                else failedCount.incrementAndGet()
                val done = processedCount.incrementAndGet()
                onProgress(
                    ImportProgress(
                        processed = done,
                        total = rows.size,
                        succeeded = successCount.get(),
                        failed = failedCount.get()
                    )
                )
            }
        )

        val failed = mutableListOf<String>()
        val credentials = mutableListOf<CreatedCredential>()
        itemResults.forEach { res ->
            val pwd = res.temporaryPassword
            if (pwd != null) {
                credentials.add(CreatedCredential(res.spec.fullName, res.spec.email, pwd))
            } else {
                failed.add("${res.spec.fullName} (${res.spec.email}): ${res.errorMessage ?: "Import failed"}")
            }
        }

        val succeededTotal = credentials.size
        if (succeededTotal > 0 && sectionId.isNotBlank()) {
            sectionRepository.incrementStudentCountBy(sectionId, succeededTotal).onFailure { error ->
                failed.add("Accounts created, but section count update failed: ${error.message}")
            }
        }

        return ImportResult(succeededTotal, failed, credentials)
    }

    suspend fun importTeachers(
        context: Context,
        uri: Uri,
        onProgress: (ImportProgress) -> Unit = {}
    ): ImportResult {
        val rows = withContext(Dispatchers.IO) {
            parseExcel(context, uri, isStudent = false)
        }.filter { row ->
            row.teacherId.isNotBlank() || row.fullName.isNotBlank() ||
                row.email.isNotBlank() || row.phone.isNotBlank() ||
                row.specialization.isNotBlank()
        }.sortedBy { it.fullName.lowercase() }

        if (rows.isEmpty()) {
            return ImportResult(0, listOf("No teacher data rows were found in the spreadsheet."))
        }

        onProgress(ImportProgress(total = rows.size))

        val processedCount = java.util.concurrent.atomic.AtomicInteger(0)
        val successCount = java.util.concurrent.atomic.AtomicInteger(0)
        val failedCount = java.util.concurrent.atomic.AtomicInteger(0)

        val specs = rows.map { row ->
            UserRepository.BulkUserSpec(
                fullName = row.fullName,
                email = row.email,
                phone = row.phone,
                teacherId = row.teacherId,
                specialization = row.specialization
            )
        }

        val itemResults = userRepository.createUsersBulk(
            specs = specs,
            role = UserRole.TEACHER,
            onItemCompleted = { res ->
                if (res.temporaryPassword != null) successCount.incrementAndGet()
                else failedCount.incrementAndGet()
                val done = processedCount.incrementAndGet()
                onProgress(
                    ImportProgress(
                        processed = done,
                        total = rows.size,
                        succeeded = successCount.get(),
                        failed = failedCount.get()
                    )
                )
            }
        )

        val failed = mutableListOf<String>()
        val credentials = mutableListOf<CreatedCredential>()
        itemResults.forEach { res ->
            val pwd = res.temporaryPassword
            if (pwd != null) {
                credentials.add(CreatedCredential(res.spec.fullName, res.spec.email, pwd))
            } else {
                failed.add("${res.spec.fullName} (${res.spec.email}): ${res.errorMessage ?: "Import failed"}")
            }
        }

        return ImportResult(credentials.size, failed, credentials)
    }

    private fun parseExcel(context: Context, uri: Uri, isStudent: Boolean): List<ImportRow> {
        val rows = mutableListOf<ImportRow>()
        val inputStream = context.contentResolver.openInputStream(uri)
            ?: throw IllegalArgumentException("Could not open the selected spreadsheet.")
        try {
            val workbook = WorkbookFactory.create(inputStream)
            try {
                val sheet = workbook.getSheetAt(0)
                for (rowIndex in 1..sheet.lastRowNum) {
                    val row = sheet.getRow(rowIndex) ?: continue
                    fun cell(i: Int) = row.getCell(i)?.let {
                        when (it.cellType) {
                            CellType.STRING -> it.stringCellValue.trim()
                            CellType.NUMERIC -> it.numericCellValue.toLong().toString()
                            else -> ""
                        }
                    } ?: ""

                    if (isStudent) {
                        rows.add(
                            ImportRow(
                                studentId = cell(0),
                                fullName = cell(1),
                                email = cell(2),
                                phone = cell(3),
                                sourceRowNumber = rowIndex + 1
                            )
                        )
                    } else {
                        rows.add(
                            ImportRow(
                                teacherId = cell(0),
                                fullName = cell(1),
                                email = cell(2),
                                phone = cell(3),
                                specialization = cell(4),
                                sourceRowNumber = rowIndex + 1
                            )
                        )
                    }
                }
            } finally {
                workbook.close()
            }
        } catch (e: Exception) {
            throw IllegalArgumentException(
                "Could not read the spreadsheet. Select a valid Excel file and try again.",
                e
            )
        } finally {
            inputStream.close()
        }
        return rows
    }
}
