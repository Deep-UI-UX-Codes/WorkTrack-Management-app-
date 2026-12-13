package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.DemoDataSeeder
import com.example.data.onGoogleSignInClicked
import com.example.model.WorkspaceRole

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AuthAndWelcomeScreen(
  onStartDemo: (WorkspaceRole, String?) -> Unit,
  onAuthSuccess: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  var selectedRole by remember { mutableStateOf(WorkspaceRole.HR_ADMIN) }
  val demoEmployees = remember { DemoDataSeeder.createInitialDemo().employees }
  var selectedEmployeeId by remember { mutableStateOf(demoEmployees.first().id) }
  var isSigningIn by remember { mutableStateOf(false) }
  var authError by remember { mutableStateOf<String?>(null) }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          colors = listOf(
            MaterialTheme.colorScheme.onPrimaryContainer,
            MaterialTheme.colorScheme.background,
          ),
          endY = 720f,
        )
      )
      .statusBarsPadding()
      .navigationBarsPadding(),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier = Modifier
        .widthIn(max = 600.dp)
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Brand Header
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        WorkTrackLogoBadge()
        Column {
          Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onPrimary,
          )
          Text(
            text = "HR, Attendance & Automated Payroll",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
          )
        }
      }

      // Hero Illustration Card
      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
      ) {
        Image(
          painter = painterResource(id = R.drawable.img_payroll_hero_1797156901776),
          contentDescription = "WorkTrack Pro payroll and attendance workspace",
          modifier = Modifier
            .fillMaxWidth()
            .height(176.dp),
          contentScale = ContentScale.Crop,
        )
      }

      // 1. Company Sales Demo Card
      Card(
        modifier = Modifier
          .fillMaxWidth()
          .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), MaterialTheme.shapes.large),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      ) {
        Column(
          modifier = Modifier.padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            StatusBadge(
              text = "COMPANY DEMO VERSION",
              containerColor = MaterialTheme.colorScheme.primaryContainer,
              contentColor = MaterialTheme.colorScheme.primary,
            )
            Icon(
              imageVector = Icons.Filled.BusinessCenter,
              contentDescription = "Company Demo",
              tint = MaterialTheme.colorScheme.primary,
            )
          }
          Text(
            text = "Live Interactive Client Demo",
            style = MaterialTheme.typography.titleLarge,
          )
          Text(
            text = "Present full HR, daily attendance, leave approval, and instant salary calculations to companies with preloaded sample staff.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          Text(
            text = "Select Demo Perspective",
            style = MaterialTheme.typography.labelLarge,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            WorkspaceRole.entries.forEach { role ->
              FilterChip(
                selected = selectedRole == role,
                onClick = { selectedRole = role },
                label = { Text(role.label) },
                modifier = Modifier.testTag("demo_role_${role.name.lowercase()}"),
              )
            }
          }

          if (selectedRole == WorkspaceRole.EMPLOYEE) {
            Text(
              text = "Preview as Employee",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              demoEmployees.forEach { emp ->
                FilterChip(
                  selected = selectedEmployeeId == emp.id,
                  onClick = { selectedEmployeeId = emp.id },
                  label = { Text(emp.name) },
                )
              }
            }
          }

          Button(
            onClick = {
              onStartDemo(
                selectedRole,
                if (selectedRole == WorkspaceRole.EMPLOYEE) selectedEmployeeId else null,
              )
            },
            modifier = Modifier
              .fillMaxWidth()
              .height(50.dp)
              .testTag("start_demo_button"),
            shape = RoundedCornerShape(12.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.PlayArrow,
              contentDescription = null,
              modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text("Launch Company Demo")
          }
        }
      }

      // 2. 7-Day Free Trial + Cloud Workspace Card
      Card(
        modifier = Modifier
          .fillMaxWidth()
          .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.large),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      ) {
        Column(
          modifier = Modifier.padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            StatusBadge(
              text = "7 DAYS FREE TRIAL",
              containerColor = MaterialTheme.colorScheme.secondaryContainer,
              contentColor = MaterialTheme.colorScheme.secondary,
            )
            Icon(
              imageVector = Icons.Filled.VerifiedUser,
              contentDescription = "Cloud Sync",
              tint = MaterialTheme.colorScheme.secondary,
            )
          }

          Text(
            text = "Real Company Cloud Workspace",
            style = MaterialTheme.typography.titleLarge,
          )
          Text(
            text = "Sign in with Google to create your company account and unlock 7 days of full HR & Payroll free. After 7 days, upgrade anytime.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          // Pricing Pills Preview
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Surface(
              modifier = Modifier.weight(1f),
              shape = MaterialTheme.shapes.medium,
              color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
            ) {
              Column(modifier = Modifier.padding(12.dp)) {
                Text("Monthly Plan", style = MaterialTheme.typography.labelMedium)
                Text(
                  "₹649 / mo",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            }
            Surface(
              modifier = Modifier.weight(1f),
              shape = MaterialTheme.shapes.medium,
              color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
            ) {
              Column(modifier = Modifier.padding(12.dp)) {
                Text("Annual Plan (Save ₹1,588)", style = MaterialTheme.typography.labelMedium)
                Text(
                  "₹6,200 / yr",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.secondary,
                )
              }
            }
          }

          if (authError != null) {
            Text(
              text = authError.orEmpty(),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.error,
            )
          }

          OutlinedButton(
            onClick = {
              authError = null
              isSigningIn = true
              onGoogleSignInClicked(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                  isSigningIn = false
                  onAuthSuccess()
                },
                onAuthError = { msg ->
                  isSigningIn = false
                  authError = msg
                },
                scope = scope,
                onAuthCancelled = {
                  isSigningIn = false
                },
              )
            },
            enabled = !isSigningIn,
            modifier = Modifier
              .fillMaxWidth()
              .height(50.dp)
              .testTag("google_sign_in_button"),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.outlinedButtonColors(
              contentColor = MaterialTheme.colorScheme.onSurface,
            ),
          ) {
            if (isSigningIn) {
              CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
              Spacer(Modifier.width(10.dp))
              Text("Signing in...")
            } else {
              Icon(
                imageVector = Icons.Filled.LockOpen,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
              )
              Spacer(Modifier.width(8.dp))
              Text("Sign in with Google (7-Day Free Trial)")
            }
          }
        }
      }
    }
  }
}

