package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Remove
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.OccupancyStatus
import com.example.data.PropertyUnit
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

enum class UnitsSubView(val label: String) {
  LEASES("Units & Leases"),
  MOVE_HANDOVER("Move-In & Out"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnitsScreen(
  propertiesState: UiState<List<PropertyUnit>>,
  initialSubView: UnitsSubView = UnitsSubView.LEASES,
  showAddSheetInitially: Boolean = false,
  onConsumeInitialAdd: () -> Unit = {},
  onAddUnit: (PropertyUnit) -> Unit,
  onUpdateUnit: (PropertyUnit) -> Unit,
  onUpdateLeaseHandover: (String, Boolean, Long, String) -> Unit,
  onDeleteUnit: (PropertyUnit) -> Unit,
) {
  val context = LocalContext.current
  var subView by remember(initialSubView) { mutableStateOf(initialSubView) }
  var filterStatus by remember { mutableStateOf<OccupancyStatus?>(null) }
  var editingUnit by remember { mutableStateOf<PropertyUnit?>(null) }
  var showAddSheet by remember(showAddSheetInitially) { mutableStateOf(showAddSheetInitially) }
  var handoverUnit by remember { mutableStateOf<PropertyUnit?>(null) }

  if (showAddSheetInitially) {
    onConsumeInitialAdd()
  }

  val allUnits = (propertiesState as? UiState.Success)?.data.orEmpty()
  val filteredUnits =
    remember(allUnits, filterStatus) {
      if (filterStatus == null) allUnits else allUnits.filter { it.statusEnum == filterStatus }
    }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      SectionHeader(
        title = if (subView == UnitsSubView.LEASES) "Units & Lease Records" else "Move-In & Out Handovers",
        subtitle = "${allUnits.size} units • ${allUnits.count { it.leaseSigned }} digital leases signed",
        actionLabel = "+ Add Unit",
        actionTag = "units_add_button",
        onAction = { showAddSheet = true },
      )
    }

    item {
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        UnitsSubView.entries.forEach { tab ->
          FilterChip(
            selected = subView == tab,
            onClick = { subView = tab },
            label = { Text(tab.label) },
            modifier = Modifier.testTag("units_tab_${tab.name.lowercase()}"),
          )
        }
      }
    }

