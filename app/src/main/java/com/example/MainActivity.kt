package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.attemptAutoSignIn
import com.example.auth.authStateFlow
import com.example.auth.signOut
import com.example.data.SashtikaRepository
import com.example.ui.SashtikaViewModel
import com.example.ui.UiState
import com.example.ui.screens.AppModuleShortcut
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.MaintenanceScreen
import com.example.ui.screens.OverviewScreen
import com.example.ui.screens.PortalAndReportsScreen
import com.example.ui.screens.PortalSubView
import com.example.ui.screens.RentScreen
import com.example.ui.screens.TasksSubView
import com.example.ui.screens.UnitsScreen
import com.example.ui.screens.UnitsSubView
import com.example.ui.theme.SashtikaTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      SashtikaTheme {
        SashtikaRoot()
      }
    }
  }
}

private enum class MainDestination(
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
) {
  OVERVIEW("Overview", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
  UNITS("Units", Icons.Filled.Apartment, Icons.Outlined.Apartment),
  RENT("Rent", Icons.AutoMirrored.Filled.ReceiptLong, Icons.AutoMirrored.Outlined.ReceiptLong),
  TASKS("Tasks", Icons.Filled.Build, Icons.Outlined.Build),
  PORTAL("Portal", Icons.Filled.Hub, Icons.Outlined.Hub),
}

@Composable
private fun SashtikaRoot() {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }
  val currentUser by
    Firebase.auth.authStateFlow().collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

  LaunchedEffect(Unit) {
    if (Firebase.auth.currentUser == null) {
      attemptAutoSignIn(
        context = context,
        credentialManager = credentialManager,
        onAuthSuccess = {},
        onUnauthenticated = {},
        scope = scope,
      )
    }
  }

  val user = currentUser
  if (user == null) {
    AuthScreen(onAuthSuccess = {})
  } else {
    key(user.uid) {
      SashtikaAuthenticatedShell(
        currentUserId = user.uid,
        userDisplayName = user.displayName?.takeIf { it.isNotBlank() } ?: "Owner",
        userEmail = user.email.orEmpty(),
        onSignOut = {
          signOut(credentialManager = credentialManager, scope = scope)
        },
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SashtikaAuthenticatedShell(
  currentUserId: String,
  userDisplayName: String,
  userEmail: String,
  onSignOut: () -> Unit,
) {
  val viewModel: SashtikaViewModel =
    viewModel(
      key = currentUserId,
      factory = viewModelFactory {
        initializer {
          val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
          val dbId = app.getString(R.string.firestore_database_id)
          val db = FirebaseFirestore.getInstance(dbId)
          SashtikaViewModel(SashtikaRepository(db), currentUserId)
        }
      },
    )

  val propertiesState by viewModel.properties.collectAsStateWithLifecycle()
  val invoicesState by viewModel.rentInvoices.collectAsStateWithLifecycle()
  val workOrdersState by viewModel.workOrders.collectAsStateWithLifecycle()
  val utilityBillsState by viewModel.utilityBills.collectAsStateWithLifecycle()
  val checksState by viewModel.propertyChecks.collectAsStateWithLifecycle()
  val noticesState by viewModel.tenantNotices.collectAsStateWithLifecycle()

  val snackbarHostState = remember { SnackbarHostState() }
  LaunchedEffect(viewModel) {
    viewModel.feedback.collect { message ->
      snackbarHostState.showSnackbar(message)
    }
  }

  var currentDestination by remember { mutableStateOf(MainDestination.OVERVIEW) }
  var unitsSubView by remember { mutableStateOf(UnitsSubView.LEASES) }
  var tasksSubView by remember { mutableStateOf(TasksSubView.WORK_ORDERS) }
  var portalSubView by remember { mutableStateOf(PortalSubView.UTILITIES) }
  var openAddUnitInitially by remember { mutableStateOf(false) }

  BackHandler(enabled = currentDestination != MainDestination.OVERVIEW) {
    currentDestination = MainDestination.OVERVIEW
  }

  val units = (propertiesState as? UiState.Success)?.data.orEmpty()
  val invoices = (invoicesState as? UiState.Success)?.data.orEmpty()
  val workOrders = (workOrdersState as? UiState.Success)?.data.orEmpty()

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 680.dp

    Scaffold(
      modifier = Modifier.fillMaxSize(),
      snackbarHost = { SnackbarHost(snackbarHostState) },
      topBar = {
        CenterAlignedTopAppBar(
          title = {
            Text(
              text = "Sashtika",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
            )
          },
          colors =
            TopAppBarDefaults.centerAlignedTopAppBarColors(
              containerColor = MaterialTheme.colorScheme.surface,
            ),
        )
      },
      bottomBar = {
        if (!useRail) {
          NavigationBar(windowInsets = WindowInsets.navigationBars) {
            MainDestination.entries.forEach { dest ->
              val selected = currentDestination == dest
              NavigationBarItem(
                selected = selected,
                onClick = { currentDestination = dest },
                icon = {
                  Icon(
                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                    contentDescription = dest.label,
                  )
                },
                label = { Text(dest.label) },
                modifier = Modifier.testTag("nav_${dest.name.lowercase()}"),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(
        modifier = Modifier.fillMaxSize().padding(innerPadding),
      ) {
        if (useRail) {
          NavigationRail(modifier = Modifier.fillMaxHeight()) {
            MainDestination.entries.forEach { dest ->
              val selected = currentDestination == dest
              NavigationRailItem(
                selected = selected,
                onClick = { currentDestination = dest },
                icon = {
                  Icon(
                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                    contentDescription = dest.label,
                  )
                },
                label = { Text(dest.label) },
              )
            }
          }
        }

        Box(
          modifier = Modifier.weight(1f).fillMaxHeight(),
          contentAlignment = Alignment.TopCenter,
        ) {
          Box(modifier = Modifier.widthIn(max = 860.dp).fillMaxSize()) {
            when (currentDestination) {
              MainDestination.OVERVIEW ->
                OverviewScreen(
                  userDisplayName = userDisplayName,
                  propertiesState = propertiesState,
                  invoicesState = invoicesState,
                  workOrdersState = workOrdersState,
                  utilityBillsState = utilityBillsState,
                  checksState = checksState,
                  noticesState = noticesState,
                  onNavigateModule = { shortcut ->
                    when (shortcut) {
                      AppModuleShortcut.RENT_DUES -> currentDestination = MainDestination.RENT
                      AppModuleShortcut.MAINTENANCE -> {
                        tasksSubView = TasksSubView.WORK_ORDERS
                        currentDestination = MainDestination.TASKS
                      }
                      AppModuleShortcut.PROPERTY_CHECKS -> {
                        tasksSubView = TasksSubView.PROPERTY_CHECKS
                        currentDestination = MainDestination.TASKS
                      }
                      AppModuleShortcut.LEASE_RECORDS -> {
                        unitsSubView = UnitsSubView.LEASES
                        currentDestination = MainDestination.UNITS
                      }
                      AppModuleShortcut.MOVE_IN_OUT -> {
                        unitsSubView = UnitsSubView.MOVE_HANDOVER
                        currentDestination = MainDestination.UNITS
                      }
                      AppModuleShortcut.UTILITY_BILLING -> {
                        portalSubView = PortalSubView.UTILITIES
                        currentDestination = MainDestination.PORTAL
                      }
                      AppModuleShortcut.TENANT_PORTAL -> {
                        portalSubView = PortalSubView.TENANT_PORTAL
                        currentDestination = MainDestination.PORTAL
                      }
                      AppModuleShortcut.LEDGER_REPORTS -> {
                        portalSubView = PortalSubView.LEDGER
                        currentDestination = MainDestination.PORTAL
                      }
                    }
                  },
                  onAddUnitClick = {
                    unitsSubView = UnitsSubView.LEASES
                    openAddUnitInitially = true
                    currentDestination = MainDestination.UNITS
                  },
                  onLoadSamplePortfolio = { viewModel.loadSamplePortfolio() },
                )

              MainDestination.UNITS ->
                UnitsScreen(
                  propertiesState = propertiesState,
                  initialSubView = unitsSubView,
                  showAddSheetInitially = openAddUnitInitially,
                  onConsumeInitialAdd = { openAddUnitInitially = false },
                  onAddUnit = { viewModel.addPropertyUnit(it) },
                  onUpdateUnit = { viewModel.updatePropertyUnit(it) },
                  onUpdateLeaseHandover = { id, signed, keys, notes ->
                    viewModel.updateLeaseHandover(id, signed, keys, notes)
                  },
                  onDeleteUnit = { viewModel.deleteRecord("properties", it.id, it.unitCode) },
                )

              MainDestination.RENT ->
                RentScreen(
                  invoicesState = invoicesState,
                  units = units,
                  onAddInvoice = { viewModel.addRentInvoice(it) },
                  onMarkPaid = { id, method, notes -> viewModel.markInvoicePaid(id, method, notes) },
                  onMarkOverdue = { viewModel.markInvoiceOverdue(it) },
                  onSendReminder = { viewModel.sendRentReminderNotice(it) },
                  onDeleteInvoice = { viewModel.deleteRecord("rentInvoices", it.id, it.unitCode) },
                )

              MainDestination.TASKS ->
                MaintenanceScreen(
                  workOrdersState = workOrdersState,
                  checksState = checksState,
                  units = units,
                  initialSubView = tasksSubView,
                  onAddWorkOrder = { viewModel.addWorkOrder(it) },
                  onUpdateWorkOrder = { id, status, vendor, cost ->
                    viewModel.updateWorkOrder(id, status, vendor, cost)
                  },
                  onDeleteWorkOrder = { viewModel.deleteRecord("workOrders", it.id, it.title) },
                  onAddPropertyCheck = { viewModel.addPropertyCheck(it) },
                  onUpdatePropertyCheck = { id, passed, total, status, findings ->
                    viewModel.updatePropertyCheck(id, passed, total, status, findings)
                  },
                  onDeletePropertyCheck = { viewModel.deleteRecord("propertyChecks", it.id, it.unitCode) },
                )

              MainDestination.PORTAL ->
                PortalAndReportsScreen(
                  userEmail = userEmail,
                  utilityBillsState = utilityBillsState,
                  noticesState = noticesState,
                  units = units,
                  invoices = invoices,
                  workOrders = workOrders,
                  initialSubView = portalSubView,
                  onAddUtilityBill = { viewModel.addUtilityBill(it) },
                  onUpdateUtilityStatus = { id, status -> viewModel.updateUtilityBillStatus(id, status) },
                  onDeleteUtility = { viewModel.deleteRecord("utilityBills", it.id, it.unitCode) },
                  onAddNotice = { viewModel.addTenantNotice(it) },
                  onDeleteNotice = { viewModel.deleteRecord("tenantNotices", it.id, it.title) },
                  onSignOut = onSignOut,
                )
            }
          }
        }
      }
    }
  }
}
