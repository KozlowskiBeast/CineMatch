package com.example.myapplication.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.myapplication.ui.theme.CinePalette

@Composable
internal fun PalettePicker(selected: CinePalette, dark: Boolean, choose: (CinePalette) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier.padding(horizontal = 16.dp, vertical = 8.dp).widthIn(max = 560.dp)
            .fillMaxWidth().selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("Kolor aplikacji", style = MaterialTheme.typography.titleMedium)
        CinePalette.entries.chunked(3).forEach { group ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                group.forEach { palette ->
                    val active = palette == selected
                    val accent = palette.accent(dark)
                    Column(
                        Modifier.weight(1f).clip(shape)
                            .background(if (active) colors.primaryContainer else colors.surfaceContainer)
                            .border(if (active) 2.dp else 1.dp, if (active) accent else colors.outlineVariant, shape)
                            .selectable(active, role = Role.RadioButton, onClick = { choose(palette) })
                            .padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(Modifier.size(28.dp).background(accent, CircleShape), contentAlignment = Alignment.Center) {
                            if (active) Icon(Icons.Default.Check, null, Modifier.size(20.dp),
                                tint = if (dark) Color.Black else Color.White)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(palette.label, style = MaterialTheme.typography.labelLarge,
                            color = if (active) colors.onPrimaryContainer else colors.onSurface)
                    }
                }
            }
        }
    }
}
