package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.Formatters
import com.example.model.Employee
import com.example.model.WorkspaceRole

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EmployeesScreen(
  employees: List<Employee>,
  currentRole: WorkspaceRole,
  showAddSheetInitially: Boolean,
  onConsumeAddSheetTrigger: () -> Unit,
  onSaveEmployee: (Employee) -> Unit,
  onDeleteEmployee: (String) -> Unit,
) {
  var searchQuery by remember { mutableStateOf("") }
  var selectedDepartment by remember { mutableStateOf("All") }
  var editingEmployee by remember { mutableStateOf<Employee?>(null) }
  var showEditorSheet by remember { mutableStateOf(false) }
  var deleteTarget by remember { mutableStateOf<Employee?>(null) }

  if (showAddSheetInitially) {
    editingEmployee = null
    showEditorSheet = true
    onConsumeAddSheetTrigger()
  }

  val departments = remember(employees) {
    listOf("All") + employees.map { it.department }.filter { it.isNotBlank() }.distinct().sorted()
  }

  val filteredEmployees = remember(employees, searchQuery, selectedDepartment) {
    employees.filter { emp ->
      val matchesDept = selectedDepartment == "All" || emp.department.equals(selectedDepartment, ignoreCase = true)
      val q = searchQuery.trim().lowercase()
      val matchesQuery = q.isEmpty() ||
        emp.name.lowercase().contains(q) ||
        emp.department.lowercase().contains(q) ||
        emp.designation.lowercase().contains(q)
      matchesDept && matchesQuery
    }
  }

  Scaffold(
    floatingActionButton = {
      if (currentRole == WorkspaceRole.HR_ADMIN) {
        FloatingActionButton(
          onClick = {
            editingEmployee = null
            showEditorSheet = true
          },
          modifier = Modifier.testTag("add_employee_fab"),
        ) {
          Icon(Icons.Filled.Add, contentDescription = "Add Employee")
        }
      }
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        OutlinedTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          placeholder = { Text("Search employees by name, role, or dept...") },
          leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("employee_search_input"),
        )
      }

      if (departments.size > 1) {
        item {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            departments.forEach { dept ->
              FilterChip(
                selected = selectedDepartment == dept,
                onClick = { selectedDepartment = dept },
                label = { Text(dept) },
              )
            }
          }
        }
      }

      if (filteredEmployees.isEmpty()) {
        item {
          EmptyStateCard(
            icon = Icons.Filled.Group,
            title = "No matching employees",
            subtitle = if (currentRole == WorkspaceRole.HR_ADMIN) {
              "Tap + to add your first employee with base salary and PF configuration."
            } else {
              "No employees match your current filter."
            },
          )
        }
      } else {
        items(filteredEmployees, key = { it.id }) { emp ->
          Card(
            modifier = Modifier
              .fillMaxWidth()
              .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), MaterialTheme.shapes.medium),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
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
                Row(
                  modifier = Modifier.weight(1f),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  Box(
                    modifier = Modifier
                      .size(44.dp)
                      .clip(CircleShape)
                      .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                  ) {
                    val initials = emp.name.split(" ")
                      .take(2)
                      .mapNotNull { it.firstOrNull()?.uppercaseChar() }
                      .joinToString("")
                      .ifBlank { "E" }
                    Text(
                      text = initials,
                      style = MaterialTheme.typography.titleMedium,
                      color = MaterialTheme.colorScheme.primary,
                      fontWeight = FontWeight.Bold,
                    )
                  }
                  Column {
                    Text(emp.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                      text = "${emp.department}${if (emp.designation.isNotBlank()) " • ${emp.designation}" else ""}",
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
                Text(
                  text = "${Formatters.formatInr(emp.monthlySalary)}/mo",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.primary,
                  fontWeight = FontWeight.Bold,
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  StatusBadge(
                    text = if (emp.pfApplicable) "PF Active" else "No PF",
                    containerColor = if (emp.pfApplicable) {
                      MaterialTheme.colorScheme.secondaryContainer
                    } else {
                      MaterialTheme.colorScheme.surfaceVariant
                    },
                    contentColor = if (emp.pfApplicable) {
                      MaterialTheme.colorScheme.secondary
                    } else {
                      MaterialTheme.colorScheme.onSurfaceVariant
                    },
                  )
                  if (emp.phone.isNotBlank()) {
                    StatusBadge(
                      text = emp.phone,
                      containerColor = MaterialTheme.colorScheme.surfaceVariant,
                      contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }

                if (currentRole == WorkspaceRole.HR_ADMIN) {
                  Row {
                    IconButton(
                      onClick = {
                        editingEmployee = emp
                        showEditorSheet = true
                      },
                    ) {
                      Icon(Icons.Filled.Edit, contentDescription = "Edit ${emp.name}")
                    }
                    IconButton(onClick = { deleteTarget = emp }) {
                      Icon(
                        Icons.Filled.DeleteOutline,
                        contentDescription = "Delete ${emp.name}",
                        tint = MaterialTheme.colorScheme.error,
                      )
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

  if (showEditorSheet) {
    EmployeeEditorBottomSheet(
      initial = editingEmployee,
      onDismiss = { showEditorSheet = false },
      onSave = { employee ->
        onSaveEmployee(employee)
        showEditorSheet = false
      },
    )
  }

  if (deleteTarget != null) {
    AlertDialog(
      onDismissRequest = { deleteTarget = null },
      title = { Text("Remove Employee") },
      text = { Text("Remove ${deleteTarget?.name} from your active directory?") },
      confirmButton = {
        Button(
          onClick = {
            deleteTarget?.id?.let(onDeleteEmployee)
            deleteTarget = null
          },
        ) {
          Text("Remove")
        }
      },
      dismissButton = {
        TextButton(onClick = { deleteTarget = null }) {
          Text("Cancel")
        }
      },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EmployeeEditorBottomSheet(
  initial: Employee?,
  onDismiss: () -> Unit,
  onSave: (Employee) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var name by remember(initial) { mutableStateOf(initial?.name ?: "") }
  var email by remember(initial) { mutableStateOf(initial?.email ?: "") }
  var phone by remember(initial) { mutableStateOf(initial?.phone ?: "") }
  var department by remember(initial) { mutableStateOf(initial?.department ?: "Engineering") }
  var designation by remember(initial) { mutableStateOf(initial?.designation ?: "") }
  var salaryText by remember(initial) {
    mutableStateOf(if (initial != null && initial.monthlySalary > 0) initial.monthlySalary.toLong().toString() else "")
  }
  var pfApplicable by remember(initial) { mutableStateOf(initial?.pfApplicable ?: true) }
  var errorText by remember { mutableStateOf<String?>(null) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = if (initial == null) "Add New Employee" else "Edit Employee",
        style = MaterialTheme.typography.headlineSmall,
      )

      OutlinedTextField(
        value = name,
        onValueChange = { name = it; errorText = null },
        label = { Text("Full Name *") },
        singleLine = true,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("emp_name_input"),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = department,
          onValueChange = { department = it; errorText = null },
          label = { Text("Department *") },
          singleLine = true,
          modifier = Modifier
            .weight(1f)
            .testTag("emp_dept_input"),
        )
        OutlinedTextField(
          value = salaryText,
          onValueChange = { salaryText = it.filter { ch -> ch.isDigit() }.take(8); errorText = null },
          label = { Text("Monthly Salary (₹) *") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier
            .weight(1f)
            .testTag("emp_salary_input"),
        )
      }

      OutlinedTextField(
        value = designation,
        onValueChange = { designation = it },
        label = { Text("Designation") },
        placeholder = { Text("e.g., Sales Executive") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = email,
          onValueChange = { email = it },
          label = { Text("Email") },
          singleLine = true,
          modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
          value = phone,
          onValueChange = { phone = it },
          label = { Text("Phone") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
          singleLine = true,
          modifier = Modifier.weight(1f),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text("Provident Fund (PF) Applicable", style = MaterialTheme.typography.titleMedium)
          Text(
            text = "Deducts company PF % automatically during salary calculation",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Switch(checked = pfApplicable, onCheckedChange = { pfApplicable = it })
      }

      if (errorText != null) {
        Text(errorText.orEmpty(), color = MaterialTheme.colorScheme.error)
      }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(bottom = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        TextButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
          Text("Cancel")
        }
        Button(
          onClick = {
            if (name.trim().isEmpty()) {
              errorText = "Employee name is required."
              return@Button
            }
            if (department.trim().isEmpty()) {
              errorText = "Department is required."
              return@Button
            }
            val salary = salaryText.toDoubleOrNull() ?: 0.0
            onSave(
              Employee(
                id = initial?.id ?: "",
                userId = initial?.userId ?: "",
                name = name.trim(),
                email = email.trim(),
                phone = phone.trim(),
                department = department.trim(),
                designation = designation.trim(),
                monthlySalary = salary,
                pfApplicable = pfApplicable,
                active = true,
              )
            )
          },
          modifier = Modifier
            .weight(2f)
            .testTag("save_employee_button"),
        ) {
          Text("Save Employee")
        }
      }
    }
  }
}
