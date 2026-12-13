package com.example.data

import com.example.model.Announcement
import com.example.model.AttendanceRecord
import com.example.model.AttendanceStatus
import com.example.model.CompanyProfile
import com.example.model.Employee
import com.example.model.LeaveRequest
import com.example.model.LeaveStatus
import com.example.model.PaymentRequest
import com.example.model.PayrollRecord
import com.example.model.SubscriptionPlan
import com.example.model.TaskStatus
import com.example.model.WorkTask
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Date

interface WorkTrackRepository {
  fun observeCompanyProfile(userId: String): Flow<CompanyProfile?>
  fun observeEmployees(userId: String): Flow<List<Employee>>
  fun observeAttendance(userId: String): Flow<List<AttendanceRecord>>
  fun observeLeaves(userId: String): Flow<List<LeaveRequest>>
  fun observeTasks(userId: String): Flow<List<WorkTask>>
  fun observeAnnouncements(userId: String): Flow<List<Announcement>>
  fun observePayrollRuns(userId: String): Flow<List<PayrollRecord>>
  fun observePaymentRequests(userId: String): Flow<List<PaymentRequest>>

  suspend fun initializeTrialProfile(
    userId: String,
    companyName: String,
    ownerName: String,
    email: String,
    workingDaysPerMonth: Int,
    pfRatePercent: Double,
  ): Result<Unit>

  suspend fun updateCompanySettings(
    userId: String,
    companyName: String,
    ownerName: String,
    workingDaysPerMonth: Int,
    pfRatePercent: Double,
  ): Result<Unit>

  suspend fun upsertEmployee(userId: String, employee: Employee): Result<Unit>
  suspend fun deleteEmployee(userId: String, employeeId: String): Result<Unit>

  suspend fun upsertAttendance(userId: String, record: AttendanceRecord): Result<Unit>
  suspend fun submitLeave(userId: String, leave: LeaveRequest): Result<Unit>
  suspend fun updateLeaveStatus(userId: String, leaveId: String, newStatus: LeaveStatus): Result<Unit>
  suspend fun createTask(userId: String, task: WorkTask): Result<Unit>
  suspend fun updateTaskStatus(userId: String, taskId: String, newStatus: TaskStatus): Result<Unit>
  suspend fun publishAnnouncement(userId: String, title: String, body: String): Result<Unit>
  suspend fun savePayrollRun(userId: String, record: PayrollRecord): Result<Unit>
  suspend fun submitPaymentRequest(
    userId: String,
    companyName: String,
    email: String,
    plan: SubscriptionPlan,
    utr: String,
  ): Result<Unit>
}

class FirestoreWorkTrackRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth,
) : WorkTrackRepository {

  private fun requireUserId(expectedUid: String): String {
    val uid = auth.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    check(uid == expectedUid) { "Signed-in user mismatch; refusing cross-user operation." }
    return uid
  }

  private fun <T> Flow<T>.logAndRethrowFirestore(uid: String, path: String): Flow<T> =
    catch { error ->
      val firestoreError = generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
      if (firestoreError == null && error is CancellationException) throw error
      val exceptionToLog = firestoreError ?: (error as? Exception)
      if (exceptionToLog != null && auth.currentUser?.uid == uid) {
        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
      }
      throw error
    }

  override fun observeCompanyProfile(userId: String): Flow<CompanyProfile?> = flow {
    val uid = requireUserId(userId)
    val path = "users/$uid"
    emitAll(
      db.collection("users").document(uid)
        .snapshots()
        .map { snapshot ->
          if (!snapshot.exists()) null
          else snapshot.toObject(CompanyProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .logAndRethrowFirestore(uid, path)
    )
  }

  override fun observeEmployees(userId: String): Flow<List<Employee>> = flow {
    val uid = requireUserId(userId)
    val path = "users/$uid/employees"
    emitAll(
      db.collection("users").document(uid).collection("employees")
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(Employee::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedBy { it.name.lowercase() }
        }
        .logAndRethrowFirestore(uid, path)
    )
  }

  override fun observeAttendance(userId: String): Flow<List<AttendanceRecord>> = flow {
    val uid = requireUserId(userId)
    val path = "users/$uid/attendance"
    emitAll(
      db.collection("users").document(uid).collection("attendance")
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(AttendanceRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.date }
        }
        .logAndRethrowFirestore(uid, path)
    )
  }

  override fun observeLeaves(userId: String): Flow<List<LeaveRequest>> = flow {
    val uid = requireUserId(userId)
    val path = "users/$uid/leaves"
    emitAll(
      db.collection("users").document(uid).collection("leaves")
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(LeaveRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
        .logAndRethrowFirestore(uid, path)
    )
  }

  override fun observeTasks(userId: String): Flow<List<WorkTask>> = flow {
    val uid = requireUserId(userId)
    val path = "users/$uid/tasks"
    emitAll(
      db.collection("users").document(uid).collection("tasks")
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(WorkTask::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
        .logAndRethrowFirestore(uid, path)
    )
  }

  override fun observeAnnouncements(userId: String): Flow<List<Announcement>> = flow {
    val uid = requireUserId(userId)
    val path = "users/$uid/announcements"
    emitAll(
      db.collection("users").document(uid).collection("announcements")
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(Announcement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
        .logAndRethrowFirestore(uid, path)
    )
  }

  override fun observePayrollRuns(userId: String): Flow<List<PayrollRecord>> = flow {
    val uid = requireUserId(userId)
    val path = "users/$uid/payrollRuns"
    emitAll(
      db.collection("users").document(uid).collection("payrollRuns")
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(PayrollRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.monthKey }
        }
        .logAndRethrowFirestore(uid, path)
    )
  }

  override fun observePaymentRequests(userId: String): Flow<List<PaymentRequest>> = flow {
    val uid = requireUserId(userId)
    val path = "users/$uid/paymentRequests"
    emitAll(
      db.collection("users").document(uid).collection("paymentRequests")
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(PaymentRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
        .logAndRethrowFirestore(uid, path)
    )
  }

  override suspend fun initializeTrialProfile(
    userId: String,
    companyName: String,
    ownerName: String,
    email: String,
    workingDaysPerMonth: Int,
    pfRatePercent: Double,
  ): Result<Unit> {
    val path = "users/$userId"
    return try {
      val uid = requireUserId(userId)
      val cleanCompany = companyName.trim().take(100)
      val cleanOwner = ownerName.trim().take(100)
      require(cleanCompany.isNotEmpty()) { "Company name is required." }
      require(cleanOwner.isNotEmpty()) { "Admin name is required." }
      val trialEnds = Timestamp(Date(System.currentTimeMillis() + 7L * 24 * 60 * 60 * 1000))
      val payload = mapOf(
        "userId" to uid,
        "companyName" to cleanCompany,
        "ownerName" to cleanOwner,
        "email" to email.trim().take(150),
        "plan" to SubscriptionPlan.TRIAL.code,
        "subscriptionStatus" to "trialing",
        "workingDaysPerMonth" to workingDaysPerMonth.coerceIn(1, 31),
        "pfRatePercent" to pfRatePercent.coerceIn(0.0, 25.0),
        "trialStartedAt" to FieldValue.serverTimestamp(),
        "trialEndsAt" to trialEnds,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      db.collection("users").document(uid).set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  override suspend fun updateCompanySettings(
    userId: String,
    companyName: String,
    ownerName: String,
    workingDaysPerMonth: Int,
    pfRatePercent: Double,
  ): Result<Unit> {
    val path = "users/$userId"
    return try {
      val uid = requireUserId(userId)
      val cleanCompany = companyName.trim().take(100)
      val cleanOwner = ownerName.trim().take(100)
      require(cleanCompany.isNotEmpty()) { "Company name is required." }
      require(cleanOwner.isNotEmpty()) { "Admin name is required." }
      db.collection("users").document(uid).update(
        mapOf(
          "companyName" to cleanCompany,
          "ownerName" to cleanOwner,
          "workingDaysPerMonth" to workingDaysPerMonth.coerceIn(1, 31),
          "pfRatePercent" to pfRatePercent.coerceIn(0.0, 25.0),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  override suspend fun upsertEmployee(userId: String, employee: Employee): Result<Unit> {
    var path = "users/$userId/employees"
    return try {
      val uid = requireUserId(userId)
      val cleanName = employee.name.trim().take(100)
      val cleanDept = employee.department.trim().take(60)
      require(cleanName.isNotEmpty()) { "Employee name is required." }
      require(cleanDept.isNotEmpty()) { "Department is required." }

      val colRef = db.collection("users").document(uid).collection("employees")
      val isCreate = employee.id.isBlank()
      val docRef = if (isCreate) colRef.document() else colRef.document(employee.id)
      path = docRef.path

      if (isCreate) {
        val payload = mapOf(
          "userId" to uid,
          "name" to cleanName,
          "email" to employee.email.trim().take(150),
          "phone" to employee.phone.trim().take(30),
          "department" to cleanDept,
          "designation" to employee.designation.trim().take(80),
          "monthlySalary" to employee.monthlySalary.coerceIn(0.0, 10_000_000.0),
          "pfApplicable" to employee.pfApplicable,
          "active" to employee.active,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        docRef.set(payload).await()
      } else {
        val updateMap = mapOf(
          "name" to cleanName,
          "email" to employee.email.trim().take(150),
          "phone" to employee.phone.trim().take(30),
          "department" to cleanDept,
          "designation" to employee.designation.trim().take(80),
          "monthlySalary" to employee.monthlySalary.coerceIn(0.0, 10_000_000.0),
          "pfApplicable" to employee.pfApplicable,
          "active" to employee.active,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        docRef.update(updateMap).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  override suspend fun deleteEmployee(userId: String, employeeId: String): Result<Unit> {
    val path = "users/$userId/employees/$employeeId"
    return try {
      val uid = requireUserId(userId)
      require(employeeId.isNotBlank()) { "Employee ID required." }
      db.collection("users").document(uid).collection("employees").document(employeeId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  override suspend fun upsertAttendance(userId: String, record: AttendanceRecord): Result<Unit> {
    val docId = record.id.ifBlank { "${record.date}_${record.employeeId}" }
    val path = "users/$userId/attendance/$docId"
    return try {
      val uid = requireUserId(userId)
      require(record.employeeId.isNotBlank()) { "Employee ID required." }
      require(record.date.length == 10) { "Invalid date format." }
      val docRef = db.collection("users").document(uid).collection("attendance").document(docId)
      val existing = docRef.get().await()
      if (existing.exists()) {
        docRef.update(
          mapOf(
            "employeeName" to record.employeeName.trim().take(100),
            "department" to record.department.trim().take(60),
            "status" to AttendanceStatus.fromLabel(record.status).label,
            "checkIn" to record.checkIn.trim().take(20),
            "checkOut" to record.checkOut.trim().take(20),
            "overtimeHours" to record.overtimeHours.coerceIn(0.0, 24.0),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      } else {
        docRef.set(
          mapOf(
            "userId" to uid,
            "employeeId" to record.employeeId,
            "employeeName" to record.employeeName.trim().take(100),
            "department" to record.department.trim().take(60),
            "date" to record.date,
            "status" to AttendanceStatus.fromLabel(record.status).label,
            "checkIn" to record.checkIn.trim().take(20),
            "checkOut" to record.checkOut.trim().take(20),
            "overtimeHours" to record.overtimeHours.coerceIn(0.0, 24.0),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  override suspend fun submitLeave(userId: String, leave: LeaveRequest): Result<Unit> {
    var path = "users/$userId/leaves"
    return try {
      val uid = requireUserId(userId)
      require(leave.employeeId.isNotBlank()) { "Employee selection required." }
      require(leave.reason.trim().isNotEmpty()) { "Leave reason required." }
      val docRef = db.collection("users").document(uid).collection("leaves").document()
      path = docRef.path
      docRef.set(
        mapOf(
          "userId" to uid,
          "employeeId" to leave.employeeId,
          "employeeName" to leave.employeeName.trim().take(100),
          "leaveType" to leave.leaveType,
          "fromDate" to leave.fromDate.take(20),
          "toDate" to leave.toDate.take(20),
          "days" to leave.days.coerceIn(1, 90),
          "reason" to leave.reason.trim().take(300),
          "status" to LeaveStatus.PENDING.label,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  override suspend fun updateLeaveStatus(
    userId: String,
    leaveId: String,
    newStatus: LeaveStatus,
  ): Result<Unit> {
    val path = "users/$userId/leaves/$leaveId"
    return try {
      val uid = requireUserId(userId)
      require(leaveId.isNotBlank()) { "Leave ID required." }
      require(newStatus == LeaveStatus.APPROVED || newStatus == LeaveStatus.REJECTED) {
        "Invalid leave transition."
      }
      db.collection("users").document(uid).collection("leaves").document(leaveId).update(
        mapOf(
          "status" to newStatus.label,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  override suspend fun createTask(userId: String, task: WorkTask): Result<Unit> {
    var path = "users/$userId/tasks"
    return try {
      val uid = requireUserId(userId)
      require(task.employeeId.isNotBlank()) { "Assignee required." }
      require(task.title.trim().isNotEmpty()) { "Task title required." }
      val docRef = db.collection("users").document(uid).collection("tasks").document()
      path = docRef.path
      docRef.set(
        mapOf(
          "userId" to uid,
          "employeeId" to task.employeeId,
          "employeeName" to task.employeeName.trim().take(100),
          "title" to task.title.trim().take(150),
          "description" to task.description.trim().take(500),
          "deadline" to task.deadline.take(20),
          "priority" to task.priority,
          "status" to TaskStatus.PENDING.label,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  override suspend fun updateTaskStatus(
    userId: String,
    taskId: String,
    newStatus: TaskStatus,
  ): Result<Unit> {
    val path = "users/$userId/tasks/$taskId"
    return try {
      val uid = requireUserId(userId)
      require(taskId.isNotBlank()) { "Task ID required." }
      db.collection("users").document(uid).collection("tasks").document(taskId).update(
        mapOf(
          "status" to newStatus.label,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  override suspend fun publishAnnouncement(userId: String, title: String, body: String): Result<Unit> {
    var path = "users/$userId/announcements"
    return try {
      val uid = requireUserId(userId)
      val cleanTitle = title.trim().take(150)
      val cleanBody = body.trim().take(1000)
      require(cleanTitle.isNotEmpty() && cleanBody.isNotEmpty()) { "Title and message required." }
      val docRef = db.collection("users").document(uid).collection("announcements").document()
      path = docRef.path
      docRef.set(
        mapOf(
          "userId" to uid,
          "title" to cleanTitle,
          "body" to cleanBody,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  override suspend fun savePayrollRun(userId: String, record: PayrollRecord): Result<Unit> {
    val docId = record.id.ifBlank { "${record.monthKey}_${record.employeeId}" }
    val path = "users/$userId/payrollRuns/$docId"
    return try {
      val uid = requireUserId(userId)
      require(record.monthKey.length == 7) { "Invalid month key." }
      require(record.employeeId.isNotBlank()) { "Employee ID required." }
      val docRef = db.collection("users").document(uid).collection("payrollRuns").document(docId)
      val existing = docRef.get().await()
      if (existing.exists()) {
        docRef.update(
          mapOf(
            "employeeName" to record.employeeName.trim().take(100),
            "department" to record.department.trim().take(60),
            "baseSalary" to record.baseSalary.coerceAtLeast(0.0),
            "workingDays" to record.workingDays.coerceIn(1, 31),
            "payableDays" to record.payableDays.coerceIn(0.0, 31.0),
            "absentDays" to record.absentDays.coerceIn(0.0, 31.0),
            "overtimeHours" to record.overtimeHours.coerceIn(0.0, 200.0),
            "overtimePay" to record.overtimePay.coerceAtLeast(0.0),
            "bonus" to record.bonus.coerceAtLeast(0.0),
            "pfDeduction" to record.pfDeduction.coerceAtLeast(0.0),
            "otherDeductions" to record.otherDeductions.coerceAtLeast(0.0),
            "netSalary" to record.netSalary.coerceAtLeast(0.0),
            "status" to if (record.status == "Paid") "Paid" else "Draft",
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      } else {
        docRef.set(
          mapOf(
            "userId" to uid,
            "monthKey" to record.monthKey,
            "employeeId" to record.employeeId,
            "employeeName" to record.employeeName.trim().take(100),
            "department" to record.department.trim().take(60),
            "baseSalary" to record.baseSalary.coerceAtLeast(0.0),
            "workingDays" to record.workingDays.coerceIn(1, 31),
            "payableDays" to record.payableDays.coerceIn(0.0, 31.0),
            "absentDays" to record.absentDays.coerceIn(0.0, 31.0),
            "overtimeHours" to record.overtimeHours.coerceIn(0.0, 200.0),
            "overtimePay" to record.overtimePay.coerceAtLeast(0.0),
            "bonus" to record.bonus.coerceAtLeast(0.0),
            "pfDeduction" to record.pfDeduction.coerceAtLeast(0.0),
            "otherDeductions" to record.otherDeductions.coerceAtLeast(0.0),
            "netSalary" to record.netSalary.coerceAtLeast(0.0),
            "status" to if (record.status == "Paid") "Paid" else "Draft",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  override suspend fun submitPaymentRequest(
    userId: String,
    companyName: String,
    email: String,
    plan: SubscriptionPlan,
    utr: String,
  ): Result<Unit> {
    var path = "users/$userId/paymentRequests"
    return try {
      val uid = requireUserId(userId)
      val cleanUtr = utr.trim()
      require(cleanUtr.matches(Regex("^[A-Za-z0-9]{8,30}$"))) {
        "UTR must be 8–30 alphanumeric characters."
      }
      require(plan == SubscriptionPlan.MONTHLY_649 || plan == SubscriptionPlan.ANNUAL_6200) {
        "Select Monthly (₹649) or Annual (₹6,200) plan."
      }
      val docRef = db.collection("users").document(uid).collection("paymentRequests").document()
      path = docRef.path
      docRef.set(
        mapOf(
          "userId" to uid,
          "companyName" to companyName.trim().ifEmpty { "My Company" }.take(100),
          "email" to email.trim().ifEmpty { auth.currentUser?.email ?: "admin@company.in" }.take(150),
          "plan" to plan.code,
          "amount" to plan.priceInr,
          "utr" to cleanUtr,
          "status" to "pending",
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }
}

class DemoWorkTrackRepository : WorkTrackRepository {
  private val initial = DemoDataSeeder.createInitialDemo()
  private val profileFlow = MutableStateFlow<CompanyProfile?>(initial.profile)
  private val employeesFlow = MutableStateFlow(initial.employees)
  private val attendanceFlow = MutableStateFlow(initial.attendance)
  private val leavesFlow = MutableStateFlow(initial.leaves)
  private val tasksFlow = MutableStateFlow(initial.tasks)
  private val announcementsFlow = MutableStateFlow(initial.announcements)
  private val payrollRunsFlow = MutableStateFlow(initial.payrollRuns)
  private val paymentRequestsFlow = MutableStateFlow<List<PaymentRequest>>(emptyList())

  fun resetDemo() {
    val fresh = DemoDataSeeder.createInitialDemo()
    profileFlow.value = fresh.profile
    employeesFlow.value = fresh.employees
    attendanceFlow.value = fresh.attendance
    leavesFlow.value = fresh.leaves
    tasksFlow.value = fresh.tasks
    announcementsFlow.value = fresh.announcements
    payrollRunsFlow.value = fresh.payrollRuns
    paymentRequestsFlow.value = emptyList()
  }

  fun setDemoTrialExpiredPreview(expired: Boolean) {
    val current = profileFlow.value ?: return
    val targetTime = if (expired) {
      Timestamp(Date(System.currentTimeMillis() - 2L * 60 * 60 * 1000))
    } else {
      Timestamp(Date(System.currentTimeMillis() + 7L * 24 * 60 * 60 * 1000))
    }
    profileFlow.value = current.copy(
      trialEndsAt = targetTime,
      subscriptionStatus = if (expired) "expired" else "trialing",
    )
  }

  override fun observeCompanyProfile(userId: String): Flow<CompanyProfile?> = profileFlow
  override fun observeEmployees(userId: String): Flow<List<Employee>> = employeesFlow
  override fun observeAttendance(userId: String): Flow<List<AttendanceRecord>> = attendanceFlow
  override fun observeLeaves(userId: String): Flow<List<LeaveRequest>> = leavesFlow
  override fun observeTasks(userId: String): Flow<List<WorkTask>> = tasksFlow
  override fun observeAnnouncements(userId: String): Flow<List<Announcement>> = announcementsFlow
  override fun observePayrollRuns(userId: String): Flow<List<PayrollRecord>> = payrollRunsFlow
  override fun observePaymentRequests(userId: String): Flow<List<PaymentRequest>> = paymentRequestsFlow

  override suspend fun initializeTrialProfile(
    userId: String,
    companyName: String,
    ownerName: String,
    email: String,
    workingDaysPerMonth: Int,
    pfRatePercent: Double,
  ): Result<Unit> {
    val now = Timestamp.now()
    profileFlow.value = CompanyProfile(
      id = "demo_company",
      userId = userId,
      companyName = companyName,
      ownerName = ownerName,
      email = email,
      plan = SubscriptionPlan.TRIAL.code,
      subscriptionStatus = "trialing",
      workingDaysPerMonth = workingDaysPerMonth,
      pfRatePercent = pfRatePercent,
      trialStartedAt = now,
      trialEndsAt = Timestamp(Date(System.currentTimeMillis() + 7L * 24 * 60 * 60 * 1000)),
      createdAt = now,
      updatedAt = now,
    )
    return Result.success(Unit)
  }

  override suspend fun updateCompanySettings(
    userId: String,
    companyName: String,
    ownerName: String,
    workingDaysPerMonth: Int,
    pfRatePercent: Double,
  ): Result<Unit> {
    val cur = profileFlow.value ?: return Result.failure(IllegalStateException("Missing profile"))
    profileFlow.value = cur.copy(
      companyName = companyName.trim(),
      ownerName = ownerName.trim(),
      workingDaysPerMonth = workingDaysPerMonth.coerceIn(1, 31),
      pfRatePercent = pfRatePercent.coerceIn(0.0, 25.0),
      updatedAt = Timestamp.now(),
    )
    return Result.success(Unit)
  }

  override suspend fun upsertEmployee(userId: String, employee: Employee): Result<Unit> {
    val cleanName = employee.name.trim()
    val cleanDept = employee.department.trim()
    if (cleanName.isEmpty() || cleanDept.isEmpty()) {
      return Result.failure(IllegalArgumentException("Name and department are required."))
    }
    val id = employee.id.ifBlank { "emp_${System.currentTimeMillis()}" }
    val updated = employee.copy(
      id = id,
      userId = userId,
      name = cleanName,
      department = cleanDept,
      updatedAt = Timestamp.now(),
    )
    employeesFlow.value = (employeesFlow.value.filterNot { it.id == id } + updated)
      .sortedBy { it.name.lowercase() }
    return Result.success(Unit)
  }

  override suspend fun deleteEmployee(userId: String, employeeId: String): Result<Unit> {
    employeesFlow.value = employeesFlow.value.filterNot { it.id == employeeId }
    return Result.success(Unit)
  }

  override suspend fun upsertAttendance(userId: String, record: AttendanceRecord): Result<Unit> {
    val docId = record.id.ifBlank { "${record.date}_${record.employeeId}" }
    val updated = record.copy(id = docId, userId = userId, updatedAt = Timestamp.now())
    attendanceFlow.value = (attendanceFlow.value.filterNot { it.id == docId } + updated)
      .sortedByDescending { it.date }
    return Result.success(Unit)
  }

  override suspend fun submitLeave(userId: String, leave: LeaveRequest): Result<Unit> {
    if (leave.reason.isBlank()) return Result.failure(IllegalArgumentException("Reason is required."))
    val id = "leave_${System.currentTimeMillis()}"
    val created = leave.copy(
      id = id,
      userId = userId,
      status = LeaveStatus.PENDING.label,
      createdAt = Timestamp.now(),
      updatedAt = Timestamp.now(),
    )
    leavesFlow.value = listOf(created) + leavesFlow.value
    return Result.success(Unit)
  }

  override suspend fun updateLeaveStatus(
    userId: String,
    leaveId: String,
    newStatus: LeaveStatus,
  ): Result<Unit> {
    leavesFlow.value = leavesFlow.value.map {
      if (it.id == leaveId) it.copy(status = newStatus.label, updatedAt = Timestamp.now()) else it
    }
    return Result.success(Unit)
  }

  override suspend fun createTask(userId: String, task: WorkTask): Result<Unit> {
    if (task.title.isBlank()) return Result.failure(IllegalArgumentException("Task title required."))
    val id = "task_${System.currentTimeMillis()}"
    val created = task.copy(
      id = id,
      userId = userId,
      status = TaskStatus.PENDING.label,
      createdAt = Timestamp.now(),
      updatedAt = Timestamp.now(),
    )
    tasksFlow.value = listOf(created) + tasksFlow.value
    return Result.success(Unit)
  }

  override suspend fun updateTaskStatus(
    userId: String,
    taskId: String,
    newStatus: TaskStatus,
  ): Result<Unit> {
    tasksFlow.value = tasksFlow.value.map {
      if (it.id == taskId) it.copy(status = newStatus.label, updatedAt = Timestamp.now()) else it
    }
    return Result.success(Unit)
  }

  override suspend fun publishAnnouncement(userId: String, title: String, body: String): Result<Unit> {
    if (title.isBlank() || body.isBlank()) {
      return Result.failure(IllegalArgumentException("Title and announcement text required."))
    }
    val created = Announcement(
      id = "ann_${System.currentTimeMillis()}",
      userId = userId,
      title = title.trim(),
      body = body.trim(),
      createdAt = Timestamp.now(),
      updatedAt = Timestamp.now(),
    )
    announcementsFlow.value = listOf(created) + announcementsFlow.value
    return Result.success(Unit)
  }

  override suspend fun savePayrollRun(userId: String, record: PayrollRecord): Result<Unit> {
    val docId = record.id.ifBlank { "${record.monthKey}_${record.employeeId}" }
    val updated = record.copy(id = docId, userId = userId, updatedAt = Timestamp.now())
    payrollRunsFlow.value = (payrollRunsFlow.value.filterNot { it.id == docId } + updated)
      .sortedByDescending { it.monthKey }
    return Result.success(Unit)
  }

  override suspend fun submitPaymentRequest(
    userId: String,
    companyName: String,
    email: String,
    plan: SubscriptionPlan,
    utr: String,
  ): Result<Unit> {
    val cleanUtr = utr.trim()
    if (!cleanUtr.matches(Regex("^[A-Za-z0-9]{8,30}$"))) {
      return Result.failure(IllegalArgumentException("UTR must be 8–30 alphanumeric characters."))
    }
    val req = PaymentRequest(
      id = "pay_${System.currentTimeMillis()}",
      userId = userId,
      companyName = companyName,
      email = email,
      plan = plan.code,
      amount = plan.priceInr,
      utr = cleanUtr,
      status = "pending",
      createdAt = Timestamp.now(),
      updatedAt = Timestamp.now(),
    )
    paymentRequestsFlow.value = listOf(req) + paymentRequestsFlow.value
    // In demo mode, preview activating the selected plan immediately so companies can see it!
    val cur = profileFlow.value
    if (cur != null) {
      profileFlow.value = cur.copy(
        plan = plan.code,
        subscriptionStatus = "active",
        planExpiresAt = Timestamp(
          Date(System.currentTimeMillis() + plan.durationDays.toLong() * 24 * 60 * 60 * 1000)
        ),
        updatedAt = Timestamp.now(),
      )
    }
    return Result.success(Unit)
  }
}
