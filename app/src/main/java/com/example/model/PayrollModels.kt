package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlin.math.roundToLong

enum class WorkspaceRole(val label: String) {
  HR_ADMIN("HR Admin"),
  MANAGEMENT("Management"),
  EMPLOYEE("Employee"),
}

enum class SubscriptionPlan(
  val code: String,
  val displayName: String,
  val priceInr: Int,
  val billingCycle: String,
  val durationDays: Int,
) {
  TRIAL("trial", "7-Day Free Trial", 0, "7 days free", 7),
  MONTHLY_649("monthly_649", "Monthly Pro", 649, "per month", 30),
  ANNUAL_6200("annual_6200", "Annual Pro", 6200, "per year", 365);

  companion object {
    fun fromCode(code: String): SubscriptionPlan =
      entries.firstOrNull { it.code == code } ?: TRIAL
  }
}

enum class AttendanceStatus(val label: String) {
  PRESENT("Present"),
  ABSENT("Absent"),
  HALF_DAY("Half Day"),
  PAID_LEAVE("Paid Leave"),
  UNPAID_LEAVE("Unpaid Leave");

  companion object {
    fun fromLabel(label: String): AttendanceStatus =
      entries.firstOrNull { it.label == label } ?: PRESENT
  }
}

enum class LeaveType(val label: String) {
  CASUAL("Casual Leave"),
  SICK("Sick Leave"),
  PAID("Paid Leave"),
  UNPAID("Unpaid Leave");

  companion object {
    fun fromLabel(label: String): LeaveType =
      entries.firstOrNull { it.label == label } ?: CASUAL
  }
}

enum class LeaveStatus(val label: String) {
  PENDING("Pending"),
  APPROVED("Approved"),
  REJECTED("Rejected");

  companion object {
    fun fromLabel(label: String): LeaveStatus =
      entries.firstOrNull { it.label == label } ?: PENDING
  }
}

enum class TaskPriority(val label: String) {
  NORMAL("Normal"),
  HIGH("High"),
  URGENT("Urgent");

  companion object {
    fun fromLabel(label: String): TaskPriority =
      entries.firstOrNull { it.label == label } ?: NORMAL
  }
}

enum class TaskStatus(val label: String) {
  PENDING("Pending"),
  IN_PROGRESS("In Progress"),
  COMPLETED("Completed");

  companion object {
    fun fromLabel(label: String): TaskStatus =
      entries.firstOrNull { it.label == label } ?: PENDING
  }
}

