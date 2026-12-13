package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.Formatters
import com.example.model.Announcement
import com.example.model.AttendanceRecord
import com.example.model.AttendanceStatus
import com.example.model.CompanyProfile
import com.example.model.Employee
import com.example.model.WorkspaceRole
import com.example.viewmodel.AccessStatus
import com.example.viewmodel.DashboardSummary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
  profile: CompanyProfile?,
  summary: DashboardSummary,
  employees: List<Employee>,
  todayAttendance: List<AttendanceRecord>,
  announcements: List<Announcement>,
  accessStatus: AccessStatus,
  isDemoMode: Boolean,
  currentRole: WorkspaceRole,
  onNavigateTab: (Int) -> Unit,
  onOpenPlans: () -> Unit,
  onOpenAddEmployee: () -> Unit,
) {
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // Trial / Demo Banner
    item {
      Card(
        modifier = Modifier
          .fillMaxWidth()
          .clickable(onClick = onOpenPlans),
        colors = CardDefaults.cardColors(
          containerColor = if (isDemoMode) {
            MaterialTheme.colorScheme.primaryContainer
          } else {
            MaterialTheme.colorScheme.secondaryContainer
          },
        ),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = when {
                isDemoMode -> "Interactive Demo Mode • ${currentRole.label}"
                accessStatus is AccessStatus.TrialActive -> "7-Day Free Trial • ${accessStatus.daysLeft} day(s) remaining"
                accessStatus is AccessStatus.PlanActive -> "${accessStatus.plan.displayName} • Active"
                else -> "Trial Expired • Upgrade Required"
              },
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Text(
              text = if (isDemoMode) {
                "Showing sample workforce. Tap to preview ₹649/mo & ₹6,200/yr plans."
              } else {
                "Plans after trial: ₹649/month or ₹6,200/year. Tap to view."
              },
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
            )
          }
          Spacer(Modifier.width(8.dp))
          Icon(
            imageVector = Icons.Filled.WorkspacePremium,
            contentDescription = "Subscription Plans",
            tint = MaterialTheme.colorScheme.primary,
          )
        }
      }
    }

    // Welcome Header
    item {
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = profile?.companyName?.ifBlank { "WorkTrack Pro" } ?: "WorkTrack Pro",
          style = MaterialTheme.typography.headlineMedium,
        )
        Text(
          text = "${Formatters.readableToday()} • ${currentRole.label} View",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    // 2x2 KPI Grid
    item {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          KpiStatCard(
            title = "Total Staff",
            value = summary.totalEmployees.toString(),
            subtitle = "Active directory",
            icon = Icons.Filled.Group,
            accentColor = MaterialTheme.colorScheme.primary,
            accentBg = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.weight(1f),
            onClick = { onNavigateTab(1) },
          )
          KpiStatCard(
            title = "Present Today",
            value = "${summary.presentToday + summary.halfDayToday}",
            subtitle = "${summary.absentToday} absent",
            icon = Icons.Filled.CheckCircle,
            accentColor = MaterialTheme.colorScheme.secondary,
            accentBg = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.weight(1f),
            onClick = { onNavigateTab(2) },
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          KpiStatCard(
            title = "Monthly Payroll",
            value = Formatters.formatInr(summary.totalMonthlyNetPayroll),
            subtitle = Formatters.formatMonthTitle(Formatters.currentMonthKey()),
            icon = Icons.Filled.AccountBalanceWallet,
            accentColor = MaterialTheme.colorScheme.primary,
            accentBg = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.weight(1f),
            onClick = { onNavigateTab(3) },
          )
          KpiStatCard(
            title = "Pending Leaves",
            value = summary.pendingLeaves.toString(),
            subtitle = "Awaiting action",
            icon = Icons.Filled.EventBusy,
            accentColor = MaterialTheme.colorScheme.tertiary,
            accentBg = MaterialTheme.colorScheme.tertiaryContainer,
            modifier = Modifier.weight(1f),
            onClick = { onNavigateTab(2) },
          )
        }
      }
    }

    // Quick Actions
    item {
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (currentRole == WorkspaceRole.HR_ADMIN) {
          AssistChip(
            onClick = onOpenAddEmployee,
            label = { Text("Add Employee") },
            leadingIcon = { Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp)) },
            modifier = Modifier.testTag("quick_add_employee"),
          )
        }
        AssistChip(
          onClick = { onNavigateTab(2) },
          label = { Text("Mark Attendance") },
          leadingIcon = { Icon(Icons.Filled.HowToReg, contentDescription = null, modifier = Modifier.size(18.dp)) },
          modifier = Modifier.testTag("quick_attendance"),
        )
        if (currentRole != WorkspaceRole.EMPLOYEE) {
          AssistChip(
            onClick = { onNavigateTab(3) },
            label = { Text("Calculate Payroll") },
            leadingIcon = { Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(18.dp)) },
            modifier = Modifier.testTag("quick_payroll"),
          )
        }
        AssistChip(
          onClick = onOpenPlans,
          label = { Text("Plans (₹649 / ₹6,200)") },
          leadingIcon = { Icon(Icons.Filled.WorkspacePremium, contentDescription = null, modifier = Modifier.size(18.dp)) },
        )
      }
    }

    // Attendance Overview Canvas Chart
    item {
      Card(
        modifier = Modifier
          .fillMaxWidth()
          .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), MaterialTheme.shapes.large),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("Today's Attendance Overview", style = MaterialTheme.typography.titleMedium)
            Icon(
              Icons.Filled.Schedule,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp),
            )
          }
          AttendanceBreakdownChart(
            presentCount = summary.presentToday,
            halfDayCount = summary.halfDayToday,
            absentCount = summary.absentToday,
            totalEmployees = summary.totalEmployees,
          )
        }
      }
    }

    // Today's Employee Status Snapshot
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Today's Workforce Status", style = MaterialTheme.typography.titleLarge)
        Button(onClick = { onNavigateTab(2) }) {
          Text("Manage")
        }
      }
    }

    if (employees.isEmpty()) {
      item {
        EmptyStateCard(
          icon = Icons.Filled.Group,
          title = "No employees added yet",
          subtitle = "Add your team members in the Staff tab to start tracking attendance and payroll.",
        )
      }
    } else {
      items(employees.take(5), key = { it.id }) { emp ->
        val record = todayAttendance.firstOrNull { it.employeeId == emp.id }
        val statusLabel = record?.status ?: "Unmarked"
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), MaterialTheme.shapes.medium),
          shape = MaterialTheme.shapes.medium,
          color = MaterialTheme.colorScheme.surface,
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(emp.name, style = MaterialTheme.typography.titleMedium)
              Text(
                text = "${emp.department}${if (record?.checkIn?.isNotBlank() == true) " • In: ${record.checkIn}" else ""}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            val (bg, fg) = when (statusLabel) {
              AttendanceStatus.PRESENT.label, AttendanceStatus.PAID_LEAVE.label ->
                MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.secondary
              AttendanceStatus.HALF_DAY.label ->
                MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.tertiary
              AttendanceStatus.ABSENT.label, AttendanceStatus.UNPAID_LEAVE.label ->
                MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.error
              else ->
                MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
            }
            StatusBadge(text = statusLabel, containerColor = bg, contentColor = fg)
          }
        }
      }
    }

    // Latest Announcement
    if (announcements.isNotEmpty()) {
      val latest = announcements.first()
      item {
        Card(
          modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), MaterialTheme.shapes.medium),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                Icons.Filled.Campaign,
                contentDescription = "Announcement",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.width(8.dp))
              Text(
                text = latest.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
              )
            }
            Text(
              text = latest.body,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}
