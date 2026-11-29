package dev.thotaupiqueur.brewos.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** A wait of unknown length: [description] says what is awaited. No progress is claimed. */
@Composable
fun LoadingIndicator(description: String, modifier: Modifier = Modifier, size: Dp = 48.dp) {
    CircularProgressIndicator(
        modifier
            .size(size)
            .semantics { contentDescription = description },
    )
}
