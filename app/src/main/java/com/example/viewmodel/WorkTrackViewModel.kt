package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DemoWorkTrackRepository
import com.example.data.Formatters
import com.example.data.WorkTrackRepository
import com.example.model.Announcement
import com.example.model.AttendanceRecord
import com.example.model.AttendanceStatus
import com.example.model.CompanyProfile
import com.example.model.ComputedPayrollItem
import com.example.model.Employee
import com.example.model.LeaveRequest
import com.example.model.LeaveStatus
import com.example.model.LeaveType
import com.example.model.PaymentRequest
import com.example.model.PayrollCalculator
import com.example.model.PayrollRecord
import com.example.model.SubscriptionPlan
import com.example.model.TaskPriority
import com.example.model.TaskStatus
import com.example.model.WorkTask
import com.example.model.WorkspaceRole
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.ceil

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}

sealed interface AccessStatus {
  data class TrialActive(val daysLeft: Int) : AccessStatus
  data class PlanActive(val plan: SubscriptionPlan, val daysLeft: Int) : AccessStatus
  data object Expired : AccessStatus
}

data class DashboardSummary(
  val totalEmployees: Int = 0,
  val presentToday: Int = 0,
  val halfDayToday: Int = 0,
  val absentToday: Int = 0,
  val pendingLeaves: Int = 0,
  val totalMonthlyNetPayroll: Double = 0.0,
)

