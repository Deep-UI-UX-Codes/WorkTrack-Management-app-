package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.Formatters
import com.example.model.AttendanceRecord
import com.example.model.AttendanceStatus
import com.example.model.Employee
import com.example.model.LeaveRequest
import com.example.model.LeaveStatus
import com.example.model.LeaveType
import com.example.model.WorkspaceRole

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AttendanceAndLeavesScreen(
  employees: List<Employee>,
  attendance: List<AttendanceRecord>,
  leaves: List<LeaveRequest>,
  selectedDate: String,
  currentRole: WorkspaceRole,
  activeEmployeeId: String,
  onSelectDate: (String) -> Unit,
  onMarkAttendance: (Employee, String, AttendanceStatus, Double) -> Unit,
  onSelfCheckIn: (Employee) -> Unit,
  onSelfCheckOut: (Employee) -> Unit,
  onSubmitLeave: (Employee, LeaveType, String, String, Int, String) -> Unit,
  onUpdateLeaveStatus: (String, LeaveStatus) -> Unit,
) {
  var subTab by remember { mutableStateOf(0) } // 0 = Daily Attendance, 1 = Leaves

  val activeEmployee = remember(employees, activeEmployeeId) {
    employees.firstOrNull { it.id == activeEmployeeId } ?: employees.firstOrNull()
  }

  Column(modifier = Modifier.fillMaxSize()) {
    SingleChoiceSegmentedButtonRow(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
      SegmentedButton(
        selected = subTab == 0,
        onClick = { subTab = 0 },
        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
        modifier = Modifier.testTag("tab_daily_attendance"),
      ) {
        Text("Attendance")
      }
      SegmentedButton(
        selected = subTab == 1,
        onClick = { subTab = 1 },
        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
        modifier = Modifier.testTag("tab_leave_requests"),
      ) {
        val pendingCount = leaves.count { it.status == LeaveStatus.PENDING.label }
        Text(if (pendingCount > 0) "Leaves ($pendingCount)" else "Leaves")
      }
    }

    if (subTab == 0) {
      val dateOptions = remember {
        listOf(
          "Today" to Formatters.todayIso(),
          "Yesterday" to Formatters.dateDaysAgoIso(1),
          "2 Days Ago" to Formatters.dateDaysAgoIso(2),
        )
      }

      val visibleEmployees = remember(employees, currentRole, activeEmployee) {
        if (currentRole == WorkspaceRole.EMPLOYEE && activeEmployee != null) {
          listOf(activeEmployee)
        } else {
          employees
        }
      }

      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Self Check-In / Check-Out Card
        if (activeEmployee != null) {
          val todayRecord = attendance.firstOrNull {
            it.employeeId == activeEmployee.id && it.date == Formatters.todayIso()
          }
          item {
            Card(
              modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f), MaterialTheme.shapes.large),
              colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
              ),
            ) {
              Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column {
                    Text(
                      text = "Quick Self Check-In (${activeEmployee.name})",
                      style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                      text = when {
                        todayRecord == null -> "Not checked in today"
                        todayRecord.checkOut.isNotBlank() ->
                          "Checked In: ${todayRecord.checkIn} • Out: ${todayRecord.checkOut}"
                        todayRecord.checkIn.isNotBlank() ->
                          "Checked In at ${todayRecord.checkIn}"
                        else -> "Status: ${todayRecord.status}"
                      },
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  Icon(
                    Icons.Filled.EventAvailable,
                    contentDescription = "Self Attendance",
                    tint = MaterialTheme.colorScheme.primary,
                  )
                }
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Button(
                    onClick = { onSelfCheckIn(activeEmployee) },
                    modifier = Modifier
                      .weight(1f)
                      .testTag("check_in_button"),
                  ) {
                    Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Check In")
                  }
                  OutlinedButton(
                    onClick = { onSelfCheckOut(activeEmployee) },
                    modifier = Modifier
                      .weight(1f)
                      .testTag("check_out_button"),
                  ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Check Out")
                  }
                }
              }
            }
          }
        }

        // Date Picker Chips
        item {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            dateOptions.forEach { (label, iso) ->
              FilterChip(
                selected = selectedDate == iso,
                onClick = { onSelectDate(iso) },
                label = { Text("$label ($iso)") },
              )
            }
          }
        }

        if (visibleEmployees.isEmpty()) {
          item {
            EmptyStateCard(
              icon = Icons.Filled.HowToReg,
              title = "No staff available",
              subtitle = "Add employees first to record daily attendance.",
            )
          }
        } else {
          items(visibleEmployees, key = { it.id }) { emp ->
            val record = attendance.firstOrNull {
              it.employeeId == emp.id && it.date == selectedDate
            }
            val currentStatus = record?.status
            val overtimeHours = record?.overtimeHours ?: 0.0

            Card(
              modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), MaterialTheme.shapes.medium),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
              Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(emp.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                      text = "${emp.department} • ${Formatters.formatInr(emp.monthlySalary)}/mo",
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  StatusBadge(
                    text = currentStatus ?: "Pending",
                    containerColor = when (currentStatus) {
                      AttendanceStatus.PRESENT.label, AttendanceStatus.PAID_LEAVE.label ->
                        MaterialTheme.colorScheme.secondaryContainer
                      AttendanceStatus.HALF_DAY.label ->
                        MaterialTheme.colorScheme.tertiaryContainer
                      AttendanceStatus.ABSENT.label, AttendanceStatus.UNPAID_LEAVE.label ->
                        MaterialTheme.colorScheme.errorContainer
                      else -> MaterialTheme.colorScheme.surfaceVariant
                    },
                    contentColor = when (currentStatus) {
                      AttendanceStatus.PRESENT.label, AttendanceStatus.PAID_LEAVE.label ->
                        MaterialTheme.colorScheme.secondary
                      AttendanceStatus.HALF_DAY.label ->
                        MaterialTheme.colorScheme.tertiary
                      AttendanceStatus.ABSENT.label, AttendanceStatus.UNPAID_LEAVE.label ->
                        MaterialTheme.colorScheme.error
                      else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                  )
                }

                if (currentRole != WorkspaceRole.EMPLOYEE) {
                  FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    AttendanceStatus.entries.forEach { st ->
                      FilterChip(
                        selected = currentStatus == st.label,
                        onClick = { onMarkAttendance(emp, selectedDate, st, overtimeHours) },
                        label = { Text(st.label) },
                      )
                    }
                  }

                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = "Overtime: ${overtimeHours}h",
                      style = MaterialTheme.typography.labelLarge,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                      OutlinedButton(
                        onClick = {
                          val nextOt = (overtimeHours - 0.5).coerceAtLeast(0.0)
                          val st = AttendanceStatus.fromLabel(currentStatus ?: AttendanceStatus.PRESENT.label)
                          onMarkAttendance(emp, selectedDate, st, nextOt)
                        },
                      ) {
                        Text("-0.5h")
                      }
                      OutlinedButton(
                        onClick = {
                          val nextOt = (overtimeHours + 0.5).coerceAtMost(12.0)
                          val st = AttendanceStatus.fromLabel(currentStatus ?: AttendanceStatus.PRESENT.label)
                          onMarkAttendance(emp, selectedDate, st, nextOt)
                        },
                      ) {
                        Text("+0.5h OT")
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }
    } else {
      // Leave Management Tab
      var selectedLeaveType by remember { mutableStateOf(LeaveType.CASUAL) }
      var daysText by remember { mutableStateOf("1") }
      var reason by remember { mutableStateOf("") }
      var selectedEmpForLeave by remember(employees, activeEmployee) {
        mutableStateOf(activeEmployee ?: employees.firstOrNull())
      }

      val visibleLeaves = remember(leaves, currentRole, activeEmployee) {
        if (currentRole == WorkspaceRole.EMPLOYEE && activeEmployee != null) {
          leaves.filter { it.employeeId == activeEmployee.id }
        } else {
          leaves
        }
      }

      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        if (employees.isNotEmpty()) {
          item {
            Card(
              modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.large),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
              Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Text("Apply for Leave", style = MaterialTheme.typography.titleMedium)

                if (currentRole != WorkspaceRole.EMPLOYEE) {
                  FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    employees.forEach { emp ->
                      FilterChip(
                        selected = selectedEmpForLeave?.id == emp.id,
                        onClick = { selectedEmpForLeave = emp },
                        label = { Text(emp.name) },
                      )
                    }
                  }
                }

                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                  verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  LeaveType.entries.forEach { lt ->
                    FilterChip(
                      selected = selectedLeaveType == lt,
                      onClick = { selectedLeaveType = lt },
                      label = { Text(lt.label) },
                    )
                  }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                  OutlinedTextField(
                    value = daysText,
                    onValueChange = { daysText = it.filter { ch -> ch.isDigit() }.take(2) },
                    label = { Text("Days") },
                    singleLine = true,
                    modifier = Modifier.width(96.dp),
                  )
                  OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Reason") },
                    singleLine = true,
                    modifier = Modifier
                      .weight(1f)
                      .testTag("leave_reason_input"),
                  )
                }

                Button(
                  onClick = {
                    val emp = selectedEmpForLeave ?: return@Button
                    val days = (daysText.toIntOrNull() ?: 1).coerceIn(1, 30)
                    val today = Formatters.todayIso()
                    onSubmitLeave(emp, selectedLeaveType, today, today, days, reason.trim())
                    reason = ""
                  },
                  enabled = reason.trim().isNotEmpty() && selectedEmpForLeave != null,
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("submit_leave_button"),
                ) {
                  Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("Submit Leave Request")
                }
              }
            }
          }
        }

        if (visibleLeaves.isEmpty()) {
          item {
            EmptyStateCard(
              icon = Icons.Filled.EventBusy,
              title = "No leave requests",
              subtitle = "Leave applications submitted by employees will appear here.",
            )
          }
        } else {
          items(visibleLeaves, key = { it.id }) { leave ->
            Card(
              modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), MaterialTheme.shapes.medium),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
              Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column {
                    Text(leave.employeeName, style = MaterialTheme.typography.titleMedium)
                    Text(
                      text = "${leave.leaveType} • ${leave.days} day(s) • ${leave.fromDate}",
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  StatusBadge(
                    text = leave.status,
                    containerColor = when (leave.status) {
                      LeaveStatus.APPROVED.label -> MaterialTheme.colorScheme.secondaryContainer
                      LeaveStatus.REJECTED.label -> MaterialTheme.colorScheme.errorContainer
                      else -> MaterialTheme.colorScheme.tertiaryContainer
                    },
                    contentColor = when (leave.status) {
                      LeaveStatus.APPROVED.label -> MaterialTheme.colorScheme.secondary
                      LeaveStatus.REJECTED.label -> MaterialTheme.colorScheme.error
                      else -> MaterialTheme.colorScheme.tertiary
                    },
                  )
                }

                Text(leave.reason, style = MaterialTheme.typography.bodyMedium)

                if (currentRole != WorkspaceRole.EMPLOYEE && leave.status == LeaveStatus.PENDING.label) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    Button(
                      onClick = { onUpdateLeaveStatus(leave.id, LeaveStatus.APPROVED) },
                      colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                      ),
                      modifier = Modifier.weight(1f),
                    ) {
                      Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(Modifier.width(6.dp))
                      Text("Approve", fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedButton(
                      onClick = { onUpdateLeaveStatus(leave.id, LeaveStatus.REJECTED) },
                      modifier = Modifier.weight(1f),
                    ) {
                      Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(Modifier.width(6.dp))
                      Text("Reject", color = MaterialTheme.colorScheme.error)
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
}
