package com.loadpredictor.presentation.promo

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.loadpredictor.domain.model.Promo

/** Binds the promo sheet to [PromoViewModel] so Home and Promos save through the same path. */
@Composable
fun PromoEntryHost(
    viewModel: PromoViewModel,
    onClose: () -> Unit,
    promoToEdit: Promo? = null,
    reloadOf: Promo? = null,
    onSaved: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    PromoEntryDialog(
        promoToEdit = promoToEdit,
        reloadOf = reloadOf,
        saveError = uiState.errorMessage,
        isSaving = uiState.isSaving,
        onDismissRequest = {
            viewModel.clearErrorMessage()
            onClose()
        },
        onSavePromo = { id, name, allowanceBytes, startTimestamp, expirationTimestamp, initialUsageOffsetBytes, simSlot, isActive, existingPromo ->
            viewModel.savePromo(
                id = id,
                name = name,
                allowanceBytes = allowanceBytes,
                startTimestamp = startTimestamp,
                expirationTimestamp = expirationTimestamp,
                initialUsageOffsetBytes = initialUsageOffsetBytes,
                simSlot = simSlot,
                isActive = isActive,
                existingPromo = existingPromo,
                onSuccess = {
                    onClose()
                    onSaved()
                }
            )
        }
    )
}