class WorkTrackViewModel(
  private val repository: WorkTrackRepository,
  val currentUserId: String,
  val isDemoMode: Boolean,
  initialRole: WorkspaceRole = WorkspaceRole.HR_ADMIN,
  initialDemoEmployeeId: String? = null,
) : ViewModel() {

  private fun <T> Flow<T>.toUiStateFlow(tagName: String): StateFlow<UiState<T>> =
    map<T, UiState<T>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing $tagName", rootError)
        emit(UiState.Error(rootError.message ?: "Failed to load $tagName"))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  val companyProfileState: StateFlow<UiState<CompanyProfile?>> =
    repository.observeCompanyProfile(currentUserId).toUiStateFlow("companyProfile")

  val employeesState: StateFlow<UiState<List<Employee>>> =
    repository.observeEmployees(currentUserId).toUiStateFlow("employees")

  val attendanceState: StateFlow<UiState<List<AttendanceRecord>>> =
    repository.observeAttendance(currentUserId).toUiStateFlow("attendance")

  val leavesState: StateFlow<UiState<List<LeaveRequest>>> =
    repository.observeLeaves(currentUserId).toUiStateFlow("leaves")

  val tasksState: StateFlow<UiState<List<WorkTask>>> =
    repository.observeTasks(currentUserId).toUiStateFlow("tasks")

  val announcementsState: StateFlow<UiState<List<Announcement>>> =
    repository.observeAnnouncements(currentUserId).toUiStateFlow("announcements")

  val payrollRunsState: StateFlow<UiState<List<PayrollRecord>>> =
    repository.observePayrollRuns(currentUserId).toUiStateFlow("payrollRuns")

  val paymentRequestsState: StateFlow<UiState<List<PaymentRequest>>> =
    repository.observePaymentRequests(currentUserId).toUiStateFlow("paymentRequests")

  private val _selectedRole = MutableStateFlow(initialRole)
  val selectedRole: StateFlow<WorkspaceRole> = _selectedRole.asStateFlow()

  private val _selectedEmployeeId = MutableStateFlow(initialDemoEmployeeId ?: "emp_1")
  val selectedEmployeeId: StateFlow<String> = _selectedEmployeeId.asStateFlow()

  private val _selectedDate = MutableStateFlow(Formatters.todayIso())
  val selectedDate: StateFlow<String> = _selectedDate.asStateFlow()

  private val _selectedMonthKey = MutableStateFlow(Formatters.currentMonthKey())
  val selectedMonthKey: StateFlow<String> = _selectedMonthKey.asStateFlow()

  private val _isBusy = MutableStateFlow(false)
  val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

  private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
  val snackbarMessages = _snackbarMessages.asSharedFlow()

  val accessStatus: StateFlow<AccessStatus> = companyProfileState
    .map { state ->
      val profile = (state as? UiState.Success)?.data ?: return@map AccessStatus.TrialActive(7)
      computeAccessStatus(profile)
    }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = AccessStatus.TrialActive(7),
    )

  val computedPayroll: StateFlow<List<ComputedPayrollItem>> = combine(
    companyProfileState,
    employeesState,
    attendanceState,
    payrollRunsState,
    selectedMonthKey,
  ) { profileState, empState, attState, runState, monthKey ->
    val profile = (profileState as? UiState.Success)?.data
    val workingDays = profile?.workingDaysPerMonth ?: 26
    val pfRate = profile?.pfRatePercent ?: 12.0
    val employees = (empState as? UiState.Success)?.data.orEmpty().filter { it.active }
    val attendance = (attState as? UiState.Success)?.data.orEmpty()
    val runs = (runState as? UiState.Success)?.data.orEmpty()

    employees.map { employee ->
      val existing = runs.firstOrNull {
        it.monthKey == monthKey && it.employeeId == employee.id
      }
      PayrollCalculator.computeForEmployee(
        employee = employee,
        monthKey = monthKey,
        attendanceRecords = attendance,
        workingDaysPerMonth = workingDays,
        pfRatePercent = pfRate,
        existingPayroll = existing,
      )
    }
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
    initialValue = emptyList(),
  )

  val dashboardSummary: StateFlow<DashboardSummary> = combine(
    employeesState,
    attendanceState,
    leavesState,
    computedPayroll,
  ) { empState, attState, leaveState, payroll ->
    val employees = (empState as? UiState.Success)?.data.orEmpty()
    val attendance = (attState as? UiState.Success)?.data.orEmpty()
    val leaves = (leaveState as? UiState.Success)?.data.orEmpty()
    val today = Formatters.todayIso()
    val todayRecords = attendance.filter { it.date == today }

    DashboardSummary(
      totalEmployees = employees.size,
      presentToday = todayRecords.count { it.status == AttendanceStatus.PRESENT.label },
      halfDayToday = todayRecords.count { it.status == AttendanceStatus.HALF_DAY.label },
      absentToday = todayRecords.count {
        it.status == AttendanceStatus.ABSENT.label || it.status == AttendanceStatus.UNPAID_LEAVE.label
      },
      pendingLeaves = leaves.count { it.status == LeaveStatus.PENDING.label },
      totalMonthlyNetPayroll = payroll.sumOf { it.netSalary },
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
    initialValue = DashboardSummary(),
  )

  fun setRole(role: WorkspaceRole) {
    _selectedRole.value = role
  }

  fun setSelectedEmployeeId(employeeId: String) {
    _selectedEmployeeId.value = employeeId
  }

  fun setSelectedDate(dateIso: String) {
    _selectedDate.value = dateIso
  }

  fun setSelectedMonth(monthKey: String) {
    _selectedMonthKey.value = monthKey
  }

  fun resetDemoData() {
    if (repository is DemoWorkTrackRepository) {
      repository.resetDemo()
      _snackbarMessages.tryEmit("Demo workspace reset to fresh company sample data.")
    }
  }

  fun toggleDemoTrialExpiredPreview(expired: Boolean) {
    if (repository is DemoWorkTrackRepository) {
      repository.setDemoTrialExpiredPreview(expired)
    }
  }

  fun initializeCompanyTrial(
    companyName: String,
    ownerName: String,
    email: String,
    workingDaysPerMonth: Int,
    pfRatePercent: Double,
  ) {
    runAction("7-day free trial activated!") {
      repository.initializeTrialProfile(
        userId = currentUserId,
        companyName = companyName,
        ownerName = ownerName,
        email = email,
        workingDaysPerMonth = workingDaysPerMonth,
        pfRatePercent = pfRatePercent,
      )
    }
  }

  fun updateCompanySettings(
    companyName: String,
    ownerName: String,
    workingDaysPerMonth: Int,
    pfRatePercent: Double,
  ) {
    runAction("Company payroll settings saved.") {
      repository.updateCompanySettings(
        userId = currentUserId,
        companyName = companyName,
        ownerName = ownerName,
        workingDaysPerMonth = workingDaysPerMonth,
        pfRatePercent = pfRatePercent,
      )
    }
  }

  fun saveEmployee(employee: Employee) {
    val label = if (employee.id.isBlank()) "Employee added." else "Employee updated."
    runAction(label) {
      repository.upsertEmployee(currentUserId, employee)
    }
  }

  fun deleteEmployee(employeeId: String) {
    runAction("Employee removed.") {
      repository.deleteEmployee(currentUserId, employeeId)
    }
  }

  fun markAttendance(
    employee: Employee,
    date: String,
    status: AttendanceStatus,
    overtimeHours: Double = 0.0,
    checkInOverride: String? = null,
    checkOutOverride: String? = null,
  ) {
    val existing = (attendanceState.value as? UiState.Success)?.data
      ?.firstOrNull { it.employeeId == employee.id && it.date == date }

    val checkIn = checkInOverride ?: existing?.checkIn?.ifBlank {
      if (status == AttendanceStatus.PRESENT || status == AttendanceStatus.HALF_DAY) Formatters.currentTimeLabel() else ""
    } ?: if (status == AttendanceStatus.PRESENT || status == AttendanceStatus.HALF_DAY) Formatters.currentTimeLabel() else ""

    val checkOut = checkOutOverride ?: existing?.checkOut.orEmpty()

    val record = AttendanceRecord(
      id = "${date}_${employee.id}",
      userId = currentUserId,
      employeeId = employee.id,
      employeeName = employee.name,
      department = employee.department,
      date = date,
      status = status.label,
      checkIn = checkIn,
      checkOut = checkOut,
      overtimeHours = overtimeHours.coerceIn(0.0, 24.0),
    )

    runAction("${employee.name} marked ${status.label}.") {
      repository.upsertAttendance(currentUserId, record)
    }
  }

  fun selfCheckIn(employee: Employee) {
    val today = Formatters.todayIso()
    val existing = (attendanceState.value as? UiState.Success)?.data
      ?.firstOrNull { it.employeeId == employee.id && it.date == today }
    if (existing != null && existing.checkIn.isNotBlank()) {
      _snackbarMessages.tryEmit("${employee.name} already checked in at ${existing.checkIn}.")
      return
    }
    markAttendance(
      employee = employee,
      date = today,
      status = AttendanceStatus.PRESENT,
      overtimeHours = existing?.overtimeHours ?: 0.0,
      checkInOverride = Formatters.currentTimeLabel(),
      checkOutOverride = "",
    )
  }

  fun selfCheckOut(employee: Employee) {
    val today = Formatters.todayIso()
    val existing = (attendanceState.value as? UiState.Success)?.data
      ?.firstOrNull { it.employeeId == employee.id && it.date == today }
    if (existing == null || existing.checkIn.isBlank()) {
      _snackbarMessages.tryEmit("Please Check In first before checking out.")
      return
    }
    if (existing.checkOut.isNotBlank()) {
      _snackbarMessages.tryEmit("Already checked out at ${existing.checkOut}.")
      return
    }
    markAttendance(
      employee = employee,
      date = today,
      status = AttendanceStatus.fromLabel(existing.status),
      overtimeHours = existing.overtimeHours,
      checkInOverride = existing.checkIn,
      checkOutOverride = Formatters.currentTimeLabel(),
    )
  }

  fun submitLeave(
    employee: Employee,
    leaveType: LeaveType,
    fromDate: String,
    toDate: String,
    days: Int,
    reason: String,
  ) {
    val leave = LeaveRequest(
      userId = currentUserId,
      employeeId = employee.id,
      employeeName = employee.name,
      leaveType = leaveType.label,
      fromDate = fromDate,
      toDate = toDate,
      days = days.coerceIn(1, 90),
      reason = reason,
      status = LeaveStatus.PENDING.label,
    )
    runAction("Leave application submitted.") {
      repository.submitLeave(currentUserId, leave)
    }
  }

  fun updateLeaveStatus(leaveId: String, status: LeaveStatus) {
    runAction("Leave ${status.label.lowercase()}.") {
      repository.updateLeaveStatus(currentUserId, leaveId, status)
    }
  }

  fun createTask(
    employee: Employee,
    title: String,
    description: String,
    deadline: String,
    priority: TaskPriority,
  ) {
    val task = WorkTask(
      userId = currentUserId,
      employeeId = employee.id,
      employeeName = employee.name,
      title = title,
      description = description,
      deadline = deadline,
      priority = priority.label,
      status = TaskStatus.PENDING.label,
    )
    runAction("Task assigned to ${employee.name}.") {
      repository.createTask(currentUserId, task)
    }
  }

  fun updateTaskStatus(taskId: String, status: TaskStatus) {
    runAction("Task updated to ${status.label}.") {
      repository.updateTaskStatus(currentUserId, taskId, status)
    }
  }

  fun publishAnnouncement(title: String, body: String) {
    runAction("Announcement published.") {
      repository.publishAnnouncement(currentUserId, title, body)
    }
  }

  fun savePayrollRecord(
    item: ComputedPayrollItem,
    bonus: Double,
    otherDeductions: Double,
    markAsPaid: Boolean,
  ) {
    val profile = (companyProfileState.value as? UiState.Success)?.data
    val pfRate = profile?.pfRatePercent ?: 12.0
    val recalculated = PayrollCalculator.computeForEmployee(
      employee = item.employee,
      monthKey = item.monthKey,
      attendanceRecords = (attendanceState.value as? UiState.Success)?.data.orEmpty(),
      workingDaysPerMonth = item.workingDays,
      pfRatePercent = pfRate,
      bonusOverride = bonus,
      otherDeductionsOverride = otherDeductions,
    )
    val record = PayrollRecord(
      id = "${recalculated.monthKey}_${recalculated.employee.id}",
      userId = currentUserId,
      monthKey = recalculated.monthKey,
      employeeId = recalculated.employee.id,
      employeeName = recalculated.employee.name,
      department = recalculated.employee.department,
      baseSalary = recalculated.employee.monthlySalary,
      workingDays = recalculated.workingDays,
      payableDays = recalculated.payableDays,
      absentDays = recalculated.totalDeductedDays,
      overtimeHours = recalculated.overtimeHours,
      overtimePay = recalculated.overtimePay,
      bonus = recalculated.bonus,
      pfDeduction = recalculated.pfDeduction,
      otherDeductions = recalculated.otherDeductions,
      netSalary = recalculated.netSalary,
      status = if (markAsPaid) "Paid" else "Draft",
    )
    val msg = if (markAsPaid) "Payslip finalized & marked Paid." else "Payroll draft saved."
    runAction(msg) {
      repository.savePayrollRun(currentUserId, record)
    }
  }

  fun runMonthlyPayrollForAll(markPaid: Boolean) {
    val items = computedPayroll.value
    if (items.isEmpty()) {
      _snackbarMessages.tryEmit("Add employees before calculating payroll.")
      return
    }
    viewModelScope.launch {
      _isBusy.value = true
      var successCount = 0
      for (item in items) {
        val record = PayrollRecord(
          id = "${item.monthKey}_${item.employee.id}",
          userId = currentUserId,
          monthKey = item.monthKey,
          employeeId = item.employee.id,
          employeeName = item.employee.name,
          department = item.employee.department,
          baseSalary = item.employee.monthlySalary,
          workingDays = item.workingDays,
          payableDays = item.payableDays,
          absentDays = item.totalDeductedDays,
          overtimeHours = item.overtimeHours,
          overtimePay = item.overtimePay,
          bonus = item.bonus,
          pfDeduction = item.pfDeduction,
          otherDeductions = item.otherDeductions,
          netSalary = item.netSalary,
          status = if (markPaid) "Paid" else "Draft",
        )
        if (repository.savePayrollRun(currentUserId, record).isSuccess) {
          successCount++
        }
      }
      _isBusy.value = false
      _snackbarMessages.tryEmit(
        if (markPaid) "Finalized payroll for $successCount employees."
        else "Calculated & saved payroll drafts for $successCount employees."
      )
    }
  }

  fun submitUpgradePayment(
    companyName: String,
    email: String,
    plan: SubscriptionPlan,
    utr: String,
  ) {
    val msg = if (isDemoMode) {
      "Demo preview: ${plan.displayName} (${Formatters.formatInr(plan.priceInr.toDouble())}) activated!"
    } else {
      "Payment UTR submitted! Plan will activate once verified."
    }
    runAction(msg) {
      repository.submitPaymentRequest(
        userId = currentUserId,
        companyName = companyName,
        email = email,
        plan = plan,
        utr = utr,
      )
    }
  }

  fun buildPayslipShareText(item: ComputedPayrollItem): String {
    val companyName = (companyProfileState.value as? UiState.Success)?.data?.companyName
      ?: "WorkTrack Pro Company"
    return buildString {
      appendLine("SALARY SLIP — $companyName")
      appendLine("Month: ${Formatters.formatMonthTitle(item.monthKey)}")
      appendLine("Employee: ${item.employee.name} (${item.employee.department})")
      if (item.employee.designation.isNotBlank()) {
        appendLine("Designation: ${item.employee.designation}")
      }
      appendLine("----------------------------------------")
      appendLine("Base Monthly Salary: ${Formatters.formatInr(item.employee.monthlySalary)}")
      appendLine("Payable Days: ${item.payableDays} / ${item.workingDays}")
      appendLine("Leave/Absent Deduction: -${Formatters.formatInr(item.leaveDeduction)}")
      appendLine("Overtime (${item.overtimeHours}h): +${Formatters.formatInr(item.overtimePay)}")
      appendLine("Bonus / Incentives: +${Formatters.formatInr(item.bonus)}")
      appendLine("PF Deduction: -${Formatters.formatInr(item.pfDeduction)}")
      appendLine("Other Deductions: -${Formatters.formatInr(item.otherDeductions)}")
      appendLine("----------------------------------------")
      appendLine("NET PAYABLE SALARY: ${Formatters.formatInr(item.netSalary)}")
      appendLine("Status: ${item.savedStatus}")
    }
  }

  fun buildPayrollCsv(): String {
    val items = computedPayroll.value
    val header = "Employee,Department,Month,BaseSalary,WorkingDays,PayableDays,LeaveDeduction,OvertimePay,Bonus,PF,OtherDeductions,NetSalary,Status"
    val rows = items.map { item ->
      listOf(
        "\"${item.employee.name.replace("\"", "\"\"")}\"",
        "\"${item.employee.department.replace("\"", "\"\"")}\"",
        item.monthKey,
        item.employee.monthlySalary.toLong(),
        item.workingDays,
        item.payableDays,
        item.leaveDeduction.toLong(),
        item.overtimePay.toLong(),
        item.bonus.toLong(),
        item.pfDeduction.toLong(),
        item.otherDeductions.toLong(),
        item.netSalary.toLong(),
        item.savedStatus,
      ).joinToString(",")
    }
    return (listOf(header) + rows).joinToString("\n")
  }

  private fun computeAccessStatus(profile: CompanyProfile): AccessStatus {
    val nowMs = System.currentTimeMillis()
    val plan = SubscriptionPlan.fromCode(profile.plan)
    if ((plan == SubscriptionPlan.MONTHLY_649 || plan == SubscriptionPlan.ANNUAL_6200) &&
      profile.subscriptionStatus == "active"
    ) {
      val expiryMs = profile.planExpiresAt?.toDate()?.time
      if (expiryMs == null || expiryMs > nowMs) {
        val daysLeft = if (expiryMs != null) {
          ceil((expiryMs - nowMs).toDouble() / DAY_MS).toInt().coerceAtLeast(1)
        } else {
          plan.durationDays
        }
        return AccessStatus.PlanActive(plan, daysLeft)
      }
    }
    val trialEndMs = profile.trialEndsAt?.toDate()?.time
      ?: return AccessStatus.TrialActive(7)
    val diffMs = trialEndMs - nowMs
    return if (diffMs > 0 && profile.subscriptionStatus != "expired") {
      val daysLeft = ceil(diffMs.toDouble() / DAY_MS).toInt().coerceIn(1, 7)
      AccessStatus.TrialActive(daysLeft)
    } else {
      AccessStatus.Expired
    }
  }

  private fun runAction(successMessage: String, block: suspend () -> Result<Unit>) {
    viewModelScope.launch {
      _isBusy.value = true
      val result = block()
      _isBusy.value = false
      result.onSuccess {
        _snackbarMessages.tryEmit(successMessage)
      }.onFailure { err ->
        _snackbarMessages.tryEmit(err.localizedMessage ?: "Operation failed.")
      }
    }
  }

  private companion object {
    const val TAG = "WorkTrackVM"
    const val STOP_TIMEOUT_MILLIS = 5000L
    const val DAY_MS = 24L * 60L * 60L * 1000L
  }
}
