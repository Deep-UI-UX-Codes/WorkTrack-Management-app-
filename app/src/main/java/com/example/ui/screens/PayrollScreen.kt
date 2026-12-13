package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.Formatters
import com.example.model.ComputedPayrollItem
import com.example.model.PayrollCalculator
import com.example.model.WorkspaceRole

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PayrollScreen(
  payrollItems: List<ComputedPayrollItem>,
  selectedMonthKey: String,
  pfRatePercent: Double,
  currentRole: WorkspaceRole,
  activeEmployeeId: String,
  onSelectMonth: (String) -> Unit,
  onSavePayrollRecord: (ComputedPayrollItem, Double, Double, Boolean) -> Unit,
  onRunAllPayroll: (Boolean) -> Unit,
  buildPayslipShareText: (ComputedPayrollItem) -> String,
  buildPayrollCsv: () -> String,
) {
  val context = LocalContext.current
  val months = remember { Formatters.recentMonths(4) }
  var selectedPayslip by remember { mutableStateOf<ComputedPayrollItem?>(null) }

  val visibleItems = remember(payrollItems, currentRole, activeEmployeeId) {
    if (currentRole == WorkspaceRole.EMPLOYEE) {
      payrollItems.filter { it.employee.id == activeEmployeeId }
    } else {
      payrollItems
    }
  }

  val totalNet = visibleItems.sumOf { it.netSalary }
  val totalBase = visibleItems.sumOf { it.employee.monthlySalary }
  val totalDeductions = visibleItems.sumOf { it.leaveDeduction + it.pfDeduction + it.otherDeductions }
  val totalAdditions = visibleItems.sumOf { it.overtimePay + it.bonus }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Month Selector
    item {
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        months.forEach { mk ->
          FilterChip(
            selected = selectedMonthKey == mk,
            onClick = { onSelectMonth(mk) },
            label = { Text(Formatters.formatMonthTitle(mk)) },
          )
        }
      }
    }

    // Payroll Summary Hero Card
    item {
      Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.onPrimaryContainer),
      ) {
        Column(
          modifier = Modifier.padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Net Payroll • ${Formatters.formatMonthTitle(selectedMonthKey)}",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
            )
            Icon(
              Icons.Filled.AccountBalanceWallet,
              contentDescription = "Payroll Summary",
              tint = MaterialTheme.colorScheme.onPrimary,
            )
          }
          Text(
            text = Formatters.formatInr(totalNet),
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onPrimary,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "Base: ${Formatters.formatInr(totalBase)}",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
            )
            Text(
              text = "+${Formatters.formatInr(totalAdditions)} OT/Bonus",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.secondaryContainer,
            )
            Text(
              text = "-${Formatters.formatInr(totalDeductions)} Ded.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.errorContainer,
            )
          }

          if (currentRole != WorkspaceRole.EMPLOYEE && visibleItems.isNotEmpty()) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Button(
                onClick = { onRunAllPayroll(true) },
                colors = ButtonDefaults.buttonColors(
                  containerColor = MaterialTheme.colorScheme.secondary,
                ),
                modifier = Modifier
                  .weight(1f)
                  .testTag("finalize_all_payroll_button"),
              ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Mark All Paid")
              }
              OutlinedButton(
                onClick = {
                  val csv = buildPayrollCsv()
                  val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/csv"
                    putExtra(Intent.EXTRA_SUBJECT, "WorkTrack Pro Payroll ($selectedMonthKey)")
                    putExtra(Intent.EXTRA_TEXT, csv)
                  }
                  context.startActivity(Intent.createChooser(intent, "Export Payroll CSV"))
                },
                colors = ButtonDefaults.outlinedButtonColors(
                  contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier
                  .weight(1f)
                  .testTag("export_payroll_csv_button"),
              ) {
                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Export CSV")
              }
            }
          }
        }
      }
    }

    if (visibleItems.isEmpty()) {
      item {
        EmptyStateCard(
          icon = Icons.AutoMirrored.Filled.ReceiptLong,
          title = "No payroll records",
          subtitle = "Add employees to automatically compute monthly salaries from attendance.",
        )
      }
    } else {
      items(visibleItems, key = { it.employee.id }) { item ->
        Card(
          modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable { selectedPayslip = item }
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
              Column(modifier = Modifier.weight(1f)) {
                Text(item.employee.name, style = MaterialTheme.typography.titleMedium)
                Text(
                  text = "${item.employee.department} • Payable ${item.payableDays}/${item.workingDays} days",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              StatusBadge(
                text = item.savedStatus,
                containerColor = if (item.savedStatus == "Paid") {
                  MaterialTheme.colorScheme.secondaryContainer
                } else {
                  MaterialTheme.colorScheme.primaryContainer
                },
                contentColor = if (item.savedStatus == "Paid") {
                  MaterialTheme.colorScheme.secondary
                } else {
                  MaterialTheme.colorScheme.primary
                },
              )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column {
                Text(
                  text = "Base ${Formatters.formatInr(item.employee.monthlySalary)}",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = "Leave -${Formatters.formatInr(item.leaveDeduction)} • PF -${Formatters.formatInr(item.pfDeduction)} • OT +${Formatters.formatInr(item.overtimePay)}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Text(
                text = Formatters.formatInr(item.netSalary),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.secondary,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
      }
    }
  }

  if (selectedPayslip != null) {
    PayslipDetailSheet(
      item = selectedPayslip!!,
      pfRatePercent = pfRatePercent,
      canEdit = currentRole != WorkspaceRole.EMPLOYEE,
      onDismiss = { selectedPayslip = null },
      onSave = { bonus, otherDed, markPaid ->
        onSavePayrollRecord(selectedPayslip!!, bonus, otherDed, markPaid)
        selectedPayslip = null
      },
      onShare = { updatedItem ->
        val slipText = buildPayslipShareText(updatedItem)
        val intent = Intent(Intent.ACTION_SEND).apply {
          type = "text/plain"
          putExtra(Intent.EXTRA_SUBJECT, "Payslip - ${updatedItem.employee.name}")
          putExtra(Intent.EXTRA_TEXT, slipText)
        }
        context.startActivity(Intent.createChooser(intent, "Share Employee Payslip"))
      },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PayslipDetailSheet(
  item: ComputedPayrollItem,
  pfRatePercent: Double,
  canEdit: Boolean,
  onDismiss: () -> Unit,
  onSave: (bonus: Double, otherDeductions: Double, markPaid: Boolean) -> Unit,
  onShare: (ComputedPayrollItem) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var bonusText by remember(item) { mutableStateOf(item.bonus.toLong().toString()) }
  var otherDedText by remember(item) { mutableStateOf(item.otherDeductions.toLong().toString()) }

  val bonus = bonusText.toDoubleOrNull() ?: 0.0
  val otherDed = otherDedText.toDoubleOrNull() ?: 0.0

  // Live preview recalculation
  val livePreview = remember(item, bonus, otherDed, pfRatePercent) {
    val proratedBase = (item.employee.monthlySalary - item.leaveDeduction).coerceAtLeast(0.0)
    val net = (proratedBase + item.overtimePay + bonus - item.pfDeduction - otherDed)
      .coerceAtLeast(0.0)
    item.copy(bonus = bonus, otherDeductions = otherDed, netSalary = net)
  }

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
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(item.employee.name, style = MaterialTheme.typography.headlineSmall)
          Text(
            text = "${item.employee.department} • ${Formatters.formatMonthTitle(item.monthKey)}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        StatusBadge(
          text = item.savedStatus,
          containerColor = MaterialTheme.colorScheme.primaryContainer,
          contentColor = MaterialTheme.colorScheme.primary,
        )
      }

      Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          PayslipRow("Base Monthly Salary", Formatters.formatInr(item.employee.monthlySalary))
          PayslipRow("Payable Days", "${item.payableDays} / ${item.workingDays} days")
          PayslipRow("Per-Day Rate", Formatters.formatInr(item.perDayRate))
          PayslipRow("Absent / Unpaid (${item.totalDeductedDays}d)", "-${Formatters.formatInr(item.leaveDeduction)}")
          PayslipRow("Overtime (${item.overtimeHours} hrs @ 1.5x)", "+${Formatters.formatInr(item.overtimePay)}")
          PayslipRow("Bonus / Incentives", "+${Formatters.formatInr(bonus)}")
          PayslipRow("PF Deduction (${if (item.employee.pfApplicable) "${pfRatePercent.toInt()}%" else "Exempt"})", "-${Formatters.formatInr(item.pfDeduction)}")
          PayslipRow("Other Deductions / Advance", "-${Formatters.formatInr(otherDed)}")
          HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text("Net Payable Salary", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
              text = Formatters.formatInr(livePreview.netSalary),
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.secondary,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }

      if (canEdit) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedTextField(
            value = bonusText,
            onValueChange = { bonusText = it.filter { ch -> ch.isDigit() }.take(7) },
            label = { Text("Bonus (₹)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier
              .weight(1f)
              .testTag("payslip_bonus_input"),
          )
          OutlinedTextField(
            value = otherDedText,
            onValueChange = { otherDedText = it.filter { ch -> ch.isDigit() }.take(7) },
            label = { Text("Other Ded. (₹)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier
              .weight(1f)
              .testTag("payslip_deduction_input"),
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = { onSave(bonus, otherDed, false) },
            modifier = Modifier.weight(1f),
          ) {
            Text("Save Draft")
          }
          Button(
            onClick = { onSave(bonus, otherDed, true) },
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
            modifier = Modifier
              .weight(1f)
              .testTag("mark_paid_button"),
          ) {
            Text("Mark Paid")
          }
        }
      }

      OutlinedButton(
        onClick = { onShare(livePreview) },
        modifier = Modifier
          .fillMaxWidth()
          .padding(bottom = 20.dp)
          .testTag("share_payslip_button"),
      ) {
        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("Share Digital Payslip")
      }
    }
  }
}

@Composable
private fun PayslipRow(label: String, value: String) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      text = value,
      style = MaterialTheme.typography.bodyMedium,
      fontWeight = FontWeight.SemiBold,
    )
  }
}
