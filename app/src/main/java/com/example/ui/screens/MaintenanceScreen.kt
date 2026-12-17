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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FactCheck
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.CheckStatus
import com.example.data.CheckType
import com.example.data.PropertyCheck
import com.example.data.PropertyUnit
import com.example.data.WorkOrder
import com.example.data.WorkOrderCategory
import com.example.data.WorkOrderPriority
import com.example.data.WorkOrderStatus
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
import com.example.ui.theme.StatusNeutral
import com.example.ui.theme.StatusNeutralBg
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg

enum class TasksSubView(val label: String) {
  WORK_ORDERS("Maintenance"),
  PROPERTY_CHECKS("Property Checks"),
}

@Composable
fun MaintenanceScreen(
  workOrdersState: UiState<List<WorkOrder>>,
  checksState: UiState<List<PropertyCheck>>,
  units: List<PropertyUnit>,
  initialSubView: TasksSubView = TasksSubView.WORK_ORDERS,
  onAddWorkOrder: (WorkOrder) -> Unit,
  onUpdateWorkOrder: (String, WorkOrderStatus, String, Double) -> Unit,
  onDeleteWorkOrder: (WorkOrder) -> Unit,
  onAddPropertyCheck: (PropertyCheck) -> Unit,
  onUpdatePropertyCheck: (String, Long, Long, CheckStatus, String) -> Unit,
  onDeletePropertyCheck: (PropertyCheck) -> Unit,
) {
  var subView by remember(initialSubView) { mutableStateOf(initialSubView) }
  var showAddWorkOrder by remember { mutableStateOf(false) }
  var showAddCheck by remember { mutableStateOf(false) }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      SectionHeader(
        title = if (subView == TasksSubView.WORK_ORDERS) "Maintenance & Vendors" else "Property Checks & Audits",
        subtitle =
          if (subView == TasksSubView.WORK_ORDERS) "Work order dispatch, vendor tracking & status updates"
          else "Routine walk-throughs, checklists & compliance audits",
        actionLabel = if (subView == TasksSubView.WORK_ORDERS) "+ Work Order" else "+ Inspection",
        actionTag = "tasks_add_button",
        onAction = {
          if (subView == TasksSubView.WORK_ORDERS) showAddWorkOrder = true else showAddCheck = true
        },
      )
    }

    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        TasksSubView.entries.forEach { tab ->
          FilterChip(
            selected = subView == tab,
            onClick = { subView = tab },
            label = { Text(tab.label) },
            modifier = Modifier.testTag("tasks_tab_${tab.name.lowercase()}"),
          )
        }
      }
    }

    if (subView == TasksSubView.WORK_ORDERS) {
      when (workOrdersState) {
        is UiState.Loading -> {
          item {
            Row(Modifier.fillMaxWidth().padding(24.dp), horizontalArrangement = Arrangement.Center) {
              CircularProgressIndicator()
            }
          }
        }
        is UiState.Error -> item { ErrorBanner(workOrdersState.message) }
        is UiState.Success -> {
          val orders = workOrdersState.data
          if (orders.isEmpty()) {
            item {
              EmptySectionCard(
                icon = Icons.Outlined.Build,
                title = "No maintenance work orders",
                subtitle = "Dispatch vendors for plumbing, electrical, HVAC, or general unit repairs.",
                primaryLabel = "Create Work Order",
                primaryTag = "empty_create_work_order_button",
                onPrimary = { showAddWorkOrder = true },
              )
            }
          } else {
            items(orders, key = { it.id }) { order ->
              WorkOrderCard(
                order = order,
                onAdvance = { nextStatus ->
                  onUpdateWorkOrder(order.id, nextStatus, order.vendorName, order.estimatedCost)
                },
                onDelete = { onDeleteWorkOrder(order) },
              )
            }
          }
        }
      }
    } else {
      when (checksState) {
        is UiState.Loading -> {
          item {
            Row(Modifier.fillMaxWidth().padding(24.dp), horizontalArrangement = Arrangement.Center) {
              CircularProgressIndicator()
            }
          }
        }
        is UiState.Error -> item { ErrorBanner(checksState.message) }
        is UiState.Success -> {
          val checks = checksState.data
          if (checks.isEmpty()) {
            item {
              EmptySectionCard(
                icon = Icons.AutoMirrored.Outlined.FactCheck,
                title = "No property checks logged",
                subtitle = "Schedule routine walk-throughs, move-in/out inspections, or compliance audits.",
                primaryLabel = "Log Property Check",
                primaryTag = "empty_create_check_button",
                onPrimary = { showAddCheck = true },
              )
            }
          } else {
            items(checks, key = { it.id }) { check ->
              PropertyCheckCard(
                check = check,
                onIncrementItem = {
                  val nextPassed = (check.passedItems + 1L).coerceAtMost(check.totalItems)
                  val nextStatus =
                    if (nextPassed >= check.totalItems) CheckStatus.PASSED else check.statusEnum
                  onUpdatePropertyCheck(check.id, nextPassed, check.totalItems, nextStatus, check.findings)
                },
                onMarkPassed = {
                  onUpdatePropertyCheck(
                    check.id,
                    check.totalItems,
                    check.totalItems,
                    CheckStatus.PASSED,
                    check.findings,
                  )
                },
                onFlagAction = {
                  onUpdatePropertyCheck(
                    check.id,
                    check.passedItems,
                    check.totalItems,
                    CheckStatus.ACTION_NEEDED,
                    check.findings,
                  )
                },
                onDelete = { onDeletePropertyCheck(check) },
              )
            }
          }
        }
      }
    }
  }

  if (showAddWorkOrder) {
    CreateWorkOrderSheet(
      units = units,
      onDismiss = { showAddWorkOrder = false },
      onSave = {
        onAddWorkOrder(it)
        showAddWorkOrder = false
      },
    )
  }

  if (showAddCheck) {
    CreatePropertyCheckSheet(
      units = units,
      onDismiss = { showAddCheck = false },
      onSave = {
        onAddPropertyCheck(it)
        showAddCheck = false
      },
    )
  }
}

