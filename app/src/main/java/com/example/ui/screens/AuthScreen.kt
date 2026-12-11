package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.firebase.GoogleSignInButton
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.SmartCyan

@Composable
fun AuthScreen(
    isDarkTheme: Boolean = false,
    onToggleTheme: () -> Unit = {},
    onRegistrationDraftReady: (RegistrationDraft) -> Unit = {},
    onAuthSuccess: () -> Unit
) {
    var selectedMode by remember { mutableIntStateOf(0) } // 0 = Sign In, 1 = Register
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Pre-sign-in Registration fields
    var regFullName by remember { mutableStateOf("") }
    var regId by remember { mutableStateOf("") }
    var regProgram by remember { mutableStateOf("") }
    var regPhone by remember { mutableStateOf("") }
    var regGender by remember { mutableStateOf("Boys") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // PC Webpage Header Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AsyncImage(
                        model = R.drawable.ic_hostel_logo,
                        contentDescription = "Hostel SmartMatch Logo",
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Hostel SmartMatch",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "University Residence & Allocation Portal",
                            style = MaterialTheme.typography.labelSmall,
                            color = SmartCyan
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onToggleTheme,
                        modifier = Modifier.testTag("auth_theme_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (isDarkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                            contentDescription = if (isDarkTheme) "Switch to Light Theme" else "Switch to Dark Theme",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.VerifiedUser,
                                contentDescription = null,
                                tint = SmartCyan,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Google Verified Auth",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

        // Responsive Split-Pane Webpage Body
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            val isWidePcLayout = maxWidth >= 700.dp

            if (isWidePcLayout) {
                Row(
                    modifier = Modifier
                        .widthIn(max = 1120.dp)
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left Web Portal Showcase Pane
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = NavyDeep)
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            AsyncImage(
                                model = R.drawable.img_campus_hero,
                                contentDescription = "University hostel campus",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                NavyDeep.copy(alpha = 0.45f),
                                                NavyDeep.copy(alpha = 0.94f)
                                            )
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(28.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Surface(color = SmartCyan, shape = RoundedCornerShape(8.dp)) {
                                    Text(
                                        text = "LPU-INSPIRED CAMPUS PORTAL",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                                Text(
                                    text = "AI Hostel Room Allocation Assistant",
                                    style = MaterialTheme.typography.displaySmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Explore BH & GH residences, compute SmartMatch AI room scores, compare compatible roommates, and track Admin-verified bed assignments.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFFE0F2FE)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                FeatureHighlightRow(
                                    icon = Icons.Filled.AutoAwesome,
                                    title = "SmartMatch AI Scoring",
                                    subtitle = "AC/Non-AC, seater, floor & quiet zones — zero full rooms.",
                                    lightMode = false
                                )
                                FeatureHighlightRow(
                                    icon = Icons.Filled.Groups,
                                    title = "Roommate Compatibility",
                                    subtitle = "Match study habits, sleep cycle & cleanliness.",
                                    lightMode = false
                                )
                                FeatureHighlightRow(
                                    icon = Icons.Filled.Shield,
                                    title = "Admin-Controlled Approval",
                                    subtitle = "Every bed assignment is verified by Hostel Staff.",
                                    lightMode = false
                                )
                            }
                        }
                    }

                    // Right Login / Registration Card
                    Box(
                        modifier = Modifier
                            .weight(0.95f)
                            .verticalScroll(rememberScrollState()),
                        contentAlignment = Alignment.Center
                    ) {
                        AuthFormCard(
                            selectedMode = selectedMode,
                            onModeChange = { selectedMode = it },
                            regFullName = regFullName,
                            onRegFullNameChange = { regFullName = it },
                            regId = regId,
                            onRegIdChange = { regId = it },
                            regProgram = regProgram,
                            onRegProgramChange = { regProgram = it },
                            regPhone = regPhone,
                            onRegPhoneChange = { regPhone = it },
                            regGender = regGender,
                            onRegGenderChange = { regGender = it },
                            errorMessage = errorMessage,
                            onAuthSuccess = {
                                errorMessage = null
                                if (selectedMode == 1) {
                                    onRegistrationDraftReady(
                                        RegistrationDraft(
                                            fullName = regFullName.trim(),
                                            registrationId = regId.trim(),
                                            phone = regPhone.trim(),
                                            program = regProgram.trim(),
                                            gender = regGender
                                        )
                                    )
                                }
                                onAuthSuccess()
                            },
                            onAuthError = { errorMessage = it }
                        )
                    }
                }
            } else {
                // Compact / Portrait Layout
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .widthIn(max = 560.dp)
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(20.dp))
                    ) {
                        AsyncImage(
                            model = R.drawable.img_campus_hero,
                            contentDescription = "University hostel campus",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, NavyDeep.copy(alpha = 0.9f))
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(16.dp)
                        ) {
                            Text(
                                text = "HOSTEL SMARTMATCH",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF7DD3FC)
                            )
                            Text(
                                text = "AI Room Allocation Portal",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    AuthFormCard(
                        selectedMode = selectedMode,
                        onModeChange = { selectedMode = it },
                        regFullName = regFullName,
                        onRegFullNameChange = { regFullName = it },
                        regId = regId,
                        onRegIdChange = { regId = it },
                        regProgram = regProgram,
                        onRegProgramChange = { regProgram = it },
                        regPhone = regPhone,
                        onRegPhoneChange = { regPhone = it },
                        regGender = regGender,
                        onRegGenderChange = { regGender = it },
                        errorMessage = errorMessage,
                        onAuthSuccess = {
                            errorMessage = null
                            if (selectedMode == 1) {
                                onRegistrationDraftReady(
                                    RegistrationDraft(
                                        fullName = regFullName.trim(),
                                        registrationId = regId.trim(),
                                        phone = regPhone.trim(),
                                        program = regProgram.trim(),
                                        gender = regGender
                                    )
                                )
                            }
                            onAuthSuccess()
                        },
                        onAuthError = { errorMessage = it },
                        modifier = Modifier.widthIn(max = 560.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthFormCard(
    selectedMode: Int,
    onModeChange: (Int) -> Unit,
    regFullName: String,
    onRegFullNameChange: (String) -> Unit,
    regId: String,
    onRegIdChange: (String) -> Unit,
    regProgram: String,
    onRegProgramChange: (String) -> Unit,
    regPhone: String,
    onRegPhoneChange: (String) -> Unit,
    regGender: String,
    onRegGenderChange: (String) -> Unit,
    errorMessage: String?,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                listOf("Sign In", "Student Registration").forEachIndexed { index, label ->
                    SegmentedButton(
                        selected = selectedMode == index,
                        onClick = { onModeChange(index) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = 2),
                        modifier = Modifier.testTag(if (index == 0) "tab_login" else "tab_register")
                    ) {
                        Text(label)
                    }
                }
            }

            if (selectedMode == 0) {
                Text(
                    text = "Welcome Back to Campus Portal",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Sign in with your verified Google account to access your student dashboard, room recommendations, or Hostel Admin console.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FeatureHighlightRow(
                    icon = Icons.Filled.VerifiedUser,
                    title = "Instant Verified Email",
                    subtitle = "Google Sign-In authenticates your identity without extra passwords.",
                    lightMode = true
                )
            } else {
                Text(
                    text = "New Student Registration",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Enter your student details below, then verify your email via Google Sign-In to create your campus profile.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = regFullName,
                        onValueChange = onRegFullNameChange,
                        label = { Text("Full Name") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("auth_reg_name_input")
                    )
                    OutlinedTextField(
                        value = regId,
                        onValueChange = onRegIdChange,
                        label = { Text("Registration ID") },
                        leadingIcon = { Icon(Icons.Filled.Badge, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("auth_reg_id_input")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = regProgram,
                        onValueChange = onRegProgramChange,
                        label = { Text("Program & Year") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = regPhone,
                        onValueChange = onRegPhoneChange,
                        label = { Text("Phone Number") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Wing:", style = MaterialTheme.typography.labelLarge)
                    listOf("Boys", "Girls").forEach { wing ->
                        FilterChip(
                            selected = regGender == wing,
                            onClick = { onRegGenderChange(wing) },
                            label = { Text("$wing Hostels") }
                        )
                    }
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = null,
                        tint = SmartCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Authentication uses Google Sign-In with verified email identity. Standalone Email OTP requires enabling an Email/OTP provider in Firebase Console.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (errorMessage != null) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            GoogleSignInButton(
                onAuthSuccess = onAuthSuccess,
                onAuthError = onAuthError
            )
        }
    }
}

@Composable
private fun FeatureHighlightRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    lightMode: Boolean
) {
    Row(verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(if (lightMode) SmartCyan.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (lightMode) SmartCyan else Color(0xFF7DD3FC),
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = if (lightMode) MaterialTheme.colorScheme.onSurface else Color.White
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = if (lightMode) MaterialTheme.colorScheme.onSurfaceVariant else Color(0xFFCBD5E1)
            )
        }
    }
}
