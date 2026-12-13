package com.example.data

import com.example.model.Announcement
import com.example.model.AttendanceRecord
import com.example.model.AttendanceStatus
import com.example.model.CompanyProfile
import com.example.model.Employee
import com.example.model.LeaveRequest
import com.example.model.LeaveStatus
import com.example.model.LeaveType
import com.example.model.PayrollRecord
import com.example.model.SubscriptionPlan
import com.example.model.TaskPriority
import com.example.model.TaskStatus
import com.example.model.WorkTask
import com.google.firebase.Timestamp
import java.util.Date

data class DemoWorkspaceSnapshot(
  val profile: CompanyProfile,
  val employees: List<Employee>,
  val attendance: List<AttendanceRecord>,
  val leaves: List<LeaveRequest>,
  val tasks: List<WorkTask>,
  val announcements: List<Announcement>,
  val payrollRuns: List<PayrollRecord>,
)

object DemoDataSeeder {
  fun createInitialDemo(): DemoWorkspaceSnapshot {
    val now = Timestamp.now()
    val trialEnd = Timestamp(Date(System.currentTimeMillis() + 7L * 24 * 60 * 60 * 1000))
    val today = Formatters.todayIso()
    val monthKey = Formatters.currentMonthKey()

    val profile = CompanyProfile(
      id = "demo_company",
      userId = "demo_user",
      companyName = "BharatTech Industries Pvt Ltd",
      ownerName = "Demo HR Admin",
      email = "demo@worktrackpro.in",
      plan = SubscriptionPlan.TRIAL.code,
      subscriptionStatus = "trialing",
      workingDaysPerMonth = 26,
      pfRatePercent = 12.0,
      trialStartedAt = now,
      trialEndsAt = trialEnd,
      createdAt = now,
      updatedAt = now,
    )

    val employees = listOf(
      Employee(
        id = "emp_1",
        userId = "demo_user",
        name = "Rahul Sharma",
        email = "rahul.sharma@bharattech.in",
        phone = "+91 98765 43210",
        department = "Engineering",
        designation = "Senior Android Developer",
        monthlySalary = 45000.0,
        pfApplicable = true,
        active = true,
        createdAt = now,
        updatedAt = now,
      ),
      Employee(
        id = "emp_2",
        userId = "demo_user",
        name = "Priya Verma",
        email = "priya.verma@bharattech.in",
        phone = "+91 98201 11223",
        department = "HR & Ops",
        designation = "HR Executive",
        monthlySalary = 32000.0,
        pfApplicable = true,
        active = true,
        createdAt = now,
        updatedAt = now,
      ),
      Employee(
        id = "emp_3",
        userId = "demo_user",
        name = "Amit Kumar",
        email = "amit.kumar@bharattech.in",
        phone = "+91 97111 88990",
        department = "Sales",
        designation = "Regional Sales Lead",
        monthlySalary = 38000.0,
        pfApplicable = true,
        active = true,
        createdAt = now,
        updatedAt = now,
      ),
      Employee(
        id = "emp_4",
        userId = "demo_user",
        name = "Neha Singh",
        email = "neha.singh@bharattech.in",
        phone = "+91 98990 44556",
        department = "Finance",
        designation = "Payroll Accountant",
        monthlySalary = 35000.0,
        pfApplicable = true,
        active = true,
        createdAt = now,
        updatedAt = now,
      ),
      Employee(
        id = "emp_5",
        userId = "demo_user",
        name = "Rohit Patel",
        email = "rohit.patel@bharattech.in",
        phone = "+91 99100 77665",
        department = "Engineering",
        designation = "QA Engineer",
        monthlySalary = 28000.0,
        pfApplicable = false,
        active = true,
        createdAt = now,
        updatedAt = now,
      ),
    )

    val attendance = buildList {
      val yesterday = Formatters.dateDaysAgoIso(1)
      val twoDaysAgo = Formatters.dateDaysAgoIso(2)

      // Today's attendance
      add(
        AttendanceRecord(
          id = "${today}_emp_1",
          userId = "demo_user",
          employeeId = "emp_1",
          employeeName = "Rahul Sharma",
          department = "Engineering",
          date = today,
          status = AttendanceStatus.PRESENT.label,
          checkIn = "09:18 AM",
          checkOut = "",
          overtimeHours = 1.5,
          createdAt = now,
          updatedAt = now,
        )
      )
      add(
        AttendanceRecord(
          id = "${today}_emp_2",
          userId = "demo_user",
          employeeId = "emp_2",
          employeeName = "Priya Verma",
          department = "HR & Ops",
          date = today,
          status = AttendanceStatus.PRESENT.label,
          checkIn = "09:05 AM",
          checkOut = "",
          overtimeHours = 0.0,
          createdAt = now,
          updatedAt = now,
        )
      )
      add(
        AttendanceRecord(
          id = "${today}_emp_3",
          userId = "demo_user",
          employeeId = "emp_3",
          employeeName = "Amit Kumar",
          department = "Sales",
          date = today,
          status = AttendanceStatus.HALF_DAY.label,
          checkIn = "09:30 AM",
          checkOut = "01:45 PM",
          overtimeHours = 0.0,
          createdAt = now,
          updatedAt = now,
        )
      )
      add(
        AttendanceRecord(
          id = "${today}_emp_4",
          userId = "demo_user",
          employeeId = "emp_4",
          employeeName = "Neha Singh",
          department = "Finance",
          date = today,
          status = AttendanceStatus.PRESENT.label,
          checkIn = "09:12 AM",
          checkOut = "",
          overtimeHours = 0.0,
          createdAt = now,
          updatedAt = now,
        )
      )
      add(
        AttendanceRecord(
          id = "${today}_emp_5",
          userId = "demo_user",
          employeeId = "emp_5",
          employeeName = "Rohit Patel",
          department = "Engineering",
          date = today,
          status = AttendanceStatus.ABSENT.label,
          checkIn = "",
          checkOut = "",
          overtimeHours = 0.0,
          createdAt = now,
          updatedAt = now,
        )
      )

      // Earlier days in same month (only if same monthKey so salary calculations stay accurate)
      if (yesterday.startsWith(monthKey)) {
        add(
          AttendanceRecord(
            id = "${yesterday}_emp_1",
            userId = "demo_user",
            employeeId = "emp_1",
            employeeName = "Rahul Sharma",
            department = "Engineering",
            date = yesterday,
            status = AttendanceStatus.PRESENT.label,
            checkIn = "09:10 AM",
            checkOut = "07:30 PM",
            overtimeHours = 2.0,
            createdAt = now,
            updatedAt = now,
          )
        )
        add(
          AttendanceRecord(
            id = "${yesterday}_emp_3",
            userId = "demo_user",
            employeeId = "emp_3",
            employeeName = "Amit Kumar",
            department = "Sales",
            date = yesterday,
            status = AttendanceStatus.UNPAID_LEAVE.label,
            checkIn = "",
            checkOut = "",
            overtimeHours = 0.0,
            createdAt = now,
            updatedAt = now,
          )
        )
      }
      if (twoDaysAgo.startsWith(monthKey)) {
        add(
          AttendanceRecord(
            id = "${twoDaysAgo}_emp_5",
            userId = "demo_user",
            employeeId = "emp_5",
            employeeName = "Rohit Patel",
            department = "Engineering",
            date = twoDaysAgo,
            status = AttendanceStatus.HALF_DAY.label,
            checkIn = "09:20 AM",
            checkOut = "01:30 PM",
            overtimeHours = 0.0,
            createdAt = now,
            updatedAt = now,
          )
        )
      }
    }

    val leaves = listOf(
      LeaveRequest(
        id = "leave_1",
        userId = "demo_user",
        employeeId = "emp_5",
        employeeName = "Rohit Patel",
        leaveType = LeaveType.SICK.label,
        fromDate = today,
        toDate = today,
        days = 1,
        reason = "Seasonal fever and rest advised by doctor.",
        status = LeaveStatus.PENDING.label,
        createdAt = now,
        updatedAt = now,
      ),
      LeaveRequest(
        id = "leave_2",
        userId = "demo_user",
        employeeId = "emp_3",
        employeeName = "Amit Kumar",
        leaveType = LeaveType.CASUAL.label,
        fromDate = Formatters.dateDaysAheadIso(3),
        toDate = Formatters.dateDaysAheadIso(4),
        days = 2,
        reason = "Family function out of town.",
        status = LeaveStatus.PENDING.label,
        createdAt = now,
        updatedAt = now,
      ),
      LeaveRequest(
        id = "leave_3",
        userId = "demo_user",
        employeeId = "emp_2",
        employeeName = "Priya Verma",
        leaveType = LeaveType.PAID.label,
        fromDate = Formatters.dateDaysAgoIso(5),
        toDate = Formatters.dateDaysAgoIso(5),
        days = 1,
        reason = "Personal errand.",
        status = LeaveStatus.APPROVED.label,
        createdAt = now,
        updatedAt = now,
      ),
    )

    val tasks = listOf(
      WorkTask(
        id = "task_1",
        userId = "demo_user",
        employeeId = "emp_4",
        employeeName = "Neha Singh",
        title = "Finalize Monthly PF & TDS Sheet",
        description = "Reconcile attendance deductions and PF contributions before salary payout.",
        deadline = Formatters.dateDaysAheadIso(2),
        priority = TaskPriority.URGENT.label,
        status = TaskStatus.IN_PROGRESS.label,
        createdAt = now,
        updatedAt = now,
      ),
      WorkTask(
        id = "task_2",
        userId = "demo_user",
        employeeId = "emp_1",
        employeeName = "Rahul Sharma",
        title = "Biometric Shift Sync Integration",
        description = "Verify morning check-in cutoff rules for engineering team.",
        deadline = Formatters.dateDaysAheadIso(4),
        priority = TaskPriority.HIGH.label,
        status = TaskStatus.PENDING.label,
        createdAt = now,
        updatedAt = now,
      ),
      WorkTask(
        id = "task_3",
        userId = "demo_user",
        employeeId = "emp_2",
        employeeName = "Priya Verma",
        title = "Onboard 2 New Sales Associates",
        description = "Collect PAN, bank details, and offer letters.",
        deadline = Formatters.dateDaysAheadIso(1),
        priority = TaskPriority.NORMAL.label,
        status = TaskStatus.COMPLETED.label,
        createdAt = now,
        updatedAt = now,
      ),
    )

    val announcements = listOf(
      Announcement(
        id = "ann_1",
        userId = "demo_user",
        title = "Monthly Salary Processing Schedule",
        body = "All attendance corrections and overtime approvals must be submitted by the 28th. Payslips will be released on the 1st.",
        createdAt = now,
        updatedAt = now,
      ),
      Announcement(
        id = "ann_2",
        userId = "demo_user",
        title = "WorkTrack Pro Digital Attendance Active",
        body = "Employees can now check in and check out directly from the Attendance tab and apply for leave seamlessly.",
        createdAt = now,
        updatedAt = now,
      ),
    )

    return DemoWorkspaceSnapshot(
      profile = profile,
      employees = employees,
      attendance = attendance,
      leaves = leaves,
      tasks = tasks,
      announcements = announcements,
      payrollRuns = emptyList(),
    )
  }
}
