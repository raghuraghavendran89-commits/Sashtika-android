package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FactCheck
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CheckStatus
import com.example.data.InvoiceStatus
import com.example.data.OccupancyStatus
import com.example.data.PropertyCheck
import com.example.data.PropertyUnit
import com.example.data.RentInvoice
import com.example.data.TenantNotice
import com.example.data.UtilityBill
import com.example.data.UtilityStatus
import com.example.data.WorkOrder
import com.example.data.WorkOrderStatus
import com.example.ui.UiState
import com.example.ui.components.EmptySectionCard
import com.example.ui.components.ErrorBanner
import com.example.ui.components.HeroExecutiveBanner
import com.example.ui.components.ModuleTileCard
import com.example.ui.components.SashtikaCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.formatCurrency
import com.example.ui.theme.SashtikaBlue
import com.example.ui.theme.SashtikaSkyAccent
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning

enum class AppModuleShortcut {
  RENT_DUES,
  MAINTENANCE,
  LEASE_RECORDS,
  TENANT_PORTAL,
  MOVE_IN_OUT,
  UTILITY_BILLING,
  PROPERTY_CHECKS,
  LEDGER_REPORTS,
}

@Composable
fun OverviewScreen(
  userDisplayName: String,
  propertiesState: UiState<List<PropertyUnit>>,
  invoicesState: UiState<List<RentInvoice>>,
  workOrdersState: UiState<List<WorkOrder>>,
  utilityBillsState: UiState<List<UtilityBill>>,
  checksState: UiState<List<PropertyCheck>>,
  noticesState: UiState<List<TenantNotice>>,
  onNavigateModule: (AppModuleShortcut) -> Unit,
  onAddUnitClick: () -> Unit,
  onLoadSamplePortfolio: () -> Unit,
) {
  val units = (propertiesState as? UiState.Success)?.data.orEmpty()
  val invoices = (invoicesState as? UiState.Success)?.data.orEmpty()
  val workOrders = (workOrdersState as? UiState.Success)?.data.orEmpty()
  val utilities = (utilityBillsState as? UiState.Success)?.data.orEmpty()
  val checks = (checksState as? UiState.Success)?.data.orEmpty()
  val notices = (noticesState as? UiState.Success)?.data.orEmpty()

  val occupiedCount = units.count { it.statusEnum == OccupancyStatus.OCCUPIED }
  val collectedRent = invoices.filter { it.statusEnum == InvoiceStatus.PAID }.sumOf { it.amount }
  val totalBilledRent = invoices.sumOf { it.amount }
  val pendingOrOverdueCount = invoices.count { it.statusEnum != InvoiceStatus.PAID }
  val openOrdersCount = workOrders.count { it.statusEnum != WorkOrderStatus.COMPLETED }
  val signedLeasesCount = units.count { it.leaseSigned }
  val unbilledUtilitiesCount = utilities.count { it.statusEnum != UtilityStatus.PAID }
  val checksNeedAction = checks.count { it.statusEnum == CheckStatus.ACTION_NEEDED }
  val totalExpenses =
    workOrders.sumOf { it.estimatedCost } + utilities.sumOf { it.totalAmount }
  val netIncome = collectedRent - totalExpenses

  val errorMessage =
    (propertiesState as? UiState.Error)?.message
      ?: (invoicesState as? UiState.Error)?.message
      ?: (workOrdersState as? UiState.Error)?.message

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item {
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = stringResource(R.string.brand_kicker),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.primary,
        )
        Text(
          text = "Welcome back, $userDisplayName",
          style = MaterialTheme.typography.headlineMedium,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
          text = stringResource(R.string.brand_subtitle),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    if (errorMessage != null) {
      item { ErrorBanner(message = errorMessage) }
    }

    item {
      HeroExecutiveBanner(
        occupiedUnits = occupiedCount,
        totalUnits = units.size,
        collectedRent = collectedRent,
        totalBilledRent = totalBilledRent,
        openWorkOrders = openOrdersCount,
        onPrimaryAction = onAddUnitClick,
      )
    }

    if (propertiesState is UiState.Loading) {
      item {
        SashtikaCard {
          Row(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
            Text("Syncing your property portfolio…", style = MaterialTheme.typography.bodyMedium)
          }
        }
      }
    } else if (units.isEmpty() && invoices.isEmpty() && workOrders.isEmpty()) {
      item {
        EmptySectionCard(
          icon = Icons.Outlined.Apartment,
          title = "Set up your Sashtika portfolio",
          subtitle = "Add your first rental unit to manage leases, rent dues, utilities, and inspections — or explore with a starter portfolio.",
          primaryLabel = "Add First Unit",
          primaryTag = "empty_add_first_unit_button",
          onPrimary = onAddUnitClick,
          secondaryLabel = "Load Sample Portfolio",
          secondaryTag = "load_sample_portfolio_button",
          onSecondary = onLoadSamplePortfolio,
        )
      }
    }

    item {
      SectionHeader(
        title = "Complete Property Solutions",
        subtitle = "Tap any module to manage operations",
      )
    }

    item {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          ModuleTileCard(
            title = "Rent & Dues",
            description = "Digital invoices, collections & late alerts.",
            badgeText = "$pendingOrOverdueCount due",
            icon = Icons.AutoMirrored.Outlined.ReceiptLong,
            accentColor = SashtikaBlue,
            testTag = "module_rent_dues",
            onClick = { onNavigateModule(AppModuleShortcut.RENT_DUES) },
            modifier = Modifier.weight(1f),
          )
          ModuleTileCard(
            title = "Maintenance",
            description = "Work order dispatch & vendor tracking.",
            badgeText = "$openOrdersCount open",
            icon = Icons.Outlined.Build,
            accentColor = StatusWarning,
            testTag = "module_maintenance",
            onClick = { onNavigateModule(AppModuleShortcut.MAINTENANCE) },
            modifier = Modifier.weight(1f),
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          ModuleTileCard(
            title = "Lease Records",
            description = "Digital lease signing & renewal vault.",
            badgeText = "$signedLeasesCount signed",
            icon = Icons.Outlined.Description,
            accentColor = StatusSuccess,
            testTag = "module_lease_records",
            onClick = { onNavigateModule(AppModuleShortcut.LEASE_RECORDS) },
            modifier = Modifier.weight(1f),
          )
          ModuleTileCard(
            title = "Tenant Portal",
            description = "Announcements, reminders & notices.",
            badgeText = "${notices.size} posts",
            icon = Icons.Outlined.Campaign,
            accentColor = SashtikaSkyAccent,
            testTag = "module_tenant_portal",
            onClick = { onNavigateModule(AppModuleShortcut.TENANT_PORTAL) },
            modifier = Modifier.weight(1f),
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          ModuleTileCard(
            title = "Move-In & Out",
            description = "Checklists, key handovers & deposits.",
            badgeText = "${units.sumOf { it.keysHandedOver }} keys",
            icon = Icons.Outlined.LocalShipping,
            accentColor = Color(0xFF7C3AED),
            testTag = "module_move_in_out",
            onClick = { onNavigateModule(AppModuleShortcut.MOVE_IN_OUT) },
            modifier = Modifier.weight(1f),
          )
          ModuleTileCard(
            title = "Utility Billing",
            description = "Sub-metering & split usage tracking.",
            badgeText = "$unbilledUtilitiesCount active",
            icon = Icons.Outlined.Bolt,
            accentColor = Color(0xFF0284C7),
            testTag = "module_utility_billing",
            onClick = { onNavigateModule(AppModuleShortcut.UTILITY_BILLING) },
            modifier = Modifier.weight(1f),
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          ModuleTileCard(
            title = "Property Checks",
            description = "Walk-throughs & compliance audits.",
            badgeText = if (checksNeedAction > 0) "$checksNeedAction flagged" else "${checks.size} logs",
            icon = Icons.AutoMirrored.Outlined.FactCheck,
            accentColor = if (checksNeedAction > 0) StatusDanger else StatusSuccess,
            testTag = "module_property_checks",
            onClick = { onNavigateModule(AppModuleShortcut.PROPERTY_CHECKS) },
            modifier = Modifier.weight(1f),
          )
          ModuleTileCard(
            title = "Ledger Reports",
            description = "Cash flow analytics & tax statements.",
            badgeText = formatCurrency(netIncome),
            icon = Icons.Outlined.Assessment,
            accentColor = Color(0xFF0F766E),
            testTag = "module_ledger_reports",
            onClick = { onNavigateModule(AppModuleShortcut.LEDGER_REPORTS) },
            modifier = Modifier.weight(1f),
          )
        }
      }
    }

    item {
      SashtikaCard {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = "Operational Snapshot",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            SnapshotMetric("Total Units", "${units.size}")
            SnapshotMetric("Deposits Held", formatCurrency(units.sumOf { it.securityDeposit }))
            SnapshotMetric("Net Cash Flow", formatCurrency(netIncome))
          }
        }
      }
    }
  }
}

@Composable
private fun SnapshotMetric(label: String, value: String) {
  Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      text = value,
      style = MaterialTheme.typography.titleMedium,
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}
