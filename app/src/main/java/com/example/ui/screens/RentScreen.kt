package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.InvoiceStatus
import com.example.data.PropertyUnit
import com.example.data.RentInvoice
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

@Composable
fun RentScreen(
  invoicesState: UiState<List<RentInvoice>>,
  units: List<PropertyUnit>,
  onAddInvoice: (RentInvoice) -> Unit,
  onMarkPaid: (String, String, String) -> Unit,
  onMarkOverdue: (String) -> Unit,
  onSendReminder: (RentInvoice) -> Unit,
  onDeleteInvoice: (RentInvoice) -> Unit,
) {
  var statusFilter by remember { mutableStateOf<InvoiceStatus?>(null) }
  var showCreateSheet by remember { mutableStateOf(false) }
  var payingInvoice by remember { mutableStateOf<RentInvoice?>(null) }

  val invoices = (invoicesState as? UiState.Success)?.data.orEmpty()
  val filtered =
    remember(invoices, statusFilter) {
      if (statusFilter == null) invoices else invoices.filter { it.statusEnum == statusFilter }
    }

  val collected = invoices.filter { it.statusEnum == InvoiceStatus.PAID }.sumOf { it.amount }
  val pending = invoices.filter { it.statusEnum == InvoiceStatus.PENDING }.sumOf { it.amount }
  val overdue = invoices.filter { it.statusEnum == InvoiceStatus.OVERDUE }.sumOf { it.amount }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      SectionHeader(
        title = "Rent & Dues",
        subtitle = "Automated invoices, digital receipts & late payment alerts",
        actionLabel = "+ Invoice",
        actionTag = "rent_add_invoice_button",
        onAction = { showCreateSheet = true },
      )
    }

    item {
      SashtikaCard {
        Row(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column {
            Text("Collected", style = MaterialTheme.typography.labelSmall, color = StatusSuccess)
            Text(
              formatCurrency(collected),
              fontFamily = JetBrainsMono,
              fontWeight = FontWeight.Bold,
              style = MaterialTheme.typography.titleMedium,
            )
          }
          Column {
            Text("Pending", style = MaterialTheme.typography.labelSmall, color = StatusWarning)
            Text(
              formatCurrency(pending),
              fontFamily = JetBrainsMono,
              fontWeight = FontWeight.Bold,
              style = MaterialTheme.typography.titleMedium,
            )
          }
          Column {
            Text("Overdue", style = MaterialTheme.typography.labelSmall, color = StatusDanger)
            Text(
              formatCurrency(overdue),
              fontFamily = JetBrainsMono,
              fontWeight = FontWeight.Bold,
              style = MaterialTheme.typography.titleMedium,
            )
          }
        }
      }
    }

    item {
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilterChip(
          selected = statusFilter == null,
          onClick = { statusFilter = null },
          label = { Text("All (${invoices.size})") },
        )
        InvoiceStatus.entries.forEach { st ->
          val count = invoices.count { it.statusEnum == st }
          FilterChip(
            selected = statusFilter == st,
            onClick = { statusFilter = if (statusFilter == st) null else st },
            label = { Text("${st.label} ($count)") },
          )
        }
      }
    }

    when (invoicesState) {
      is UiState.Loading -> {
        item {
          Row(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalArrangement = Arrangement.Center,
          ) {
            CircularProgressIndicator()
          }
        }
      }
      is UiState.Error -> {
        item { ErrorBanner(message = invoicesState.message) }
      }
      is UiState.Success -> {
        if (filtered.isEmpty()) {
          item {
            EmptySectionCard(
              icon = Icons.AutoMirrored.Outlined.ReceiptLong,
              title = "No rent invoices yet",
              subtitle = "Generate monthly rent invoices for your units and track UPI, bank transfer, or cash settlements.",
              primaryLabel = "Create Rent Invoice",
              primaryTag = "empty_create_invoice_button",
              onPrimary = { showCreateSheet = true },
            )
          }
        } else {
          items(filtered, key = { it.id }) { invoice ->
            val (fg, bg) =
              when (invoice.statusEnum) {
                InvoiceStatus.PAID -> StatusSuccess to StatusSuccessBg
                InvoiceStatus.PENDING -> StatusWarning to StatusWarningBg
                InvoiceStatus.OVERDUE -> StatusDanger to StatusDangerBg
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
                  Column {
                    Text(
                      text = "${invoice.unitCode} • ${invoice.tenantName}",
                      style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                      text = "${invoice.billingMonth} • Due ${invoice.dueDate}",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  StatusPill(label = invoice.statusEnum.label, foreground = fg, background = bg)
                }

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = formatCurrency(invoice.amount),
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  if (invoice.paymentMethod.isNotBlank()) {
                    Text(
                      text = "via ${invoice.paymentMethod}",
                      style = MaterialTheme.typography.labelMedium,
                      color = StatusSuccess,
                    )
                  }
                }

                if (invoice.notes.isNotBlank()) {
                  Text(
                    text = invoice.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  if (invoice.statusEnum != InvoiceStatus.PAID) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                      Button(
                        onClick = { payingInvoice = invoice },
                        modifier = Modifier.height(48.dp),
                      ) {
                        Icon(
                          Icons.Outlined.Payments,
                          contentDescription = null,
                          modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Record Payment")
                      }
                      if (invoice.statusEnum == InvoiceStatus.PENDING) {
                        OutlinedButton(
                          onClick = { onMarkOverdue(invoice.id) },
                          modifier = Modifier.height(48.dp),
                        ) {
                          Text("Overdue")
                        }
                      }
                    }
                  } else {
                    Text(
                      text = "Settled & Locked",
                      style = MaterialTheme.typography.labelMedium,
                      color = StatusSuccess,
                    )
                  }

                  Row {
                    if (invoice.statusEnum != InvoiceStatus.PAID) {
                      IconButton(onClick = { onSendReminder(invoice) }) {
                        Icon(
                          imageVector = Icons.Outlined.NotificationsActive,
                          contentDescription = "Send rent reminder",
                          tint = MaterialTheme.colorScheme.primary,
                          modifier = Modifier.size(20.dp),
                        )
                      }
                    }
                    IconButton(onClick = { onDeleteInvoice(invoice) }) {
                      Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete invoice",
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

  if (showCreateSheet) {
    CreateInvoiceSheet(
      units = units,
      onDismiss = { showCreateSheet = false },
      onSave = { inv ->
        onAddInvoice(inv)
        showCreateSheet = false
      },
    )
  }

  payingInvoice?.let { inv ->
    RecordPaymentDialog(
      invoice = inv,
      onDismiss = { payingInvoice = null },
      onConfirm = { method, notes ->
        onMarkPaid(inv.id, method, notes)
        payingInvoice = null
      },
    )
  }
}

@Composable
private fun RecordPaymentDialog(
  invoice: RentInvoice,
  onDismiss: () -> Unit,
  onConfirm: (String, String) -> Unit,
) {
  val methods = listOf("UPI AutoPay", "Bank Transfer", "Cash", "Cheque")
  var selectedMethod by remember { mutableStateOf(methods.first()) }
  var notes by remember { mutableStateOf("Payment verified") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Record Payment • ${invoice.unitCode}") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
          text = "Settling ${formatCurrency(invoice.amount)} for ${invoice.tenantName}. Paid invoices are locked in the ledger.",
          style = MaterialTheme.typography.bodyMedium,
        )
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          methods.forEach { method ->
            FilterChip(
              selected = selectedMethod == method,
              onClick = { selectedMethod = method },
              label = { Text(method) },
            )
          }
        }
        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text("Receipt / Reference Notes") },
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(onClick = { onConfirm(selectedMethod, notes) }) {
        Text("Confirm Paid")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateInvoiceSheet(
  units: List<PropertyUnit>,
  onDismiss: () -> Unit,
  onSave: (RentInvoice) -> Unit,
) {
  val firstOccupied = units.firstOrNull { it.tenantName.isNotBlank() }
  var unitCode by remember { mutableStateOf(firstOccupied?.unitCode ?: "") }
  var tenantName by remember { mutableStateOf(firstOccupied?.tenantName ?: "") }
  var billingMonth by remember { mutableStateOf("Dec 2026") }
  var amountText by remember { mutableStateOf(if (firstOccupied != null) "${firstOccupied.monthlyRent.toLong()}" else "22000") }
  var dueDate by remember { mutableStateOf("2026-12-05") }
  var notes by remember { mutableStateOf("Monthly rent invoice") }

  ModalBottomSheet(onDismissRequest = onDismiss) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text("Create Rent Invoice", style = MaterialTheme.typography.headlineSmall)

      if (units.isNotEmpty()) {
        Text("Quick Fill From Unit", style = MaterialTheme.typography.labelMedium)
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          units.forEach { u ->
            FilterChip(
              selected = unitCode == u.unitCode,
              onClick = {
                unitCode = u.unitCode
                tenantName = u.tenantName.ifBlank { "Resident" }
                amountText = "${u.monthlyRent.toLong()}"
              },
              label = { Text("${u.unitCode} (${u.tenantName.ifBlank { "Vacant" }})") },
            )
          }
        }
      }

      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = unitCode,
          onValueChange = { unitCode = it },
          label = { Text("Unit Code*") },
          modifier = Modifier.weight(1f),
          singleLine = true,
        )
        OutlinedTextField(
          value = billingMonth,
          onValueChange = { billingMonth = it },
          label = { Text("Billing Month*") },
          modifier = Modifier.weight(1.2f),
          singleLine = true,
        )
      }
      OutlinedTextField(
        value = tenantName,
        onValueChange = { tenantName = it },
        label = { Text("Tenant Name*") },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
      )
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = amountText,
          onValueChange = { amountText = it },
          label = { Text("Amount (₹)*") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          modifier = Modifier.weight(1f),
          singleLine = true,
        )
        OutlinedTextField(
          value = dueDate,
          onValueChange = { dueDate = it },
          label = { Text("Due Date*") },
          modifier = Modifier.weight(1f),
          singleLine = true,
        )
      }
      OutlinedTextField(
        value = notes,
        onValueChange = { notes = it },
        label = { Text("Invoice Notes") },
        modifier = Modifier.fillMaxWidth(),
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
              RentInvoice(
                unitCode = unitCode.trim(),
                tenantName = tenantName.trim(),
                billingMonth = billingMonth.trim(),
                amount = amountText.toDoubleOrNull() ?: 0.0,
                dueDate = dueDate.trim(),
                status = InvoiceStatus.PENDING.name,
                notes = notes.trim(),
              )
            )
          },
          enabled =
            unitCode.isNotBlank() &&
              tenantName.isNotBlank() &&
              (amountText.toDoubleOrNull() ?: 0.0) > 0.0,
          modifier = Modifier.weight(1f).height(48.dp).testTag("save_invoice_button"),
        ) {
          Text("Create Invoice")
        }
      }
      Spacer(modifier = Modifier.height(8.dp))
    }
  }
}
