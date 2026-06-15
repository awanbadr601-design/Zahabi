package com.example.data

import kotlinx.coroutines.flow.Flow

class AcademyRepository(private val academyDao: AcademyDao) {

    val allClasses: Flow<List<ClassEntity>> = academyDao.getAllClasses()
    val allStudents: Flow<List<StudentEntity>> = academyDao.getAllStudents()
    val allAttendance: Flow<List<AttendanceEntity>> = academyDao.getAllAttendance()
    val allGrades: Flow<List<GradeEntity>> = academyDao.getAllGrades()
    val allFeePayments: Flow<List<FeePaymentEntity>> = academyDao.getAllFeePayments()
    val allTeachers: Flow<List<TeacherEntity>> = academyDao.getAllTeachers()

    fun getStudentsByClass(classId: Int): Flow<List<StudentEntity>> =
        academyDao.getStudentsByClass(classId)

    fun getAttendanceForClassAndDate(classId: Int, date: String): Flow<List<AttendanceEntity>> =
        academyDao.getAttendanceForClassAndDate(classId, date)

    fun getGradesForStudent(studentId: Int): Flow<List<GradeEntity>> =
        academyDao.getGradesForStudent(studentId)

    fun getFeePaymentForStudent(studentId: Int): Flow<List<FeePaymentEntity>> =
        academyDao.getFeePaymentForStudent(studentId)

    suspend fun insertClass(classEntity: ClassEntity) = academyDao.insertClass(classEntity)
    suspend fun deleteClass(classEntity: ClassEntity) = academyDao.deleteClass(classEntity)

    suspend fun insertStudent(studentEntity: StudentEntity) = academyDao.insertStudent(studentEntity)
    suspend fun deleteStudent(studentEntity: StudentEntity) = academyDao.deleteStudent(studentEntity)

    suspend fun insertAttendance(attendance: AttendanceEntity) = academyDao.insertAttendance(attendance)
    suspend fun insertAttendanceList(attendanceList: List<AttendanceEntity>) = academyDao.insertAttendanceList(attendanceList)

    suspend fun insertGrade(grade: GradeEntity) = academyDao.insertGrade(grade)
    suspend fun deleteGrade(grade: GradeEntity) = academyDao.deleteGrade(grade)

    suspend fun insertFeePayment(feePayment: FeePaymentEntity) = academyDao.insertFeePayment(feePayment)
    suspend fun deleteFeePayment(feePayment: FeePaymentEntity) = academyDao.deleteFeePayment(feePayment)

    suspend fun insertTeacher(teacher: TeacherEntity) = academyDao.insertTeacher(teacher)
    suspend fun deleteTeacher(teacher: TeacherEntity) = academyDao.deleteTeacher(teacher)
}
