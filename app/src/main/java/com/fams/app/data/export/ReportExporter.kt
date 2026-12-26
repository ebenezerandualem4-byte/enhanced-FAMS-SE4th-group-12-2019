package com.fams.app.data.export

import com.fams.app.domain.analytics.AcademicAnalytics
import com.fams.app.domain.model.AttendanceRecord
import com.fams.app.domain.model.Grade
import com.fams.app.domain.model.PlacementApplication
import com.fams.app.domain.model.PlacementCycle
import com.fams.app.domain.model.Subject
import com.fams.app.domain.model.User
import com.itextpdf.text.BaseColor
import com.itextpdf.text.Document
import com.itextpdf.text.Element
import com.itextpdf.text.Font
import com.itextpdf.text.PageSize
import com.itextpdf.text.Paragraph
import com.itextpdf.text.Phrase
import com.itextpdf.text.pdf.PdfPCell
import com.itextpdf.text.pdf.PdfPTable
import com.itextpdf.text.pdf.PdfWriter
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Generates PDF (iTextG) and Excel .xlsx (Apache POI) academic reports.
 */
object ReportExporter {

    private val titleFont = Font(Font.FontFamily.HELVETICA, 16f, Font.BOLD, BaseColor(25, 55, 109))
    private val sectionFont = Font(Font.FontFamily.HELVETICA, 12f, Font.BOLD, BaseColor.BLACK)
    private val bodyFont = Font(Font.FontFamily.HELVETICA, 10f, Font.NORMAL, BaseColor.DARK_GRAY)
    private val headerFont = Font(Font.FontFamily.HELVETICA, 10f, Font.BOLD, BaseColor.WHITE)
    private val headerBg = BaseColor(33, 82, 155)

