package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

inline fun <reified T : Enum<T>> safeEnum(raw: String, default: T): T =
  enumValues<T>().firstOrNull { it.name == raw } ?: default

enum class OccupancyStatus(val label: String) {
  OCCUPIED("Occupied"),
  VACANT("Vacant"),
  NOTICE("On Notice"),
}

enum class InvoiceStatus(val label: String) {
  PENDING("Pending"),
  OVERDUE("Overdue"),
  PAID("Paid"),
}

enum class WorkOrderCategory(val label: String) {
  PLUMBING("Plumbing"),
  ELECTRICAL("Electrical"),
  HVAC("HVAC"),
  APPLIANCE("Appliance"),
  GENERAL("General"),
}

enum class WorkOrderPriority(val label: String) {
  LOW("Low"),
  MEDIUM("Medium"),
  HIGH("High"),
  URGENT("Urgent"),
}

enum class WorkOrderStatus(val label: String) {
  OPEN("Open"),
  IN_PROGRESS("In Progress"),
  COMPLETED("Completed"),
}

enum class UtilityType(val label: String, val unitLabel: String) {
  ELECTRICITY("Electricity", "kWh"),
  WATER("Water", "kL"),
  GAS("Gas", "m³"),
  SHARED("Shared Split", "units"),
}

enum class UtilityStatus(val label: String) {
  UNBILLED("Unbilled"),
  BILLED("Billed"),
  PAID("Paid"),
}

enum class CheckType(val label: String) {
  ROUTINE("Routine Walk-Through"),
  MOVE_IN("Move-In Checklist"),
  MOVE_OUT("Move-Out Checklist"),
  COMPLIANCE("Compliance Audit"),
}

enum class CheckStatus(val label: String) {
  SCHEDULED("Scheduled"),
  PASSED("Passed"),
  ACTION_NEEDED("Action Needed"),
}

enum class NoticeCategory(val label: String) {
  ANNOUNCEMENT("Announcement"),
  REMINDER("Payment Reminder"),
  MESSAGE("Direct Message"),
}

enum class NoticeChannel(val label: String) {
  PORTAL("Tenant Portal"),
  SMS("SMS Alert"),
  EMAIL("Email"),
}

@Keep
@IgnoreExtraProperties
data class PropertyUnit(
  @DocumentId val id: String = "",
  val userId: String = "",
  val unitCode: String = "",
  val propertyName: String = "",
  val tenantName: String = "",
  val tenantPhone: String = "",
  val tenantEmail: String = "",
  val monthlyRent: Double = 0.0,
  val securityDeposit: Double = 0.0,
  val occupancyStatus: String = OccupancyStatus.OCCUPIED.name,
  val leaseStart: String = "",
  val leaseEnd: String = "",
  val leaseSigned: Boolean = false,
  val keysHandedOver: Long = 0L,
  val moveChecklistNotes: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val statusEnum: OccupancyStatus
    get() = safeEnum(occupancyStatus, OccupancyStatus.OCCUPIED)
}

@Keep
@IgnoreExtraProperties
data class RentInvoice(
  @DocumentId val id: String = "",
  val userId: String = "",
  val unitCode: String = "",
  val tenantName: String = "",
  val billingMonth: String = "",
  val amount: Double = 0.0,
  val dueDate: String = "",
  val status: String = InvoiceStatus.PENDING.name,
  val paymentMethod: String = "",
  val notes: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val statusEnum: InvoiceStatus
    get() = safeEnum(status, InvoiceStatus.PENDING)
}

@Keep
@IgnoreExtraProperties
data class WorkOrder(
  @DocumentId val id: String = "",
  val userId: String = "",
  val unitCode: String = "",
  val title: String = "",
  val category: String = WorkOrderCategory.GENERAL.name,
  val priority: String = WorkOrderPriority.MEDIUM.name,
  val vendorName: String = "",
  val estimatedCost: Double = 0.0,
  val status: String = WorkOrderStatus.OPEN.name,
  val notes: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val categoryEnum: WorkOrderCategory
    get() = safeEnum(category, WorkOrderCategory.GENERAL)

  val priorityEnum: WorkOrderPriority
    get() = safeEnum(priority, WorkOrderPriority.MEDIUM)

  val statusEnum: WorkOrderStatus
    get() = safeEnum(status, WorkOrderStatus.OPEN)
}

@Keep
@IgnoreExtraProperties
data class UtilityBill(
  @DocumentId val id: String = "",
  val userId: String = "",
  val unitCode: String = "",
  val utilityType: String = UtilityType.ELECTRICITY.name,
  val billingPeriod: String = "",
  val previousReading: Double = 0.0,
  val currentReading: Double = 0.0,
  val ratePerUnit: Double = 0.0,
  val totalAmount: Double = 0.0,
  val status: String = UtilityStatus.UNBILLED.name,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val typeEnum: UtilityType
    get() = safeEnum(utilityType, UtilityType.ELECTRICITY)

  val statusEnum: UtilityStatus
    get() = safeEnum(status, UtilityStatus.UNBILLED)

  val usageUnits: Double
    get() = (currentReading - previousReading).coerceAtLeast(0.0)
}

@Keep
@IgnoreExtraProperties
data class PropertyCheck(
  @DocumentId val id: String = "",
  val userId: String = "",
  val unitCode: String = "",
  val checkType: String = CheckType.ROUTINE.name,
  val inspectorName: String = "",
  val passedItems: Long = 0L,
  val totalItems: Long = 10L,
  val status: String = CheckStatus.SCHEDULED.name,
  val findings: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val typeEnum: CheckType
    get() = safeEnum(checkType, CheckType.ROUTINE)

  val statusEnum: CheckStatus
    get() = safeEnum(status, CheckStatus.SCHEDULED)
}

@Keep
@IgnoreExtraProperties
data class TenantNotice(
  @DocumentId val id: String = "",
  val userId: String = "",
  val audienceUnit: String = "All Units",
  val title: String = "",
  val category: String = NoticeCategory.ANNOUNCEMENT.name,
  val message: String = "",
  val channel: String = NoticeChannel.PORTAL.name,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val categoryEnum: NoticeCategory
    get() = safeEnum(category, NoticeCategory.ANNOUNCEMENT)

  val channelEnum: NoticeChannel
    get() = safeEnum(channel, NoticeChannel.PORTAL)
}