@Composable
fun CompanyOnboardingScreen(
  defaultEmail: String,
  defaultOwnerName: String,
  isBusy: Boolean,
  onActivateTrial: (companyName: String, ownerName: String, workingDays: Int, pfPercent: Double) -> Unit,
  onSignOut: () -> Unit,
) {
  var companyName by remember { mutableStateOf("") }
  var ownerName by remember { mutableStateOf(defaultOwnerName.ifBlank { "HR Admin" }) }
  var workingDaysText by remember { mutableStateOf("26") }
  var pfRateText by remember { mutableStateOf("12") }
  var errorText by remember { mutableStateOf<String?>(null) }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .statusBarsPadding()
      .navigationBarsPadding(),
    contentAlignment = Alignment.Center,
  ) {
    Card(
      modifier = Modifier
        .widthIn(max = 520.dp)
        .padding(20.dp)
        .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.large),
      shape = MaterialTheme.shapes.large,
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
      Column(
        modifier = Modifier
          .verticalScroll(rememberScrollState())
          .padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        StatusBadge(
          text = "STEP 1 OF 1 • 7-DAY FREE TRIAL",
          containerColor = MaterialTheme.colorScheme.secondaryContainer,
          contentColor = MaterialTheme.colorScheme.secondary,
        )
        Text(
          text = "Set Up Your Company Payroll",
          style = MaterialTheme.typography.headlineMedium,
        )
        Text(
          text = "Signed in as $defaultEmail. Configure your monthly working days and PF rate to start your 7-day free trial.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        OutlinedTextField(
          value = companyName,
          onValueChange = { companyName = it; errorText = null },
          label = { Text("Company Name") },
          placeholder = { Text("e.g., Sharma Logistics Pvt Ltd") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("onboarding_company_input"),
        )

        OutlinedTextField(
          value = ownerName,
          onValueChange = { ownerName = it; errorText = null },
          label = { Text("HR / Owner Name") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("onboarding_owner_input"),
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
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
            label = { Text("Default PF %") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          TrialBullet("7 full days free — unlimited employees & payslips")
          TrialBullet("Automated attendance-based salary & overtime math")
          TrialBullet("Continue after trial at ₹649/month or ₹6,200/year")
        }

        if (errorText != null) {
          Text(
            text = errorText.orEmpty(),
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodyMedium,
          )
        }

        Button(
          onClick = {
            if (companyName.trim().isEmpty()) {
              errorText = "Please enter your company name."
              return@Button
            }
            if (ownerName.trim().isEmpty()) {
              errorText = "Please enter admin name."
              return@Button
            }
            val days = (workingDaysText.toIntOrNull() ?: 26).coerceIn(1, 31)
            val pf = (pfRateText.toDoubleOrNull() ?: 12.0).coerceIn(0.0, 25.0)
            onActivateTrial(companyName.trim(), ownerName.trim(), days, pf)
          },
          enabled = !isBusy,
          modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .testTag("activate_trial_button"),
        ) {
          Icon(Icons.Filled.RocketLaunch, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text(if (isBusy) "Activating Trial..." else "Activate 7-Day Free Trial")
        }

        OutlinedButton(
          onClick = onSignOut,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text("Use Another Account")
        }
      }
    }
  }
}

@Composable
private fun TrialBullet(text: String) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Icon(
      imageVector = Icons.Filled.CheckCircle,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.secondary,
      modifier = Modifier.size(16.dp),
    )
    Text(
      text = text,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}
