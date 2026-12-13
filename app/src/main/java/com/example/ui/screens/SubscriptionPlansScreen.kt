package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import com.example.data.Formatters
import com.example.model.CompanyProfile
import com.example.model.PaymentRequest
import com.example.model.SubscriptionPlan
import com.example.viewmodel.AccessStatus

@Composable
fun SubscriptionPlansScreen(
  profile: CompanyProfile?,
  accessStatus: AccessStatus,
  paymentRequests: List<PaymentRequest>,
  isDemoMode: Boolean,
  isBusy: Boolean,
  onSubmitPayment: (plan: SubscriptionPlan, utr: String, companyName: String, email: String) -> Unit,
  onBack: (() -> Unit)? = null,
  onLaunchDemoFallback: (() -> Unit)? = null,
  onSignOut: (() -> Unit)? = null,
) {
  if (onBack != null) {
    BackHandler { onBack() }
  }

  var selectedPlan by remember { mutableStateOf(SubscriptionPlan.ANNUAL_6200) }
  var companyName by remember(profile?.companyName) {
    mutableStateOf(profile?.companyName ?: "")
  }
  var email by remember(profile?.email) {
    mutableStateOf(profile?.email ?: "")
  }
  var utr by remember { mutableStateOf("") }
  var validationError by remember { mutableStateOf<String?>(null) }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .statusBarsPadding()
      .navigationBarsPadding(),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier = Modifier
        .widthIn(max = 640.dp)
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          if (onBack != null) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("plans_back_button")) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
              )
            }
          }
          Text(
            text = "WorkTrack Pro Plans",
            style = MaterialTheme.typography.headlineSmall,
          )
        }
        Icon(
          imageVector = Icons.Filled.WorkspacePremium,
          contentDescription = "Premium Plans",
          tint = MaterialTheme.colorScheme.primary,
        )
      }

      // Trial / Status Hero Card
      Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
          containerColor = when (accessStatus) {
            is AccessStatus.Expired -> MaterialTheme.colorScheme.errorContainer
            is AccessStatus.TrialActive -> MaterialTheme.colorScheme.primaryContainer
            is AccessStatus.PlanActive -> MaterialTheme.colorScheme.secondaryContainer
          },
        ),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          when (accessStatus) {
            is AccessStatus.Expired -> {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  Icons.Filled.Lock,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.error,
                  modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                  text = "7-Day Free Trial Ended",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onErrorContainer,
                )
              }
              Text(
                text = "Choose the Monthly (₹649/month) or Annual (₹6,200/year) plan below to continue managing HR, attendance, and payroll.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
              )
            }
            is AccessStatus.TrialActive -> {
              Text(
                text = "7-Day Free Trial Active • ${accessStatus.daysLeft} day(s) left",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
              )
              Text(
                text = "Upgrade anytime before your trial ends to keep your company data uninterrupted.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
              )
            }
            is AccessStatus.PlanActive -> {
              Text(
                text = "${accessStatus.plan.displayName} Active • ${accessStatus.daysLeft} day(s) remaining",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
              )
              Text(
                text = "All HR, attendance, salary calculation, and payslip export tools are unlocked.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
              )
            }
          }
        }
      }

      // Plan Selection Cards (₹649/month & ₹6,200/year)
      PlanOptionCard(
        plan = SubscriptionPlan.MONTHLY_649,
        badge = "FLEXIBLE MONTHLY",
        savingsNote = "Billed monthly • Full HR & Payroll",
        selected = selectedPlan == SubscriptionPlan.MONTHLY_649,
        onSelect = { selectedPlan = SubscriptionPlan.MONTHLY_649 },
        modifier = Modifier.testTag("plan_monthly_649"),
      )

      PlanOptionCard(
        plan = SubscriptionPlan.ANNUAL_6200,
        badge = "BEST VALUE • SAVE ₹1,588",
        savingsNote = "₹517/month effective • 365 days full access",
        selected = selectedPlan == SubscriptionPlan.ANNUAL_6200,
        onSelect = { selectedPlan = SubscriptionPlan.ANNUAL_6200 },
        modifier = Modifier.testTag("plan_annual_6200"),
      )

      // Payment / UTR Submission Card
      Card(
        modifier = Modifier
          .fillMaxWidth()
          .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.large),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      ) {
        Column(
          modifier = Modifier.padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text(
            text = "Activate ${selectedPlan.displayName} (${Formatters.formatInr(selectedPlan.priceInr.toDouble())})",
            style = MaterialTheme.typography.titleLarge,
          )
          Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceVariant,
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Text("UPI / Bank Transfer Instructions", style = MaterialTheme.typography.labelLarge)
              Text(
                text = "Pay ${Formatters.formatInr(selectedPlan.priceInr.toDouble())} via UPI to worktrackpro@upi and enter your 8–30 digit UTR / Transaction ID below for activation.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          OutlinedTextField(
            value = companyName,
            onValueChange = { companyName = it; validationError = null },
            label = { Text("Company Name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )

          OutlinedTextField(
            value = email,
            onValueChange = { email = it; validationError = null },
            label = { Text("Billing Email") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )

          OutlinedTextField(
            value = utr,
            onValueChange = { utr = it; validationError = null },
            label = { Text("UPI UTR / Transaction Reference") },
            placeholder = { Text("e.g., UTR4298172635") },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("payment_utr_input"),
          )

          if (validationError != null) {
            Text(
              text = validationError.orEmpty(),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.error,
            )
          }

          Button(
            onClick = {
              val cleanUtr = utr.trim()
              if (companyName.trim().isEmpty()) {
                validationError = "Company name is required."
                return@Button
              }
              if (!cleanUtr.matches(Regex("^[A-Za-z0-9]{8,30}$"))) {
                validationError = "Enter a valid 8–30 character alphanumeric UTR reference."
                return@Button
              }
              onSubmitPayment(selectedPlan, cleanUtr, companyName.trim(), email.trim())
              utr = ""
            },
            enabled = !isBusy,
            modifier = Modifier
              .fillMaxWidth()
              .height(50.dp)
              .testTag("submit_payment_button"),
          ) {
            Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
              if (isDemoMode) "Preview Plan Activation (${Formatters.formatInr(selectedPlan.priceInr.toDouble())})"
              else "Submit UTR (${Formatters.formatInr(selectedPlan.priceInr.toDouble())})",
            )
          }
        }
      }

      if (paymentRequests.isNotEmpty()) {
        Card(
          modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text("Submitted Payment Requests", style = MaterialTheme.typography.titleMedium)
            paymentRequests.forEach { req ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column {
                  Text(
                    text = "${SubscriptionPlan.fromCode(req.plan).displayName} • ${Formatters.formatInr(req.amount.toDouble())}",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                  )
                  Text(
                    text = "UTR: ${req.utr}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                StatusBadge(
                  text = req.status.uppercase(),
                  containerColor = if (req.status == "approved") {
                    MaterialTheme.colorScheme.secondaryContainer
                  } else {
                    MaterialTheme.colorScheme.tertiaryContainer
                  },
                  contentColor = if (req.status == "approved") {
                    MaterialTheme.colorScheme.secondary
                  } else {
                    MaterialTheme.colorScheme.tertiary
                  },
                )
              }
            }
          }
        }
      }

      if (accessStatus is AccessStatus.Expired) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          if (onLaunchDemoFallback != null) {
            OutlinedButton(
              onClick = onLaunchDemoFallback,
              modifier = Modifier.weight(1f),
            ) {
              Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Open Demo")
            }
          }
          if (onSignOut != null) {
            OutlinedButton(
              onClick = onSignOut,
              modifier = Modifier.weight(1f),
            ) {
              Text("Sign Out")
            }
          }
        }
      }
    }
  }
}

