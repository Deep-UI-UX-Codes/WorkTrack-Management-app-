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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddTask
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.LockClock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.Formatters
import com.example.model.Announcement
import com.example.model.CompanyProfile
import com.example.model.Employee
import com.example.model.TaskPriority
import com.example.model.TaskStatus
import com.example.model.WorkTask
import com.example.model.WorkspaceRole

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MoreWorkspaceScreen(
  profile: CompanyProfile?,
  employees: List<Employee>,
  tasks: List<WorkTask>,
  announcements: List<Announcement>,
  currentRole: WorkspaceRole,
  activeEmployeeId: String,
  isDemoMode: Boolean,
  onCreateTask: (Employee, String, String, String, TaskPriority) -> Unit,
  onUpdateTaskStatus: (String, TaskStatus) -> Unit,
  onPublishAnnouncement: (String, String) -> Unit,
  onUpdateSettings: (String, String, Int, Double) -> Unit,
  onOpenPlans: () -> Unit,
  onResetDemo: () -> Unit,
  onSimulateTrialExpiry: () -> Unit,
) {
  var subTab by remember { mutableStateOf(0) } // 0 = Tasks, 1 = Notices, 2 = Settings & Plans

  Column(modifier = Modifier.fillMaxSize()) {
    SingleChoiceSegmentedButtonRow(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
      SegmentedButton(
        selected = subTab == 0,
        onClick = { subTab = 0 },
        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3),
      ) { Text("Tasks") }
      SegmentedButton(
        selected = subTab == 1,
        onClick = { subTab = 1 },
        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3),
      ) { Text("Notices") }
      SegmentedButton(
        selected = subTab == 2,
        onClick = { subTab = 2 },
        shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3),
      ) { Text("Settings") }
    }

    when (subTab) {
      0 -> {
        var taskTitle by remember { mutableStateOf("") }
        var taskDesc by remember { mutableStateOf("") }
        var priority by remember { mutableStateOf(TaskPriority.NORMAL) }
        var assignee by remember(employees) { mutableStateOf(employees.firstOrNull()) }

        val visibleTasks = remember(tasks, currentRole, activeEmployeeId) {
          if (currentRole == WorkspaceRole.EMPLOYEE) {
            tasks.filter { it.employeeId == activeEmployeeId }
          } else {
            tasks
          }
        }

        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          if (currentRole != WorkspaceRole.EMPLOYEE && employees.isNotEmpty()) {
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
                  Text("Assign Work Task", style = MaterialTheme.typography.titleMedium)
                  FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    employees.forEach { emp ->
                      FilterChip(
                        selected = assignee?.id == emp.id,
                        onClick = { assignee = emp },
                        label = { Text(emp.name) },
                      )
                    }
                  }
                  OutlinedTextField(
                    value = taskTitle,
                    onValueChange = { taskTitle = it },
                    label = { Text("Task Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                  )
                  OutlinedTextField(
                    value = taskDesc,
                    onValueChange = { taskDesc = it },
                    label = { Text("Details (Optional)") },
                    modifier = Modifier.fillMaxWidth(),
                  )
                  FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TaskPriority.entries.forEach { p ->
                      FilterChip(
                        selected = priority == p,
                        onClick = { priority = p },
                        label = { Text(p.label) },
                      )
                    }
                  }
                  Button(
                    onClick = {
                      val emp = assignee ?: return@Button
                      onCreateTask(emp, taskTitle.trim(), taskDesc.trim(), Formatters.dateDaysAheadIso(3), priority)
                      taskTitle = ""
                      taskDesc = ""
                    },
                    enabled = taskTitle.trim().isNotEmpty() && assignee != null,
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Icon(Icons.Filled.AddTask, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Assign Task")
                  }
                }
              }
            }
          }

          if (visibleTasks.isEmpty()) {
            item {
              EmptyStateCard(
                icon = Icons.Filled.TaskAlt,
                title = "No tasks assigned",
                subtitle = "Assign work items to employees and track completion.",
              )
            }
          } else {
            items(visibleTasks, key = { it.id }) { task ->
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
                    Text(task.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    StatusBadge(
                      text = task.status,
                      containerColor = if (task.status == TaskStatus.COMPLETED.label) {
                        MaterialTheme.colorScheme.secondaryContainer
                      } else {
                        MaterialTheme.colorScheme.primaryContainer
                      },
                      contentColor = if (task.status == TaskStatus.COMPLETED.label) {
                        MaterialTheme.colorScheme.secondary
                      } else {
                        MaterialTheme.colorScheme.primary
                      },
                    )
                  }
                  Text(
                    text = "${task.employeeName} • Due ${task.deadline} • ${task.priority}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  if (task.description.isNotBlank()) {
                    Text(task.description, style = MaterialTheme.typography.bodyMedium)
                  }
                  if (task.status != TaskStatus.COMPLETED.label) {
                    OutlinedButton(
                      onClick = { onUpdateTaskStatus(task.id, TaskStatus.COMPLETED) },
                      modifier = Modifier.fillMaxWidth(),
                    ) {
                      Text("Mark Completed")
                    }
                  }
                }
              }
            }
          }
        }
      }

      1 -> {
        var annTitle by remember { mutableStateOf("") }
        var annBody by remember { mutableStateOf("") }

        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          if (currentRole != WorkspaceRole.EMPLOYEE) {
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
                  Text("Publish Announcement", style = MaterialTheme.typography.titleMedium)
                  OutlinedTextField(
                    value = annTitle,
                    onValueChange = { annTitle = it },
                    label = { Text("Headline") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                  )
                  OutlinedTextField(
                    value = annBody,
                    onValueChange = { annBody = it },
                    label = { Text("Announcement Details") },
                    modifier = Modifier.fillMaxWidth(),
                  )
                  Button(
                    onClick = {
                      onPublishAnnouncement(annTitle.trim(), annBody.trim())
                      annTitle = ""
                      annBody = ""
                    },
                    enabled = annTitle.trim().isNotEmpty() && annBody.trim().isNotEmpty(),
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Icon(Icons.Filled.Campaign, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Publish Notice")
                  }
                }
              }
            }
          }

          if (announcements.isEmpty()) {
            item {
              EmptyStateCard(
                icon = Icons.Filled.Campaign,
                title = "No announcements yet",
                subtitle = "HR and Management notices will appear here.",
              )
            }
          } else {
            items(announcements, key = { it.id }) { ann ->
              Card(
                modifier = Modifier
                  .fillMaxWidth()
                  .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), MaterialTheme.shapes.medium),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              ) {
                Column(
                  modifier = Modifier.padding(16.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Text(ann.title, style = MaterialTheme.typography.titleMedium)
                  Text(
                    text = ann.body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }
        }
      }

      else -> {
        var companyName by remember(profile?.companyName) {
          mutableStateOf(profile?.companyName ?: "WorkTrack Company")
        }
        var ownerName by remember(profile?.ownerName) {
          mutableStateOf(profile?.ownerName ?: "HR Admin")
        }
        var workingDaysText by remember(profile?.workingDaysPerMonth) {
          mutableStateOf((profile?.workingDaysPerMonth ?: 26).toString())
        }
        var pfRateText by remember(profile?.pfRatePercent) {
          mutableStateOf((profile?.pfRatePercent ?: 12.0).toInt().toString())
        }

        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          item {
            Card(
              modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.large),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
              Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Filled.Settings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                  Spacer(Modifier.width(8.dp))
                  Text("Company Payroll Settings", style = MaterialTheme.typography.titleMedium)
                }
                OutlinedTextField(
                  value = companyName,
                  onValueChange = { companyName = it },
                  label = { Text("Company Name") },
                  singleLine = true,
                  modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                  value = ownerName,
                  onValueChange = { ownerName = it },
                  label = { Text("Admin / HR Name") },
                  singleLine = true,
                  modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                  OutlinedTextField(
                    value = workingDaysText,
                    onValueChange = { workingDaysText = it.filter { ch -> ch.isDigit() }.take(2) },
                    label = { Text("Working Days / Mo") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                  )
                  OutlinedTextField(
                    value = pfRateText,
                    onValueChange = { pfRateText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(5) },
                    label = { Text("PF Rate %") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                  )
                }
                Button(
                  onClick = {
                    val days = (workingDaysText.toIntOrNull() ?: 26).coerceIn(1, 31)
                    val pf = (pfRateText.toDoubleOrNull() ?: 12.0).coerceIn(0.0, 25.0)
                    onUpdateSettings(companyName.trim(), ownerName.trim(), days, pf)
                  },
                  enabled = companyName.trim().isNotEmpty() && ownerName.trim().isNotEmpty(),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Text("Save Payroll Rules")
                }
              }
            }
          }

          item {
            Card(
              modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f), MaterialTheme.shapes.large),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)),
            ) {
              Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Filled.WorkspacePremium, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                  Spacer(Modifier.width(8.dp))
                  Text("Subscription & Trial Plans", style = MaterialTheme.typography.titleMedium)
                }
                Text(
                  text = "7-Day Free Trial included. Upgrade anytime to Monthly (₹649/month) or Annual (₹6,200/year).",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                  onClick = onOpenPlans,
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("open_plans_button"),
                ) {
                  Text("View Plans & Upgrade")
                }
              }
            }
          }

          if (isDemoMode) {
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
                  Text("Company Demo Controls", style = MaterialTheme.typography.titleMedium)
                  OutlinedButton(
                    onClick = onSimulateTrialExpiry,
                    modifier = Modifier
                      .fillMaxWidth()
                      .testTag("simulate_trial_expiry_button"),
                  ) {
                    Icon(Icons.Filled.LockClock, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Preview 7-Day Trial Expired Paywall")
                  }
                  OutlinedButton(
                    onClick = onResetDemo,
                    modifier = Modifier
                      .fillMaxWidth()
                      .testTag("reset_demo_button"),
                  ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Reset Demo Data")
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
