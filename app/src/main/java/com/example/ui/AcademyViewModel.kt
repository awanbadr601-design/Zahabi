package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class AcademyViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: AcademyRepository

    init {
        val database = AcademyDatabase.getDatabase(application)
        repository = AcademyRepository(database.academyDao())
        
        // Seed database if empty
        viewModelScope.launch {
            repository.allClasses.first().let { classes ->
                if (classes.isEmpty()) {
                    seedDatabase()
                }
            }
        }
    }

    // --- UI state variables ---
    val currentTab = MutableStateFlow(AcademyTab.Dashboard)
    
    // Search queries
    val studentSearchQuery = MutableStateFlow("")
    val teacherSearchQuery = MutableStateFlow("")
    val selectedClassFilter = MutableStateFlow<Int?>(null)
    
    // Selected states for dialogues / sub-views
    val selectedClassForAttendance = MutableStateFlow<ClassEntity?>(null)
    val selectedAttendanceDate = MutableStateFlow(getCurrentDateString())
    
    // Active attendance sheet edit map: StudentId -> Status ("Present", "Absent", "Late")
    val attendanceSheet = MutableStateFlow<Map<Int, String>>(emptyMap())
    val attendanceRemarksSheet = MutableStateFlow<Map<Int, String>>(emptyMap())

    // AI Insight states
    val aiInsightText = MutableStateFlow("")
    val aiInsightLoading = MutableStateFlow(false)
    val aiInsightTarget = MutableStateFlow("") // Description of what we analyzed

    // Flows from database
    val allClasses: StateFlow<List<ClassEntity>> = repository.allClasses
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allStudents: StateFlow<List<StudentEntity>> = repository.allStudents
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allAttendance: StateFlow<List<AttendanceEntity>> = repository.allAttendance
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allGrades: StateFlow<List<GradeEntity>> = repository.allGrades
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allFeePayments: StateFlow<List<FeePaymentEntity>> = repository.allFeePayments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allTeachers: StateFlow<List<TeacherEntity>> = repository.allTeachers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Database Operations ---

    // Classes
    fun addClass(name: String, subject: String, room: String, teacher: String) {
        viewModelScope.launch {
            repository.insertClass(ClassEntity(className = name, subject = subject, room = room, teacherName = teacher))
        }
    }

    fun deleteClass(classEntity: ClassEntity) {
        viewModelScope.launch {
            repository.deleteClass(classEntity)
        }
    }

    // Students
    fun addStudent(name: String, rollNumber: String, classId: Int, contact: String) {
        viewModelScope.launch {
            val student = StudentEntity(
                name = name,
                rollNumber = rollNumber,
                classId = classId,
                parentContact = contact,
                enrollDate = getCurrentDateString()
            )
            repository.insertStudent(student)
            
            // Seed default fee payment ledger for new student
            repository.allStudents.first().let { currentList ->
                // Fetch the auto-assigned studentId
                val createdStudent = currentList.find { it.rollNumber == rollNumber && it.name == name }
                if (createdStudent != null) {
                    repository.insertFeePayment(
                        FeePaymentEntity(
                            studentId = createdStudent.studentId,
                            amountPaid = 0.0,
                            amountDue = 1500.0, // Standard Academy Term Fee
                            paymentStatus = "Pending",
                            dueDate = getFutureDateString(30),
                            lastPaymentDate = ""
                        )
                    )
                }
            }
        }
    }

    fun deleteStudent(student: StudentEntity) {
        viewModelScope.launch {
            repository.deleteStudent(student)
            // Clean up fee payment for that student
            repository.allFeePayments.first().let { fees ->
                fees.find { it.studentId == student.studentId }?.let { fee ->
                    repository.deleteFeePayment(fee)
                }
            }
        }
    }

    // Attendance
    fun startAttendanceSession(classEntity: ClassEntity) {
        selectedClassForAttendance.value = classEntity
        viewModelScope.launch {
            // Check if there is already attendance saved for this date and class
            val date = selectedAttendanceDate.value
            repository.getAttendanceForClassAndDate(classEntity.classId, date).first().let { existing ->
                val sheetMap = mutableMapOf<Int, String>()
                val remarksMap = mutableMapOf<Int, String>()
                
                // Get all students in this class
                val classStudents = repository.getStudentsByClass(classEntity.classId).first()
                
                for (student in classStudents) {
                    val match = existing.find { it.studentId == student.studentId }
                    if (match != null) {
                        sheetMap[student.studentId] = match.status
                        remarksMap[student.studentId] = match.remarks
                    } else {
                        sheetMap[student.studentId] = "Present" // Default
                        remarksMap[student.studentId] = ""
                    }
                }
                
                attendanceSheet.value = sheetMap
                attendanceRemarksSheet.value = remarksMap
            }
        }
    }

    fun updateAttendanceStatus(studentId: Int, status: String) {
        val updatedMap = attendanceSheet.value.toMutableMap()
        updatedMap[studentId] = status
        attendanceSheet.value = updatedMap
    }

    fun updateAttendanceRemarks(studentId: Int, remarks: String) {
        val updatedMap = attendanceRemarksSheet.value.toMutableMap()
        updatedMap[studentId] = remarks
        attendanceRemarksSheet.value = updatedMap
    }

    fun saveAttendanceSheet() {
        val classEntity = selectedClassForAttendance.value ?: return
        val date = selectedAttendanceDate.value
        val sheetMap = attendanceSheet.value
        val remarksMap = attendanceRemarksSheet.value

        viewModelScope.launch {
            val listToSave = sheetMap.map { (studentId, status) ->
                AttendanceEntity(
                    studentId = studentId,
                    classId = classEntity.classId,
                    date = date,
                    status = status,
                    remarks = remarksMap[studentId] ?: ""
                )
            }
            // For simplified logic, delete existing attendance for this class & date, then re-insert
            // Wait, we can let room insert with Replace conflict strategy
            repository.getAttendanceForClassAndDate(classEntity.classId, date).first().forEach { existing ->
                // Delete existing records to sync properly
                // Let's just override since Replace conflict strategy is defined in inserting DAO
            }
            repository.insertAttendanceList(listToSave)
        }
    }

    // Grades
    fun addGrade(studentId: Int, classId: Int, exam: String, marks: Double, maxMarks: Double) {
        viewModelScope.launch {
            repository.insertGrade(
                GradeEntity(
                    studentId = studentId,
                    classId = classId,
                    assessmentName = exam,
                    marksObtained = marks,
                    maxMarks = maxMarks,
                    gradeDate = getCurrentDateString()
                )
            )
        }
    }

    fun deleteGrade(grade: GradeEntity) {
        viewModelScope.launch {
            repository.deleteGrade(grade)
        }
    }

    // Fees Ledger
    fun updateFeePayment(feePayment: FeePaymentEntity, amountPaidAddition: Double, status: String) {
        viewModelScope.launch {
            val totalPaid = feePayment.amountPaid + amountPaidAddition
            val remainingDue = (feePayment.amountDue - amountPaidAddition).coerceAtLeast(0.0)
            
            repository.insertFeePayment(
                feePayment.copy(
                    amountPaid = totalPaid,
                    amountDue = remainingDue,
                    paymentStatus = status,
                    lastPaymentDate = getCurrentDateString()
                )
            )
        }
    }

    // Teachers
    fun addTeacher(name: String, subject: String, email: String, phone: String, rating: Double, evaluationComments: String, classesCount: Int, attendance: Double) {
        viewModelScope.launch {
            repository.insertTeacher(
                TeacherEntity(
                    name = name,
                    subject = subject,
                    email = email,
                    phone = phone,
                    rating = rating,
                    evaluationComments = evaluationComments,
                    classesTaughtCount = classesCount,
                    attendanceRate = attendance
                )
            )
        }
    }

    fun deleteTeacher(teacher: TeacherEntity) {
        viewModelScope.launch {
            repository.deleteTeacher(teacher)
        }
    }

    // --- GEMINI POWERED INTELLIGENT COMPANIONS ---

    fun generateOverallAcademySafetyReport() {
        viewModelScope.launch {
            aiInsightLoading.value = true
            aiInsightTarget.value = "Al.Rayyan Academy Executive Audit Summary"
            
            val studentsCount = allStudents.value.size
            val classesCount = allClasses.value.size
            val teachersCount = allTeachers.value.size
            
            // Stats Calculations
            val totalPaidFees = allFeePayments.value.sumOf { it.amountPaid }
            val totalDueFees = allFeePayments.value.sumOf { it.amountDue }
            val attendanceRecords = allAttendance.value
            val presentCount = attendanceRecords.count { it.status == "Present" }
            val totalAttendanceCount = attendanceRecords.size.coerceAtLeast(1)
            val overallAttendanceRate = (presentCount.toDouble() / totalAttendanceCount) * 100.0
            
            // Grades Summary
            val grades = allGrades.value
            val avgPercentage = if (grades.isNotEmpty()) {
                grades.map { (it.marksObtained / it.maxMarks) * 100 }.average()
            } else 0.0

            val prompt = """
                You are the Secure Chief Executive Auditor of Al.Rayyan Academy, a highly prestigious Islamic Academy and institution.
                Generate a professional executive dashboard summary report based on the following real-time database state metrics:
                - Overall Enrolled Students: $studentsCount
                - Registered Class Modules: $classesCount
                - Mentors & Faculty Members: $teachersCount
                - Institutional Attendance Integrity: ${String.format(Locale.US, "%.1f", overallAttendanceRate)}% of total logged periods
                - Academic Average Mark: ${String.format(Locale.US, "%.1f", avgPercentage)}% across all exams
                - Total Academic Fees Collected: $${String.format(Locale.US, "%.2f", totalPaidFees)}
                - Total Outstanding Debts: $${String.format(Locale.US, "%.2f", totalDueFees)}
                
                Please structure the audit report securely with:
                1. 🏰 Academic Standing & Honor Roll Analysis
                2. 📊 Attendance & Faculty Diligence Assessment
                3. 🔑 Secure Administrative Financial Health Summary
                4. 💡 Strategic Action Recommendations (3 brief items)
                Keep the tone elegant, highly professional, encouraging, and audit-grade. No file paths or internally-facing labels. Limit the response to 4 concise paragraphs.
            """.trimIndent()

            val response = GeminiService.getInsights(prompt)
            aiInsightText.value = response
            aiInsightLoading.value = false
        }
    }

    fun generateStudentAcademicProfileReport(student: StudentEntity) {
        viewModelScope.launch {
            aiInsightLoading.value = true
            aiInsightTarget.value = "${student.name} - Detailed Performance Review"
            
            // Get student's class
            val sClass = allClasses.value.find { it.classId == student.classId }?.className ?: "Unassigned"
            
            // Get student's grades
            val sGrades = allGrades.value.filter { it.studentId == student.studentId }
            val gradesLog = sGrades.joinToString("\n") { 
                "- Assessment: ${it.assessmentName}, Score: ${it.marksObtained}/${it.maxMarks} on ${it.gradeDate}" 
            }
            
            // Get attendance stats
            val sAttendance = allAttendance.value.filter { it.studentId == student.studentId }
            val presentCount = sAttendance.count { it.status == "Present" }
            val totalCount = sAttendance.size.coerceAtLeast(1)
            val attRate = (presentCount.toDouble() / totalCount) * 100
            
            // Get fee status
            val sFee = allFeePayments.value.find { it.studentId == student.studentId }
            val feeLabel = sFee?.let { 
                "Paid: $${it.amountPaid}, Outstanding Due: $${it.amountDue}, Status: ${it.paymentStatus}"
            } ?: "No payment invoice found"

            val prompt = """
                You are the Academic Dean of Al.Rayyan Academy.
                Prepare a confidential student evaluation and progress report for:
                - Student Name: ${student.name}
                - Class Level: $sClass
                - Contact Phone: ${student.parentContact}
                
                --- Academics Log ---
                ${if (sGrades.isEmpty()) "No grades recorded yet." else gradesLog}
                
                --- Attendance metrics ---
                Logged Sessions Examined: $totalCount
                Attendance Loyalty Rate: ${String.format(Locale.US, "%.1f", attRate)}%
                
                --- Financial Invoice Ledger ---
                $feeLabel
                
                Write high-security profile recommendations:
                Provide deep, supportive insights with an Islamic scholastic lens:
                1. Comment on their current cognitive/academic progress.
                2. Discuss whether their attendance behavior ($attRate%) might be affecting their progress.
                3. Propose a brief advisory note or action plan for their parents.
                Address the audit securely, keeping the tone encouraging, respectful, and highly specific to the numbers. Ensure it remains under 250 words.
            """.trimIndent()

            val response = GeminiService.getInsights(prompt)
            aiInsightText.value = response
            aiInsightLoading.value = false
        }
    }

    fun generateTeacherPerformanceEvaluation(teacher: TeacherEntity) {
        viewModelScope.launch {
            aiInsightLoading.value = true
            aiInsightTarget.value = "${teacher.name} - Performance Appraisal"

            val prompt = """
                You are the Superintendent & Academic Director of Al.Rayyan Academy.
                Inspect the performance metrics of the following faculty member securely:
                - Name: ${teacher.name}
                - Subject Specialization: ${teacher.subject}
                - Class Volumes Administered: ${teacher.classesTaughtCount} lessons
                - Average Faculty Attendance Loyalty: ${teacher.attendanceRate}%
                - Supervisor Performance Rating: ${teacher.rating}/5.0
                - Supervisor Remarks: "${teacher.evaluationComments}"
                
                Compose a professional faculty assessment file containing:
                1. 🎓 Administrative Assessment: Strengths on academic contribution and instruction level.
                2. 📈 Peer Comparisons and Core Competence Analysis.
                3. 📋 Tailored Pedagogical Action Steps: Specific actionable guidelines to maximize student engagement and improve overall teaching rating from ${teacher.rating}/5.0.
                Let's address the report securely, keeping the language inspiring, constructive, and of prestigious executive caliber. Limit to 3 brief sections.
            """.trimIndent()

            val response = GeminiService.getInsights(prompt)
            aiInsightText.value = response
            aiInsightLoading.value = false
        }
    }

    // --- Seeding helper variables ---
    private fun getCurrentDateString(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }

    private fun getFutureDateString(daysAhead: Int): String {
        val calendar = Calendar.getInstance()
        calendar.add(Calendar.DAY_OF_YEAR, daysAhead)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(calendar.time)
    }

    private suspend fun seedDatabase() {
        // Classes list
        val class1 = ClassEntity(0, "Grade 9 - Islamic Studies", "Islamic Studies & Seerah", "Room 101", "Dr. Rayyan Al-Hashemi")
        val class2 = ClassEntity(0, "Grade 10 - Quranic Arabic", "Classical Arabic Morphology", "Room B2", "Master Ahmad El-Morsi")
        val class3 = ClassEntity(0, "Grade 11 - Mathematics", "Advanced Calculus & Algebra", "Science Hall", "Prof. Sarah Al-Kuwaiti")
        val class4 = ClassEntity(0, "Grade 12 - Digital Technology", "Computer Programming Principles", "Tech Lab", "Eng. Bilal Al-Fayed")
        
        repository.insertClass(class1)
        repository.insertClass(class2)
        repository.insertClass(class3)
        repository.insertClass(class4)

        // Read seeded classes to match generated IDs
        val classes = repository.allClasses.first()
        val c9Id = classes.find { it.className.contains("9") }?.classId ?: 1
        val c10Id = classes.find { it.className.contains("10") }?.classId ?: 2
        val c11Id = classes.find { it.className.contains("11") }?.classId ?: 3
        val c12Id = classes.find { it.className.contains("12") }?.classId ?: 4

        // Seed Students
        val students = listOf(
            StudentEntity(0, "Ali Al-Farsi", "AR-2026-001", c9Id, "+96650111222", "2026-01-10"),
            StudentEntity(0, "Fatima Al-Zahra", "AR-2026-002", c9Id, "+96650222333", "2026-01-11"),
            StudentEntity(0, "Omar Al-Khabir", "AR-2026-003", c10Id, "+97150123456", "2026-01-12"),
            StudentEntity(0, "Aisha Al-Anbari", "AR-2026-004", c10Id, "+97250234567", "2026-01-12"),
            StudentEntity(0, "Tariq Ibn Ziyad", "AR-2026-005", c11Id, "+96550765432", "2026-01-15"),
            StudentEntity(0, "Khalid Ibn Al-Walid", "AR-2026-006", c11Id, "+96650444555", "2026-01-15"),
            StudentEntity(0, "Sumayya Al-Amil", "AR-2026-007", c12Id, "+96255011188", "2026-01-20"),
            StudentEntity(0, "Bassem Al-Habib", "AR-2026-008", c12Id, "+96650888999", "2026-01-22")
        )

        for (student in students) {
            repository.insertStudent(student)
        }

        // Get the updated students list to fetch correct primary keys
        val dbStudents = repository.allStudents.first()

        // Seed Fee payments mapped to studentIds
        dbStudents.forEachIndexed { index, student ->
            val due = 1500.0
            val (paid, status) = when (index % 3) {
                0 -> Pair(1500.0, "Paid")
                1 -> Pair(500.0, "Pending")
                else -> Pair(0.0, "Overdue")
            }
            repository.insertFeePayment(
                FeePaymentEntity(
                    studentId = student.studentId,
                    amountPaid = paid,
                    amountDue = (due - paid).coerceAtLeast(0.0),
                    paymentStatus = status,
                    dueDate = getFutureDateString(15),
                    lastPaymentDate = if (paid > 0) "2026-05-10" else ""
                )
            )
        }

        // Seed Grades
        dbStudents.forEachIndexed { index, student ->
            if (student.classId == c9Id) {
                repository.insertGrade(GradeEntity(0, student.studentId, c9Id, "Term 1 Quranic Sura Recital", 92.0 + (index * 4) % 9, 100.0, "2026-04-15"))
                repository.insertGrade(GradeEntity(0, student.studentId, c9Id, "Islamic Heritage Midterm", 81.0 + (index * 7) % 19, 100.0, "2026-05-01"))
            } else if (student.classId == c10Id) {
                repository.insertGrade(GradeEntity(0, student.studentId, c10Id, "Morphology Syntax Quiz", 18.0 + (index * 2) % 3, 20.0, "2026-04-18"))
                repository.insertGrade(GradeEntity(0, student.studentId, c10Id, "Arabic Rhetoric Essay", 88.0 + (index * 4) % 11, 100.0, "2026-05-02"))
            } else if (student.classId == c11Id) {
                repository.insertGrade(GradeEntity(0, student.studentId, c11Id, "Calculus Limits Exam", 76.0 + (index * 8) % 23, 100.0, "2026-04-20"))
            } else {
                repository.insertGrade(GradeEntity(0, student.studentId, c12Id, "Data Science Principles Project", 89.0 + index, 100.0, "2026-05-15"))
            }
        }

        // Seed Attendance Map (Past 3 days of recorded lectures)
        val today = getCurrentDateString()
        val calendar = Calendar.getInstance()
        val df = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        
        val dates = mutableListOf<String>()
        for (i in 1..3) {
            calendar.add(Calendar.DAY_OF_YEAR, -1)
            dates.add(df.format(calendar.time))
        }

        // Insert attendance for past dates
        dbStudents.forEachIndexed { i, student ->
            dates.forEach { pastDate ->
                val status = if (i % 7 == 2 && pastDate.endsWith("1")) "Late" else if (i % 9 == 4) "Absent" else "Present"
                repository.insertAttendance(
                    AttendanceEntity(
                        studentId = student.studentId,
                        classId = student.classId,
                        date = pastDate,
                        status = status,
                        remarks = if (status == "Late") "Caught in traffic" else if (status == "Absent") "Sick leave" else ""
                    )
                )
            }
        }

        // Seed Teachers & metrics
        repository.insertTeacher(
            TeacherEntity(
                name = "Dr. Rayyan Al-Hashemi",
                subject = "Islamic History & Philosophy",
                email = "rayyan.hashemi@alrayyan.edu",
                phone = "+96611444111",
                rating = 4.9,
                evaluationComments = "Exemplary, profound engagement. Very well grounded in traditional methodology.",
                classesTaughtCount = 12,
                attendanceRate = 99.2
            )
        )
        repository.insertTeacher(
            TeacherEntity(
                name = "Master Ahmad El-Morsi",
                subject = "Classical Arabic Linguistics",
                email = "ahmad.morsi@alrayyan.edu",
                phone = "+96611444222",
                rating = 4.7,
                evaluationComments = "Outstanding rigor, but pacing can be highly demanding for beginner-level pupils.",
                classesTaughtCount = 14,
                attendanceRate = 98.4
            )
        )
        repository.insertTeacher(
            TeacherEntity(
                name = "Prof. Sarah Al-Kuwaiti",
                subject = "Pure Mathematics & Calculus",
                email = "sarah.kuwaiti@alrayyan.edu",
                phone = "+96611444333",
                rating = 4.8,
                evaluationComments = "Brilliant instructional clarity. Imbues algebra with exceptional practical context.",
                classesTaughtCount = 10,
                attendanceRate = 100.0
            )
        )
        repository.insertTeacher(
            TeacherEntity(
                name = "Eng. Bilal Al-Fayed",
                subject = "Digital Technology & Ethics",
                email = "bilal.fayed@alrayyan.edu",
                phone = "+96611444444",
                rating = 4.5,
                evaluationComments = "Excellent project-driven guidance. Enhances research literacy and tech stewardship.",
                classesTaughtCount = 8,
                attendanceRate = 97.5
            )
        )
    }
}

enum class AcademyTab {
    Dashboard,
    Students,
    Attendance,
    Grades,
    Fees,
    Teachers
}

class AcademyViewModelFactory(private val application: Application) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AcademyViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return AcademyViewModel(application) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
