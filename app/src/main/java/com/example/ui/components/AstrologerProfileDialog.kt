package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.astrology.AstrologerProfile

/**
 * Reusable modal dialog for configuring the shared Astrologer / Purohit Profile
 * used across both the Muhurtha Patrika PDF and One-Page Horoscope PDF.
 */
@Composable
fun AstrologerProfileDialog(
    current: AstrologerProfile,
    onDismiss: () -> Unit,
    onSave: (AstrologerProfile) -> Unit,
    onClear: () -> Unit,
    isPractitionerAuthorized: Boolean = false,
    practitionerEmail: String = "",
    isPractitionerAuthBusy: Boolean = false,
    practitionerAuthMessage: String = "",
    practitionerAuthIsError: Boolean = false,
    onPractitionerSignIn: (() -> Unit)? = null,
    onPractitionerSignOut: (() -> Unit)? = null
) {
    var name by remember(current) { mutableStateOf(current.name) }
    var title by remember(current) { mutableStateOf(current.title) }
    var phone by remember(current) { mutableStateOf(current.phone) }
    var city by remember(current) { mutableStateOf(current.city) }
    var showPrivacyDialog by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Outlined.ManageAccounts,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "Astrologer / Purohit Profile",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Saved automatically on this device and shared across both the Muhurtha Patrika PDF and One-Page Horoscope PDF.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Astrologer / Purohit Name") },
                    placeholder = { Text("e.g. Pt. Raghavendra Shastri") },
                    leadingIcon = { Icon(Icons.Outlined.Badge, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("astro_profile_name_input")
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title / Credentials (optional)") },
                    placeholder = { Text("e.g. Jyotisha Vidwan, Purohit") },
                    leadingIcon = { Icon(Icons.Outlined.WorkspacePremium, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("astro_profile_title_input")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone / WhatsApp") },
                    placeholder = { Text("e.g. +91 98450 00000") },
                    leadingIcon = { Icon(Icons.Outlined.Call, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("astro_profile_phone_input")
                )
                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it },
                    label = { Text("City / Address (optional)") },
                    placeholder = { Text("e.g. Jayanagar, Bengaluru") },
                    leadingIcon = { Icon(Icons.Outlined.LocationOn, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("astro_profile_city_input")
                )

                if (onPractitionerSignIn != null || onPractitionerSignOut != null) {
                    HorizontalDivider(
                        modifier = Modifier.padding(top = 8.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isPractitionerAuthorized) {
                                Text(
                                    text = if (practitionerEmail.isNotBlank()) "Signed in: $practitionerEmail" else "Practitioner verified",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = { onPractitionerSignOut?.invoke() },
                                    enabled = !isPractitionerAuthBusy,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("practitioner_sign_out_button")
                                ) {
                                    Text("Sign Out")
                                }
                            } else {
                                Spacer(Modifier.weight(1f))
                                TextButton(
                                    onClick = { onPractitionerSignIn?.invoke() },
                                    enabled = !isPractitionerAuthBusy,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("practitioner_sign_in_button")
                                ) {
                                    Text(
                                        text = if (isPractitionerAuthBusy) "Signing in..." else "Practitioner Sign-In",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        if (practitionerAuthMessage.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (practitionerAuthIsError) {
                                    MaterialTheme.colorScheme.errorContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = practitionerAuthMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (practitionerAuthIsError) {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(
                    modifier = Modifier.padding(top = 6.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    TextButton(
                        onClick = { showPrivacyDialog = true },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("privacy_policy_link_button")
                    ) {
                        Text(
                            text = "Privacy Policy",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        AstrologerProfile(
                            name = name.trim(),
                            title = title.trim(),
                            phone = phone.trim(),
                            city = city.trim()
                        )
                    )
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("astro_profile_save_button")
            ) {
                Text("Save Profile")
            }
        },
        dismissButton = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (current.hasAnyDetails || name.isNotBlank() || title.isNotBlank() || phone.isNotBlank() || city.isNotBlank()) {
                    TextButton(
                        onClick = onClear,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("astro_profile_clear_button")
                    ) {
                        Text("Clear", color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("astro_profile_cancel_button")
                ) {
                    Text("Cancel")
                }
            }
        }
    )

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Outlined.PrivacyTip,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(
                    text = "Privacy Policy – Arunodaya Darpana",
                    style = MaterialTheme.typography.titleMedium
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Effective Date: December 30, 2026 · Developer: Arun Kumar S",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Data Collection & Local Processing",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Birth dates, birth times, locations, and horoscope/Panchanga inputs are processed locally on your device to calculate astrological charts and Muhurthas. They are not sold or shared with third parties.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "Practitioner Sign-In (Optional)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Authorized practitioners who optionally sign in with Google (via Firebase Authentication) have their email verified against an allowlist solely to access the Parihara & Prescription module.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "Data Deletion & Contact",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "You can clear local app data anytime from your device settings, or email contact@arunodayadarpana.com to request deletion of any practitioner account data.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showPrivacyDialog = false },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("privacy_policy_close_button")
                ) {
                    Text("Close")
                }
            }
        )
    }
}

/**
 * Compact reusable summary + "Edit Default Details" link + "Include Astrologer Details in PDF"
 * toggle displayed inside both Muhurtha Patrika and One-Page Horoscope screens.
 */
@Composable
fun AstrologerProfileSummaryCard(
    profile: AstrologerProfile,
    includeInPdf: Boolean,
    onToggleInclude: (Boolean) -> Unit,
    onEditProfile: () -> Unit,
    toggleTestTag: String,
    editTestTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ManageAccounts,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Astrologer / Purohit Details",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                TextButton(
                    onClick = onEditProfile,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag(editTestTag)
                ) {
                    Text("Edit Default Details", maxLines = 1)
                }
            }

            if (profile.hasAnyDetails) {
                val headline = profile.displayHeadline()
                val contact = profile.displayContactLine()
                if (headline.isNotEmpty()) {
                    Text(
                        text = headline,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (contact.isNotEmpty()) {
                    Text(
                        text = contact,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Text(
                    text = "No default profile saved yet. Tap \"Edit Default Details\" to add your name, title, phone, or city.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(enabled = profile.hasAnyDetails) { onToggleInclude(!includeInPdf) }
                    .padding(end = 4.dp)
                    .testTag(toggleTestTag),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Checkbox(
                    checked = includeInPdf && profile.hasAnyDetails,
                    enabled = profile.hasAnyDetails,
                    onCheckedChange = { onToggleInclude(it) }
                )
                Text(
                    text = "Include Astrologer Details in PDF",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (profile.hasAnyDetails) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        }
    }
}