    item {
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilterChip(
          selected = filterStatus == null,
          onClick = { filterStatus = null },
          label = { Text("All (${allUnits.size})") },
        )
        OccupancyStatus.entries.forEach { status ->
          val count = allUnits.count { it.statusEnum == status }
          FilterChip(
            selected = filterStatus == status,
            onClick = { filterStatus = if (filterStatus == status) null else status },
            label = { Text("${status.label} ($count)") },
          )
        }
      }
    }

    when (propertiesState) {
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
        item { ErrorBanner(message = propertiesState.message) }
      }
      is UiState.Success -> {
        if (filteredUnits.isEmpty()) {
          item {
            EmptySectionCard(
              icon = Icons.Outlined.Apartment,
              title = "No units match this view",
              subtitle = "Add a rental unit with tenant details, lease terms, and key handover tracking.",
              primaryLabel = "Add Rental Unit",
              primaryTag = "empty_units_add_button",
              onPrimary = { showAddSheet = true },
            )
          }
        } else {
          items(filteredUnits, key = { it.id }) { unit ->
            val (fg, bg) =
              when (unit.statusEnum) {
                OccupancyStatus.OCCUPIED -> StatusSuccess to StatusSuccessBg
                OccupancyStatus.NOTICE -> StatusWarning to StatusWarningBg
                OccupancyStatus.VACANT -> StatusNeutral to StatusNeutralBg
              }
            SashtikaCard(onClick = { handoverUnit = unit }) {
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
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = unit.unitCode,
                      fontFamily = JetBrainsMono,
                      fontWeight = FontWeight.Bold,
                      style = MaterialTheme.typography.titleMedium,
                      color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                      text = unit.propertyName,
                      style = MaterialTheme.typography.titleSmall,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                  }
                  StatusPill(label = unit.statusEnum.label, foreground = fg, background = bg)
                }

                if (unit.tenantName.isNotBlank()) {
                  Text(
                    text = "Resident: ${unit.tenantName}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                } else {
                  Text(
                    text = "Ready for occupancy",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }

                if (subView == UnitsSubView.LEASES) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Text(
                      text = "Rent: ${formatCurrency(unit.monthlyRent)}/mo",
                      fontFamily = JetBrainsMono,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                      text = "Deposit: ${formatCurrency(unit.securityDeposit)}",
                      fontFamily = JetBrainsMono,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  if (unit.leaseStart.isNotBlank() || unit.leaseEnd.isNotBlank()) {
                    Text(
                      text = "Lease Term: ${unit.leaseStart.ifBlank { "—" }} → ${unit.leaseEnd.ifBlank { "—" }}",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                } else {
                  Text(
                    text = unit.moveChecklistNotes.ifBlank { "No move-in/out checklist notes yet." },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusPill(
                      label = if (unit.leaseSigned) "Lease Signed" else "Unsigned",
                      foreground = if (unit.leaseSigned) StatusSuccess else StatusDanger,
                      background = if (unit.leaseSigned) StatusSuccessBg else StatusDangerBg,
                    )
                    StatusPill(
                      label = "${unit.keysHandedOver} keys",
                      foreground = MaterialTheme.colorScheme.primary,
                      background = MaterialTheme.colorScheme.primaryContainer,
                    )
                  }
                  Row {
                    if (unit.tenantPhone.isNotBlank()) {
                      IconButton(
                        onClick = {
                          context.startActivity(
                            Intent(Intent.ACTION_DIAL, Uri.parse("tel:${unit.tenantPhone}"))
                          )
                        }
                      ) {
                        Icon(
                          imageVector = Icons.Outlined.Call,
                          contentDescription = "Call ${unit.tenantName}",
                          modifier = Modifier.size(20.dp),
                        )
                      }
                    }
                    if (unit.tenantEmail.isNotBlank()) {
                      IconButton(
                        onClick = {
                          context.startActivity(
                            Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${unit.tenantEmail}"))
                          )
                        }
                      ) {
                        Icon(
                          imageVector = Icons.Outlined.Email,
                          contentDescription = "Email ${unit.tenantName}",
                          modifier = Modifier.size(20.dp),
                        )
                      }
                    }
                    IconButton(onClick = { editingUnit = unit }) {
                      Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = "Edit ${unit.unitCode}",
                        modifier = Modifier.size(20.dp),
                      )
                    }
                    IconButton(onClick = { onDeleteUnit(unit) }) {
                      Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete ${unit.unitCode}",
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

  if (showAddSheet || editingUnit != null) {
    UnitEditorSheet(
      initialUnit = editingUnit,
      onDismiss = {
        showAddSheet = false
        editingUnit = null
      },
      onSave = { unit ->
        if (editingUnit == null) onAddUnit(unit) else onUpdateUnit(unit)
        showAddSheet = false
        editingUnit = null
      },
    )
  }

  handoverUnit?.let { unit ->
    HandoverQuickDialog(
      unit = unit,
      onDismiss = { handoverUnit = null },
      onSave = { signed, keys, notes ->
        onUpdateLeaseHandover(unit.id, signed, keys, notes)
        handoverUnit = null
      },
    )
  }
}

@Composable
private fun HandoverQuickDialog(
  unit: PropertyUnit,
  onDismiss: () -> Unit,
  onSave: (Boolean, Long, String) -> Unit,
) {
  var leaseSigned by remember { mutableStateOf(unit.leaseSigned) }
  var keysCount by remember { mutableLongStateOf(unit.keysHandedOver) }
  var notes by remember { mutableStateOf(unit.moveChecklistNotes) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("${unit.unitCode} • Lease & Key Handover") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = StatusSuccess)
            Text("Digital Lease Signed", style = MaterialTheme.typography.bodyLarge)
          }
          Switch(checked = leaseSigned, onCheckedChange = { leaseSigned = it })
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(Icons.Outlined.Key, contentDescription = null)
            Text("Keys Handed Over", style = MaterialTheme.typography.bodyLarge)
          }
          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { if (keysCount > 0) keysCount-- }) {
              Icon(Icons.Outlined.Remove, contentDescription = "Decrease keys", modifier = Modifier.size(20.dp))
            }
            Text(
              text = "$keysCount",
              fontFamily = JetBrainsMono,
              style = MaterialTheme.typography.titleMedium,
            )
            IconButton(onClick = { if (keysCount < 50) keysCount++ }) {
              Icon(Icons.Outlined.Add, contentDescription = "Increase keys", modifier = Modifier.size(20.dp))
            }
          }
        }

        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text("Move-In / Out Checklist Notes") },
          modifier = Modifier.fillMaxWidth(),
          minLines = 2,
          maxLines = 4,
        )
      }
    },
    confirmButton = {
      Button(onClick = { onSave(leaseSigned, keysCount, notes) }) {
        Text("Save Handover")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UnitEditorSheet(
  initialUnit: PropertyUnit?,
  onDismiss: () -> Unit,
  onSave: (PropertyUnit) -> Unit,
) {
  var unitCode by remember { mutableStateOf(initialUnit?.unitCode ?: "") }
  var propertyName by remember { mutableStateOf(initialUnit?.propertyName ?: "Sashtika Heights") }
  var tenantName by remember { mutableStateOf(initialUnit?.tenantName ?: "") }
  var tenantPhone by remember { mutableStateOf(initialUnit?.tenantPhone ?: "") }
  var tenantEmail by remember { mutableStateOf(initialUnit?.tenantEmail ?: "") }
  var rentText by remember { mutableStateOf(if (initialUnit != null) "${initialUnit.monthlyRent.toLong()}" else "22000") }
  var depositText by remember { mutableStateOf(if (initialUnit != null) "${initialUnit.securityDeposit.toLong()}" else "66000") }
  var status by remember { mutableStateOf(initialUnit?.statusEnum ?: OccupancyStatus.OCCUPIED) }
  var leaseStart by remember { mutableStateOf(initialUnit?.leaseStart ?: "2026-01-01") }
  var leaseEnd by remember { mutableStateOf(initialUnit?.leaseEnd ?: "2026-12-31") }
  var leaseSigned by remember { mutableStateOf(initialUnit?.leaseSigned ?: false) }
  var keysText by remember { mutableStateOf("${initialUnit?.keysHandedOver ?: 2L}") }
  var notes by remember { mutableStateOf(initialUnit?.moveChecklistNotes ?: "") }

  ModalBottomSheet(onDismissRequest = onDismiss) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = if (initialUnit == null) "Add Property Unit & Lease" else "Edit ${initialUnit.unitCode}",
        style = MaterialTheme.typography.headlineSmall,
      )
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = unitCode,
          onValueChange = { unitCode = it },
          label = { Text("Unit Code*") },
          placeholder = { Text("A-204") },
          modifier = Modifier.weight(1f),
          singleLine = true,
        )
        OutlinedTextField(
          value = propertyName,
          onValueChange = { propertyName = it },
          label = { Text("Building*") },
          modifier = Modifier.weight(1.6f),
          singleLine = true,
        )
      }

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OccupancyStatus.entries.forEach { item ->
          FilterChip(
            selected = status == item,
            onClick = { status = item },
            label = { Text(item.label) },
          )
        }
      }

      OutlinedTextField(
        value = tenantName,
        onValueChange = { tenantName = it },
        label = { Text("Resident Name") },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
      )
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = tenantPhone,
          onValueChange = { tenantPhone = it },
          label = { Text("Phone") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
          modifier = Modifier.weight(1f),
          singleLine = true,
        )
        OutlinedTextField(
          value = tenantEmail,
          onValueChange = { tenantEmail = it },
          label = { Text("Email") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
          modifier = Modifier.weight(1f),
          singleLine = true,
        )
      }
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = rentText,
          onValueChange = { rentText = it },
          label = { Text("Monthly Rent (₹)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          modifier = Modifier.weight(1f),
          singleLine = true,
        )
        OutlinedTextField(
          value = depositText,
          onValueChange = { depositText = it },
          label = { Text("Deposit (₹)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          modifier = Modifier.weight(1f),
          singleLine = true,
        )
      }
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = leaseStart,
          onValueChange = { leaseStart = it },
          label = { Text("Lease Start") },
          modifier = Modifier.weight(1f),
          singleLine = true,
        )
        OutlinedTextField(
          value = leaseEnd,
          onValueChange = { leaseEnd = it },
          label = { Text("Lease End") },
          modifier = Modifier.weight(1f),
          singleLine = true,
        )
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Digital Lease Signed", style = MaterialTheme.typography.bodyLarge)
        Switch(checked = leaseSigned, onCheckedChange = { leaseSigned = it })
      }
      OutlinedTextField(
        value = keysText,
        onValueChange = { keysText = it },
        label = { Text("Keys Handed Over") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
      )
      OutlinedTextField(
        value = notes,
        onValueChange = { notes = it },
        label = { Text("Move-In / Out Notes") },
        modifier = Modifier.fillMaxWidth(),
        minLines = 2,
      )

      Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(
          onClick = onDismiss,
          modifier = Modifier.weight(1f).height(48.dp),
        ) {
          Text("Cancel")
        }
        Button(
          onClick = {
            onSave(
              (initialUnit ?: PropertyUnit()).copy(
                unitCode = unitCode.trim(),
                propertyName = propertyName.trim(),
                tenantName = tenantName.trim(),
                tenantPhone = tenantPhone.trim(),
                tenantEmail = tenantEmail.trim(),
                monthlyRent = rentText.toDoubleOrNull() ?: 0.0,
                securityDeposit = depositText.toDoubleOrNull() ?: 0.0,
                occupancyStatus = status.name,
                leaseStart = leaseStart.trim(),
                leaseEnd = leaseEnd.trim(),
                leaseSigned = leaseSigned,
                keysHandedOver = keysText.toLongOrNull() ?: 0L,
                moveChecklistNotes = notes.trim(),
              )
            )
          },
          enabled = unitCode.isNotBlank() && propertyName.isNotBlank(),
          modifier = Modifier.weight(1f).height(48.dp).testTag("save_unit_button"),
        ) {
          Text("Save Unit")
        }
      }
      Spacer(modifier = Modifier.height(8.dp))
    }
  }
}
