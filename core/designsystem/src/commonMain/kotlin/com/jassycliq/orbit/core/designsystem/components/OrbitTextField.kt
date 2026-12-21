package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField // ds-wrapper
import androidx.compose.material3.OutlinedTextFieldDefaults // ds-wrapper
import androidx.compose.material3.Text
import androidx.compose.material3.TextField // ds-wrapper
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.TextFieldDefaults // ds-wrapper
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation

/** The looks an [OrbitTextField] comes in. */
enum class OrbitTextFieldStyle {
    /** A labelled form field (sign-in, composer title, API keys). */
    Outlined,

    /** A pill-shaped query field with a leading icon (search, autocomplete). */
    Search,

    /** No container or underline: long-form text that fills its surface (the composer body). */
    Borderless,
}

/**
 * Orbit's one text field. Label, placeholder, prefix and supporting text are plain strings so the type
 * scale stays consistent; [trailing] is a slot for an inline action such as Add. Pass a
 * [visualTransformation] to mask a password.
 */
@Composable
fun OrbitTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    style: OrbitTextFieldStyle = OrbitTextFieldStyle.Outlined,
    label: String? = null,
    placeholder: String? = null,
    prefix: String? = null,
    supportingText: String? = null,
    leadingIcon: ImageVector? = null,
    trailing: (@Composable () -> Unit)? = null,
    isError: Boolean = false,
    enabled: Boolean = true,
    singleLine: Boolean = false,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
) {
    val slots = Slots(label, placeholder, prefix, supportingText, leadingIcon)
    if (style == OrbitTextFieldStyle.Borderless) {
        TextField(
            value = value, onValueChange = onValueChange, modifier = modifier, enabled = enabled,
            textStyle = MaterialTheme.typography.bodyLarge, label = slots.label, placeholder = slots.placeholder,
            leadingIcon = slots.leading, trailingIcon = trailing, prefix = slots.prefix, supportingText = slots.supporting,
            isError = isError, keyboardOptions = keyboardOptions, keyboardActions = keyboardActions,
            visualTransformation = visualTransformation,
            singleLine = singleLine, maxLines = maxLines, minLines = minLines, colors = borderlessColors(),
        )
    } else {
        OutlinedTextField(
            value = value, onValueChange = onValueChange, modifier = modifier, enabled = enabled,
            textStyle = MaterialTheme.typography.bodyLarge, label = slots.label, placeholder = slots.placeholder,
            leadingIcon = slots.leading, trailingIcon = trailing, prefix = slots.prefix, supportingText = slots.supporting,
            isError = isError, keyboardOptions = keyboardOptions, keyboardActions = keyboardActions,
            visualTransformation = visualTransformation,
            singleLine = singleLine, maxLines = maxLines, minLines = minLines, shape = style.shape(),
        )
    }
}

/** [OrbitTextField] for a [TextFieldValue], when the caller owns the selection (the composer's markdown bar inserts at the caret). */
@Composable
fun OrbitTextField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    modifier: Modifier = Modifier,
    style: OrbitTextFieldStyle = OrbitTextFieldStyle.Outlined,
    label: String? = null,
    placeholder: String? = null,
    prefix: String? = null,
    supportingText: String? = null,
    leadingIcon: ImageVector? = null,
    trailing: (@Composable () -> Unit)? = null,
    isError: Boolean = false,
    enabled: Boolean = true,
    singleLine: Boolean = false,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
) {
    val slots = Slots(label, placeholder, prefix, supportingText, leadingIcon)
    if (style == OrbitTextFieldStyle.Borderless) {
        TextField(
            value = value, onValueChange = onValueChange, modifier = modifier, enabled = enabled,
            textStyle = MaterialTheme.typography.bodyLarge, label = slots.label, placeholder = slots.placeholder,
            leadingIcon = slots.leading, trailingIcon = trailing, prefix = slots.prefix, supportingText = slots.supporting,
            isError = isError, keyboardOptions = keyboardOptions, keyboardActions = keyboardActions,
            visualTransformation = visualTransformation,
            singleLine = singleLine, maxLines = maxLines, minLines = minLines, colors = borderlessColors(),
        )
    } else {
        OutlinedTextField(
            value = value, onValueChange = onValueChange, modifier = modifier, enabled = enabled,
            textStyle = MaterialTheme.typography.bodyLarge, label = slots.label, placeholder = slots.placeholder,
            leadingIcon = slots.leading, trailingIcon = trailing, prefix = slots.prefix, supportingText = slots.supporting,
            isError = isError, keyboardOptions = keyboardOptions, keyboardActions = keyboardActions,
            visualTransformation = visualTransformation,
            singleLine = singleLine, maxLines = maxLines, minLines = minLines, shape = style.shape(),
        )
    }
}

/** The string parameters as Material's composable slots. */
private class Slots(label: String?, placeholder: String?, prefix: String?, supporting: String?, leadingIcon: ImageVector?) {
    val label: (@Composable () -> Unit)? = label?.let { { Text(it) } }
    val placeholder: (@Composable () -> Unit)? = placeholder?.let { { Text(it) } }
    val prefix: (@Composable () -> Unit)? = prefix?.let { { Text(it) } }
    val supporting: (@Composable () -> Unit)? = supporting?.let { { Text(it) } }
    val leading: (@Composable () -> Unit)? = leadingIcon?.let { { Icon(it, contentDescription = null) } }
}

@Composable
private fun OrbitTextFieldStyle.shape(): Shape =
    if (this == OrbitTextFieldStyle.Search) MaterialTheme.shapes.extraLarge else OutlinedTextFieldDefaults.shape

@Composable
private fun borderlessColors(): TextFieldColors = TextFieldDefaults.colors(
    focusedContainerColor = Color.Transparent,
    unfocusedContainerColor = Color.Transparent,
    disabledContainerColor = Color.Transparent,
    errorContainerColor = Color.Transparent,
    focusedIndicatorColor = Color.Transparent,
    unfocusedIndicatorColor = Color.Transparent,
    disabledIndicatorColor = Color.Transparent,
)
