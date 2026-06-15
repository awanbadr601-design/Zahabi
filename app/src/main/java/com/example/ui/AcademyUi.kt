package com.example.ui

import android.app.Application
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.*
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AcademyMainScreen() {
    val context = LocalContext.current
    val app = context.applicationContext as Application
    val viewModel: AcademyViewModel = viewModel(
        factory = AcademyViewModelFactory(app)
    )

    val currentTabState by viewModel.currentTab.collectAsStateWithLifecycle()
    val classes by viewModel.allClasses.collectAsStateWithLifecycle()
    val students by viewModel.allStudents.collectAsStateWithLifecycle()
    val teachers by viewModel.allTeachers.collectAsStateWithLifecycle()
    val grades by viewModel.allGrades.collectAsStateWithLifecycle()
    val fees by viewModel.allFeePayments.collectAsStateWithLifecycle()
    val attendanceLog by viewModel.allAttendance.collectAsStateWithLifecycle()

    // Dialog triggering states
    var showAddStudentDialog by remember { mutableStateOf(false) }
    var showAddClassDialog by remember { mutableStateOf(false) }
    var showAddGradeDialog by remember { mutableStateOf(false) }
    var showAddTeacherDialog by remember { mutableStateOf(false) }
    var showFeePaymentDialog by remember { mutableStateOf(false) }
    var selectedFeeEntryForPayment by remember { mutableStateOf<FeePaymentEntity?>(null) }
    var showAiAnalysisDialog by remember { mutableStateOf(false) }

    // Detail modal states
    var activeStudentViewDetail by remember { mutableStateOf<StudentEntity?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.School,
                            contentDescription = "Academy logo",
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Al.Rayyan Academy",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp
                                )
                            )
                            Text(
                                text = "Secure Institutional Management Slate",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = MaterialTheme.colorScheme.secondary,
                                    letterSpacing = 0.8.sp
                                )
                            )
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            viewModel.generateOverallAcademySafetyReport()
                            showAiAnalysisDialog = true
                        },
                        modifier = Modifier.testTag("ai_audit_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "Gemini Audit Analysis",
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier.testTag("academy_top_bar")
            )
        },
        bottomBar = {
            AcademyBottomNavigation(
                activeTab = currentTabState,
                onTabSelected = { 
                    viewModel.currentTab.value = it
                    activeStudentViewDetail = null // Close detail modal on tab switch
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            GlobalSearchBar(
                viewModel = viewModel,
                classes = classes,
                students = students,
                teachers = teachers,
                onStudentSelected = { s ->
                    viewModel.currentTab.value = AcademyTab.Students
                    activeStudentViewDetail = s
                },
                onTeacherSelected = { t ->
                    viewModel.currentTab.value = AcademyTab.Teachers
                    viewModel.teacherSearchQuery.value = t.name
                },
                onClassSelected = { c ->
                    viewModel.currentTab.value = AcademyTab.Students
                    viewModel.selectedClassFilter.value = c.classId
                    viewModel.studentSearchQuery.value = ""
                }
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
            when (currentTabState) {
                AcademyTab.Dashboard -> {
                    DashboardTab(
                        viewModel = viewModel,
                        classes = classes,
                        students = students,
                        teachers = teachers,
                        fees = fees,
                        attendanceLog = attendanceLog,
                        onTriggerAudit = {
                            viewModel.generateOverallAcademySafetyReport()
                            showAiAnalysisDialog = true
                        }
                    )
                }

                AcademyTab.Students -> {
                    if (activeStudentViewDetail != null) {
                        StudentDetailView(
                            student = activeStudentViewDetail!!,
                            viewModel = viewModel,
                            classes = classes,
                            grades = grades,
                            attendanceLog = attendanceLog,
                            fees = fees,
                            onBack = { activeStudentViewDetail = null },
                            onTriggerStudentAi = { s ->
                                viewModel.generateStudentAcademicProfileReport(s)
                                showAiAnalysisDialog = true
                            }
                        )
                    } else {
                        StudentsTab(
                            viewModel = viewModel,
                            students = students,
                            classes = classes,
                            onStudentClicked = { activeStudentViewDetail = it },
                            onAddStudentClick = { showAddStudentDialog = true },
                            onAddClassClick = { showAddClassDialog = true }
                        )
                    }
                }

                AcademyTab.Attendance -> {
                    AttendanceTab(
                        viewModel = viewModel,
                        classes = classes,
                        students = students
                    )
                }

                AcademyTab.Grades -> {
                    GradesTab(
                        viewModel = viewModel,
                        students = students,
                        classes = classes,
                        grades = grades,
                        onAddGradeClick = { showAddGradeDialog = true }
                    )
                }

                AcademyTab.Fees -> {
                    FeesTab(
                        viewModel = viewModel,
                        students = students,
                        fees = fees,
                        onRecordPaymentClick = {
                            selectedFeeEntryForPayment = it
                            showFeePaymentDialog = true
                        }
                    )
                }

                AcademyTab.Teachers -> {
                    TeachersTab(
                        viewModel = viewModel,
                        teachers = teachers,
                        onAddTeacherClick = { showAddTeacherDialog = true },
                        onTeacherAppraise = { t ->
                            viewModel.generateTeacherPerformanceEvaluation(t)
                            showAiAnalysisDialog = true
                        }
                    )
                }
            }

            // --- DIALOG MODALS ---

            if (showAddStudentDialog) {
                AddStudentDialog(
                    classes = classes,
                    onDismiss = { showAddStudentDialog = false },
                    onConfirm = { name, roll, classId, contact ->
                        viewModel.addStudent(name, roll, classId, contact)
                        showAddStudentDialog = false
                    }
                )
            }

            if (showAddClassDialog) {
                AddClassDialog(
                    onDismiss = { showAddClassDialog = false },
                    onConfirm = { name, subject, room, teacher ->
                        viewModel.addClass(name, subject, room, teacher)
                        showAddClassDialog = false
                    }
                )
            }

            if (showAddGradeDialog) {
                AddGradeDialog(
                    students = students,
                    classes = classes,
                    onDismiss = { showAddGradeDialog = false },
                    onConfirm = { studentId, classId, examName, marks, maxMarks ->
                        viewModel.addGrade(studentId, classId, examName, marks, maxMarks)
                        showAddGradeDialog = false
                    }
                )
            }

            if (showFeePaymentDialog && selectedFeeEntryForPayment != null) {
                RecordPaymentDialog(
                    feePayment = selectedFeeEntryForPayment!!,
                    studentName = students.find { it.studentId == selectedFeeEntryForPayment!!.studentId }?.name ?: "Unknown Student",
                    onDismiss = { 
                        showFeePaymentDialog = false
                        selectedFeeEntryForPayment = null
                    },
                    onConfirm = { paidAddition, status ->
                        viewModel.updateFeePayment(selectedFeeEntryForPayment!!, paidAddition, status)
                        showFeePaymentDialog = false
                        selectedFeeEntryForPayment = null
                    }
                )
            }

            if (showAddTeacherDialog) {
                AddTeacherDialog(
                    onDismiss = { showAddTeacherDialog = false },
                    onConfirm = { name, specialty, email, phone, rating, comments, classesCount, attPr ->
                        viewModel.addTeacher(name, specialty, email, phone, rating, comments, classesCount, attPr)
                        showAddTeacherDialog = false
                    }
                )
            }

            if (showAiAnalysisDialog) {
                val insightText by viewModel.aiInsightText.collectAsStateWithLifecycle()
                val isLoading by viewModel.aiInsightLoading.collectAsStateWithLifecycle()
                val targetTitle by viewModel.aiInsightTarget.collectAsStateWithLifecycle()
                
                AiInsightsDialog(
                    title = targetTitle,
                    responseText = insightText,
                    loading = isLoading,
                    onDismiss = { 
                        showAiAnalysisDialog = false
                        viewModel.aiInsightText.value = ""
                    }
                )
            }
        }
    }
}
}

