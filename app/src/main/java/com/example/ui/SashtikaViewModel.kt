package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CheckStatus
import com.example.data.InvoiceStatus
import com.example.data.NoticeCategory
import com.example.data.NoticeChannel
import com.example.data.PropertyCheck
import com.example.data.PropertyUnit
import com.example.data.RentInvoice
import com.example.data.SashtikaRepository
import com.example.data.TenantNotice
import com.example.data.UtilityBill
import com.example.data.UtilityStatus
import com.example.data.WorkOrder
import com.example.data.WorkOrderStatus
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}

class SashtikaViewModel(
  private val repository: SashtikaRepository,
  private val currentUserId: String,
) : ViewModel() {

  private val _feedback = MutableSharedFlow<String>(extraBufferCapacity = 4)
  val feedback = _feedback.asSharedFlow()

  val properties: StateFlow<UiState<List<PropertyUnit>>> =
    repository.observeProperties(currentUserId).toUiState("Failed to observe units")

  val rentInvoices: StateFlow<UiState<List<RentInvoice>>> =
    repository.observeRentInvoices(currentUserId).toUiState("Failed to observe rent invoices")

  val workOrders: StateFlow<UiState<List<WorkOrder>>> =
    repository.observeWorkOrders(currentUserId).toUiState("Failed to observe maintenance orders")

  val utilityBills: StateFlow<UiState<List<UtilityBill>>> =
    repository.observeUtilityBills(currentUserId).toUiState("Failed to observe utility bills")

  val propertyChecks: StateFlow<UiState<List<PropertyCheck>>> =
    repository.observePropertyChecks(currentUserId).toUiState("Failed to observe property checks")

  val tenantNotices: StateFlow<UiState<List<TenantNotice>>> =
    repository.observeTenantNotices(currentUserId).toUiState("Failed to observe tenant notices")

  private fun <T> Flow<List<T>>.toUiState(fallbackMessage: String): StateFlow<UiState<List<T>>> =
    this.map<List<T>, UiState<List<T>>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, fallbackMessage, rootError)
        emit(UiState.Error(rootError.localizedMessage ?: fallbackMessage))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  private fun launchMutation(successMessage: String, block: suspend () -> Result<Unit>) {
    viewModelScope.launch {
      val result = block()
      result
        .onSuccess { if (successMessage.isNotBlank()) _feedback.tryEmit(successMessage) }
        .onFailure { err -> _feedback.tryEmit(err.localizedMessage ?: "Action failed. Please check inputs.") }
    }
  }

  fun addPropertyUnit(unit: PropertyUnit) =
    launchMutation("Unit ${unit.unitCode.trim()} saved") { repository.addPropertyUnit(unit) }

  fun updatePropertyUnit(unit: PropertyUnit) =
    launchMutation("Unit ${unit.unitCode.trim()} updated") { repository.updatePropertyUnit(unit) }

  fun updateLeaseHandover(
    propertyId: String,
    leaseSigned: Boolean,
    keysHandedOver: Long,
    notes: String,
  ) =
    launchMutation("Lease & handover updated") {
      repository.updateLeaseHandover(propertyId, leaseSigned, keysHandedOver, notes)
    }

  fun addRentInvoice(invoice: RentInvoice) =
    launchMutation("Invoice created for ${invoice.unitCode.trim()}") {
      repository.addRentInvoice(invoice)
    }

  fun markInvoicePaid(invoiceId: String, paymentMethod: String, notes: String) =
    launchMutation("Payment recorded") {
      repository.markRentInvoicePaid(invoiceId, paymentMethod, notes)
    }

  fun markInvoiceOverdue(invoiceId: String) =
    launchMutation("Marked as overdue") {
      repository.updateRentInvoiceStatus(invoiceId, InvoiceStatus.OVERDUE)
    }

  fun sendRentReminderNotice(invoice: RentInvoice) =
    launchMutation("Reminder posted to Tenant Portal") {
      repository.addTenantNotice(
        TenantNotice(
          audienceUnit = invoice.unitCode,
          title = "Rent Reminder — ${invoice.billingMonth}",
          category = NoticeCategory.REMINDER.name,
          message = "Hi ${invoice.tenantName}, rent of ₹${invoice.amount.toLong()} for unit ${invoice.unitCode} is due on ${invoice.dueDate}.",
          channel = NoticeChannel.SMS.name,
        )
      )
    }

  fun addWorkOrder(order: WorkOrder) =
    launchMutation("Work order dispatched") { repository.addWorkOrder(order) }

  fun updateWorkOrder(
    orderId: String,
    status: WorkOrderStatus,
    vendorName: String,
    estimatedCost: Double,
  ) =
    launchMutation("Work order updated") {
      repository.updateWorkOrderStatus(orderId, status, vendorName, estimatedCost)
    }

  fun addUtilityBill(bill: UtilityBill) =
    launchMutation("Utility reading logged") { repository.addUtilityBill(bill) }

  fun updateUtilityBillStatus(billId: String, status: UtilityStatus) =
    launchMutation("Utility bill updated") { repository.updateUtilityBillStatus(billId, status) }

  fun addPropertyCheck(check: PropertyCheck) =
    launchMutation("Inspection logged") { repository.addPropertyCheck(check) }

  fun updatePropertyCheck(
    checkId: String,
    passedItems: Long,
    totalItems: Long,
    status: CheckStatus,
    findings: String,
  ) =
    launchMutation("Inspection updated") {
      repository.updatePropertyCheck(checkId, passedItems, totalItems, status, findings)
    }

  fun addTenantNotice(notice: TenantNotice) =
    launchMutation("Notice published") { repository.addTenantNotice(notice) }

  fun deleteRecord(collectionName: String, docId: String, label: String) =
    launchMutation("$label removed") { repository.deleteDocument(collectionName, docId) }

  fun loadSamplePortfolio() =
    launchMutation("Starter portfolio loaded") { repository.loadSamplePortfolio() }

  private companion object {
    const val TAG = "SashtikaVM"
    const val STOP_TIMEOUT_MILLIS = 5000L
  }
}
