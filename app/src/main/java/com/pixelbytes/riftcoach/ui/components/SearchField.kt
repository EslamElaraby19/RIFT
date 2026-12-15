package com.pixelbytes.riftcoach.ui.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.pixelbytes.riftcoach.R

/** Single-line search box with a clear button. */
@Composable
fun SearchField(
    value: String,
    onChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Outlined.Search,
    enabled: Boolean = true,
) = OutlinedTextField(
    value = value,
    onValueChange = onChange,
    modifier = modifier,
    enabled = enabled,
    singleLine = true,
    shape = RoundedCornerShape(16.dp),
    placeholder = { Text(placeholder) },
    leadingIcon = { Icon(icon, null) },
    trailingIcon = {
        if (value.isNotEmpty()) IconButton({ onChange("") }) { Icon(Icons.Outlined.Close, stringResource(R.string.clear_search)) }
    },
)
