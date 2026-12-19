package app.what.foundation.data.settings.types

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.what.foundation.core.UIComponent
import app.what.foundation.data.settings.PreferenceStorage
import app.what.foundation.data.settings.views.BaseSettingRow
import app.what.foundation.ui.Gap
import app.what.foundation.ui.bclick
import app.what.foundation.ui.controllers.rememberDialogController

fun <T : Enum<T>> PreferenceStorage.Value<T>.asSingleChoice(
    options: Array<T>,
    onDisplay: (T) -> String = { it.toString() },
    sideEffect: (T) -> Unit = {}
) = object : UIComponent {
    @Composable
    override fun content(modifier: Modifier) {
        val state by collect()
        val dialog = rememberDialogController()

        BaseSettingRow(
            value = this@asSingleChoice,
            modifier = modifier,
            onClick = {
                dialog.open {
                    val selected by collect()
                    ChoiceDialogContent(
                        options = options,
                        selected = selected,
                        onDisplay = onDisplay,
                        onSelect = { sideEffect(it); set(it); dialog.close() }
                    )
                }
            }
        ) {
            Text(
                text = state?.let(onDisplay) ?: "Не выбрано",
                color = colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End,
                modifier = Modifier.widthIn(max = 152.dp)
            )
        }
    }
}

fun <T : Any> PreferenceStorage.Value<T>.asDynamicSingleChoice(
    optionsProvider: @Composable () -> List<T>,
    onDisplay: (T) -> String = { it.toString() },
    sideEffect: (T) -> Unit = {}
) = object : UIComponent {
    @Composable
    override fun content(modifier: Modifier) {
        val state by collect()
        val options = optionsProvider()
        val dialog = rememberDialogController()

        BaseSettingRow(
            value = this@asDynamicSingleChoice,
            modifier = modifier,
            onClick = {
                dialog.open {
                    val liveOptions = optionsProvider()
                    val selected by collect()
                    ChoiceDialogContent(
                        options = liveOptions,
                        selected = selected,
                        onDisplay = onDisplay,
                        onSelect = { sideEffect(it); set(it); dialog.close() }
                    )
                }
            }
        ) {
            Text(
                text = state?.let(onDisplay) ?: "Не выбрано",
                color = colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End,
                modifier = Modifier.widthIn(max = 152.dp)
            )
        }
    }
}

@Composable
fun <T> ChoiceDialogContent(
    options: Array<T>,
    selected: T?,
    onDisplay: (T) -> String,
    onSelect: (T) -> Unit
) = ChoiceDialogContent(
    options = options.toList(),
    selected = selected,
    onDisplay = onDisplay,
    onSelect = onSelect
)

@Composable
fun <T> ChoiceDialogContent(
    options: List<T>,
    selected: T?,
    onDisplay: (T) -> String,
    onSelect: (T) -> Unit
) = Column(
    modifier = Modifier
        .fillMaxWidth()
        .heightIn(max = 460.dp)
        .verticalScroll(rememberScrollState())
        .padding(8.dp),
) {
    options.forEach { option ->
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .bclick { onSelect(option) }
                .padding(12.dp, 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(selected = option == selected, onClick = null)
            Gap(12)
            Text(onDisplay(option))
        }
    }
}