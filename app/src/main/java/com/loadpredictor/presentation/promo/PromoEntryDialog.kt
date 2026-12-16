package com.loadpredictor.presentation.promo

import androidx.compose.animation.animateContentSize
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.loadpredictor.domain.model.Promo
import com.loadpredictor.domain.model.SimSlot
import com.loadpredictor.presentation.theme.DatrackTheme
import com.loadpredictor.presentation.tools.ToolChoices
import com.loadpredictor.presentation.tools.ToolNotice
import com.loadpredictor.presentation.tools.ToolPrimary
import com.loadpredictor.presentation.tools.ToolSecondary
import com.loadpredictor.presentation.tools.ToolSection
import com.loadpredictor.presentation.tools.ToolSheet
import com.loadpredictor.presentation.tools.toolFieldColors
import java.text.DateFormat
import java.util.Calendar
import java.util.Date
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.semantics.role

enum class DataUnit(val multiplier: Long, val label: String) {
    GB(1024L * 1024L * 1024L, "GB"),
    MB(1024L * 1024L, "MB")
}

private const val CUSTOM_PRESET_LABEL = "Custom"

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PromoEntryDialog(
    onDismissRequest: () -> Unit,
    promoToEdit: Promo? = null,
    saveError: String? = null,
    isSaving: Boolean = false,
    reloadOf: Promo? = null,
    onSavePromo: (
        id: Long,
        name: String,
        allowanceBytes: Long,
        startTimestamp: Long,
        expirationTimestamp: Long?,
        initialUsageOffsetBytes: Long,
        simSlot: SimSlot,
        isActive: Boolean,
        existingPromo: Promo?
    ) -> Unit
) {
    val colors = DatrackTheme.colors
    val context = LocalContext.current
    var exactExpiry by rememberSaveable { mutableStateOf(promoToEdit?.expirationTimestamp) }
    val isEditMode = promoToEdit != null
    // Editing changes a saved promo; reloading copies its shape into a new one that starts now.
    val source = promoToEdit ?: reloadOf
    val defaultPreset = PromoPresets.DEFAULT_PRESET

    val matchingPreset = remember(source) {
        source?.let { promo ->
            PromoPresets.ALL_PRESETS.firstOrNull { it.title.equals(promo.name, ignoreCase = true) }
        }
    }

    val initialAllowancePair = remember(source) {
        if (source != null) {
            val gb = source.totalAllowanceBytes.toDouble() / (1024.0 * 1024.0 * 1024.0)
            if (gb >= 1.0) {
                val str = if (gb == gb.toLong().toDouble()) {
                    gb.toLong().toString()
                } else {
                    "%.2f".format(gb).trimEnd('0').trimEnd('.')
                }
                Pair(str, DataUnit.GB)
            } else {
                val mb = source.totalAllowanceBytes / (1024 * 1024)
                Pair(mb.toString(), DataUnit.MB)
            }
        } else {
            val defaultGb = defaultPreset.allowanceBytes / (1024L * 1024L * 1024L)
            Pair(defaultGb.toString(), DataUnit.GB)
        }
    }

    val initialDurationDays = remember(source) {
        if (reloadOf != null) {
            reloadDurationDays(reloadOf)?.toString().orEmpty()
        } else if (promoToEdit?.expirationTimestamp != null) {
            val days = maxOf(1L, (promoToEdit.expirationTimestamp - promoToEdit.startTimestamp) / (24L * 3_600_000L))
            days.toString()
        } else {
            (defaultPreset.durationDays ?: 7).toString()
        }
    }

    var selectedCarrierLabel by rememberSaveable {
        mutableStateOf(
            if (source != null) {
                matchingPreset?.carrier?.displayName ?: CUSTOM_PRESET_LABEL
            } else {
                defaultPreset.carrier.displayName
            }
        )
    }
    var selectedPresetTitle by rememberSaveable {
        mutableStateOf<String?>(if (source != null) matchingPreset?.title else defaultPreset.title)
    }
    var promoName by rememberSaveable {
        mutableStateOf(source?.name ?: defaultPreset.title)
    }
    var allowanceValueStr by rememberSaveable { mutableStateOf(initialAllowancePair.first) }
    var selectedUnit by rememberSaveable { mutableStateOf(initialAllowancePair.second) }
    var usedValueStr by rememberSaveable {
        mutableStateOf(
            promoToEdit?.takeIf { it.initialUsageOffsetBytes > 0L }?.let {
                val mb = it.initialUsageOffsetBytes / 1048576.0
                if (mb == mb.toLong().toDouble()) mb.toLong().toString() else "%.2f".format(mb).trimEnd('0').trimEnd('.')
            } ?: ""
        )
    }
    var usedUnit by rememberSaveable { mutableStateOf(DataUnit.MB) }
    var isNoExpiry by rememberSaveable {
        mutableStateOf(source?.isNoExpiry ?: (defaultPreset.durationDays == null))
    }
    var durationDaysStr by rememberSaveable { mutableStateOf(initialDurationDays) }
    var selectedSimSlot by rememberSaveable { mutableStateOf(source?.simSlot ?: SimSlot.SIM_1) }
    var setAsActive by rememberSaveable { mutableStateOf(promoToEdit?.isActive ?: true) }
    var validationError by rememberSaveable { mutableStateOf<String?>(null) }

    fun applyPreset(preset: PromoPreset) {
        selectedCarrierLabel = preset.carrier.displayName
        selectedPresetTitle = preset.title
        promoName = preset.title
        val gb = preset.allowanceBytes.toDouble() / (1024.0 * 1024.0 * 1024.0)
        allowanceValueStr = if (gb >= 1.0) gb.toInt().toString() else (preset.allowanceBytes / (1024 * 1024)).toString()
        selectedUnit = if (gb >= 1.0) DataUnit.GB else DataUnit.MB
        isNoExpiry = (preset.durationDays == null)
        durationDaysStr = preset.durationDays?.toString() ?: ""
        selectedSimSlot = preset.defaultSimSlot
        exactExpiry = null
        validationError = null
    }

    ToolSheet(
        title = when {
            isEditMode -> "Edit Promo"
            reloadOf != null -> "Reload promo"
            else -> "Add Promo"
        },
        busy = isSaving,
        canDismiss = !isSaving,
        onDismiss = onDismissRequest,
        scrollable = true,
        feedback = validationError ?: saveError.orEmpty(),
        feedbackError = true,
        footer = {
            ToolPrimary(
                label = if (isEditMode) "Save Changes" else "Save Promo",
                enabled = !isSaving,
                onClick = {
                    val finalPromoName = promoName.ifBlank { selectedPresetTitle ?: "My Promo" }
                    val numAllowance = allowanceValueStr.toDoubleOrNull()
                    if (numAllowance == null || !numAllowance.isFinite() || numAllowance <= 0.0 ||
                        numAllowance > Long.MAX_VALUE.toDouble() / selectedUnit.multiplier
                    ) {
                        validationError = "Please enter a valid positive allowance."
                        return@ToolPrimary
                    }
                    val allowanceBytes = (numAllowance * selectedUnit.multiplier).toLong()

                    val usedBytes = if (usedValueStr.isNotBlank()) {
                        val value = usedValueStr.toDoubleOrNull()
                        if (value == null || !value.isFinite() || value < 0 ||
                            value > Long.MAX_VALUE.toDouble() / usedUnit.multiplier
                        ) {
                            validationError = "Enter a valid already-used amount."
                            return@ToolPrimary
                        }
                        val bytes = (value * usedUnit.multiplier).toLong()
                        if (bytes > allowanceBytes) {
                            validationError = "Used amount cannot exceed the total allowance."
                            return@ToolPrimary
                        }
                        bytes
                    } else {
                        0L
                    }

                    val baselineStart = promoToEdit?.startTimestamp ?: System.currentTimeMillis()
                    val currentExpiry = exactExpiry
                    if (!isNoExpiry && currentExpiry != null && currentExpiry <= baselineStart) {
                        validationError = "Expiry must be after tracking started."
                        return@ToolPrimary
                    }

                    val expirationTimestamp: Long? = if (!isNoExpiry) {
                        val days = durationDaysStr.toIntOrNull()
                        if (currentExpiry == null && (days == null || days <= 0)) {
                            validationError = "Please enter valid duration days (e.g. 7)."
                            return@ToolPrimary
                        }
                        currentExpiry ?: (baselineStart + ((days ?: 0) * 24L * 3_600_000L))
                    } else {
                        null
                    }

                    onSavePromo(
                        promoToEdit?.id ?: 0L,
                        finalPromoName.trim(),
                        allowanceBytes,
                        baselineStart,
                        expirationTimestamp,
                        usedBytes,
                        selectedSimSlot,
                        setAsActive,
                        promoToEdit
                    )
                }
            )
        }
    ) {
        if (promoToEdit?.correctionAt != null) {
            ToolNotice(
                text = "Changing tracking start or already-used bytes clears the carrier baseline. Its history remains marked undone. Renaming keeps the baseline.",
                error = false
            )
        }

        if (reloadOf != null) {
            ToolNotice("Starts a new tracking window now. ${reloadOf.name} stays in your saved promos.")
        }

        ToolSection(
            title = "Quick presets",
            description = "Illustrative PH prepaid open-access presets. App-only bonus buckets are not tracked separately."
        ) {
            val carrierOptions = remember { PromoCarrier.entries.map { it.displayName } + CUSTOM_PRESET_LABEL }
            ToolChoices(
                options = carrierOptions,
                selected = selectedCarrierLabel,
                enabled = !isSaving,
                onSelect = { chosen ->
                    selectedCarrierLabel = chosen
                    if (chosen == CUSTOM_PRESET_LABEL) {
                        selectedPresetTitle = null
                        if (!isEditMode) promoName = ""
                        validationError = null
                    } else {
                        val carrier = PromoCarrier.entries.first { it.displayName == chosen }
                        val firstForCarrier = PromoPresets.presetsFor(carrier).firstOrNull()
                        if (firstForCarrier != null) {
                            applyPreset(firstForCarrier)
                        }
                    }
                }
            )

            val activeCarrier = PromoCarrier.entries.firstOrNull { it.displayName == selectedCarrierLabel }
            if (activeCarrier != null) {
                FlowRow(
                    modifier = Modifier.selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PromoPresets.presetsFor(activeCarrier).forEach { preset ->
                        val selected = selectedPresetTitle == preset.title
                        FilterChip(
                            selected = selected,
                            enabled = !isSaving,
                            onClick = { applyPreset(preset) },
                            label = {
                                val pricePart = preset.illustrativePricePhp?.let { " · ₱$it" }.orEmpty()
                                // Padding keeps a wrapped label off the chip's border.
                                Text(
                                    text = "${preset.title} (${preset.description}$pricePart)",
                                    modifier = Modifier.padding(vertical = 6.dp)
                                )
                            },
                            leadingIcon = if (selected) {
                                { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else {
                                null
                            },
                            modifier = Modifier
                                .semantics { role = Role.RadioButton }
                                .heightIn(min = 48.dp),
                            border = BorderStroke(1.dp, if (selected) colors.primary else colors.outline),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.primaryContainer,
                                selectedLabelColor = colors.onPrimaryContainer,
                                selectedLeadingIconColor = colors.onPrimaryContainer,
                                labelColor = colors.textMedium
                            )
                        )
                    }
                }
            }
        }

        if (selectedPresetTitle == null || isEditMode) {
            OutlinedTextField(
                value = promoName,
                onValueChange = {
                    promoName = it
                    validationError = null
                },
                enabled = !isSaving,
                label = { Text("Promo Name") },
                placeholder = { Text("e.g. Smart Magic Data 249") },
                singleLine = true,
                colors = toolFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
        }

        ToolSection(title = "Allowance") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = allowanceValueStr,
                    onValueChange = {
                        allowanceValueStr = it.filter { ch -> ch.isDigit() || ch == '.' }
                        validationError = null
                    },
                    enabled = !isSaving,
                    label = { Text("Amount") },
                    placeholder = { Text("6") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = toolFieldColors(),
                    modifier = Modifier.weight(1f)
                )
                UnitChoicePair(
                    selectedUnit = selectedUnit,
                    enabled = !isSaving,
                    onUnitSelected = { selectedUnit = it }
                )
            }
        }

        ToolSection(title = "Validity") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .toggleable(
                        value = isNoExpiry,
                        enabled = !isSaving,
                        role = Role.Switch,
                        onValueChange = {
                            isNoExpiry = it
                            validationError = null
                        }
                    ),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "No Expiration",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium,
                    color = if (isNoExpiry) colors.primary else colors.textHigh
                )
                Switch(
                    checked = isNoExpiry,
                    enabled = !isSaving,
                    onCheckedChange = null,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = colors.onPrimary,
                        checkedTrackColor = colors.primary,
                        uncheckedThumbColor = colors.textMedium,
                        uncheckedTrackColor = colors.surface2,
                        uncheckedBorderColor = colors.textLow
                    )
                )
            }

            Column(
                modifier = Modifier.animateContentSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!isNoExpiry) {
                    OutlinedTextField(
                        value = durationDaysStr,
                        onValueChange = {
                            durationDaysStr = it.filter { ch -> ch.isDigit() }
                            exactExpiry = null
                            validationError = null
                        },
                        enabled = !isSaving,
                        label = { Text(if (isEditMode) "Days total validity" else "Days from today") },
                        placeholder = { Text("7") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = toolFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    exactExpiry?.let {
                        ToolNotice("Actual expiry: ${DateFormat.getDateTimeInstance().format(Date(it))}")
                    }

                    ToolSecondary(
                        label = "Set actual expiry date and time",
                        enabled = !isSaving,
                        onClick = {
                            val cal = Calendar.getInstance().apply {
                                timeInMillis = exactExpiry ?: (System.currentTimeMillis() + 7 * 86_400_000L)
                            }
                            DatePickerDialog(
                                context,
                                { _, year, month, day ->
                                    cal.set(year, month, day)
                                    TimePickerDialog(
                                        context,
                                        { _, hour, minute ->
                                            cal.set(Calendar.HOUR_OF_DAY, hour)
                                            cal.set(Calendar.MINUTE, minute)
                                            cal.set(Calendar.SECOND, 0)
                                            cal.set(Calendar.MILLISECOND, 0)
                                            exactExpiry = cal.timeInMillis
                                            validationError = null
                                        },
                                        cal.get(Calendar.HOUR_OF_DAY),
                                        cal.get(Calendar.MINUTE),
                                        false
                                    ).show()
                                },
                                cal.get(Calendar.YEAR),
                                cal.get(Calendar.MONTH),
                                cal.get(Calendar.DAY_OF_MONTH)
                            ).show()
                        }
                    )
                } else {
                    ToolNotice("Non-expiring / Data cap only")
                }
            }
        }

        ToolSection(
            title = "Already used (optional)",
            description = "Only if you started this promo before adding it here."
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = usedValueStr,
                    onValueChange = {
                        usedValueStr = it.filter { ch -> ch.isDigit() || ch == '.' }
                        validationError = null
                    },
                    enabled = !isSaving,
                    label = { Text("Amount used") },
                    placeholder = { Text("0") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = toolFieldColors(),
                    modifier = Modifier.weight(1f)
                )
                UnitChoicePair(
                    selectedUnit = usedUnit,
                    enabled = !isSaving,
                    onUnitSelected = { usedUnit = it }
                )
            }
        }

        ToolSection(title = "SIM Slot") {
            ToolChoices(
                options = listOf("SIM 1", "SIM 2"),
                selected = if (selectedSimSlot == SimSlot.SIM_1) "SIM 1" else "SIM 2",
                enabled = !isSaving,
                onSelect = { slotLabel ->
                    selectedSimSlot = if (slotLabel == "SIM 1") SimSlot.SIM_1 else SimSlot.SIM_2
                }
            )
        }
    }
}

@Composable
private fun UnitChoicePair(
    selectedUnit: DataUnit,
    enabled: Boolean,
    onUnitSelected: (DataUnit) -> Unit
) {
    val colors = DatrackTheme.colors
    Row(
        modifier = Modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        DataUnit.entries.forEach { unit ->
            val selected = unit == selectedUnit
            FilterChip(
                selected = selected,
                enabled = enabled,
                onClick = { onUnitSelected(unit) },
                label = { Text(unit.label) },
                leadingIcon = if (selected) {
                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                } else {
                    null
                },
                modifier = Modifier
                    .semantics { role = Role.RadioButton }
                    .heightIn(min = 48.dp),
                border = BorderStroke(1.dp, if (selected) colors.primary else colors.outline),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = colors.primaryContainer,
                    selectedLabelColor = colors.onPrimaryContainer,
                    selectedLeadingIconColor = colors.onPrimaryContainer,
                    labelColor = colors.textMedium
                )
            )
        }
    }
}
