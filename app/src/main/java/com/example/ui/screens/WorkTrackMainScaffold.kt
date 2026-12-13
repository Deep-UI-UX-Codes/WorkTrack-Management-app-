package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Formatters
import com.example.model.WorkspaceRole
import com.example.viewmodel.AccessStatus
import com.example.viewmodel.UiState
import com.example.viewmodel.WorkTrackViewModel

private data class NavDestination(
  val label: String,
  val icon: ImageVector,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkTrackMainScaffold(
  viewModel: WorkTrackViewModel,
  userEmail: String,
  userDisplayName: String,
  onExitDemoOrSignOut: () -> Unit,
  onSwitchToDemoFromExpired: (() -> Unit)? = null,
) {
  val profileState by viewModel.companyProfileState.collectAsStateWithLifecycle()
  val employeesState by viewModel.employeesState.collectAsStateWithLifecycle()
  val attendanceState by viewModel.attendanceState.collectAsStateWithLifecycle()
  val leavesState by viewModel.leavesState.collectAsStateWithLifecycle()
  val tasksState by viewModel.tasksState.collectAsStateWithLifecycle()
  val announcementsState by viewModel.announcementsState.collectAsStateWithLifecycle()
  val paymentRequestsState by viewModel.paymentRequestsState.collectAsStateWithLifecycle()
  val computedPayroll by viewModel.computedPayroll.collectAsStateWithLifecycle()
  val summary by viewModel.dashboardSummary.collectAsStateWithLifecycle()
  val accessStatus by viewModel.accessStatus.collectAsStateWithLifecycle()
  val selectedRole by viewModel.selectedRole.collectAsStateWithLifecycle()
  val selectedEmployeeId by viewModel.selectedEmployeeId.collectAsStateWithLifecycle()
  val selectedDate by viewModel.selectedDate.collectAsStateWithLifecycle()
  val selectedMonthKey by viewModel.selectedMonthKey.collectAsStateWithLifecycle()
  val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

  val snackbarHostState = remember { SnackbarHostState() }
  LaunchedEffect(viewModel) {
    viewModel.snackbarMessages.collect { msg ->
      snackbarHostState.showSnackbar(msg)
    }
  }

  // First-time cloud user without company profile -> show 7-Day Trial Onboarding
  val profileSuccess = profileState as? UiState.Success
  if (!viewModel.isDemoMode && profileSuccess != null && profileSuccess.data == null) {
    CompanyOnboardingScreen(
      defaultEmail = userEmail,
      defaultOwnerName = userDisplayName,
      isBusy = isBusy,
      onActivateTrial = { companyName, ownerName, workingDays, pfPercent ->
        viewModel.initializeCompanyTrial(
          companyName = companyName,
          ownerName = ownerName,
          email = userEmail,
          workingDaysPerMonth = workingDays,
          pfRatePercent = pfPercent,
        )
      },
      onSignOut = onExitDemoOrSignOut,
    )
    return
  }

  val profile = profileSuccess?.data
  val employees = (employeesState as? UiState.Success)?.data.orEmpty()
  val attendance = (attendanceState as? UiState.Success)?.data.orEmpty()
  val leaves = (leavesState as? UiState.Success)?.data.orEmpty()
  val tasks = (tasksState as? UiState.Success)?.data.orEmpty()
  val announcements = (announcementsState as? UiState.Success)?.data.orEmpty()
  val paymentRequests = (paymentRequestsState as? UiState.Success)?.data.orEmpty()

  var showPlansScreen by rememberSaveable { mutableStateOf(false) }

  // If 7-day trial expired (in live or simulated demo), gate behind SubscriptionPlansScreen
  if (accessStatus is AccessStatus.Expired || showPlansScreen) {
    SubscriptionPlansScreen(
      profile = profile,
      accessStatus = accessStatus,
      paymentRequests = paymentRequests,
      isDemoMode = viewModel.isDemoMode,
      isBusy = isBusy,
      onSubmitPayment = { plan, utr, companyName, email ->
        viewModel.submitUpgradePayment(companyName, email, plan, utr)
      },
      onBack = if (accessStatus !is AccessStatus.Expired) {
        { showPlansScreen = false }
      } else if (viewModel.isDemoMode) {
        {
          viewModel.toggleDemoTrialExpiredPreview(false)
          showPlansScreen = false
        }
      } else {
        null
      },
      onLaunchDemoFallback = onSwitchToDemoFromExpired,
      onSignOut = onExitDemoOrSignOut,
    )
    return
  }

  var selectedTab by rememberSaveable { mutableIntStateOf(0) }
  var triggerAddEmployeeSheet by remember { mutableStateOf(false) }
  var showRoleDialog by remember { mutableStateOf(false) }

  if (selectedTab != 0) {
    BackHandler { selectedTab = 0 }
  }

  val destinations = remember {
    listOf(
      NavDestination("Home", Icons.Filled.Dashboard),
      NavDestination("Staff", Icons.Filled.Group),
      NavDestination("Attendance", Icons.Filled.HowToReg),
      NavDestination("Payroll", Icons.Filled.AccountBalanceWallet),
      NavDestination("More", Icons.Filled.Apps),
    )
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 680.dp

    Scaffold(
      contentWindowInsets = WindowInsets(0, 0, 0, 0),
      snackbarHost = { SnackbarHost(snackbarHostState) },
      topBar = {
        TopAppBar(
          colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
          ),
          title = {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              WorkTrackLogoBadge(modifier = Modifier.size(34.dp))
              Column {
                Text(
                  text = "WorkTrack Pro",
                  style = MaterialTheme.typography.titleMedium,
                )
                Text(
                  text = if (viewModel.isDemoMode) {
                    "DEMO • ${selectedRole.label}"
                  } else {
                    when (val st = accessStatus) {
                      is AccessStatus.TrialActive -> "7-Day Trial (${st.daysLeft}d left)"
                      is AccessStatus.PlanActive -> st.plan.displayName
                      AccessStatus.Expired -> "Expired"
                    }
                  },
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            }
          },
          actions = {
            if (viewModel.isDemoMode) {
              IconButton(
                onClick = { showRoleDialog = true },
                modifier = Modifier.testTag("switch_demo_role_button"),
              ) {
                Icon(Icons.Filled.SwapHoriz, contentDescription = "Switch Demo Role")
              }
            }
            IconButton(
              onClick = onExitDemoOrSignOut,
              modifier = Modifier.testTag("sign_out_button"),
            ) {
              Icon(
                Icons.AutoMirrored.Filled.ExitToApp,
                contentDescription = if (viewModel.isDemoMode) "Exit Demo" else "Sign Out",
              )
            }
          },
        )
      },
      bottomBar = {
        if (!useRail) {
          NavigationBar {
            destinations.forEachIndexed { index, dest ->
              NavigationBarItem(
                selected = selectedTab == index,
                onClick = { selectedTab = index },
                icon = { Icon(dest.icon, contentDescription = dest.label) },
                label = { Text(dest.label) },
                modifier = Modifier.testTag("nav_${dest.label.lowercase()}"),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
      ) {
        if (useRail) {
          NavigationRail {
            destinations.forEachIndexed { index, dest ->
              NavigationRailItem(
                selected = selectedTab == index,
                onClick = { selectedTab = index },
                icon = { Icon(dest.icon, contentDescription = dest.label) },
                label = { Text(dest.label) },
              )
            }
          }
        }

        Column(modifier = Modifier.weight(1f)) {
          val todayAttendance = remember(attendance) {
            val today = Formatters.todayIso()
            attendance.filter { it.date == today }
          }

          when (selectedTab) {
            0 -> DashboardScreen(
              profile = profile,
              summary = summary,
              employees = employees,
              todayAttendance = todayAttendance,
              announcements = announcements,
              accessStatus = accessStatus,
              isDemoMode = viewModel.isDemoMode,
              currentRole = selectedRole,
              onNavigateTab = { selectedTab = it },
              onOpenPlans = { showPlansScreen = true },
              onOpenAddEmployee = {
                triggerAddEmployeeSheet = true
                selectedTab = 1
              },
            )
            1 -> EmployeesScreen(
              employees = employees,
              currentRole = selectedRole,
              showAddSheetInitially = triggerAddEmployeeSheet,
              onConsumeAddSheetTrigger = { triggerAddEmployeeSheet = false },
              onSaveEmployee = viewModel::saveEmployee,
              onDeleteEmployee = viewModel::deleteEmployee,
            )
            2 -> AttendanceAndLeavesScreen(
              employees = employees,
              attendance = attendance,
              leaves = leaves,
              selectedDate = selectedDate,
              currentRole = selectedRole,
              activeEmployeeId = selectedEmployeeId,
              onSelectDate = viewModel::setSelectedDate,
              onMarkAttendance = viewModel::markAttendance,
              onSelfCheckIn = viewModel::selfCheckIn,
              onSelfCheckOut = viewModel::selfCheckOut,
              onSubmitLeave = viewModel::submitLeave,
              onUpdateLeaveStatus = viewModel::updateLeaveStatus,
            )
            3 -> PayrollScreen(
              payrollItems = computedPayroll,
              selectedMonthKey = selectedMonthKey,
              pfRatePercent = profile?.pfRatePercent ?: 12.0,
              currentRole = selectedRole,
              activeEmployeeId = selectedEmployeeId,
              onSelectMonth = viewModel::setSelectedMonth,
              onSavePayrollRecord = viewModel::savePayrollRecord,
              onRunAllPayroll = viewModel::runMonthlyPayrollForAll,
              buildPayslipShareText = viewModel::buildPayslipShareText,
              buildPayrollCsv = viewModel::buildPayrollCsv,
            )
            else -> MoreWorkspaceScreen(
              profile = profile,
              employees = employees,
              tasks = tasks,
              announcements = announcements,
              currentRole = selectedRole,
              activeEmployeeId = selectedEmployeeId,
              isDemoMode = viewModel.isDemoMode,
              onCreateTask = viewModel::createTask,
              onUpdateTaskStatus = viewModel::updateTaskStatus,
              onPublishAnnouncement = viewModel::publishAnnouncement,
              onUpdateSettings = viewModel::updateCompanySettings,
              onOpenPlans = { showPlansScreen = true },
              onResetDemo = viewModel::resetDemoData,
              onSimulateTrialExpiry = {
                viewModel.toggleDemoTrialExpiredPreview(true)
              },
            )
          }
        }
      }
    }
  }

  if (showRoleDialog) {
    AlertDialog(
      onDismissRequest = { showRoleDialog = false },
      title = { Text("Switch Demo Perspective") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "Demonstrate different user roles to your client company:",
            style = MaterialTheme.typography.bodyMedium,
          )
          WorkspaceRole.entries.forEach { role ->
            FilterChip(
              selected = selectedRole == role,
              onClick = {
                viewModel.setRole(role)
                if (role != WorkspaceRole.EMPLOYEE) {
                  showRoleDialog = false
                }
              },
              label = { Text(role.label) },
              modifier = Modifier.fillMaxWidth(),
            )
          }
          if (selectedRole == WorkspaceRole.EMPLOYEE && employees.isNotEmpty()) {
            Spacer(Modifier.size(4.dp))
            Text("Employee Account:", style = MaterialTheme.typography.labelLarge)
            employees.take(5).forEach { emp ->
              FilterChip(
                selected = selectedEmployeeId == emp.id,
                onClick = {
                  viewModel.setSelectedEmployeeId(emp.id)
                  showRoleDialog = false
                },
                label = { Text(emp.name) },
              )
            }
          }
        }
      },
      confirmButton = {
        Button(onClick = { showRoleDialog = false }) {
          Text("Done")
        }
      },
    )
  }
}