@Keep
@IgnoreExtraProperties
data class CompanyProfile(
  @DocumentId val id: String = "",
  val userId: String = "",
  val companyName: String = "",
  val ownerName: String = "",
  val email: String = "",
  val plan: String = SubscriptionPlan.TRIAL.code,
  val subscriptionStatus: String = "trialing",
  val workingDaysPerMonth: Int = 26,
  val pfRatePercent: Double = 12.0,
  @ServerTimestamp val trialStartedAt: Timestamp? = null,
  val trialEndsAt: Timestamp? = null,
  val planExpiresAt: Timestamp? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Employee(
  @DocumentId val id: String = "",
  val userId: String = "",
  val name: String = "",
  val email: String = "",
  val phone: String = "",
  val department: String = "",
  val designation: String = "",
  val monthlySalary: Double = 0.0,
  val pfApplicable: Boolean = true,
  val active: Boolean = true,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AttendanceRecord(
  @DocumentId val id: String = "",
  val userId: String = "",
  val employeeId: String = "",
  val employeeName: String = "",
  val department: String = "",
  val date: String = "",
  val status: String = AttendanceStatus.PRESENT.label,
  val checkIn: String = "",
  val checkOut: String = "",
  val overtimeHours: Double = 0.0,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LeaveRequest(
  @DocumentId val id: String = "",
  val userId: String = "",
  val employeeId: String = "",
  val employeeName: String = "",
  val leaveType: String = LeaveType.CASUAL.label,
  val fromDate: String = "",
  val toDate: String = "",
  val days: Int = 1,
  val reason: String = "",
  val status: String = LeaveStatus.PENDING.label,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class WorkTask(
  @DocumentId val id: String = "",
  val userId: String = "",
  val employeeId: String = "",
  val employeeName: String = "",
  val title: String = "",
  val description: String = "",
  val deadline: String = "",
  val priority: String = TaskPriority.NORMAL.label,
  val status: String = TaskStatus.PENDING.label,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Announcement(
  @DocumentId val id: String = "",
  val userId: String = "",
  val title: String = "",
  val body: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PayrollRecord(
  @DocumentId val id: String = "",
  val userId: String = "",
  val monthKey: String = "",
  val employeeId: String = "",
  val employeeName: String = "",
  val department: String = "",
  val baseSalary: Double = 0.0,
  val workingDays: Int = 26,
  val payableDays: Double = 26.0,
  val absentDays: Double = 0.0,
  val overtimeHours: Double = 0.0,
  val overtimePay: Double = 0.0,
  val bonus: Double = 0.0,
  val pfDeduction: Double = 0.0,
  val otherDeductions: Double = 0.0,
  val netSalary: Double = 0.0,
  val status: String = "Draft",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PaymentRequest(
  @DocumentId val id: String = "",
  val userId: String = "",
  val companyName: String = "",
  val email: String = "",
  val plan: String = SubscriptionPlan.MONTHLY_649.code,
  val amount: Int = 649,
  val utr: String = "",
  val status: String = "pending",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class ComputedPayrollItem(
  val employee: Employee,
  val monthKey: String,
  val workingDays: Int,
  val presentDaysLogged: Int,
  val paidLeaveDaysLogged: Int,
  val halfDaysLogged: Int,
  val absentDaysLogged: Int,
  val unpaidLeaveDaysLogged: Int,
  val totalDeductedDays: Double,
  val payableDays: Double,
  val perDayRate: Double,
  val leaveDeduction: Double,
  val overtimeHours: Double,
  val overtimePay: Double,
  val bonus: Double,
  val pfDeduction: Double,
  val otherDeductions: Double,
  val netSalary: Double,
  val savedStatus: String,
)

object PayrollCalculator {
  fun computeForEmployee(
    employee: Employee,
    monthKey: String,
    attendanceRecords: List<AttendanceRecord>,
    workingDaysPerMonth: Int,
    pfRatePercent: Double,
    existingPayroll: PayrollRecord? = null,
    bonusOverride: Double? = null,
    otherDeductionsOverride: Double? = null,
  ): ComputedPayrollItem {
    val workingDays = workingDaysPerMonth.coerceIn(1, 31)
    val monthAttendance = attendanceRecords.filter {
      it.employeeId == employee.id && it.date.startsWith(monthKey)
    }

    var presentCount = 0
    var paidLeaveCount = 0
    var halfDayCount = 0
    var absentCount = 0
    var unpaidLeaveCount = 0
    var overtimeHours = 0.0

    for (record in monthAttendance) {
      overtimeHours += record.overtimeHours.coerceAtLeast(0.0)
      when (AttendanceStatus.fromLabel(record.status)) {
        AttendanceStatus.PRESENT -> presentCount++
        AttendanceStatus.PAID_LEAVE -> paidLeaveCount++
        AttendanceStatus.HALF_DAY -> halfDayCount++
        AttendanceStatus.ABSENT -> absentCount++
        AttendanceStatus.UNPAID_LEAVE -> unpaidLeaveCount++
      }
    }

    val deductedDays = (absentCount + unpaidLeaveCount + halfDayCount * 0.5)
      .coerceIn(0.0, workingDays.toDouble())
    val payableDays = (workingDays - deductedDays).coerceIn(0.0, workingDays.toDouble())
    val baseSalary = employee.monthlySalary.coerceAtLeast(0.0)
    val perDayRate = baseSalary / workingDays.toDouble()
    val leaveDeduction = (deductedDays * perDayRate).roundToLong().toDouble()

    val overtimeHourlyRate = (perDayRate / 8.0) * 1.5
    val overtimePay = (overtimeHours * overtimeHourlyRate).roundToLong().toDouble()

    val bonus = (bonusOverride ?: existingPayroll?.bonus ?: 0.0).coerceAtLeast(0.0)
    val otherDeductions =
      (otherDeductionsOverride ?: existingPayroll?.otherDeductions ?: 0.0).coerceAtLeast(0.0)

    val proratedBase = (baseSalary - leaveDeduction).coerceAtLeast(0.0)
    val pfDeduction = if (employee.pfApplicable) {
      (proratedBase * (pfRatePercent.coerceIn(0.0, 25.0) / 100.0)).roundToLong().toDouble()
    } else {
      0.0
    }

    val netSalary = (proratedBase + overtimePay + bonus - pfDeduction - otherDeductions)
      .coerceAtLeast(0.0)
      .roundToLong()
      .toDouble()

    return ComputedPayrollItem(
      employee = employee,
      monthKey = monthKey,
      workingDays = workingDays,
      presentDaysLogged = presentCount,
      paidLeaveDaysLogged = paidLeaveCount,
      halfDaysLogged = halfDayCount,
      absentDaysLogged = absentCount,
      unpaidLeaveDaysLogged = unpaidLeaveCount,
      totalDeductedDays = deductedDays,
      payableDays = payableDays,
      perDayRate = perDayRate.roundToLong().toDouble(),
      leaveDeduction = leaveDeduction,
      overtimeHours = overtimeHours,
      overtimePay = overtimePay,
      bonus = bonus,
      pfDeduction = pfDeduction,
      otherDeductions = otherDeductions,
      netSalary = netSalary,
      savedStatus = existingPayroll?.status ?: "Draft",
    )
  }
}
