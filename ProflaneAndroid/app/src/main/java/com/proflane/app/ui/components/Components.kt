package com.proflane.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CenterFocusWeak
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CenterFocusWeak
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.proflane.app.R
import com.proflane.app.ui.theme.ProflaneColors
import com.proflane.app.ui.theme.ProflaneType

/* ------------------------------------------------------------------------- */
/* Brand                                                                     */
/* ------------------------------------------------------------------------- */

@Composable
fun Wordmark(
    modifier: Modifier = Modifier,
    iconSize: Dp = 24.dp,
    tint: Color = ProflaneColors.OnSurface,
    label: String = "Proflane",
    textStyle: TextStyle = ProflaneType.headlineMd,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_proflane_mark),
            contentDescription = null,
            modifier = Modifier.size(iconSize),
            colorFilter = ColorFilter.tint(tint),
        )
        if (label.isNotEmpty()) {
            Text(text = label, style = textStyle, color = tint)
        }
    }
}

/* ------------------------------------------------------------------------- */
/* Buttons                                                                   */
/* ------------------------------------------------------------------------- */

@Composable
fun PrimaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = ProflaneColors.Obsidian,
    contentColor: Color = Color.White,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(containerColor)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = label, style = ProflaneType.labelLg, color = contentColor)
    }
}

@Composable
fun OutlineButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(ProflaneColors.Surface)
            .border(1.dp, ProflaneColors.OutlineVariant, CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = ProflaneColors.OnSurface,
            )
            Spacer8()
        }
        Text(text = label, style = ProflaneType.labelLg, color = ProflaneColors.OnSurface)
    }
}

@Composable
fun IconCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = ProflaneColors.SurfaceContainer,
    contentColor: Color = ProflaneColors.OnSurface,
    size: Dp = 40.dp,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(containerColor)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(20.dp),
            tint = contentColor,
        )
    }
}

@Composable
fun Spacer8() {
    Box(modifier = Modifier.width(8.dp))
}

/* ------------------------------------------------------------------------- */
/* Data display                                                              */
/* ------------------------------------------------------------------------- */

@Composable
fun StatusBadge(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = ProflaneColors.Success,
    contentColor: Color = ProflaneColors.OnSuccess,
) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(containerColor)
            .padding(horizontal = 16.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = ProflaneType.labelMd,
            color = contentColor,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun HairlineDivider(
    modifier: Modifier = Modifier,
    color: Color = ProflaneColors.Outline,
) {
    HorizontalDivider(modifier = modifier, thickness = 1.dp, color = color)
}

@Composable
fun HairlineRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = ProflaneColors.OnSurface,
    valueStyle: TextStyle = ProflaneType.labelLg,
    labelStyle: TextStyle = ProflaneType.bodyMd,
    showDivider: Boolean = true,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = label, style = labelStyle, color = ProflaneColors.OnSurfaceVariant)
            Text(
                text = value,
                style = valueStyle,
                color = valueColor,
                textAlign = TextAlign.End,
                modifier = Modifier.padding(start = 16.dp),
            )
        }
        if (showDivider) {
            HairlineDivider()
        }
    }
}

/* ------------------------------------------------------------------------- */
/* Inputs                                                                    */
/* ------------------------------------------------------------------------- */

@Composable
fun ProflaneTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    textStyle: TextStyle = ProflaneType.bodyMd,
    isPassword: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    trailingIcon: (@Composable () -> Unit)? = null,
) {
    var passwordVisible by remember { mutableStateOf(false) }

    val eyeToggle: (@Composable () -> Unit)? = if (isPassword) {
        {
            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                Icon(
                    imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff
                    else Icons.Outlined.Visibility,
                    contentDescription = if (passwordVisible) "Hide password" else "Show password",
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    } else {
        null
    }

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        placeholder = {
            Text(
                text = placeholder,
                style = textStyle,
                color = ProflaneColors.OnSurfaceVariant,
            )
        },
        textStyle = textStyle,
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        keyboardOptions = keyboardOptions,
        visualTransformation = if (isPassword && !passwordVisible) {
            PasswordVisualTransformation()
        } else {
            VisualTransformation.None
        },
        trailingIcon = trailingIcon ?: eyeToggle,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = ProflaneColors.SurfaceContainer,
            unfocusedContainerColor = ProflaneColors.SurfaceContainer,
            focusedBorderColor = ProflaneColors.ElectricBlue,
            unfocusedBorderColor = ProflaneColors.Outline,
            focusedTextColor = ProflaneColors.OnSurface,
            unfocusedTextColor = ProflaneColors.OnSurface,
            focusedPlaceholderColor = ProflaneColors.OnSurfaceVariant,
            unfocusedPlaceholderColor = ProflaneColors.OnSurfaceVariant,
            focusedTrailingIconColor = ProflaneColors.OnSurfaceVariant,
            unfocusedTrailingIconColor = ProflaneColors.OnSurfaceVariant,
            cursorColor = ProflaneColors.ElectricBlue,
        ),
    )
}

@Composable
fun FieldLabel(text: String, modifier: Modifier = Modifier, trailing: (@Composable () -> Unit)? = null) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = text, style = ProflaneType.labelMd, color = ProflaneColors.OnSurface)
        trailing?.invoke()
    }
}

/* ------------------------------------------------------------------------- */
/* Bottom navigation                                                         */
/* ------------------------------------------------------------------------- */

enum class ProflaneTab(
    val label: String,
    val icon: ImageVector,
    val activeIcon: ImageVector,
) {
    Home("Home", Icons.Outlined.Home, Icons.Filled.Home),
    Scan("Scan", Icons.Outlined.CenterFocusWeak, Icons.Filled.CenterFocusWeak),
    Market("Market", Icons.Outlined.Storefront, Icons.Filled.Storefront),
    Saved("Saved", Icons.Outlined.BookmarkBorder, Icons.Filled.Bookmark),
}

@Composable
fun ProflaneBottomNav(
    selected: ProflaneTab,
    onSelect: (ProflaneTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .shadow(elevation = 12.dp, shape = CircleShape, clip = false)
            .clip(CircleShape)
            .background(Color(0xE6FFFFFF))
            .border(1.dp, ProflaneColors.Outline.copy(alpha = 0.85f), CircleShape)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ProflaneTab.entries.forEach { tab ->
            val active = tab == selected
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(if (active) ProflaneColors.SurfaceContainerHigh else Color.Transparent)
                    .clickable(role = Role.Tab, onClick = { onSelect(tab) })
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Icon(
                    imageVector = if (active) tab.activeIcon else tab.icon,
                    contentDescription = tab.label,
                    modifier = Modifier.size(22.dp),
                    tint = if (active) ProflaneColors.OnSurface else ProflaneColors.OnSurfaceVariant,
                )
                Text(
                    text = tab.label,
                    style = ProflaneType.labelSm,
                    color = if (active) ProflaneColors.OnSurface else ProflaneColors.OnSurfaceVariant,
                )
            }
        }
    }
}
