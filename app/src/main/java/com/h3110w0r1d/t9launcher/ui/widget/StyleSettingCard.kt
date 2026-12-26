package com.h3110w0r1d.t9launcher.ui.widget

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun StyleSettingCard(
    title: String,
    value: String? = null,
    guideColor: Color = Color.Unspecified,
    content: @Composable () -> Unit,
) {
    Card(modifier = Modifier.padding(bottom = 10.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (guideColor != Color.Unspecified) GuideDot(guideColor)
                Text(title, modifier = Modifier.weight(1f))
                if (value != null) {
                    Text(value, modifier = Modifier.padding(start = 8.dp), color = MaterialTheme.colorScheme.primary)
                }
            }
            content()
        }
    }
}

@Composable
internal fun GuideDot(color: Color) {
    Box(Modifier.padding(end = 6.dp).size(9.dp).background(color, CircleShape))
}
