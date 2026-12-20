package com.medical.dosely.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.medical.dosely.R
import com.medical.dosely.ui.theme.DoselyColors
import com.medical.dosely.ui.theme.DoselyShapes
import com.medical.dosely.ui.theme.DoselyTheme

// CUSTOM COMPONENTS
@Composable
fun DoselyTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    modifier: Modifier = Modifier,
    isPassword: Boolean = false,
    isError: Boolean = false,
    supportingText: String? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = { Text(placeholder,
            color = DoselyColors.PrimaryText80) },
        modifier = modifier,
        shape = DoselyShapes.field,
        isError = isError,
        supportingText = supportingText?.let { { Text(it) } },
        visualTransformation =
            if (isPassword) PasswordVisualTransformation()
            else VisualTransformation.None,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = DoselyColors.PrimaryText,
            unfocusedBorderColor = DoselyColors.PrimaryText,
            errorBorderColor = DoselyColors.Tertiary,
            focusedLabelColor = DoselyColors.PrimaryText,
            unfocusedLabelColor = DoselyColors.PrimaryText,
            errorLabelColor = DoselyColors.Tertiary,
            focusedTextColor = DoselyColors.PrimaryText,
            unfocusedTextColor = DoselyColors.PrimaryText,
            errorTextColor = DoselyColors.Tertiary,
            focusedContainerColor = DoselyColors.Neutral,
            unfocusedContainerColor = DoselyColors.Neutral,
            errorContainerColor = DoselyColors.Neutral,
            cursorColor = DoselyColors.PrimaryText,
            errorCursorColor = DoselyColors.Tertiary,
            errorSupportingTextColor = DoselyColors.Tertiary
        )
    )
}

enum class DoselyButtonType { Primary, Secondary, Outline, Ping, Danger, Neutral }

@Composable
fun DoselyButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    type: DoselyButtonType = DoselyButtonType.Primary
) {
    val (containerColor, contentColor, border) = when (type) {
        DoselyButtonType.Primary -> Triple(DoselyColors.Primary, DoselyColors.PrimaryText, null)
        DoselyButtonType.Secondary -> Triple(DoselyColors.Secondary, DoselyColors.PrimaryText, null)
        DoselyButtonType.Outline -> Triple(DoselyColors.Neutral, DoselyColors.PrimaryText, BorderStroke(2.dp,
            DoselyColors.PrimaryText))
        DoselyButtonType.Ping -> Triple(DoselyColors.Ping, DoselyColors.PrimaryText, null)
        DoselyButtonType.Danger -> Triple(DoselyColors.Neutral, DoselyColors.TertiaryDark, BorderStroke(2.dp,
            DoselyColors.TertiaryDark))
        DoselyButtonType.Neutral -> Triple(DoselyColors.Neutral, DoselyColors.PrimaryText, null)
    }

    Button(
        onClick = onClick,
        enabled = enabled,
        shape = DoselyShapes.button,
        border = border,
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = containerColor.copy(alpha = 0.5f),
            disabledContentColor = contentColor.copy(alpha = 0.7f)

        ),
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelLarge
        )
    }
}

@Composable
fun DoselyLogoCircle(
    modifier: Modifier = Modifier
) {
    Box(
        modifier = Modifier
            .size(170.dp),
        contentAlignment = Alignment.Center
    ) {
        // Shadow Element
        Box(
            modifier = Modifier
                .size(170.dp)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            DoselyColors.PrimaryText.copy(alpha = 0.5f),
                            DoselyColors.PrimaryText.copy(alpha = 0.25f),
                            Color.Transparent
                        ),
                        radius = with(LocalDensity.current) {
                            (170.dp/2).toPx()
                        } ),
                    shape = CircleShape
                )
        )

        // Actual Image
        Box(
            modifier = Modifier
                .size(140.dp)
                .clip(RoundedCornerShape(70.dp))
                .background(DoselyColors.Neutral),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.logo_default),
                contentDescription = "Dosely logo",
                modifier = Modifier
                    .size(130.dp)
            )
        }
    }
}

// PREVIEW
@Preview(showBackground = true, name = "Text Field - Username")
@Composable
fun DoselyTextFieldPreview() {
    DoselyTheme {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .background(DoselyColors.Neutral)
                .padding(16.dp)
        ) {
            DoselyTextField(
                value = "user123@gmail.com",
                onValueChange = {},
                label = "E-Mail",
                placeholder = "Enter your e-mail",
            )
            DoselyTextField(
                value = "user123",
                onValueChange = {},
                label = "E-Mail",
                placeholder = "Enter your e-mail",
                isError = true,
                supportingText = "Invalid email"
            )
            DoselyTextField(
                value = "secretvalue",
                onValueChange = {},
                label = "Password",
                placeholder = "Enter your password",
                isPassword = true,
            )
        }
    }
}

@Preview(showBackground = true, name = "Button - Enabled")
@Composable
fun DoselyButtonPreview(){
    DoselyTheme {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .background(DoselyColors.Neutral)
                .padding(16.dp)
        ) {
            DoselyButton(
                text = "BUTTON TEXT",
                onClick = {},
                type = DoselyButtonType.Primary
            )
            DoselyButton(
                text = "BUTTON TEXT",
                onClick = {},
                type = DoselyButtonType.Secondary
            )
            DoselyButton(
                text = "BUTTON TEXT",
                onClick = {},
                type = DoselyButtonType.Outline
            )
            DoselyButton(
                text = "BUTTON TEXT",
                onClick = {},
                type = DoselyButtonType.Ping
            )
        }
    }
}

@Preview(showBackground = true, name = "DoselyLogoCirclePreview")
@Composable
fun DoselyLogoCirclePreview() {
    DoselyTheme {
        Column(
            modifier = Modifier
                .background(DoselyColors.Neutral)
                .padding(16.dp)
        ) {
            DoselyLogoCircle()
        }
    }
}
