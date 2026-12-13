package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.model.AttendanceRecord
import com.example.model.AttendanceStatus
import com.example.model.Employee
import com.example.model.PayrollCalculator
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read app name string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("WorkTrack Pro", appName)
  }

  @Test
  fun `payroll calculator prorates absent half-day overtime and pf accurately`() {
    val emp = Employee(
      id = "e1",
      name = "Test Staff",
      department = "IT",
      monthlySalary = 26000.0,
      pfApplicable = true,
    )
    val records = listOf(
      AttendanceRecord(
        id = "2026-12-01_e1",
        employeeId = "e1",
        date = "2026-12-01",
        status = AttendanceStatus.ABSENT.label,
        overtimeHours = 0.0,
      ),
      AttendanceRecord(
        id = "2026-12-02_e1",
        employeeId = "e1",
        date = "2026-12-02",
        status = AttendanceStatus.HALF_DAY.label,
        overtimeHours = 0.0,
      ),
      AttendanceRecord(
        id = "2026-12-03_e1",
        employeeId = "e1",
        date = "2026-12-03",
        status = AttendanceStatus.PRESENT.label,
        overtimeHours = 4.0,
      ),
    )

    val result = PayrollCalculator.computeForEmployee(
      employee = emp,
      monthKey = "2026-12",
      attendanceRecords = records,
      workingDaysPerMonth = 26,
      pfRatePercent = 12.0,
      bonusOverride = 1000.0,
      otherDeductionsOverride = 200.0,
    )

    // Per-day = 1000. Deducted = 1.5 days -> 1500. Prorated base = 24500.
    // Overtime = 4h * (1000/8 * 1.5) = 4 * 187.5 = 750.
    // PF = 12% of 24500 = 2940.
    // Net = 24500 + 750 + 1000 - 2940 - 200 = 23110.
    assertEquals(24.5, result.payableDays, 0.01)
    assertEquals(1500.0, result.leaveDeduction, 0.01)
    assertEquals(750.0, result.overtimePay, 0.01)
    assertEquals(2940.0, result.pfDeduction, 0.01)
    assertEquals(23110.0, result.netSalary, 0.01)
  }
}