@Composable
private fun WorkOrderCard(
  order: WorkOrder,
  onAdvance: (WorkOrderStatus) -> Unit,
  onDelete: () -> Unit,
) {
  val (prioFg, prioBg) =
    when (order.priorityEnum) {
      WorkOrderPriority.URGENT, WorkOrderPriority.HIGH -> StatusDanger to StatusDangerBg
      WorkOrderPriority.MEDIUM -> StatusWarning to StatusWarningBg
      WorkOrderPriority.LOW -> StatusNeutral to StatusNeutralBg
    }
  val (stFg, stBg) =
    when (order.statusEnum) {
      WorkOrderStatus.COMPLETED -> StatusSuccess to StatusSuccessBg
      WorkOrderStatus.IN_PROGRESS -> MaterialTheme.colorScheme.primary to MaterialTheme.colorScheme.primaryContainer
      WorkOrderStatus.OPEN -> StatusWarning to StatusWarningBg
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
          text = "${order.unitCode} • ${order.categoryEnum.label}",
          fontFamily = JetBrainsMono,
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          StatusPill(order.priorityEnum.label, prioFg, prioBg)
          StatusPill(order.statusEnum.label, stFg, stBg)
        }
      }

      Text(order.title, style = MaterialTheme.typography.titleMedium)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "Vendor: ${order.vendorName.ifBlank { "Unassigned" }}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = "Est. ${formatCurrency(order.estimatedCost)}",
          fontFamily = JetBrainsMono,
          fontWeight = FontWeight.SemiBold,
          style = MaterialTheme.typography.bodySmall,
        )
      }

      if (order.notes.isNotBlank()) {
        Text(
          text = order.notes,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        when (order.statusEnum) {
          WorkOrderStatus.OPEN -> {
            Button(
              onClick = { onAdvance(WorkOrderStatus.IN_PROGRESS) },
              modifier = Modifier.height(48.dp),
            ) {
              Text("Dispatch / Start")
            }
          }
          WorkOrderStatus.IN_PROGRESS -> {
            Button(
              onClick = { onAdvance(WorkOrderStatus.COMPLETED) },
              modifier = Modifier.height(48.dp),
            ) {
              Text("Mark Completed")
            }
          }
          WorkOrderStatus.COMPLETED -> {
            Text(
              text = "Completed & Verified",
              style = MaterialTheme.typography.labelMedium,
              color = StatusSuccess,
            )
          }
        }
        IconButton(onClick = onDelete) {
          Icon(
            imageVector = Icons.Outlined.DeleteOutline,
            contentDescription = "Delete work order",
            tint = StatusDanger,
            modifier = Modifier.size(20.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun PropertyCheckCard(
  check: PropertyCheck,
  onIncrementItem: () -> Unit,
  onMarkPassed: () -> Unit,
  onFlagAction: () -> Unit,
  onDelete: () -> Unit,
) {
  val (fg, bg) =
    when (check.statusEnum) {
      CheckStatus.PASSED -> StatusSuccess to StatusSuccessBg
      CheckStatus.ACTION_NEEDED -> StatusDanger to StatusDangerBg
      CheckStatus.SCHEDULED -> StatusWarning to StatusWarningBg
    }
  val progress =
    if (check.totalItems > 0) (check.passedItems.toFloat() / check.totalItems.toFloat()).coerceIn(0f, 1f)
    else 0f

  SashtikaCard {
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
            text = "${check.unitCode} • ${check.typeEnum.label}",
            style = MaterialTheme.typography.titleMedium,
          )
          Text(
            text = "Inspector: ${check.inspectorName}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        StatusPill(check.statusEnum.label, fg, bg)
      }

      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text("Checklist Progress", style = MaterialTheme.typography.labelMedium)
          Text(
            text = "${check.passedItems} / ${check.totalItems} items",
            fontFamily = JetBrainsMono,
            style = MaterialTheme.typography.labelMedium,
          )
        }
        LinearProgressIndicator(
          progress = { progress },
          modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
        )
      }

      if (check.findings.isNotBlank()) {
        Text(
          text = check.findings,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (check.statusEnum != CheckStatus.PASSED) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconButton(onClick = onIncrementItem) {
              Icon(Icons.Outlined.Add, contentDescription = "Pass checklist item", modifier = Modifier.size(20.dp))
            }
            Button(onClick = onMarkPassed, modifier = Modifier.height(48.dp)) {
              Text("Pass Audit")
            }
            if (check.statusEnum != CheckStatus.ACTION_NEEDED) {
              OutlinedButton(onClick = onFlagAction, modifier = Modifier.height(48.dp)) {
                Text("Flag")
              }
            }
          }
        } else {
          Text("Compliance Cleared", style = MaterialTheme.typography.labelMedium, color = StatusSuccess)
        }
        IconButton(onClick = onDelete) {
          Icon(
            imageVector = Icons.Outlined.DeleteOutline,
            contentDescription = "Delete property check",
            tint = StatusDanger,
            modifier = Modifier.size(20.dp),
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateWorkOrderSheet(
  units: List<PropertyUnit>,
  onDismiss: () -> Unit,
  onSave: (WorkOrder) -> Unit,
) {
  var unitCode by remember { mutableStateOf(units.firstOrNull()?.unitCode ?: "A-101") }
  var title by remember { mutableStateOf("") }
  var category by remember { mutableStateOf(WorkOrderCategory.PLUMBING) }
  var priority by remember { mutableStateOf(WorkOrderPriority.MEDIUM) }
  var vendorName by remember { mutableStateOf("") }
  var costText by remember { mutableStateOf("1200") }
  var notes by remember { mutableStateOf("") }

  ModalBottomSheet(onDismissRequest = onDismiss) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text("Dispatch Work Order", style = MaterialTheme.typography.headlineSmall)
      OutlinedTextField(
        value = unitCode,
        onValueChange = { unitCode = it },
        label = { Text("Unit Code*") },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
      )
      OutlinedTextField(
        value = title,
        onValueChange = { title = it },
        label = { Text("Issue Summary*") },
        placeholder = { Text("AC condenser servicing") },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
      )
      Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        WorkOrderCategory.entries.forEach { cat ->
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
        WorkOrderPriority.entries.forEach { prio ->
          FilterChip(
            selected = priority == prio,
            onClick = { priority = prio },
            label = { Text(prio.label) },
          )
        }
      }
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = vendorName,
          onValueChange = { vendorName = it },
          label = { Text("Vendor Name") },
          modifier = Modifier.weight(1.4f),
          singleLine = true,
        )
        OutlinedTextField(
          value = costText,
          onValueChange = { costText = it },
          label = { Text("Est. Cost (₹)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          modifier = Modifier.weight(1f),
          singleLine = true,
        )
      }
      OutlinedTextField(
        value = notes,
        onValueChange = { notes = it },
        label = { Text("Dispatch Notes") },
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
              WorkOrder(
                unitCode = unitCode.trim(),
                title = title.trim(),
                category = category.name,
                priority = priority.name,
                vendorName = vendorName.trim(),
                estimatedCost = costText.toDoubleOrNull() ?: 0.0,
                status = WorkOrderStatus.OPEN.name,
                notes = notes.trim(),
              )
            )
          },
          enabled = unitCode.isNotBlank() && title.isNotBlank(),
          modifier = Modifier.weight(1f).height(48.dp).testTag("save_work_order_button"),
        ) {
          Text("Dispatch")
        }
      }
      Spacer(modifier = Modifier.height(8.dp))
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreatePropertyCheckSheet(
  units: List<PropertyUnit>,
  onDismiss: () -> Unit,
  onSave: (PropertyCheck) -> Unit,
) {
  var unitCode by remember { mutableStateOf(units.firstOrNull()?.unitCode ?: "A-101") }
  var checkType by remember { mutableStateOf(CheckType.ROUTINE) }
  var inspector by remember { mutableStateOf("Property Manager") }
  var totalText by remember { mutableStateOf("10") }
  var passedText by remember { mutableStateOf("8") }
  var findings by remember { mutableStateOf("") }

  ModalBottomSheet(onDismissRequest = onDismiss) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text("Log Property Inspection", style = MaterialTheme.typography.headlineSmall)
      OutlinedTextField(
        value = unitCode,
        onValueChange = { unitCode = it },
        label = { Text("Unit Code*") },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
      )
      Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        CheckType.entries.forEach { t ->
          FilterChip(
            selected = checkType == t,
            onClick = { checkType = t },
            label = { Text(t.label) },
          )
        }
      }
      OutlinedTextField(
        value = inspector,
        onValueChange = { inspector = it },
        label = { Text("Inspector Name*") },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
      )
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = passedText,
          onValueChange = { passedText = it },
          label = { Text("Items Passed") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          modifier = Modifier.weight(1f),
          singleLine = true,
        )
        OutlinedTextField(
          value = totalText,
          onValueChange = { totalText = it },
          label = { Text("Total Items") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          modifier = Modifier.weight(1f),
          singleLine = true,
        )
      }
      OutlinedTextField(
        value = findings,
        onValueChange = { findings = it },
        label = { Text("Walk-Through Findings") },
        modifier = Modifier.fillMaxWidth(),
        minLines = 2,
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
            val total = (totalText.toLongOrNull() ?: 10L).coerceAtLeast(1L)
            val passed = (passedText.toLongOrNull() ?: 0L).coerceIn(0L, total)
            onSave(
              PropertyCheck(
                unitCode = unitCode.trim(),
                checkType = checkType.name,
                inspectorName = inspector.trim(),
                passedItems = passed,
                totalItems = total,
                status = if (passed >= total) CheckStatus.PASSED.name else CheckStatus.SCHEDULED.name,
                findings = findings.trim(),
              )
            )
          },
          enabled = unitCode.isNotBlank() && inspector.isNotBlank(),
          modifier = Modifier.weight(1f).height(48.dp).testTag("save_check_button"),
        ) {
          Text("Save Audit")
        }
      }
      Spacer(modifier = Modifier.height(8.dp))
    }
  }
}
