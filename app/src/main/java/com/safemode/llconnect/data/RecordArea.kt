package com.safemode.llconnect.data

/** The per-vehicle record areas exposed by LubeLogger. */
enum class RecordArea(
    val label: String,
    /** Names a single record, as in "Add tax record"; [label] is the plural section name. */
    val singular: String,
    val supportsAdd: Boolean,
    /** Whether records in this area carry file attachments. */
    val supportsAttachments: Boolean,
) {
    SERVICE("Service", "Service", true, true),
    REPAIR("Repairs", "Repair", true, true),
    UPGRADE("Upgrades", "Upgrade", true, true),
    GAS("Fuel", "Fuel", true, true),
    ODOMETER("Odometer", "Odometer", true, true),
    TAX("Taxes", "Tax", true, true),
    PLAN("Planner", "Planner", true, true),
    SUPPLY("Supplies", "Supply", true, true),
    REMINDER("Reminders", "Reminder", true, false),
    EQUIPMENT("Equipment", "Equipment", true, true),
    NOTE("Notes", "Note", true, true),
}

/** Lightweight per-area summary shown on the vehicle dashboard tiles. */
data class AreaSummary(
    val count: Int,
    /** Most recent activity date (or, for reminders, the soonest due date); null if none/undated. */
    val lastDate: String?,
)

/** A flattened, display-ready view of any record type. */
data class RecordRow(
    val id: String,
    val title: String,
    val subtitle: String?,
    val trailing: String?,
    val meta: String?,
    /** True when the record has at least one file attachment (drives the list indicator). */
    val hasAttachments: Boolean = false,
)