// Custom sophisticated BottomNavigation using modern M3 standards
@Composable
fun AcademyBottomNavigation(
    activeTab: AcademyTab,
    onTabSelected: (AcademyTab) -> Unit
) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 8.dp,
        modifier = Modifier
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("academy_bottom_navigation")
    ) {
        NavigationBarItem(
            selected = activeTab == AcademyTab.Dashboard,
            onClick = { onTabSelected(AcademyTab.Dashboard) },
            icon = { Icon(Icons.Default.Dashboard, contentDescription = "Dashboard") },
            label = { Text("Dashboard", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.primary,
                selectedTextColor = MaterialTheme.colorScheme.primary,
                indicatorColor = MaterialTheme.colorScheme.secondaryContainer
            ),
            modifier = Modifier.testTag("nav_dashboard")
        )
        NavigationBarItem(
            selected = activeTab == AcademyTab.Students,
            onClick = { onTabSelected(AcademyTab.Students) },
            icon = { Icon(Icons.Default.People, contentDescription = "Students") },
            label = { Text("Students", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.primary,
                selectedTextColor = MaterialTheme.colorScheme.primary,
                indicatorColor = MaterialTheme.colorScheme.secondaryContainer
            ),
            modifier = Modifier.testTag("nav_students")
        )
        NavigationBarItem(
            selected = activeTab == AcademyTab.Attendance,
            onClick = { onTabSelected(AcademyTab.Attendance) },
            icon = { Icon(Icons.Default.CheckCircle, contentDescription = "Attendance") },
            label = { Text("Attendance", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.primary,
                selectedTextColor = MaterialTheme.colorScheme.primary,
                indicatorColor = MaterialTheme.colorScheme.secondaryContainer
            ),
            modifier = Modifier.testTag("nav_attendance")
        )
        NavigationBarItem(
            selected = activeTab == AcademyTab.Grades,
            onClick = { onTabSelected(AcademyTab.Grades) },
            icon = { Icon(Icons.Default.TrendingUp, contentDescription = "Grades") },
            label = { Text("Grades", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.primary,
                selectedTextColor = MaterialTheme.colorScheme.primary,
                indicatorColor = MaterialTheme.colorScheme.secondaryContainer
            ),
            modifier = Modifier.testTag("nav_grades")
        )
        NavigationBarItem(
            selected = activeTab == AcademyTab.Fees,
            onClick = { onTabSelected(AcademyTab.Fees) },
            icon = { Icon(Icons.Default.Payments, contentDescription = "Fees") },
            label = { Text("Fees", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.primary,
                selectedTextColor = MaterialTheme.colorScheme.primary,
                indicatorColor = MaterialTheme.colorScheme.secondaryContainer
            ),
            modifier = Modifier.testTag("nav_fees")
        )
        NavigationBarItem(
            selected = activeTab == AcademyTab.Teachers,
            onClick = { onTabSelected(AcademyTab.Teachers) },
            icon = { Icon(Icons.Default.SupervisorAccount, contentDescription = "Teachers") },
            label = { Text("Teachers", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.primary,
                selectedTextColor = MaterialTheme.colorScheme.primary,
                indicatorColor = MaterialTheme.colorScheme.secondaryContainer
            ),
            modifier = Modifier.testTag("nav_teachers")
        )
    }
}

// --- TAB 1: DASHBOARD VIEW ---
@Composable
fun DashboardTab(
    viewModel: AcademyViewModel,
    classes: List<ClassEntity>,
    students: List<StudentEntity>,
    teachers: List<TeacherEntity>,
    fees: List<FeePaymentEntity>,
    attendanceLog: List<AttendanceEntity>,
    onTriggerAudit: () -> Unit
) {
    // Stats computations
    val totalStudents = students.size
    val totalClasses = classes.size
    val totalTeachers = teachers.size
    val totalCollected = fees.sumOf { it.amountPaid }
    val totalRemaining = fees.sumOf { it.amountDue }

    val recentAbsences = attendanceLog
        .filter { it.status == "Absent" }
        .take(5)

    val presentCount = attendanceLog.count { it.status == "Present" }
    val totalLogSize = attendanceLog.size.coerceAtLeast(1)
    val attendanceRate = (presentCount.toDouble() / totalLogSize) * 100.0

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Welcome Header Banner
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                ),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.secondary
                                )
                            )
                        )
                        .padding(24.dp)
                ) {
                    Column {
                        Text(
                            text = "Assalamu Alaikum,",
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Admin Dashboard Slate",
                            color = MaterialTheme.colorScheme.onPrimary,
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Secure local database and metrics dashboard for Al.Rayyan Academy. Powered by state encryption and Gemini AI.",
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }

        // Summary Statistics Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Key Academy Indicators",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatCard(
                        title = "Students",
                        value = "$totalStudents",
                        icon = Icons.Default.People,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f).testTag("stat_students")
                    )
                    StatCard(
                        title = "Attendance Level",
                        value = "${String.format(Locale.US, "%.1f", attendanceRate)}%",
                        icon = Icons.Default.PlaylistAddCheck,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f).testTag("stat_attendance")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatCard(
                        title = "Collected Fees",
                        value = "$${String.format(Locale.US, "%.0f", totalCollected)}",
                        icon = Icons.Default.Payments,
                        color = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.weight(1f).testTag("stat_collected")
                    )
                    StatCard(
                        title = "Outstanding Due",
                        value = "$${String.format(Locale.US, "%.0f", totalRemaining)}",
                        icon = Icons.Default.MoneyOff,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.weight(1f).testTag("stat_due")
                    )
                }
            }
        }

        // Gemini Assistant Glowing Card
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onTriggerAudit() }
                    .testTag("ai_assistant_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "AI",
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "AI Secure Executive Audit",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Inspect financial balances, pedagogical milestones, and attendance fidelity instantly.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = "Review",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                }
            }
        }

        // Recent Absences alerts
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Attendance Alerts",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${recentAbsences.size} recorded leaves",
                            style = MaterialTheme.typography.labelMedium.copy(color = MaterialTheme.colorScheme.secondary)
                        )
                    }
                    
                    if (recentAbsences.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "🟢 Complete Attendance Integrity—No Recent Unexcused Absences",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.secondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.height(12.dp))
                        recentAbsences.forEach { record ->
                            val sName = students.find { it.studentId == record.studentId }?.name ?: "Unknown student"
                            val cName = classes.find { it.classId == record.classId }?.className ?: "Class"
                            
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Cancel,
                                        contentDescription = "Absent",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = sName,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "$cName • ${record.date}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                        )
                                    }
                                }
                                if (record.remarks.isNotEmpty()) {
                                    Badge(
                                        containerColor = MaterialTheme.colorScheme.errorContainer,
                                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                                    ) {
                                        Text(record.remarks, fontSize = 10.sp, modifier = Modifier.padding(2.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StatCard(
    title: String,
    value: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(1.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

// --- TAB 2: STUDENTS VIEW & CLASS LISTS ---
@Composable
fun StudentsTab(
    viewModel: AcademyViewModel,
    students: List<StudentEntity>,
    classes: List<ClassEntity>,
    onStudentClicked: (StudentEntity) -> Unit,
    onAddStudentClick: () -> Unit,
    onAddClassClick: () -> Unit
) {
    val query by viewModel.studentSearchQuery.collectAsStateWithLifecycle()
    val selectedClassFilter by viewModel.selectedClassFilter.collectAsStateWithLifecycle()

    val filteredStudents = students.filter { s ->
        (selectedClassFilter == null || s.classId == selectedClassFilter) &&
        (s.name.contains(query, ignoreCase = true) || s.rollNumber.contains(query, ignoreCase = true))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Class Registry Filter Carousel
        Text(
            text = "Class Schedules & Registers",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(8.dp))
        
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            item {
                FilterChip(
                    selected = selectedClassFilter == null,
                    onClick = { viewModel.selectedClassFilter.value = null },
                    label = { Text("All Registers") },
                    modifier = Modifier.testTag("filter_all_classes")
                )
            }
            items(classes) { cl ->
                FilterChip(
                    selected = selectedClassFilter == cl.classId,
                    onClick = { viewModel.selectedClassFilter.value = cl.classId },
                    label = { Text(cl.className) },
                    modifier = Modifier.testTag("filter_class_${cl.classId}")
                )
            }
            item {
                AssistChip(
                    onClick = onAddClassClick,
                    label = { Text("Add Class") },
                    leadingIcon = { Icon(Icons.Default.Add, contentDescription = "New class") }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Search bar
        OutlinedTextField(
            value = query,
            onValueChange = { viewModel.studentSearchQuery.value = it },
            placeholder = { Text("Search by student name or roll number...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("student_search_input"),
            shape = RoundedCornerShape(12.dp),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Enrolled Academy Students (${filteredStudents.size})",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )
            Button(
                onClick = onAddStudentClick,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("register_student_btn")
            ) {
                Icon(Icons.Default.PersonAdd, contentDescription = "Add student")
                Spacer(modifier = Modifier.width(6.dp))
                Text("Register")
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (filteredStudents.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Default.Group,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "No Academy Students Registered",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                    Text(
                        "Click 'Register' or add classes to start populating.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(filteredStudents) { student ->
                    val clName = classes.find { it.classId == student.classId }?.className ?: "Unassigned Class"
                    
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        shape = RoundedCornerShape(12.dp),
                        elevation = CardDefaults.cardElevation(1.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onStudentClicked(student) }
                            .testTag("student_card_${student.studentId}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = student.name,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row {
                                    Badge(
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    ) {
                                        Text(clName, fontSize = 11.sp, modifier = Modifier.padding(2.dp))
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Roll: ${student.rollNumber}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { viewModel.deleteStudent(student) },
                                    modifier = Modifier.testTag("delete_student_${student.studentId}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete Student",
                                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f)
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = "Open student file",
                                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// Student Detailed Profile modal with historic attendance, grades, and fee records
@Composable
fun StudentDetailView(
    student: StudentEntity,
    viewModel: AcademyViewModel,
    classes: List<ClassEntity>,
    grades: List<GradeEntity>,
    attendanceLog: List<AttendanceEntity>,
    fees: List<FeePaymentEntity>,
    onBack: () -> Unit,
    onTriggerStudentAi: (StudentEntity) -> Unit
) {
    val myClass = classes.find { it.classId == student.classId }
    val myGrades = grades.filter { it.studentId == student.studentId }
    val myAttendance = attendanceLog.filter { it.studentId == student.studentId }
    val myFee = fees.find { it.studentId == student.studentId }

    val presentSessions = myAttendance.count { it.status == "Present" }
    val totalSessions = myAttendance.size.coerceAtLeast(1)
    val attendancePercent = (presentSessions.toDouble() / totalSessions) * 100.0

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_btn")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = student.name,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Confidential Scholastic Profile Record",
                        style = MaterialTheme.typography.labelMedium.copy(color = MaterialTheme.colorScheme.secondary)
                    )
                }
            }
        }

        // Student Profile Header card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Registration: ${student.rollNumber}",
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Button(
                            onClick = { onTriggerStudentAi(student) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.tertiary,
                                contentColor = MaterialTheme.colorScheme.onTertiary
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.testTag("student_ai_analysis_btn")
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("AI Study Audit", fontSize = 12.sp)
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    ProfileRow(label = "Class Registration", value = myClass?.className ?: "Unassigned Class")
                    ProfileRow(label = "Enrollment Date", value = student.enrollDate)
                    ProfileRow(label = "Primary Guardian Contact", value = student.parentContact)
                    ProfileRow(label = "Attendance Integrity", value = "${String.format(Locale.US, "%.1f", attendancePercent)}% ($presentSessions of $totalSessions recorded periods)")
                }
            }
        }

        // Grades history section
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Examination Log & Grading",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    
                    if (myGrades.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("No Grades recorded yet for this student.", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                        }
                    } else {
                        myGrades.forEach { grd ->
                            val scorePercentage = (grd.marksObtained / grd.maxMarks) * 100
                            val gradeLetter = getGradeLetter(scorePercentage)

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(grd.assessmentName, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                    Text("Logged on ${grd.gradeDate}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = "${grd.marksObtained}/${grd.maxMarks} (${String.format(Locale.US, "%.0f", scorePercentage)}%)",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                    
                                    Badge(
                                        containerColor = getGradeColor(gradeLetter),
                                        contentColor = Color.White
                                    ) {
                                        Text(gradeLetter, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp))
                                    }

                                    IconButton(
                                        onClick = { viewModel.deleteGrade(grd) },
                                        modifier = Modifier.size(24.dp).testTag("delete_grade_${grvID(grd)}")
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete grade", tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f), modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Ledger Invoice history
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Academy Financial ledger",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    
                    if (myFee == null) {
                        Text("No fee payment records initialized.", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                    } else {
                        ProfileRow(label = "Total Term Fees Invoice", value = "$${String.format(Locale.US, "%.2f", myFee.amountPaid + myFee.amountDue)}")
                        ProfileRow(label = "Total Collected", value = "$${String.format(Locale.US, "%.2f", myFee.amountPaid)}")
                        ProfileRow(label = "Outstanding Balance", value = "$${String.format(Locale.US, "%.2f", myFee.amountDue)}")
                        ProfileRow(label = "Payment Date Log", value = if (myFee.lastPaymentDate.isEmpty()) "Never paid" else myFee.lastPaymentDate)
                        
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Fee Status Code", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Badge(
                                containerColor = getFeeStatusColor(myFee.paymentStatus),
                                contentColor = Color.White
                            ) {
                                Text(myFee.paymentStatus, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

// Helpers for detail view
fun grvID(grd: GradeEntity): String = "${grd.gradeId}"

@Composable
fun ProfileRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
        Text(text = value, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
    }
}

// --- TAB 3: ATTENDANCE TRACKER ---
@Composable
fun AttendanceTab(
    viewModel: AcademyViewModel,
    classes: List<ClassEntity>,
    students: List<StudentEntity>
) {
    var selectedClass by remember { mutableStateOf<ClassEntity?>(null) }
    val selectedDate by viewModel.selectedAttendanceDate.collectAsStateWithLifecycle()
    val activeSheet by viewModel.attendanceSheet.collectAsStateWithLifecycle()
    val activeRemarks by viewModel.attendanceRemarksSheet.collectAsStateWithLifecycle()

    var showDatePickerDialog by remember { mutableStateOf(false) }
    var showSaveSuccessDialog by remember { mutableStateOf(false) }

    // List of students in selected Class
    val classStudents = remember(selectedClass, students) {
        if (selectedClass != null) {
            students.filter { it.classId == selectedClass!!.classId }
        } else emptyList()
    }

    // Auto trigger attendance session on changes
    LaunchedEffect(selectedClass, selectedDate, students) {
        if (selectedClass != null) {
            viewModel.startAttendanceSession(selectedClass!!)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "Period Attendance Tracker",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(12.dp))

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                // Class Selector Select
                Text(
                    text = "Select Course Registry",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
                Spacer(modifier = Modifier.height(6.dp))
                
                var dropdownExpanded by remember { mutableStateOf(false) }
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { dropdownExpanded = true },
                        modifier = Modifier.fillMaxWidth().testTag("select_class_dropdown_btn")
                    ) {
                        Text(
                            text = selectedClass?.className ?: "Select a Class registers...",
                            overflow = TextOverflow.Ellipsis,
                            maxLines = 1
                        )
                    }
                    DropdownMenu(
                        expanded = dropdownExpanded,
                        onDismissRequest = { dropdownExpanded = false },
                        modifier = Modifier.fillMaxWidth(0.9f)
                    ) {
                        classes.forEach { cl ->
                            DropdownMenuItem(
                                text = { Text(cl.className) },
                                onClick = {
                                    selectedClass = cl
                                    dropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Date Picker
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Attendance Date Stamp:", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                    
                    OutlinedButton(
                        onClick = { showDatePickerDialog = true },
                        modifier = Modifier.testTag("date_picker_button")
                    ) {
                        Icon(Icons.Default.Event, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(selectedDate)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (selectedClass == null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Select a Course Register class above to load student registers.",
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                    textAlign = TextAlign.Center
                )
            }
        } else if (classStudents.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "No students enrolled in ${selectedClass!!.className}.",
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                    textAlign = TextAlign.Center
                )
            }
        } else {
            val presentCount = classStudents.count { (activeSheet[it.studentId] ?: "Present") == "Present" }
            val lateCount = classStudents.count { activeSheet[it.studentId] == "Late" }
            val absentCount = classStudents.count { activeSheet[it.studentId] == "Absent" }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
            ) {
                AttendanceStackedBar(
                    presentCount = presentCount,
                    lateCount = lateCount,
                    absentCount = absentCount,
                    modifier = Modifier.padding(16.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Attendance Ledger Registers (${classStudents.size} students)",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Button(
                    onClick = {
                        viewModel.saveAttendanceSheet()
                        showSaveSuccessDialog = true
                    },
                    modifier = Modifier.testTag("save_attendance_btn"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save Attendance")
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(classStudents) { student ->
                    val status = activeSheet[student.studentId] ?: "Present"
                    val remark = activeRemarks[student.studentId] ?: ""

                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(12.dp),
                        elevation = CardDefaults.cardElevation(1.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    student.name,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                Text(
                                    "Roll: ${student.rollNumber}",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                )
                            }
                            
                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Remarks custom input
                                OutlinedTextField(
                                    value = remark,
                                    onValueChange = { viewModel.updateAttendanceRemarks(student.studentId, it) },
                                    placeholder = { Text("Add notes...", fontSize = 11.sp) },
                                    modifier = Modifier
                                        .weight(0.45f)
                                        .height(44.dp)
                                        .testTag("attendance_remarks_${student.studentId}"),
                                    textStyle = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                    singleLine = true
                                )
                                Spacer(modifier = Modifier.width(8.dp))

                                // Tri-State Present/Absent/Late selector
                                Row(
                                    modifier = Modifier.weight(0.55f),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    AttendancePill(
                                        label = "Present",
                                        selected = status == "Present",
                                        activeColor = Color(0xFF2E7D32),
                                        onClick = { viewModel.updateAttendanceStatus(student.studentId, "Present") },
                                        modifier = Modifier.testTag("pill_present_${student.studentId}")
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    AttendancePill(
                                        label = "Late",
                                        selected = status == "Late",
                                        activeColor = Color(0xFFEF6C00),
                                        onClick = { viewModel.updateAttendanceStatus(student.studentId, "Late") },
                                        modifier = Modifier.testTag("pill_late_${student.studentId}")
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    AttendancePill(
                                        label = "Absent",
                                        selected = status == "Absent",
                                        activeColor = Color(0xFFC62828),
                                        onClick = { viewModel.updateAttendanceStatus(student.studentId, "Absent") },
                                        modifier = Modifier.testTag("pill_absent_${student.studentId}")
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Simulating Date picker logic
        if (showDatePickerDialog) {
            AlertDialog(
                onDismissRequest = { showDatePickerDialog = false },
                title = { Text("Select Simulation Date") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Simulate attendance for different administrative days:")
                        
                        val formatter = java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US)
                        val cal = Calendar.getInstance()
                        val dates = List(7) { i ->
                            if (i > 0) cal.add(Calendar.DAY_OF_YEAR, -1)
                            formatter.format(cal.time)
                        }

                        dates.forEach { dt ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        viewModel.selectedAttendanceDate.value = dt
                                        showDatePickerDialog = false
                                    }
                                    .padding(vertical = 12.dp, horizontal = 16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(dt)
                                if (dt == selectedDate) {
                                    Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                }
                            }
                            HorizontalDivider()
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showDatePickerDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }

        if (showSaveSuccessDialog) {
            AlertDialog(
                onDismissRequest = { showSaveSuccessDialog = false },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF2E7D32),
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Register Saved Successfully")
                    }
                },
                text = {
                    Text(
                        text = "The attendance log for ${selectedClass!!.className} on $selectedDate has been permanently recorded into the local offline ledger.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                confirmButton = {
                    Button(
                        onClick = { showSaveSuccessDialog = false },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                    ) {
                        Text("Acknowledge")
                    }
                }
            )
        }
    }
}

@Composable
fun AttendancePill(
    label: String,
    selected: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) activeColor else MaterialTheme.colorScheme.surfaceVariant)
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun AttendanceStackedBar(
    presentCount: Int,
    lateCount: Int,
    absentCount: Int,
    modifier: Modifier = Modifier
) {
    val total = (presentCount + lateCount + absentCount).coerceAtLeast(1)
    val presentRatio = presentCount.toFloat() / total
    val lateRatio = lateCount.toFloat() / total
    val absentRatio = absentCount.toFloat() / total

    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Today's Attendance Level",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            val formatPercent = (presentRatio * 100).toInt()
            Text(
                text = "$formatPercent% Present",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = Color(0xFF2E7D32)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
        ) {
            if (presentCount > 0) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .weight(presentRatio.coerceAtLeast(0.001f))
                        .background(Color(0xFF2E7D32))
                )
            }
            if (lateCount > 0) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .weight(lateRatio.coerceAtLeast(0.001f))
                        .background(Color(0xFFEF6C00))
                )
            }
            if (absentCount > 0) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .weight(absentRatio.coerceAtLeast(0.001f))
                        .background(Color(0xFFC62828))
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            LegendItem(label = "Present ($presentCount)", color = Color(0xFF2E7D32))
            LegendItem(label = "Late ($lateCount)", color = Color(0xFFEF6C00))
            LegendItem(label = "Absent ($absentCount)", color = Color(0xFFC62828))
        }
    }
}

@Composable
fun LegendItem(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(color)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(text = label, style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// --- TAB 4: GRADES & CERTIFICATIONS ---
@Composable
fun GradesTab(
    viewModel: AcademyViewModel,
    students: List<StudentEntity>,
    classes: List<ClassEntity>,
    grades: List<GradeEntity>,
    onAddGradeClick: () -> Unit
) {
    var searchStudentQuery by remember { mutableStateOf("") }
    val filteredStudents = students.filter { s ->
        s.name.contains(searchStudentQuery, ignoreCase = true) ||
        s.rollNumber.contains(searchStudentQuery, ignoreCase = true)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Grades & Checklist Ledger",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )
            Button(
                onClick = onAddGradeClick,
                modifier = Modifier.testTag("log_grade_btn"),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(Icons.Default.PostAdd, contentDescription = "Log Exam")
                Spacer(modifier = Modifier.width(6.dp))
                Text("Log Mark")
            }
        }
        
        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = searchStudentQuery,
            onValueChange = { searchStudentQuery = it },
            placeholder = { Text("Search students to see academic files...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            modifier = Modifier.fillMaxWidth().testTag("grades_student_search"),
            shape = RoundedCornerShape(12.dp),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Total Academy Exams Locked (${grades.size})",
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(8.dp))

        if (filteredStudents.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text("No matching student records found.", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredStudents) { student ->
                    val myGrades = grades.filter { it.studentId == student.studentId }
                    val myClass = classes.find { it.classId == student.classId }?.className ?: "Class"
                    
                    val averagePercent = if (myGrades.isNotEmpty()) {
                        myGrades.map { (it.marksObtained / it.maxMarks) * 100 }.average()
                    } else null

                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(12.dp),
                        elevation = CardDefaults.cardElevation(1.dp),
                        modifier = Modifier.fillMaxWidth().testTag("grades_student_card_${student.studentId}")
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(student.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
                                    Text("$myClass • Roll: ${student.rollNumber}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                                }
                                
                                if (averagePercent != null) {
                                    Column(horizontalAlignment = Alignment.End) {
                                        val ltr = getGradeLetter(averagePercent)
                                        Badge(
                                            containerColor = getGradeColor(ltr),
                                            contentColor = Color.White
                                        ) {
                                            Text("GPA Avg: $ltr", fontWeight = FontWeight.Black, fontSize = 12.sp, modifier = Modifier.padding(4.dp))
                                        }
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text("${String.format(Locale.US, "%.1f", averagePercent)}% Average score", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                } else {
                                    Text("No Grades Logged", style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)))
                                }
                            }

                            if (myGrades.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                HorizontalDivider()
                                Spacer(modifier = Modifier.height(8.dp))
                                
                                myGrades.take(2).forEach { gr ->
                                    val pr = (gr.marksObtained / gr.maxMarks) * 100
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 2.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = gr.assessmentName,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(0.6f)
                                        )
                                        Text(
                                            text = "${gr.marksObtained}/${gr.maxMarks} (${String.format(Locale.US, "%.0f", pr)}%)",
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp,
                                            modifier = Modifier.weight(0.4f),
                                            textAlign = TextAlign.End
                                        )
                                    }
                                }
                                if (myGrades.size > 2) {
                                    Text(
                                        text = "+ ${myGrades.size - 2} other assessments on student profile",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

fun getGradeLetter(percentage: Double): String {
    return when {
        percentage >= 95.0 -> "A+"
        percentage >= 90.0 -> "A"
        percentage >= 85.0 -> "B+"
        percentage >= 80.0 -> "B"
        percentage >= 70.0 -> "C"
        percentage >= 60.0 -> "D"
        else -> "F"
    }
}

fun getGradeColor(letter: String): Color {
    return when (letter) {
        "A+" -> Color(0xFF1B5E20)
        "A" -> Color(0xFF2E7D32)
        "B+" -> Color(0xFF43A047)
        "B" -> Color(0xFFEF6C00)
        "C" -> Color(0xFFFB8C00)
        "D" -> Color(0xFF6D4C41)
        else -> Color(0xFFC62828)
    }
}

// --- TAB 5: FINANCIAL FEES LEDGER ---
@Composable
fun FeesTab(
    viewModel: AcademyViewModel,
    students: List<StudentEntity>,
    fees: List<FeePaymentEntity>,
    onRecordPaymentClick: (FeePaymentEntity) -> Unit
) {
    var searchFeeQuery by remember { mutableStateOf("") }
    
    val totalCollected = fees.sumOf { it.amountPaid }
    val totalRemaining = fees.sumOf { it.amountDue }
    val matchingFees = fees.filter { entry ->
        val s = students.find { it.studentId == entry.studentId }
        s != null && s.name.contains(searchFeeQuery, ignoreCase = true)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.cardElevation(2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Analytics,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Academy Financial Health & Analytics",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                
                Spacer(modifier = Modifier.height(16.dp))

                val totalBilling = (totalCollected + totalRemaining).coerceAtLeast(1.0)
                val colPct = (totalCollected / totalBilling * 100).toFloat()
                val duePct = (totalRemaining / totalBilling * 100).toFloat()

                val paidInvoices = fees.count { it.paymentStatus == "Paid" }
                val pendingInvoices = fees.count { it.paymentStatus == "Pending" }
                val overdueInvoices = fees.count { it.paymentStatus == "Overdue" }
                val totalInvoices = fees.size.coerceAtLeast(1)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Donut Chart
                    Box(
                        modifier = Modifier.size(110.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeWidth = 10.dp.toPx()
                            val diameter = size.minDimension - strokeWidth
                            val topLeft = Offset(
                                (size.width - diameter) / 2f,
                                (size.height - diameter) / 2f
                            )
                            val arcSize = Size(diameter, diameter)

                            // Underlay track
                            drawArc(
                                color = Color(0xFFFFCDD2), // Rose background for dues
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                                topLeft = topLeft,
                                size = arcSize
                            )

                            // Overlay progress in green
                            val sweepAngle = (colPct / 100f) * 360f
                            drawArc(
                                color = Color(0xFF2E7D32), // Vibrant green
                                startAngle = -90f,
                                sweepAngle = sweepAngle,
                                useCenter = false,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                                topLeft = topLeft,
                                size = arcSize
                            )
                        }

                        // Center percentage text
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${String.format(Locale.US, "%.0f", colPct)}%",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Paid",
                                style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.secondary)
                            )
                        }
                    }

                    // Legend and exact amounts
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f).padding(start = 16.dp)
                    ) {
                        Column {
                            Text("Total Collected", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                            Text(
                                text = "$${String.format(Locale.US, "%,.2f", totalCollected)} (${String.format(Locale.US, "%.1f", colPct)}%)",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF2E7D32)
                            )
                        }

                        Column {
                            Text("Total Outstanding", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                            Text(
                                text = "$${String.format(Locale.US, "%,.2f", totalRemaining)} (${String.format(Locale.US, "%.1f", duePct)}%)",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFFC62828)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Spacer(modifier = Modifier.height(12.dp))

                // Progression horizontal bars
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Student Ledger Clearances Summary",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Paid
                    InvoiceProgressBarRow(
                        label = "Paid Invoices",
                        count = paidInvoices,
                        total = totalInvoices,
                        color = Color(0xFF2E7D32)
                    )

                    // Pending
                    InvoiceProgressBarRow(
                        label = "Pending Invoices",
                        count = pendingInvoices,
                        total = totalInvoices,
                        color = Color(0xFFEF6C00)
                    )

                    // Overdue
                    InvoiceProgressBarRow(
                        label = "Overdue Invoices",
                        count = overdueInvoices,
                        total = totalInvoices,
                        color = Color(0xFFC62828)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Search Ledger
        OutlinedTextField(
            value = searchFeeQuery,
            onValueChange = { searchFeeQuery = it },
            placeholder = { Text("Search Ledger by student name...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            modifier = Modifier.fillMaxWidth().testTag("fee_search_query"),
            shape = RoundedCornerShape(12.dp),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Institutional Invoices Log (${matchingFees.size})",
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(8.dp))

        if (matchingFees.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text("No database invoices matched searching parameters.", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(matchingFees) { entry ->
                    val s = students.find { it.studentId == entry.studentId }
                    val sName = s?.name ?: "Unknown Student"
                    val sRoll = s?.rollNumber ?: "AR-XXXX"

                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(12.dp),
                        elevation = CardDefaults.cardElevation(1.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(sName, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
                                    Text("Roll: $sRoll", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                                }
                                Badge(
                                    containerColor = getFeeStatusColor(entry.paymentStatus),
                                    contentColor = Color.White
                                ) {
                                    Text(
                                        text = entry.paymentStatus,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            HorizontalDivider()
                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("Paid Amount", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                                    Text("$${String.format(Locale.US, "%.0f", entry.amountPaid)}", fontWeight = FontWeight.Bold)
                                }
                                Column {
                                    Text("Due Outstanding", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                                    Text("$${String.format(Locale.US, "%.0f", entry.amountDue)}", fontWeight = FontWeight.Bold, color = if (entry.amountDue > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Payment Due Date", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                                    Text(entry.dueDate, fontWeight = FontWeight.Medium)
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(
                                    onClick = { onRecordPaymentClick(entry) },
                                    modifier = Modifier.testTag("record_pay_btn_${entry.feePaymentId}")
                                ) {
                                    Icon(Icons.Default.AddCard, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Post Collection")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

fun getFeeStatusColor(status: String): Color {
    return when (status) {
        "Paid" -> Color(0xFF2E7D32)
        "Pending" -> Color(0xFFEF6C00)
        else -> Color(0xFFC62828)
    }
}

@Composable
fun InvoiceProgressBarRow(
    label: String,
    count: Int,
    total: Int,
    color: Color
) {
    val ratio = if (total > 0) count.toFloat() / total.toFloat() else 0f
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("$count / $total", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold))
        }
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(ratio)
                    .clip(RoundedCornerShape(4.dp))
                    .background(color)
            )
        }
    }
}

// --- TAB 6: TEACHERS & PERFORMANCE METRICS ---
@Composable
fun TeachersTab(
    viewModel: AcademyViewModel,
    teachers: List<TeacherEntity>,
    onAddTeacherClick: () -> Unit,
    onTeacherAppraise: (TeacherEntity) -> Unit
) {
    val query by viewModel.teacherSearchQuery.collectAsStateWithLifecycle()
    val filteredTeachers = teachers.filter { t ->
        t.name.contains(query, ignoreCase = true) || t.subject.contains(query, ignoreCase = true)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Faculty & Performance Register",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )
            Button(
                onClick = onAddTeacherClick,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.testTag("onboard_teacher_btn")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Onboard Lecturers")
                Spacer(modifier = Modifier.width(6.dp))
                Text("Onboard")
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = query,
            onValueChange = { viewModel.teacherSearchQuery.value = it },
            placeholder = { Text("Search teachers by name or specialty...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            modifier = Modifier.fillMaxWidth().testTag("teacher_search_query"),
            shape = RoundedCornerShape(12.dp),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Academy Faculty Directory (${filteredTeachers.size})",
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(8.dp))

        if (filteredTeachers.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text("No teacher profiles matched searching parameters.", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredTeachers) { teacher ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(12.dp),
                        elevation = CardDefaults.cardElevation(1.dp),
                        modifier = Modifier.fillMaxWidth().testTag("teacher_card_${teacher.teacherId}")
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(0.6f)) {
                                    Text(teacher.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
                                    Text(teacher.subject, fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
                                }
                                
                                Button(
                                    onClick = { onTeacherAppraise(teacher) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.testTag("teacher_appraisal_btn_${teacher.teacherId}")
                                ) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Appraise", fontSize = 11.sp)
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            HorizontalDivider()
                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("Classes Administered", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                                    Text("${teacher.classesTaughtCount} terms", fontWeight = FontWeight.Bold)
                                }
                                Column {
                                    Text("Attendance Fidelity", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                                    Text("${teacher.attendanceRate}%", fontWeight = FontWeight.Bold, color = if (teacher.attendanceRate > 98) Color(0xFF2E7D32) else MaterialTheme.colorScheme.onSurface)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Performance score", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Star, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("${teacher.rating}/5.0", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            
                            if (teacher.evaluationComments.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                        .padding(8.dp)
                                ) {
                                    Row {
                                        Icon(Icons.Default.FormatQuote, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = teacher.evaluationComments,
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Contact: ${teacher.phone}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f))
                                IconButton(
                                    onClick = { viewModel.deleteTeacher(teacher) },
                                    modifier = Modifier.size(24.dp).testTag("delete_teacher_${teacher.teacherId}")
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f), modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- POPUP DIALOGS IMPLEMENTATIONS ---

@Composable
fun AddStudentDialog(
    classes: List<ClassEntity>,
    onDismiss: () -> Unit,
    onConfirm: (String, String, Int, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var roll by remember { mutableStateOf("") }
    var selectedClass by remember { mutableStateOf<ClassEntity?>(classes.firstOrNull()) }
    var contact by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Register Student", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Student Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("add_student_name_input")
                )
                OutlinedTextField(
                    value = roll,
                    onValueChange = { roll = it },
                    label = { Text("Roll Number (e.g. AR-2026-042)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("add_student_roll_input")
                )
                
                // Dropdown class select
                var selectClassExpanded by remember { mutableStateOf(false) }
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { selectClassExpanded = true },
                        modifier = Modifier.fillMaxWidth().testTag("add_student_class_dropdown")
                    ) {
                        Text(selectedClass?.className ?: "Select Class Registers")
                    }
                    DropdownMenu(
                        expanded = selectClassExpanded,
                        onDismissRequest = { selectClassExpanded = false }
                    ) {
                        classes.forEach { cl ->
                            DropdownMenuItem(
                                text = { Text(cl.className) },
                                onClick = {
                                    selectedClass = cl
                                    selectClassExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = contact,
                    onValueChange = { contact = it },
                    label = { Text("Parent/Guardian Contact") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("add_student_contact_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotEmpty() && roll.isNotEmpty() && selectedClass != null) {
                        onConfirm(name, roll, selectedClass!!.classId, contact)
                    }
                },
                modifier = Modifier.testTag("confirm_register_student")
            ) {
                Text("Confirm Registration")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun AddClassDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("") }
    var room by remember { mutableStateOf("") }
    var teacher by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Course Room", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Class Label (e.g. Grade 11 - Math)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("add_class_name_input")
                )
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("Subject Specialty") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("add_class_subject_input")
                )
                OutlinedTextField(
                    value = room,
                    onValueChange = { room = it },
                    label = { Text("Room Assignment (e.g. Room B102)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("add_class_room_input")
                )
                OutlinedTextField(
                    value = teacher,
                    onValueChange = { teacher = it },
                    label = { Text("Assigned Mentor Faculty") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("add_class_teacher_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotEmpty() && subject.isNotEmpty() && room.isNotEmpty()) {
                        onConfirm(name, subject, room, teacher)
                    }
                },
                modifier = Modifier.testTag("confirm_add_class")
            ) {
                Text("Lock Class")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun AddGradeDialog(
    students: List<StudentEntity>,
    classes: List<ClassEntity>,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int, String, Double, Double) -> Unit
) {
    var selectedStudent by remember { mutableStateOf<StudentEntity?>(students.firstOrNull()) }
    var selectedClass by remember { mutableStateOf<ClassEntity?>(classes.firstOrNull()) }
    var examName by remember { mutableStateOf("") }
    var marksText by remember { mutableStateOf("") }
    var maxMarksText by remember { mutableStateOf("100") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Examination Results", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Dropdown student selection
                var studentExpanded by remember { mutableStateOf(false) }
                Text("Select Student File:")
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { studentExpanded = true },
                        modifier = Modifier.fillMaxWidth().testTag("add_grade_student_dropdown")
                    ) {
                        Text(selectedStudent?.name ?: "Search Student")
                    }
                    DropdownMenu(
                        expanded = studentExpanded,
                        onDismissRequest = { studentExpanded = false }
                    ) {
                        students.forEach { s ->
                            DropdownMenuItem(
                                text = { Text("${s.name} (${s.rollNumber})") },
                                onClick = {
                                    selectedStudent = s
                                    studentExpanded = false
                                }
                            )
                        }
                    }
                }

                // Dropdown Class select
                var classExpanded by remember { mutableStateOf(false) }
                Text("Course Exam Period:")
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { classExpanded = true },
                        modifier = Modifier.fillMaxWidth().testTag("add_grade_class_dropdown")
                    ) {
                        Text(selectedClass?.className ?: "Check course schedules")
                    }
                    DropdownMenu(
                        expanded = classExpanded,
                        onDismissRequest = { classExpanded = false }
                    ) {
                        classes.forEach { cl ->
                            DropdownMenuItem(
                                text = { Text(cl.className) },
                                onClick = {
                                    selectedClass = cl
                                    classExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = examName,
                    onValueChange = { examName = it },
                    label = { Text("Milestone / Test Name (e.g. Midterm Oral)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("add_grade_exam_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = marksText,
                        onValueChange = { marksText = it },
                        label = { Text("Marks Obtained") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("add_grade_marks_input")
                    )
                    OutlinedTextField(
                        value = maxMarksText,
                        onValueChange = { maxMarksText = it },
                        label = { Text("Max Marks Limit") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("add_grade_max_marks_input")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val marks = marksText.toDoubleOrNull()
                    val max = maxMarksText.toDoubleOrNull() ?: 100.0
                    if (selectedStudent != null && selectedClass != null && examName.isNotEmpty() && marks != null) {
                        onConfirm(selectedStudent!!.studentId, selectedClass!!.classId, examName, marks, max)
                    }
                },
                modifier = Modifier.testTag("confirm_add_grade_btn")
            ) {
                Text("Save Grade card")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun RecordPaymentDialog(
    feePayment: FeePaymentEntity,
    studentName: String,
    onDismiss: () -> Unit,
    onConfirm: (Double, String) -> Unit
) {
    var amountCollectedText by remember { mutableStateOf("") }
    var selectStatus by remember { mutableStateOf("Paid") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Tuition Fee payment", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Registrant student: $studentName")
                Text("Current Outstanding Invoice: $${feePayment.amountDue}", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.error)
                
                OutlinedTextField(
                    value = amountCollectedText,
                    onValueChange = { amountCollectedText = it },
                    label = { Text("Collected Amount ($)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("tuition_payment_input")
                )

                Text("Updated Billing Invoice Status:")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val statusCodes = listOf("Paid", "Pending", "Overdue")
                    statusCodes.forEach { code ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selectStatus == code) getFeeStatusColor(code) else MaterialTheme.colorScheme.surfaceVariant)
                                .clickable { selectStatus = code }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(code, fontWeight = FontWeight.Bold, color = if (selectStatus == code) Color.White else MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val addition = amountCollectedText.toDoubleOrNull() ?: 0.0
                    onConfirm(addition, selectStatus)
                },
                modifier = Modifier.testTag("confirm_post_payment")
            ) {
                Text("Commit payment")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun AddTeacherDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, String, Double, String, Int, Double) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var ratingText by remember { mutableStateOf("4.5") }
    var evaluationComments by remember { mutableStateOf("") }
    var classesCountText by remember { mutableStateOf("6") }
    var attendanceText by remember { mutableStateOf("98.5") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Onboard Instructor", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)) },
        text = {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Mentor Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("add_teacher_name")
                    )
                }
                item {
                    OutlinedTextField(
                        value = subject,
                        onValueChange = { subject = it },
                        label = { Text("Specialty Class (e.g. Classical Seerah)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("add_teacher_specialty")
                    )
                }
                item {
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Academic Email Address") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Contact Phone") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = ratingText,
                            onValueChange = { ratingText = it },
                            label = { Text("Initial Rating (1-5)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("add_teacher_rating")
                        )
                        OutlinedTextField(
                            value = classesCountText,
                            onValueChange = { classesCountText = it },
                            label = { Text("Classes Count") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                item {
                    OutlinedTextField(
                        value = attendanceText,
                        onValueChange = { attendanceText = it },
                        label = { Text("Fidelity Attendance rate (%)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = evaluationComments,
                        onValueChange = { evaluationComments = it },
                        label = { Text("Administrative Review remarks") },
                        modifier = Modifier.fillMaxWidth().testTag("add_teacher_comments")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val rating = ratingText.toDoubleOrNull() ?: 4.0
                    val classesCount = classesCountText.toIntOrNull() ?: 4
                    val att = attendanceText.toDoubleOrNull() ?: 98.0
                    if (name.isNotEmpty() && subject.isNotEmpty()) {
                        onConfirm(name, subject, email, phone, rating, evaluationComments, classesCount, att)
                    }
                },
                modifier = Modifier.testTag("confirm_onboard_teacher")
            ) {
                Text("Lock Record")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun AiInsightsDialog(
    title: String,
    responseText: String,
    loading: Boolean,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        },
        text = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 150.dp, max = 380.dp),
                contentAlignment = Alignment.Center
            ) {
                if (loading) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.tertiary)
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            "Securing Database Access and drafting appraisal report...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        item {
                            Text(
                                text = responseText,
                                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.testTag("dismiss_ai_dialog_btn")
            ) {
                Text("Understood")
            }
        }
    )
}

@Composable
fun GlobalSearchBar(
    viewModel: AcademyViewModel,
    classes: List<ClassEntity>,
    students: List<StudentEntity>,
    teachers: List<TeacherEntity>,
    onStudentSelected: (StudentEntity) -> Unit,
    onTeacherSelected: (TeacherEntity) -> Unit,
    onClassSelected: (ClassEntity) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current

    val filteredStudents = remember(searchQuery, students) {
        if (searchQuery.isBlank()) emptyList()
        else students.filter { s ->
            s.name.contains(searchQuery, ignoreCase = true) ||
            s.rollNumber.contains(searchQuery, ignoreCase = true)
        }.take(5)
    }

    val filteredTeachers = remember(searchQuery, teachers) {
        if (searchQuery.isBlank()) emptyList()
        else teachers.filter { t ->
            t.name.contains(searchQuery, ignoreCase = true) ||
            t.subject.contains(searchQuery, ignoreCase = true)
        }.take(5)
    }

    val filteredClasses = remember(searchQuery, classes) {
        if (searchQuery.isBlank()) emptyList()
        else classes.filter { c ->
            c.className.contains(searchQuery, ignoreCase = true) ||
            c.subject.contains(searchQuery, ignoreCase = true) ||
            c.teacherName.contains(searchQuery, ignoreCase = true)
        }.take(5)
    }

    val hasResults = filteredStudents.isNotEmpty() || filteredTeachers.isNotEmpty() || filteredClasses.isNotEmpty()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("global_search_container")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("global_search_input"),
                placeholder = {
                    Text(
                        text = "Search students, teachers, classes...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search Icon",
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { 
                                searchQuery = ""
                                focusManager.clearFocus()
                            },
                            modifier = Modifier.testTag("global_search_clear_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Cancel,
                                contentDescription = "Clear Search",
                                tint = MaterialTheme.colorScheme.outline
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                ),
                textStyle = MaterialTheme.typography.bodyMedium
            )

            if (searchQuery.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrapContentHeight()
                        .testTag("global_search_results_card")
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp)
                            .padding(vertical = 4.dp)
                    ) {
                        if (!hasResults) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(
                                            imageVector = Icons.Default.Search,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                            modifier = Modifier.size(32.dp)
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = "No records found for \"$searchQuery\"",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.outline
                                        )
                                    }
                                }
                            }
                        }

                        // Students Section
                        if (filteredStudents.isNotEmpty()) {
                            item {
                                SearchHeader(title = "Students", icon = Icons.Default.People)
                            }
                            items(filteredStudents) { student ->
                                val className = classes.find { it.classId == student.classId }?.className ?: "N/A"
                                SearchResultItem(
                                    title = student.name,
                                    subtitle = "Roll: ${student.rollNumber} | Class: $className",
                                    tag = "Student",
                                    onClick = {
                                        onStudentSelected(student)
                                        searchQuery = ""
                                        focusManager.clearFocus()
                                    }
                                )
                            }
                        }

                        // Teachers Section
                        if (filteredTeachers.isNotEmpty()) {
                            item {
                                SearchHeader(title = "Teachers", icon = Icons.Default.SupervisorAccount)
                            }
                            items(filteredTeachers) { teacher ->
                                SearchResultItem(
                                    title = teacher.name,
                                    subtitle = "Subject: ${teacher.subject} | Performance: ${teacher.rating} ⭐",
                                    tag = "Teacher",
                                    onClick = {
                                        onTeacherSelected(teacher)
                                        searchQuery = ""
                                        focusManager.clearFocus()
                                    }
                                )
                            }
                        }

                        // Classes Section
                        if (filteredClasses.isNotEmpty()) {
                            item {
                                SearchHeader(title = "Class Schedules", icon = Icons.Default.School)
                            }
                            items(filteredClasses) { cl ->
                                SearchResultItem(
                                    title = cl.className,
                                    subtitle = "Subject: ${cl.subject} | Room: ${cl.room} | Instructor: ${cl.teacherName}",
                                    tag = "Class",
                                    onClick = {
                                        onClassSelected(cl)
                                        searchQuery = ""
                                        focusManager.clearFocus()
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SearchHeader(title: String, icon: ImageVector) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun SearchResultItem(
    title: String,
    subtitle: String,
    tag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = tag,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            color = MaterialTheme.colorScheme.secondary,
            modifier = Modifier
                .background(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(4.dp)
                )
                .padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}
