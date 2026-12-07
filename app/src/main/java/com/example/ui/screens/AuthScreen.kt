package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GoogleSignInButton
import com.example.ui.theme.RongBlueContainer
import com.example.ui.theme.RongBluePrimary
import com.example.ui.theme.RongCardBorder
import com.example.ui.theme.RongError
import com.example.ui.theme.RongErrorContainer
import com.example.ui.theme.RongInk
import com.example.ui.theme.RongInkMuted
import com.example.ui.theme.RongInkSecondary
import com.example.ui.theme.RongOffWhite
import com.example.ui.theme.RongOrangeAccent
import com.example.ui.theme.RongOrangeContainer
import com.example.ui.theme.RongWhite

enum class AuthPortal(val label: String, val icon: ImageVector) {
    CUSTOMER("Customer", Icons.Rounded.ShoppingBag),
    OWNER_ADMIN("Owner Admin", Icons.Rounded.AdminPanelSettings),
    DELIVERY_STAFF("Delivery Staff", Icons.Rounded.LocalShipping)
}

@Composable
fun AuthScreen(
    selectedPortal: AuthPortal,
    onSelectPortal: (AuthPortal) -> Unit,
    accessDeniedMessage: String?,
    onAuthSuccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(RongWhite)
            .systemBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 540.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = RongBluePrimary,
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.ShoppingBag,
                            contentDescription = null,
                            tint = RongWhite,
                            modifier = Modifier.size(20.dp)
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(5.dp)
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(RongOrangeAccent)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "RONG ",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = RongBluePrimary
                )
                Text(
                    text = "KART",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = RongOrangeAccent
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = RongOffWhite),
                border = BorderStroke(1.dp, RongCardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_auth_hero_1796676625117),
                    contentDescription = "Rong Kart express shopping platform",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "Select Sign-In Portal",
                style = MaterialTheme.typography.titleMedium,
                color = RongInk
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AuthPortal.entries.forEach { portal ->
                    val active = selectedPortal == portal
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (active) RongBluePrimary else RongOffWhite,
                        border = BorderStroke(1.dp, if (active) RongBluePrimary else RongCardBorder),
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                onSelectPortal(portal)
                                errorMessage = null
                            }
                            .testTag("portal_tab_${portal.name.lowercase()}")
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = portal.icon,
                                contentDescription = portal.label,
                                tint = if (active) RongWhite else RongBluePrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = portal.label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (active) RongWhite else RongInk,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            if (!accessDeniedMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = RongErrorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = accessDeniedMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = RongError,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = RongWhite),
                border = BorderStroke(1.dp, RongCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    when (selectedPortal) {
                        AuthPortal.CUSTOMER -> {
                            Text(
                                text = stringResource(R.string.auth_welcome_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = RongInk
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            PerkRow(
                                icon = Icons.Rounded.Bolt,
                                text = "Use promo WELCOME20 for \$20 off \$100+ orders",
                                accent = RongOrangeAccent
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            PerkRow(
                                icon = Icons.Rounded.LocalShipping,
                                text = "6-stage live order tracking & Cash on Delivery",
                                accent = RongBluePrimary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            PerkRow(
                                icon = Icons.Rounded.VerifiedUser,
                                text = "Instant Google registration with cloud-synced cart",
                                accent = RongBluePrimary
                            )
                        }

                        AuthPortal.OWNER_ADMIN -> {
                            Text(
                                text = "Owner & Authorized Admin Portal",
                                style = MaterialTheme.typography.titleMedium,
                                color = RongInk
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            PerkRow(
                                icon = Icons.Rounded.Security,
                                text = "Verified by backend /admins role rules (customers never elevated)",
                                accent = RongBluePrimary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            PerkRow(
                                icon = Icons.Rounded.AdminPanelSettings,
                                text = "Manage products, stock, orders, couriers, analytics & device sessions",
                                accent = RongOrangeAccent
                            )
                        }

                        AuthPortal.DELIVERY_STAFF -> {
                            Text(
                                text = "Delivery Courier Portal",
                                style = MaterialTheme.typography.titleMedium,
                                color = RongInk
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            PerkRow(
                                icon = Icons.Rounded.LocalShipping,
                                text = "Accept tasks, navigate to customers & mark delivered",
                                accent = RongOrangeAccent
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            PerkRow(
                                icon = Icons.Rounded.Security,
                                text = "Restricted to /deliveryStaff authorized accounts with safety gates",
                                accent = RongBluePrimary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    GoogleSignInButton(
                        label = when (selectedPortal) {
                            AuthPortal.CUSTOMER -> "Continue as Customer with Google"
                            AuthPortal.OWNER_ADMIN -> "Sign In to Admin Dashboard"
                            AuthPortal.DELIVERY_STAFF -> "Sign In to Delivery Portal"
                        },
                        onAuthSuccess = {
                            errorMessage = null
                            onAuthSuccess()
                        },
                        onAuthError = { msg ->
                            errorMessage = msg
                        }
                    )
                }
            }

            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = RongErrorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMessage ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = RongError,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Role access enforced by Firebase Security Rules • Google Identity Services",
                style = MaterialTheme.typography.labelSmall,
                color = RongInkMuted,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun PerkRow(
    icon: ImageVector,
    text: String,
    accent: Color
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(
            shape = CircleShape,
            color = if (accent == RongOrangeAccent) RongOrangeContainer else RongBlueContainer,
            modifier = Modifier.size(28.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = RongInkSecondary
        )
    }
}

@Composable
fun CustomerRegistrationScreen(
    initialName: String,
    initialEmail: String,
    isSaving: Boolean,
    onSaveProfile: (name: String, email: String, phone: String, address: String, city: String, postalCode: String) -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    var name by rememberSaveable { mutableStateOf(initialName) }
    var email by rememberSaveable { mutableStateOf(initialEmail) }
    var phone by rememberSaveable { mutableStateOf("") }
    var address by rememberSaveable { mutableStateOf("") }
    var city by rememberSaveable { mutableStateOf("") }
    var postalCode by rememberSaveable { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(RongWhite)
            .systemBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = RongOrangeContainer
            ) {
                Text(
                    text = "CUSTOMER REGISTRATION",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = RongOrangeAccent,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.registration_title),
                style = MaterialTheme.typography.headlineMedium,
                color = RongInk
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.registration_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = RongInkSecondary
            )
            Spacer(modifier = Modifier.height(20.dp))

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Full Name") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reg_name_input")
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Email Address") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reg_email_input")
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("Phone Number") },
                placeholder = { Text("+1 555 019 2834") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reg_phone_input")
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                label = { Text("Delivery Street Address") },
                placeholder = { Text("42 Market Street, Apt 4B") },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reg_address_input")
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it },
                    label = { Text("City") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.4f)
                        .testTag("reg_city_input")
                )
                OutlinedTextField(
                    value = postalCode,
                    onValueChange = { postalCode = it },
                    label = { Text("ZIP / Postal") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("reg_postal_input")
                )
            }

            if (validationError != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = validationError ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = RongError
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    when {
                        name.trim().length < 2 -> validationError = "Please enter your full name."
                        email.trim().length < 3 -> validationError = "Please enter a valid email."
                        phone.trim().length < 5 -> validationError = "Please enter a valid phone number."
                        address.trim().length < 5 -> validationError = "Please enter your delivery address."
                        city.trim().length < 2 -> validationError = "Please enter your city."
                        else -> {
                            validationError = null
                            onSaveProfile(name, email, phone, address, city, postalCode)
                        }
                    }
                },
                enabled = !isSaving,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = RongBluePrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("reg_save_button")
            ) {
                Text(
                    text = if (isSaving) "Saving Profile…" else "Save & Start Shopping",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = onSkip,
                enabled = !isSaving,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("reg_skip_button")
            ) {
                Text("Browse Store First")
            }
        }
    }
}
