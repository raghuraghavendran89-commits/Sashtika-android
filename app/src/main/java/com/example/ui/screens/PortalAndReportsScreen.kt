package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.InvoiceStatus
import com.example.data.NoticeCategory
import com.example.data.NoticeChannel
import com.example.data.PropertyUnit
import com.example.data.RentInvoice
import com.example.data.TenantNotice
import com.example.data.UtilityBill
import com.example.data.UtilityStatus
import com.example.data.UtilityType
import com.example.data.WorkOrder
import com.example.ui.UiState
import com.example.ui.components.EmptySectionCard
import com.example.ui.components.ErrorBanner
import com.example.ui.components.SashtikaCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatCurrency
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusDangerBg
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg

enum class PortalSubView(val label: String) {
  UTILITIES("Utility Billing"),
  TENANT_PORTAL("Tenant Portal"),
  LEDGER("Ledger Reports"),
}

@Composable
fun PortalAndReportsScreen(
  userEmail: String,
  utilityBillsState: UiState<List<UtilityBill>>,
  noticesState: UiState<List<TenantNotice>>,
  units: List<PropertyUnit>,
  invoices: List<RentInvoice>,
  workOrders: List<WorkOrder>,
  initialSubView: PortalSubView = PortalSubView.UTILITIES,
  onAddUtilityBill: (UtilityBill) -> Unit,
  onUpdateUtilityStatus: (String, UtilityStatus) -> Unit,
  onDeleteUtility: (UtilityBill) -> Unit,
  onAddNotice: (TenantNotice) -> Unit,
  onDeleteNotice: (TenantNotice) -> Unit,
  onSignOut: () -> Unit,
) {
  val context = LocalContext.current
  var subView by remember(initialSubView) { mutableStateOf(initialSubView) }
  var showAddUtility by remember { mutableStateOf(false) }
  var showAddNotice by remember { mutableStateOf(false) }

  val utilities = (utilityBillsState as? UiState.Success)?.data.orEmpty()
  val notices = (noticesState as? UiState.Success)?.data.orEmpty()

  val rentCollected = invoices.filter { it.statusEnum == InvoiceStatus.PAID }.sumOf { it.amount }
  val rentReceivable = invoices.filter { it.statusEnum != InvoiceStatus.PAID }.sumOf { it.amount }
  val maintenanceSpend = workOrders.sumOf { it.estimatedCost }
  val utilityRecovered = utilities.filter { it.statusEnum == UtilityStatus.PAID }.sumOf { it.totalAmount }
  val utilityPending = utilities.filter { it.statusEnum != UtilityStatus.PAID }.sumOf { it.totalAmount }
  val netOperatingIncome = rentCollected + utilityRecovered - maintenanceSpend

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      SectionHeader(
        title = subView.label,
        subtitle =
          when (subView) {
            PortalSubView.UTILITIES -> "Sub-metering, split utility billing & usage tracking"
            PortalSubView.TENANT_PORTAL -> "Direct announcements, reminders & resident notices"
            PortalSubView.LEDGER -> "Cash flow analytics, income statements & tax summary"
          },
        actionLabel =
          when (subView) {
            PortalSubView.UTILITIES -> "+ Reading"
            PortalSubView.TENANT_PORTAL -> "+ Notice"
            PortalSubView.LEDGER -> null
          },
        actionTag = "portal_add_button",
        onAction = {
          when (subView) {
            PortalSubView.UTILITIES -> showAddUtility = true
            PortalSubView.TENANT_PORTAL -> showAddNotice = true
            PortalSubView.LEDGER -> Unit
          }
        },
      )
    }

    item {
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        PortalSubView.entries.forEach { tab ->
          FilterChip(
            selected = subView == tab,
            onClick = { subView = tab },
            label = { Text(tab.label) },
            modifier = Modifier.testTag("portal_tab_${tab.name.lowercase()}"),
          )
        }
      }
    }

    when (subView) {
      PortalSubView.UTILITIES -> {
        when (utilityBillsState) {
          is UiState.Loading -> item { LoadingRow() }
          is UiState.Error -> item { ErrorBanner(utilityBillsState.message) }
          is UiState.Success -> {
            if (utilities.isEmpty()) {
              item {
                EmptySectionCard(
                  icon = Icons.Outlined.Bolt,
                  title = "No utility meter readings",
                  subtitle = "Log electricity, water, or gas sub-meter readings to calculate split billing automatically.",
                  primaryLabel = "Log Meter Reading",
                  primaryTag = "empty_log_utility_button",
                  onPrimary = { showAddUtility = true },
                )
              }
            } else {
              items(utilities, key = { it.id }) { bill ->
                val (fg, bg) =
                  when (bill.statusEnum) {
                    UtilityStatus.PAID -> StatusSuccess to StatusSuccessBg
                    UtilityStatus.BILLED -> MaterialTheme.colorScheme.primary to MaterialTheme.colorScheme.primaryContainer
                    UtilityStatus.UNBILLED -> StatusWarning to StatusWarningBg
                  }
                SashtikaCard {
                  Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Text(
                        text = "${bill.unitCode} • ${bill.typeEnum.label}",
                        style = MaterialTheme.typography.titleMedium,
                      )
                      StatusPill(bill.statusEnum.label, fg, bg)
                    }
                    Text(
                      text = "${bill.billingPeriod} • Meter: ${bill.previousReading} → ${bill.currentReading} (${bill.usageUnits} ${bill.typeEnum.unitLabel})",
                      fontFamily = JetBrainsMono,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Text(
                        text = formatCurrency(bill.totalAmount),
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleLarge,
                      )
                      Row(verticalAlignment = Alignment.CenterVertically) {
                        if (bill.statusEnum == UtilityStatus.UNBILLED) {
                          Button(
                            onClick = { onUpdateUtilityStatus(bill.id, UtilityStatus.BILLED) },
                            modifier = Modifier.height(48.dp),
                          ) {
                            Text("Send Bill")
                          }
                        } else if (bill.statusEnum == UtilityStatus.BILLED) {
                          Button(
                            onClick = { onUpdateUtilityStatus(bill.id, UtilityStatus.PAID) },
                            modifier = Modifier.height(48.dp),
                          ) {
                            Text("Mark Paid")
                          }
                        }
                        IconButton(onClick = { onDeleteUtility(bill) }) {
                          Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete utility bill",
                            tint = StatusDanger,
                            modifier = Modifier.size(20.dp),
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

      PortalSubView.TENANT_PORTAL -> {
        when (noticesState) {
          is UiState.Loading -> item { LoadingRow() }
          is UiState.Error -> item { ErrorBanner(noticesState.message) }
          is UiState.Success -> {
            if (notices.isEmpty()) {
              item {
                EmptySectionCard(
                  icon = Icons.Outlined.Campaign,
                  title = "No tenant notices published",
                  subtitle = "Send announcements, maintenance alerts, or payment reminders to specific units or all residents.",
                  primaryLabel = "Publish Notice",
                  primaryTag = "empty_publish_notice_button",
                  onPrimary = { showAddNotice = true },
                )
              }
            } else {
              items(notices, key = { it.id }) { notice ->
                SashtikaCard {
                  Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatusPill(
                          notice.audienceUnit,
                          MaterialTheme.colorScheme.primary,
                          MaterialTheme.colorScheme.primaryContainer,
                        )
                        StatusPill(
                          notice.channelEnum.label,
                          StatusSuccess,
                          StatusSuccessBg,
                        )
                      }
                      IconButton(onClick = { onDeleteNotice(notice) }) {
                        Icon(
                          imageVector = Icons.Outlined.DeleteOutline,
                          contentDescription = "Delete notice",
                          tint = StatusDanger,
                          modifier = Modifier.size(20.dp),
                        )
                      }
                    }
                    Text(notice.title, style = MaterialTheme.typography.titleMedium)
                    Text(
                      notice.message,
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
            }
          }
        }
      }

      PortalSubView.LEDGER -> {
        item {
          SashtikaCard {
            Column(
              modifier = Modifier.padding(18.dp),
              verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              Text("Cash Flow Statement", style = MaterialTheme.typography.titleLarge)
              LedgerLine("Rent Collected (Paid Invoices)", rentCollected, StatusSuccess)
              LedgerLine("Utilities Recovered", utilityRecovered, StatusSuccess)
              LedgerLine("Pending / Overdue Receivables", rentReceivable + utilityPending, StatusWarning)
              LedgerLine("Maintenance & Vendor Spend", -maintenanceSpend, StatusDanger)

              val maxScale = maxOf(rentCollected + utilityRecovered, maintenanceSpend, 1.0)
              Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Inflow vs Maintenance Outflow", style = MaterialTheme.typography.labelMedium)
                CashFlowBar(
                  label = "Inflow",
                  ratio = ((rentCollected + utilityRecovered) / maxScale).toFloat().coerceIn(0.05f, 1f),
                  color = StatusSuccess,
                )
                CashFlowBar(
                  label = "Expense",
                  ratio = (maintenanceSpend / maxScale).toFloat().coerceIn(0.02f, 1f),
                  color = StatusDanger,
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text("Net Operating Income", style = MaterialTheme.typography.titleMedium)
                Text(
                  text = formatCurrency(netOperatingIncome),
                  fontFamily = JetBrainsMono,
                  fontWeight = FontWeight.Bold,
                  style = MaterialTheme.typography.headlineSmall,
                  color = if (netOperatingIncome >= 0) StatusSuccess else StatusDanger,
                )
              }

              Button(
                onClick = {
                  val summary =
                    buildString {
                      appendLine("Sashtika Tenant Management — Ledger Summary")
                      appendLine("Units Managed: ${units.size}")
                      appendLine("Rent Collected: ${formatCurrency(rentCollected)}")
                      appendLine("Utilities Recovered: ${formatCurrency(utilityRecovered)}")
                      appendLine("Receivables Pending: ${formatCurrency(rentReceivable + utilityPending)}")
                      appendLine("Maintenance Expenses: ${formatCurrency(maintenanceSpend)}")
                      appendLine("Net Operating Income: ${formatCurrency(netOperatingIncome)}")
                    }
                  val shareIntent =
                    Intent(Intent.ACTION_SEND).apply {
                      type = "text/plain"
                      putExtra(Intent.EXTRA_SUBJECT, "Sashtika Ledger Report")
                      putExtra(Intent.EXTRA_TEXT, summary)
                    }
                  context.startActivity(Intent.createChooser(shareIntent, "Export Tax-Ready Ledger"))
                },
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("export_ledger_button"),
              ) {
                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(8.dp))
                Text("Export Tax-Ready Summary")
              }
            }
          }
        }
      }
    }

    item {
      SashtikaCard {
        Row(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Signed-in Account", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(userEmail.ifBlank { "Property Owner" }, style = MaterialTheme.typography.titleSmall)
          }
          OutlinedButton(
            onClick = onSignOut,
            modifier = Modifier.height(48.dp).testTag("sign_out_button"),
          ) {
            Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.size(6.dp))
            Text("Sign Out")
          }
        }
      }
    }
  }

  if (showAddUtility) {
    CreateUtilitySheet(
      units = units,
      onDismiss = { showAddUtility = false },
      onSave = {
        onAddUtilityBill(it)
        showAddUtility = false
      },
    )
  }

  if (showAddNotice) {
    CreateNoticeSheet(
      units = units,
      onDismiss = { showAddNotice = false },
      onSave = {
        onAddNotice(it)
        showAddNotice = false
      },
    )
  }
}

@Composable
private fun LoadingRow() {
  Row(Modifier.fillMaxWidth().padding(24.dp), horizontalArrangement = Arrangement.Center) {
    CircularProgressIndicator()
  }
}

@Composable
private fun LedgerLine(label: String, amount: Double, color: Color) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(
      text = formatCurrency(amount),
      fontFamily = JetBrainsMono,
      fontWeight = FontWeight.SemiBold,
      style = MaterialTheme.typography.bodyMedium,
      color = color,
    )
  }
}

@Composable
private fun CashFlowBar(label: String, ratio: Float, color: Color) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Text(label, style = MaterialTheme.typography.labelSmall, modifier = Modifier.size(width = 58.dp, height = 16.dp))
    Box(
      modifier =
        Modifier.weight(1f)
          .height(10.dp)
          .clip(RoundedCornerShape(5.dp))
          .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
      Box(
        modifier =
          Modifier.fillMaxWidth(ratio)
            .height(10.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(color)
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateUtilitySheet(
  units: List<PropertyUnit>,
  onDismiss: () -> Unit,
  onSave: (UtilityBill) -> Unit,
) {
  var unitCode by remember { mutableStateOf(units.firstOrNull()?.unitCode ?: "A-101") }
  var utilityType by remember { mutableStateOf(UtilityType.ELECTRICITY) }
  var period by remember { mutableStateOf("Dec 2026") }
  var prevText by remember { mutableStateOf("4200") }
  var currText by remember { mutableStateOf("4350") }
  var rateText by remember { mutableStateOf("8.0") }

  val prev = prevText.toDoubleOrNull() ?: 0.0
  val curr = currText.toDoubleOrNull() ?: 0.0
  val rate = rateText.toDoubleOrNull() ?: 0.0
  val computedTotal = ((curr - prev).coerceAtLeast(0.0) * rate)

  ModalBottomSheet(onDismissRequest = onDismiss) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text("Log Sub-Meter Reading", style = MaterialTheme.typography.headlineSmall)
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = unitCode,
          onValueChange = { unitCode = it },
          label = { Text("Unit Code*") },
          modifier = Modifier.weight(1f),
          singleLine = true,
        )
        OutlinedTextField(
          value = period,
          onValueChange = { period = it },
          label = { Text("Period*") },
          modifier = Modifier.weight(1.2f),
          singleLine = true,
        )
      }
      Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        UtilityType.entries.forEach { t ->
          FilterChip(
            selected = utilityType == t,
            onClick = { utilityType = t },
            label = { Text(t.label) },
          )
        }
      }
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = prevText,
          onValueChange = { prevText = it },
          label = { Text("Prev Reading") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          modifier = Modifier.weight(1f),
          singleLine = true,
        )
        OutlinedTextField(
          value = currText,
          onValueChange = { currText = it },
          label = { Text("Curr Reading") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          modifier = Modifier.weight(1f),
          singleLine = true,
        )
        OutlinedTextField(
          value = rateText,
          onValueChange = { rateText = it },
          label = { Text("Rate/${utilityType.unitLabel}") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          modifier = Modifier.weight(1f),
          singleLine = true,
        )
      }
      Text(
        text = "Calculated Total: ${formatCurrency(computedTotal)}",
        fontFamily = JetBrainsMono,
        fontWeight = FontWeight.Bold,
        style = MaterialTheme.typography.titleMedium,
      )
      Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).height(48.dp)) {
          Text("Cancel")
        }
        Button(
          onClick = {
            onSave(
              UtilityBill(
                unitCode = unitCode.trim(),
                utilityType = utilityType.name,
                billingPeriod = period.trim(),
                previousReading = prev,
                currentReading = curr,
                ratePerUnit = rate,
                totalAmount = computedTotal,
                status = UtilityStatus.UNBILLED.name,
              )
            )
          },
          enabled = unitCode.isNotBlank() && curr >= prev,
          modifier = Modifier.weight(1f).height(48.dp).testTag("save_utility_button"),
        ) {
          Text("Save Reading")
        }
      }
      Spacer(modifier = Modifier.height(8.dp))
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateNoticeSheet(
  units: List<PropertyUnit>,
  onDismiss: () -> Unit,
  onSave: (TenantNotice) -> Unit,
) {
  var audience by remember { mutableStateOf("All Units") }
  var title by remember { mutableStateOf("") }
  var category by remember { mutableStateOf(NoticeCategory.ANNOUNCEMENT) }
  var channel by remember { mutableStateOf(NoticeChannel.PORTAL) }
  var message by remember { mutableStateOf("") }

  ModalBottomSheet(onDismissRequest = onDismiss) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text("Publish Tenant Notice", style = MaterialTheme.typography.headlineSmall)
      Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilterChip(
          selected = audience == "All Units",
          onClick = { audience = "All Units" },
          label = { Text("All Units") },
        )
        units.forEach { u ->
          FilterChip(
            selected = audience == u.unitCode,
            onClick = { audience = u.unitCode },
            label = { Text(u.unitCode) },
          )
        }
      }
      OutlinedTextField(
        value = title,
        onValueChange = { title = it },
        label = { Text("Notice Title*") },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
      )
      Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        NoticeCategory.entries.forEach { cat ->
          FilterChip(
            selected = category == cat,
            onClick = { category = cat },
            label = { Text(cat.label) },
          )
        }
      }
      Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        NoticeChannel.entries.forEach { ch ->
          FilterChip(
            selected = channel == ch,
            onClick = { channel = ch },
            label = { Text(ch.label) },
          )
        }
      }
      OutlinedTextField(
        value = message,
        onValueChange = { message = it },
        label = { Text("Message*") },
        modifier = Modifier.fillMaxWidth(),
        minLines = 3,
      )
      Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).height(48.dp)) {
          Text("Cancel")
        }
        Button(
          onClick = {
            onSave(
              TenantNotice(
                audienceUnit = audience,
                title = title.trim(),
                category = category.name,
                message = message.trim(),
                channel = channel.name,
              )
            )
          },
          enabled = title.isNotBlank() && message.isNotBlank(),
          modifier = Modifier.weight(1f).height(48.dp).testTag("save_notice_button"),
        ) {
          Text("Publish")
        }
      }
      Spacer(modifier = Modifier.height(8.dp))
    }
  }
}
