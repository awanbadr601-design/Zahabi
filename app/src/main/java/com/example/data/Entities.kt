package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "classes")
data class ClassEntity(
    @PrimaryKey(autoGenerate = true) val classId: Int = 0,
    val className: String,
    val subject: String,
    val room: String,
    val teacherName: String
)

@Entity(tableName = "students")
data class StudentEntity(
    @PrimaryKey(autoGenerate = true) val studentId: Int = 0,
    val name: String,
    val rollNumber: String,
    val classId: Int, // Refers to ClassEntity.classId
    val parentContact: String,
    val enrollDate: String
)

@Entity(tableName = "attendance")
data class AttendanceEntity(
    @PrimaryKey(autoGenerate = true) val attendanceId: Int = 0,
    val studentId: Int,
    val classId: Int,
    val date: String, // "yyyy-MM-dd"
    val status: String, // "Present", "Absent", "Late"
    val remarks: String = ""
)

@Entity(tableName = "grades")
data class GradeEntity(
    @PrimaryKey(autoGenerate = true) val gradeId: Int = 0,
    val studentId: Int,
    val classId: Int,
    val assessmentName: String, // e.g. "Term Exam", "Monthly Checklist"
    val marksObtained: Double,
    val maxMarks: Double,
    val gradeDate: String
)

@Entity(tableName = "fee_payments")
data class FeePaymentEntity(
    @PrimaryKey(autoGenerate = true) val feePaymentId: Int = 0,
    val studentId: Int,
    val amountPaid: Double,
    val amountDue: Double,
    val paymentStatus: String, // "Paid", "Pending", "Overdue"
    val dueDate: String, // "yyyy-MM-dd"
    val lastPaymentDate: String // "yyyy-MM-dd" or empty
)

@Entity(tableName = "teachers")
data class TeacherEntity(
    @PrimaryKey(autoGenerate = true) val teacherId: Int = 0,
    val name: String,
    val subject: String,
    val email: String,
    val phone: String,
    val rating: Double, // Performance Rating (1.0 to 5.0)
    val evaluationComments: String,
    val classesTaughtCount: Int,
    val attendanceRate: Double // Attendance percentage e.g. 98.4
)