@Composable
private fun PlanOptionCard(
  plan: SubscriptionPlan,
  badge: String,
  savingsNote: String,
  selected: Boolean,
  onSelect: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val borderColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
  val borderWidth = if (selected) 2.dp else 1.dp

  Card(
    modifier = modifier
      .fillMaxWidth()
      .clip(MaterialTheme.shapes.large)
      .clickable(onClick = onSelect)
      .border(borderWidth, borderColor, MaterialTheme.shapes.large),
    colors = CardDefaults.cardColors(
      containerColor = if (selected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
      } else {
        MaterialTheme.colorScheme.surface
      },
    ),
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        StatusBadge(
          text = badge,
          containerColor = if (plan == SubscriptionPlan.ANNUAL_6200) {
            MaterialTheme.colorScheme.secondaryContainer
          } else {
            MaterialTheme.colorScheme.primaryContainer
          },
          contentColor = if (plan == SubscriptionPlan.ANNUAL_6200) {
            MaterialTheme.colorScheme.secondary
          } else {
            MaterialTheme.colorScheme.primary
          },
        )
        if (selected) {
          Icon(
            imageVector = Icons.Filled.CheckCircle,
            contentDescription = "Selected plan",
            tint = MaterialTheme.colorScheme.primary,
          )
        }
      }

      Row(
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(
          text = Formatters.formatInr(plan.priceInr.toDouble()),
          style = MaterialTheme.typography.displaySmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = "/ ${if (plan == SubscriptionPlan.ANNUAL_6200) "year" else "month"}",
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(bottom = 4.dp),
        )
      }

      Text(
        text = plan.displayName,
        style = MaterialTheme.typography.titleMedium,
      )
      Text(
        text = savingsNote,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = "• Unlimited employees • Daily attendance & overtime • Auto salary slips & CSV export",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