    private fun timestampText(): String =
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())

    fun exportStudentTranscriptPdf(
        outputStream: OutputStream,
        student: User?,
        grades: List<Grade>,
        attendance: List<AttendanceRecord>
    ) {
        val alert = AcademicAnalytics.evaluateStudentRisk(grades, attendance)
        val subjects = AcademicAnalytics.summarizeBySubject(grades, attendance)

        val document = Document(PageSize.A4, 36f, 36f, 36f, 36f)
        PdfWriter.getInstance(document, outputStream)
        document.open()

        document.add(Paragraph("FAMS — Student Academic Transcript", titleFont))
        document.add(Paragraph("Generated: ${timestampText()}", bodyFont))
        document.add(Paragraph(" "))

        document.add(Paragraph("Student: ${student?.fullName ?: "Student"}", sectionFont))
        if (!student?.email.isNullOrBlank()) {
            document.add(Paragraph("Email: ${student?.email}", bodyFont))
        }
        val gpaText = alert.gpa?.let { String.format(Locale.US, "%.2f / 4.00", it) } ?: "N/A"
        val attText = alert.overallAttendanceRate?.let { "${it.toInt()}%" } ?: "N/A"
        document.add(Paragraph("GPA: $gpaText   |   Standing: ${alert.standing.label}   |   Attendance: $attText", bodyFont))
        document.add(Paragraph(" "))

        document.add(Paragraph("Subject Performance", sectionFont))
        document.add(Paragraph(" "))

        val table = PdfPTable(floatArrayOf(3.2f, 1.3f, 1.3f, 2.2f)).apply {
            widthPercentage = 100f
        }
        addHeaderRow(table, listOf("Subject", "Letter", "Score", "Attendance"))

        if (subjects.isEmpty()) {
            val emptyCell = PdfPCell(Phrase("No grades or attendance recorded yet.", bodyFont)).apply {
                colspan = 4
                setPadding(8f)
            }
            table.addCell(emptyCell)
        } else {
            subjects.forEach { subj ->
                val grade = subj.latestGrade
                val letter = grade?.let {
                    it.letterGrade.ifBlank { AcademicAnalytics.scoreToLetter(it.value) }
                } ?: "--"
                val score = grade?.let { "${it.value.toInt()}%" } ?: "--"
                val att = subj.attendanceRate?.let {
                    "${it.toInt()}% (${subj.attendedCount}/${subj.totalSessions})"
                } ?: "--"
                addBodyRow(table, listOf(subj.subjectName, letter, score, att))
            }
        }

        document.add(table)
        document.close()
    }

    fun exportAttendancePdf(
        outputStream: OutputStream,
        sectionLabel: String,
        dateLabel: String,
        records: List<AttendanceRecord>
    ) {
        val rate = AcademicAnalytics.calculateAttendanceRate(records)
        val summaries = AcademicAnalytics.summarizeStudentAttendanceRisk(records)
        val atRisk = summaries.filter { it.isAtRisk }

        val document = Document(PageSize.A4, 36f, 36f, 36f, 36f)
        PdfWriter.getInstance(document, outputStream)
        document.open()

        document.add(Paragraph("FAMS — Attendance Monitoring Report", titleFont))
        document.add(Paragraph("Generated: ${timestampText()}", bodyFont))
        document.add(Paragraph("Section: $sectionLabel   |   Date Filter: ${dateLabel.ifBlank { "All Dates" }}", bodyFont))
        document.add(Paragraph("Total Records: ${records.size}   |   Overall Rate: ${rate.toInt()}%   |   At-Risk (<75%): ${atRisk.size}", bodyFont))
        document.add(Paragraph(" "))

        document.add(Paragraph("Per-Student Attendance Summary", sectionFont))
        document.add(Paragraph(" "))

        val summaryTable = PdfPTable(floatArrayOf(3f, 1.5f, 1.5f, 1.5f)).apply {
            widthPercentage = 100f
        }
        addHeaderRow(summaryTable, listOf("Student", "Present/Total", "Rate", "Status"))
        if (summaries.isEmpty()) {
            val emptyCell = PdfPCell(Phrase("No attendance records found.", bodyFont)).apply {
                colspan = 4
                setPadding(8f)
            }
            summaryTable.addCell(emptyCell)
        } else {
            summaries.forEach { s ->
                addBodyRow(
                    summaryTable,
                    listOf(
                        s.studentName,
                        "${s.presentCount}/${s.totalSessions}",
                        "${s.attendanceRate.toInt()}%",
                        if (s.isAtRisk) "At-Risk" else "OK"
                    )
                )
            }
        }
        document.add(summaryTable)

        document.add(Paragraph(" "))
        document.add(Paragraph("Detailed Attendance Records", sectionFont))
        document.add(Paragraph(" "))

        val detailTable = PdfPTable(floatArrayOf(1.5f, 2.5f, 1.2f, 1.2f, 1.2f, 2.4f)).apply {
            widthPercentage = 100f
        }
        addHeaderRow(detailTable, listOf("Date", "Student", "Status", "Start", "End", "Justification"))

        if (records.isEmpty()) {
            val emptyCell = PdfPCell(Phrase("No detailed records found.", bodyFont)).apply {
                colspan = 6
                setPadding(8f)
            }
            detailTable.addCell(emptyCell)
        } else {
            records.forEach { r ->
                addBodyRow(
                    detailTable,
                    listOf(
                        r.date,
                        r.studentName,
                        r.status.value,
                        r.startTime.ifBlank { "--" },
                        r.endTime.ifBlank { "--" },
                        r.rescheduleReason ?: "--"
                    )
                )
            }
        }
        document.add(detailTable)
        document.close()
    }

    fun exportAttendanceExcel(
        outputStream: OutputStream,
        sectionLabel: String,
        dateLabel: String,
        records: List<AttendanceRecord>
    ) {
        val workbook = XSSFWorkbook()
        try {
            val summarySheet = workbook.createSheet("Summary")
            val metaRow = summarySheet.createRow(0)
            metaRow.createCell(0).setCellValue("Section: $sectionLabel")
            metaRow.createCell(1).setCellValue("Date: ${dateLabel.ifBlank { "All" }}")
            metaRow.createCell(2).setCellValue("Generated: ${timestampText()}")

            val sumHeader = summarySheet.createRow(2)
            listOf("Student", "Section", "Present", "Total Sessions", "Rate %", "Status")
                .forEachIndexed { idx, title -> sumHeader.createCell(idx).setCellValue(title) }

            val summaries = AcademicAnalytics.summarizeStudentAttendanceRisk(records)
            summaries.forEachIndexed { index, s ->
                val row = summarySheet.createRow(index + 3)
                row.createCell(0).setCellValue(s.studentName)
                row.createCell(1).setCellValue(s.sectionId)
                row.createCell(2).setCellValue(s.presentCount.toDouble())
                row.createCell(3).setCellValue(s.totalSessions.toDouble())
                row.createCell(4).setCellValue(s.attendanceRate.toDouble())
                row.createCell(5).setCellValue(if (s.isAtRisk) "At-Risk (<75%)" else "OK")
            }

            val detailSheet = workbook.createSheet("Records")
            val detHeader = detailSheet.createRow(0)
            listOf("Date", "Student", "Section", "Subject", "Status", "Start Time", "End Time", "Reschedule Reason")
                .forEachIndexed { idx, title -> detHeader.createCell(idx).setCellValue(title) }

            records.forEachIndexed { index, r ->
                val row = detailSheet.createRow(index + 1)
                row.createCell(0).setCellValue(r.date)
                row.createCell(1).setCellValue(r.studentName)
                row.createCell(2).setCellValue(r.sectionId)
                row.createCell(3).setCellValue(r.subjectName)
                row.createCell(4).setCellValue(r.status.value)
                row.createCell(5).setCellValue(r.startTime)
                row.createCell(6).setCellValue(r.endTime)
                row.createCell(7).setCellValue(r.rescheduleReason ?: "")
            }

            setContentBasedColumnWidths(summarySheet)
            setContentBasedColumnWidths(detailSheet)
            workbook.write(outputStream)
        } finally {
            workbook.close()
        }
    }

    /**
     * Generates an Excel (.xlsx) workbook for department student distribution.
     * When [departmentFilter] is non-null, exports only students placed in that department;
     * when null, creates a Summary sheet plus one sheet per assigned department.
     */
    fun exportDepartmentDistributionExcel(
        outputStream: OutputStream,
        cycle: PlacementCycle,
        applications: List<PlacementApplication>,
        usersById: Map<String, User>,
        departmentFilter: String? = null
    ) {
        val workbook = XSSFWorkbook()
        try {
            val placedApps = applications
                .filter { it.assignedOption.isNotBlank() }
                .let { list ->
                    if (departmentFilter != null) {
                        list.filter { it.assignedOption.equals(departmentFilter, ignoreCase = true) }
                    } else list
                }

            val grouped = placedApps.groupBy { it.assignedOption }
                .toSortedMap(String.CASE_INSENSITIVE_ORDER)

            if (departmentFilter == null) {
                val summary = workbook.createSheet("Summary")
                val meta = summary.createRow(0)
                meta.createCell(0).setCellValue("Cycle: ${cycle.title}")
                meta.createCell(1).setCellValue("Stage: ${cycle.stage.label}")
                meta.createCell(2).setCellValue("Generated: ${timestampText()}")

                val header = summary.createRow(2)
                listOf("Department / Stream", "Parent Track", "Quota", "Placed Students", "Lowest Composite %")
                    .forEachIndexed { i, t -> header.createCell(i).setCellValue(t) }

                val optionsByName = cycle.options.associateBy { it.streamName.lowercase() }
                grouped.entries.forEachIndexed { idx, (dept, deptApps) ->
                    val opt = optionsByName[dept.lowercase()]
                    val requiresCoc = opt?.requiresCoc == true
                    val minScore = deptApps.minOfOrNull {
                        if (requiresCoc) (it.academicMark * 0.5) + ((it.cocScore ?: 0.0) * 0.5) else it.academicMark
                    }
                    val row = summary.createRow(idx + 3)
                    row.createCell(0).setCellValue(dept)
                    row.createCell(1).setCellValue(opt?.parentTrack?.label ?: "")
                    row.createCell(2).setCellValue(opt?.quota?.toString() ?: "Unlimited")
                    row.createCell(3).setCellValue(deptApps.size.toDouble())
                    row.createCell(4).setCellValue(minScore?.let { String.format("%.1f", it) } ?: "--")
                }
            }

            val usedSheetNames = mutableSetOf<String>()
            val targets = if (departmentFilter != null) {
                mapOf(departmentFilter to (grouped[departmentFilter] ?: placedApps))
            } else grouped

            targets.forEach { (deptName, deptApps) ->
                val rawName = deptName.replace(Regex("[\\\\/?*\\[\\]:]"), " ").trim().ifBlank { "Department" }
                var sheetName = rawName.take(31)
                var suffix = 2
                while (!usedSheetNames.add(sheetName)) {
                    val s = " $suffix"
                    sheetName = rawName.take(31 - s.length) + s
                    suffix++
                }

                val sheet = workbook.createSheet(sheetName)
                val meta = sheet.createRow(0)
                meta.createCell(0).setCellValue("Department: $deptName")
                meta.createCell(1).setCellValue("Cycle: ${cycle.title}")
                meta.createCell(2).setCellValue("Total Students: ${deptApps.size}")
                meta.createCell(3).setCellValue("Generated: ${timestampText()}")

                val header = sheet.createRow(2)
                listOf(
                    "No.",
                    "Student ID",
                    "Full Name",
                    "Email",
                    "Phone",
                    "Track",
                    "Academic Mark %",
                    "COC Score %",
                    "Composite %",
                    "Choice Rank",
                    "Assigned Department"
                ).forEachIndexed { idx, title -> header.createCell(idx).setCellValue(title) }

                val requiresCoc = cycle.options.firstOrNull {
                    it.streamName.equals(deptName, ignoreCase = true)
                }?.requiresCoc == true

                val sorted = deptApps.sortedByDescending {
                    if (requiresCoc) (it.academicMark * 0.5) + ((it.cocScore ?: 0.0) * 0.5) else it.academicMark
                }

                sorted.forEachIndexed { idx, app ->
                    val user = usersById[app.studentId]
                    val composite = if (requiresCoc) {
                        (app.academicMark * 0.5) + ((app.cocScore ?: 0.0) * 0.5)
                    } else app.academicMark
                    val choiceIdx = app.rankedChoices.indexOfFirst {
                        it.equals(deptName, ignoreCase = true)
                    }
                    val choiceLabel = if (choiceIdx >= 0) "Choice #${choiceIdx + 1}" else "Auto-Assigned"

                    val row = sheet.createRow(idx + 3)
                    row.createCell(0).setCellValue((idx + 1).toDouble())
                    row.createCell(1).setCellValue(app.studentNumber.ifBlank { user?.studentId ?: "" })
                    row.createCell(2).setCellValue(app.studentName.ifBlank { user?.fullName ?: "" })
                    row.createCell(3).setCellValue(user?.email ?: "")
                    row.createCell(4).setCellValue(user?.phone ?: "")
                    row.createCell(5).setCellValue(app.parentTrack.label)
                    row.createCell(6).setCellValue(String.format("%.1f", app.academicMark))
                    row.createCell(7).setCellValue(app.cocScore?.let { String.format("%.1f", it) } ?: "--")
                    row.createCell(8).setCellValue(String.format("%.1f", composite))
                    row.createCell(9).setCellValue(choiceLabel)
                    row.createCell(10).setCellValue(app.assignedOption)
                }
                setContentBasedColumnWidths(sheet)
            }

            if (departmentFilter == null) {
                setContentBasedColumnWidths(workbook.getSheet("Summary"))
            }
            workbook.write(outputStream)
        } finally {
            workbook.close()
        }
    }

    private fun setContentBasedColumnWidths(sheet: org.apache.poi.ss.usermodel.Sheet) {
        val columnCount = (0..sheet.lastRowNum)
            .mapNotNull { sheet.getRow(it)?.lastCellNum?.toInt() }
            .maxOrNull() ?: return

        for (columnIndex in 0 until columnCount) {
            val contentWidth = (0..sheet.lastRowNum)
                .mapNotNull { rowIndex ->
                    sheet.getRow(rowIndex)?.getCell(columnIndex)?.toString()?.length
                }
                .maxOrNull() ?: 0
            val width = (contentWidth + 2).coerceIn(MIN_COLUMN_WIDTH, MAX_COLUMN_WIDTH)
            sheet.setColumnWidth(columnIndex, width * 256)
        }
    }

    private const val MIN_COLUMN_WIDTH = 10
    private const val MAX_COLUMN_WIDTH = 50

    /**
     * Generates a standardized PDF Course Registration Slip for a student.
     */
    fun exportRegistrationSlipPdf(
        outputStream: OutputStream,
        studentName: String,
        studentIdNumber: String,
        email: String,
        academicYear: String,
        semesterName: String,
        streamOrDepartment: String,
        sectionName: String,
        courses: List<Subject>
    ) {
        val document = Document(PageSize.A4, 36f, 36f, 36f, 36f)
        PdfWriter.getInstance(document, outputStream)
        document.open()

        val universityPara = Paragraph("DEBRE BIRHAN UNIVERSITY", titleFont).apply {
            alignment = Element.ALIGN_CENTER
        }
        document.add(universityPara)
        document.add(
            Paragraph("FRESHMAN ACADEMIC MANAGEMENT SYSTEM (FAMS)", bodyFont).apply {
                alignment = Element.ALIGN_CENTER
            }
        )
        val slipBannerFont = Font(Font.FontFamily.HELVETICA, 11f, Font.BOLD, BaseColor(13, 71, 161))
        document.add(
            Paragraph("OFFICIAL COURSE REGISTRATION SLIP", slipBannerFont).apply {
                alignment = Element.ALIGN_CENTER
                spacingBefore = 6f
                spacingAfter = 14f
            }
        )

        val metaTable = PdfPTable(4).apply {
            widthPercentage = 100f
            setWidths(floatArrayOf(1.6f, 2.4f, 1.6f, 2.4f))
            spacingAfter = 14f
        }
        fun addMetaPair(label: String, value: String) {
            metaTable.addCell(PdfPCell(Phrase(label, bodyFont)).apply {
                backgroundColor = BaseColor(240, 244, 248)
                setPadding(6f)
            })
            metaTable.addCell(PdfPCell(Phrase(value.ifBlank { "N/A" }, bodyFont)).apply {
                setPadding(6f)
            })
        }
        addMetaPair("Student Name", studentName)
        addMetaPair("Student ID", studentIdNumber)
        addMetaPair("Academic Year", academicYear)
        addMetaPair("Semester / Term", semesterName)
        addMetaPair("Stream / Dept", streamOrDepartment)
        addMetaPair("Assigned Section", sectionName)
        addMetaPair("Email", email)
        addMetaPair("Issued On", timestampText())
        document.add(metaTable)

        document.add(Paragraph("Registered Courses", sectionFont).apply { spacingAfter = 6f })
        val courseTable = PdfPTable(4).apply {
            widthPercentage = 100f
            setWidths(floatArrayOf(0.8f, 1.8f, 4.2f, 1.4f))
        }
        addHeaderRow(courseTable, listOf("No.", "Course Code", "Course Title", "Credit Hrs"))
        val totalCredits = courses.sumOf { it.creditHours }
        if (courses.isEmpty()) {
            val emptyCell = PdfPCell(Phrase("No courses assigned to this stream/section yet.", bodyFont)).apply {
                colspan = 4
                setPadding(8f)
            }
            courseTable.addCell(emptyCell)
        } else {
            courses.forEachIndexed { idx, subj ->
                addBodyRow(
                    courseTable,
                    listOf(
                        (idx + 1).toString(),
                        subj.code.ifBlank { "-" },
                        subj.name,
                        subj.creditHours.toString()
                    )
                )
            }
        }
        val summaryLabel = PdfPCell(
            Phrase("Total Registered Courses: ${courses.size}", bodyFont)
        ).apply {
            colspan = 3
            backgroundColor = BaseColor(240, 244, 248)
            setPadding(7f)
        }
        val overloadTag = if (totalCredits > 35) " (Overload)" else ""
        val summaryCredits = PdfPCell(
            Phrase("$totalCredits cr$overloadTag", bodyFont)
        ).apply {
            backgroundColor = BaseColor(240, 244, 248)
            setPadding(7f)
        }
        courseTable.addCell(summaryLabel)
        courseTable.addCell(summaryCredits)
        document.add(courseTable)

        val sigTable = PdfPTable(2).apply {
            widthPercentage = 100f
            spacingBefore = 28f
        }
        sigTable.addCell(PdfPCell(Phrase("Student Signature: _________________________", bodyFont)).apply {
            border = PdfPCell.NO_BORDER
            setPaddingTop(10f)
        })
        sigTable.addCell(PdfPCell(Phrase("Coordinator / Registrar: ____________________", bodyFont)).apply {
            border = PdfPCell.NO_BORDER
            setPaddingTop(10f)
        })
        document.add(sigTable)

        document.close()
    }

    private fun addHeaderRow(table: PdfPTable, headers: List<String>) {
        headers.forEach { text ->
            val cell = PdfPCell(Phrase(text, headerFont)).apply {
                backgroundColor = headerBg
                horizontalAlignment = Element.ALIGN_LEFT
                setPadding(6f)
            }
            table.addCell(cell)
        }
    }

    private fun addBodyRow(table: PdfPTable, values: List<String>) {
        values.forEach { text ->
            val cell = PdfPCell(Phrase(text, bodyFont)).apply {
                setPadding(6f)
            }
            table.addCell(cell)
        }
    }
}
