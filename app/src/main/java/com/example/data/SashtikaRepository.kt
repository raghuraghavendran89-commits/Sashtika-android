package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class SashtikaRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private fun requireUserId(): String =
    auth.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

  private inline fun <reified T> observeUserCollection(
    userId: String,
    collectionName: String,
    crossinline sortKey: (T) -> Timestamp,
  ): Flow<List<T>> = flow {
    val uid = requireUserId()
    check(uid == userId) { "Signed-in user mismatch; refusing cross-user read." }
    val path = "users/$uid/$collectionName"
    emitAll(
      db.collection("users")
        .document(uid)
        .collection(collectionName)
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(T::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending(sortKey)
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  fun observeProperties(userId: String): Flow<List<PropertyUnit>> =
    observeUserCollection(userId, "properties") { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }

  fun observeRentInvoices(userId: String): Flow<List<RentInvoice>> =
    observeUserCollection(userId, "rentInvoices") { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }

  fun observeWorkOrders(userId: String): Flow<List<WorkOrder>> =
    observeUserCollection(userId, "workOrders") { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }

  fun observeUtilityBills(userId: String): Flow<List<UtilityBill>> =
    observeUserCollection(userId, "utilityBills") { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }

  fun observePropertyChecks(userId: String): Flow<List<PropertyCheck>> =
    observeUserCollection(userId, "propertyChecks") { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }

  fun observeTenantNotices(userId: String): Flow<List<TenantNotice>> =
    observeUserCollection(userId, "tenantNotices") { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }

  // --- Properties & Lease Records ---

  suspend fun addPropertyUnit(unit: PropertyUnit): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/properties"
    return try {
      val uid = requireUserId()
      val unitCode = unit.unitCode.trim().take(24)
      val propertyName = unit.propertyName.trim().take(80)
      require(unitCode.isNotEmpty()) { "Unit code is required." }
      require(propertyName.isNotEmpty()) { "Property name is required." }
      require(unit.monthlyRent >= 0.0 && unit.securityDeposit >= 0.0) { "Rent and deposit must be non-negative." }

      val docRef = db.collection("users").document(uid).collection("properties").document()
      docPath = docRef.path
      val payload =
        mapOf(
          "userId" to uid,
          "unitCode" to unitCode,
          "propertyName" to propertyName,
          "tenantName" to unit.tenantName.trim().take(80),
          "tenantPhone" to unit.tenantPhone.trim().take(30),
          "tenantEmail" to unit.tenantEmail.trim().take(100),
          "monthlyRent" to unit.monthlyRent,
          "securityDeposit" to unit.securityDeposit,
          "occupancyStatus" to unit.statusEnum.name,
          "leaseStart" to unit.leaseStart.trim().take(24),
          "leaseEnd" to unit.leaseEnd.trim().take(24),
          "leaseSigned" to unit.leaseSigned,
          "keysHandedOver" to unit.keysHandedOver.coerceIn(0L, 50L),
          "moveChecklistNotes" to unit.moveChecklistNotes.trim().take(500),
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      docRef.set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updatePropertyUnit(unit: PropertyUnit): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/properties/${unit.id}"
    return try {
      val uid = requireUserId()
      require(unit.id.isNotBlank()) { "Property ID is required." }
      val unitCode = unit.unitCode.trim().take(24)
      val propertyName = unit.propertyName.trim().take(80)
      require(unitCode.isNotEmpty() && propertyName.isNotEmpty()) { "Unit code and property name are required." }

      val docRef = db.collection("users").document(uid).collection("properties").document(unit.id)
      docPath = docRef.path
      docRef
        .update(
          mapOf(
            "unitCode" to unitCode,
            "propertyName" to propertyName,
            "tenantName" to unit.tenantName.trim().take(80),
            "tenantPhone" to unit.tenantPhone.trim().take(30),
            "tenantEmail" to unit.tenantEmail.trim().take(100),
            "monthlyRent" to unit.monthlyRent.coerceAtLeast(0.0),
            "securityDeposit" to unit.securityDeposit.coerceAtLeast(0.0),
            "occupancyStatus" to unit.statusEnum.name,
            "leaseStart" to unit.leaseStart.trim().take(24),
            "leaseEnd" to unit.leaseEnd.trim().take(24),
            "leaseSigned" to unit.leaseSigned,
            "keysHandedOver" to unit.keysHandedOver.coerceIn(0L, 50L),
            "moveChecklistNotes" to unit.moveChecklistNotes.trim().take(500),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateLeaseHandover(
    propertyId: String,
    leaseSigned: Boolean,
    keysHandedOver: Long,
    moveChecklistNotes: String,
  ): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/properties/$propertyId"
    return try {
      val uid = requireUserId()
      require(propertyId.isNotBlank()) { "Property ID is required." }
      val docRef = db.collection("users").document(uid).collection("properties").document(propertyId)
      docPath = docRef.path
      docRef
        .update(
          mapOf(
            "leaseSigned" to leaseSigned,
            "keysHandedOver" to keysHandedOver.coerceIn(0L, 50L),
            "moveChecklistNotes" to moveChecklistNotes.trim().take(500),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  // --- Rent & Dues ---

  suspend fun addRentInvoice(invoice: RentInvoice): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/rentInvoices"
    return try {
      val uid = requireUserId()
      val unitCode = invoice.unitCode.trim().take(24)
      val tenantName = invoice.tenantName.trim().take(80)
      val billingMonth = invoice.billingMonth.trim().take(32)
      val dueDate = invoice.dueDate.trim().take(24)
      require(unitCode.isNotEmpty() && tenantName.isNotEmpty() && billingMonth.isNotEmpty() && dueDate.isNotEmpty()) {
        "Unit, tenant, billing month, and due date are required."
      }
      require(invoice.amount > 0.0) { "Invoice amount must be greater than zero." }

      val docRef = db.collection("users").document(uid).collection("rentInvoices").document()
      docPath = docRef.path
      docRef
        .set(
          mapOf(
            "userId" to uid,
            "unitCode" to unitCode,
            "tenantName" to tenantName,
            "billingMonth" to billingMonth,
            "amount" to invoice.amount,
            "dueDate" to dueDate,
            "status" to invoice.statusEnum.name,
            "paymentMethod" to invoice.paymentMethod.trim().take(40),
            "notes" to invoice.notes.trim().take(400),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun markRentInvoicePaid(
    invoiceId: String,
    paymentMethod: String,
    notes: String,
  ): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/rentInvoices/$invoiceId"
    return try {
      val uid = requireUserId()
      require(invoiceId.isNotBlank()) { "Invoice ID is required." }
      val docRef = db.collection("users").document(uid).collection("rentInvoices").document(invoiceId)
      docPath = docRef.path
      docRef
        .update(
          mapOf(
            "status" to InvoiceStatus.PAID.name,
            "paymentMethod" to paymentMethod.trim().take(40),
            "notes" to notes.trim().take(400),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateRentInvoiceStatus(invoiceId: String, status: InvoiceStatus): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/rentInvoices/$invoiceId"
    return try {
      val uid = requireUserId()
      require(invoiceId.isNotBlank()) { "Invoice ID is required." }
      val docRef = db.collection("users").document(uid).collection("rentInvoices").document(invoiceId)
      docPath = docRef.path
      docRef
        .update(
          mapOf(
            "status" to status.name,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  // --- Maintenance Work Orders ---

  suspend fun addWorkOrder(order: WorkOrder): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/workOrders"
    return try {
      val uid = requireUserId()
      val unitCode = order.unitCode.trim().take(24)
      val title = order.title.trim().take(100)
      require(unitCode.isNotEmpty() && title.isNotEmpty()) { "Unit code and issue title are required." }
      require(order.estimatedCost >= 0.0) { "Estimated cost cannot be negative." }

      val docRef = db.collection("users").document(uid).collection("workOrders").document()
      docPath = docRef.path
      docRef
        .set(
          mapOf(
            "userId" to uid,
            "unitCode" to unitCode,
            "title" to title,
            "category" to order.categoryEnum.name,
            "priority" to order.priorityEnum.name,
            "vendorName" to order.vendorName.trim().take(80),
            "estimatedCost" to order.estimatedCost,
            "status" to order.statusEnum.name,
            "notes" to order.notes.trim().take(400),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateWorkOrderStatus(
    orderId: String,
    status: WorkOrderStatus,
    vendorName: String,
    estimatedCost: Double,
  ): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/workOrders/$orderId"
    return try {
      val uid = requireUserId()
      require(orderId.isNotBlank()) { "Work order ID is required." }
      val docRef = db.collection("users").document(uid).collection("workOrders").document(orderId)
      docPath = docRef.path
      docRef
        .update(
          mapOf(
            "status" to status.name,
            "vendorName" to vendorName.trim().take(80),
            "estimatedCost" to estimatedCost.coerceAtLeast(0.0),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  // --- Utility Billing ---

  suspend fun addUtilityBill(bill: UtilityBill): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/utilityBills"
    return try {
      val uid = requireUserId()
      val unitCode = bill.unitCode.trim().take(24)
      val billingPeriod = bill.billingPeriod.trim().take(32)
      require(unitCode.isNotEmpty() && billingPeriod.isNotEmpty()) { "Unit code and billing period are required." }
      require(bill.previousReading >= 0.0 && bill.currentReading >= bill.previousReading) {
        "Current reading must be greater than or equal to previous reading."
      }
      val computedTotal = ((bill.currentReading - bill.previousReading) * bill.ratePerUnit).coerceAtLeast(0.0)

      val docRef = db.collection("users").document(uid).collection("utilityBills").document()
      docPath = docRef.path
      docRef
        .set(
          mapOf(
            "userId" to uid,
            "unitCode" to unitCode,
            "utilityType" to bill.typeEnum.name,
            "billingPeriod" to billingPeriod,
            "previousReading" to bill.previousReading,
            "currentReading" to bill.currentReading,
            "ratePerUnit" to bill.ratePerUnit.coerceAtLeast(0.0),
            "totalAmount" to if (bill.totalAmount > 0.0) bill.totalAmount else computedTotal,
            "status" to bill.statusEnum.name,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateUtilityBillStatus(billId: String, status: UtilityStatus): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/utilityBills/$billId"
    return try {
      val uid = requireUserId()
      require(billId.isNotBlank()) { "Utility bill ID is required." }
      val docRef = db.collection("users").document(uid).collection("utilityBills").document(billId)
      docPath = docRef.path
      docRef
        .update(
          mapOf(
            "status" to status.name,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  // --- Property Checks & Move-In / Out Inspections ---

  suspend fun addPropertyCheck(check: PropertyCheck): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/propertyChecks"
    return try {
      val uid = requireUserId()
      val unitCode = check.unitCode.trim().take(24)
      val inspector = check.inspectorName.trim().take(80)
      require(unitCode.isNotEmpty() && inspector.isNotEmpty()) { "Unit code and inspector name are required." }
      val total = check.totalItems.coerceIn(1L, 200L)
      val passed = check.passedItems.coerceIn(0L, total)

      val docRef = db.collection("users").document(uid).collection("propertyChecks").document()
      docPath = docRef.path
      docRef
        .set(
          mapOf(
            "userId" to uid,
            "unitCode" to unitCode,
            "checkType" to check.typeEnum.name,
            "inspectorName" to inspector,
            "passedItems" to passed,
            "totalItems" to total,
            "status" to check.statusEnum.name,
            "findings" to check.findings.trim().take(500),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updatePropertyCheck(
    checkId: String,
    passedItems: Long,
    totalItems: Long,
    status: CheckStatus,
    findings: String,
  ): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/propertyChecks/$checkId"
    return try {
      val uid = requireUserId()
      require(checkId.isNotBlank()) { "Inspection ID is required." }
      val safePassed = passedItems.coerceIn(0L, totalItems.coerceAtLeast(1L))
      val docRef = db.collection("users").document(uid).collection("propertyChecks").document(checkId)
      docPath = docRef.path
      docRef
        .update(
          mapOf(
            "passedItems" to safePassed,
            "status" to status.name,
            "findings" to findings.trim().take(500),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  // --- Tenant Portal Notices ---

  suspend fun addTenantNotice(notice: TenantNotice): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tenantNotices"
    return try {
      val uid = requireUserId()
      val title = notice.title.trim().take(100)
      val message = notice.message.trim().take(600)
      val audience = notice.audienceUnit.trim().ifEmpty { "All Units" }.take(40)
      require(title.isNotEmpty() && message.isNotEmpty()) { "Title and message are required." }

      val docRef = db.collection("users").document(uid).collection("tenantNotices").document()
      docPath = docRef.path
      docRef
        .set(
          mapOf(
            "userId" to uid,
            "audienceUnit" to audience,
            "title" to title,
            "category" to notice.categoryEnum.name,
            "message" to message,
            "channel" to notice.channelEnum.name,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  // --- Delete Helper ---

  suspend fun deleteDocument(collectionName: String, docId: String): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/$collectionName/$docId"
    return try {
      val uid = requireUserId()
      require(docId.isNotBlank()) { "Document ID cannot be blank." }
      val docRef = db.collection("users").document(uid).collection(collectionName).document(docId)
      docPath = docRef.path
      docRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  // --- User-Triggered Sample Portfolio Loader (only invoked on explicit user tap) ---

  suspend fun loadSamplePortfolio(): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
    return try {
      val uid = requireUserId()
      val userDoc = db.collection("users").document(uid)
      docPath = userDoc.path
      val batch = db.batch()
      val now = FieldValue.serverTimestamp()

      val sampleUnits =
        listOf(
          mapOf(
            "userId" to uid,
            "unitCode" to "A-101",
            "propertyName" to "Sashtika Heights",
            "tenantName" to "Ananya Rao",
            "tenantPhone" to "+91 98450 11223",
            "tenantEmail" to "ananya.rao@example.com",
            "monthlyRent" to 24000.0,
            "securityDeposit" to 72000.0,
            "occupancyStatus" to OccupancyStatus.OCCUPIED.name,
            "leaseStart" to "2026-01-01",
            "leaseEnd" to "2026-12-31",
            "leaseSigned" to true,
            "keysHandedOver" to 2L,
            "moveChecklistNotes" to "Move-in inspection cleared; 2 main keys + 1 mailbox key issued.",
            "createdAt" to now,
            "updatedAt" to now,
          ),
          mapOf(
            "userId" to uid,
            "unitCode" to "A-204",
            "propertyName" to "Sashtika Heights",
            "tenantName" to "Vikram Sethi",
            "tenantPhone" to "+91 98111 44556",
            "tenantEmail" to "vikram.s@example.com",
            "monthlyRent" to 28500.0,
            "securityDeposit" to 85500.0,
            "occupancyStatus" to OccupancyStatus.NOTICE.name,
            "leaseStart" to "2025-11-01",
            "leaseEnd" to "2026-12-31",
            "leaseSigned" to true,
            "keysHandedOver" to 2L,
            "moveChecklistNotes" to "Move-out walkthrough scheduled for Dec 30.",
            "createdAt" to now,
            "updatedAt" to now,
          ),
          mapOf(
            "userId" to uid,
            "unitCode" to "B-302",
            "propertyName" to "Sashtika Courtyard",
            "tenantName" to "",
            "tenantPhone" to "",
            "tenantEmail" to "",
            "monthlyRent" to 21000.0,
            "securityDeposit" to 63000.0,
            "occupancyStatus" to OccupancyStatus.VACANT.name,
            "leaseStart" to "",
            "leaseEnd" to "",
            "leaseSigned" to false,
            "keysHandedOver" to 0L,
            "moveChecklistNotes" to "Freshly painted; ready for new tenant handover.",
            "createdAt" to now,
            "updatedAt" to now,
          ),
        )
      sampleUnits.forEach { batch.set(userDoc.collection("properties").document(), it) }

      val sampleInvoices =
        listOf(
          mapOf(
            "userId" to uid,
            "unitCode" to "A-101",
            "tenantName" to "Ananya Rao",
            "billingMonth" to "Dec 2026",
            "amount" to 24000.0,
            "dueDate" to "2026-12-05",
            "status" to InvoiceStatus.PAID.name,
            "paymentMethod" to "UPI AutoPay",
            "notes" to "Settled on Dec 3",
            "createdAt" to now,
            "updatedAt" to now,
          ),
          mapOf(
            "userId" to uid,
            "unitCode" to "A-204",
            "tenantName" to "Vikram Sethi",
            "billingMonth" to "Dec 2026",
            "amount" to 28500.0,
            "dueDate" to "2026-12-05",
            "status" to InvoiceStatus.OVERDUE.name,
            "paymentMethod" to "",
            "notes" to "Automated reminder queued",
            "createdAt" to now,
            "updatedAt" to now,
          ),
        )
      sampleInvoices.forEach { batch.set(userDoc.collection("rentInvoices").document(), it) }

      batch.set(
        userDoc.collection("workOrders").document(),
        mapOf(
          "userId" to uid,
          "unitCode" to "A-101",
          "title" to "Kitchen sink trap seal & pressure check",
          "category" to WorkOrderCategory.PLUMBING.name,
          "priority" to WorkOrderPriority.HIGH.name,
          "vendorName" to "MetroFix Plumbing",
          "estimatedCost" to 1450.0,
          "status" to WorkOrderStatus.IN_PROGRESS.name,
          "notes" to "Technician scheduled for tomorrow 10 AM.",
          "createdAt" to now,
          "updatedAt" to now,
        ),
      )

      batch.set(
        userDoc.collection("utilityBills").document(),
        mapOf(
          "userId" to uid,
          "unitCode" to "A-101",
          "utilityType" to UtilityType.ELECTRICITY.name,
          "billingPeriod" to "Dec 2026",
          "previousReading" to 4210.0,
          "currentReading" to 4385.0,
          "ratePerUnit" to 8.0,
          "totalAmount" to 1400.0,
          "status" to UtilityStatus.BILLED.name,
          "createdAt" to now,
          "updatedAt" to now,
        ),
      )

      batch.set(
        userDoc.collection("propertyChecks").document(),
        mapOf(
          "userId" to uid,
          "unitCode" to "A-204",
          "checkType" to CheckType.MOVE_OUT.name,
          "inspectorName" to "Rohan Verma",
          "passedItems" to 9L,
          "totalItems" to 12L,
          "status" to CheckStatus.ACTION_NEEDED.name,
          "findings" to "Living room wall touch-up & balcony screen latch pending.",
          "createdAt" to now,
          "updatedAt" to now,
        ),
      )

      batch.set(
        userDoc.collection("tenantNotices").document(),
        mapOf(
          "userId" to uid,
          "audienceUnit" to "All Units",
          "title" to "Quarterly Fire & Safety Walk-Through",
          "category" to NoticeCategory.ANNOUNCEMENT.name,
          "message" to "Routine compliance inspection across common corridors this Saturday 10 AM - 12 PM.",
          "channel" to NoticeChannel.PORTAL.name,
          "createdAt" to now,
          "updatedAt" to now,
        ),
      )

      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }
}
