package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.HistoryEntity
import com.example.ui.theme.MyApplicationTheme
import com.example.utils.ExportUtils
import com.example.utils.QrGeneratorUtils
import com.example.viewmodel.QrViewModel
import com.example.viewmodel.QrViewModelFactory
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val viewModel: QrViewModel = viewModel(
                factory = QrViewModelFactory(application)
            )

            MyApplicationTheme(darkTheme = viewModel.isDarkTheme) {
                Scaffold(
                    modifier = Modifier.fillMaxSize().testTag("main_scaffold"),
                    contentWindowInsets = WindowInsets.safeDrawing
                ) { innerPadding ->
                    SmartQrScreen(
                        viewModel = viewModel,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

@Composable
fun SmartQrScreen(viewModel: QrViewModel, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    // Observe QR History from Room DB
    val historyList by viewModel.qrHistory.collectAsState()

    // Determine tablet orientation / side-by-side mode
    val configuration = LocalConfiguration.current
    val isTablet = configuration.screenWidthDp >= 720

    // Gradient Background depending on theme
    val bgBrush = if (viewModel.isDarkTheme) {
        Brush.verticalGradient(
            colors = listOf(Color(0xFF0A0A0A), Color(0xFF0A0A0A))
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(Color(0xFFFAFAFA), Color(0xFFFAFAFA))
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(brush = bgBrush)
            .verticalScroll(scrollState)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
        ) {
            // 1. HEADER SECTION (Identity & Mode Switch)
            HeaderSection(
                isDark = viewModel.isDarkTheme,
                onToggleTheme = { viewModel.toggleTheme() },
                onReset = {
                    viewModel.resetAllFields()
                    Toast.makeText(context, "Fields reset successfully", Toast.LENGTH_SHORT).show()
                }
            )

            Spacer(modifier = Modifier.height(20.dp))

            // 2. HERO HIGHLIGHT
            HeroSection()

            Spacer(modifier = Modifier.height(24.dp))

            // 3. MAIN WORKPLACE WORKFLOW (Dual Pane or Stacked)
            if (isTablet) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    // LEFT COLUMN: Generator selections and customization options
                    Column(modifier = Modifier.weight(1.2f)) {
                        TypeTabsSelector(
                            activeType = viewModel.activeTab,
                            onTabSelected = { viewModel.selectTab(it) }
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        FormInputsContainer(viewModel = viewModel)

                        Spacer(modifier = Modifier.height(20.dp))

                        CustomizerPanel(viewModel = viewModel)
                    }

                    // RIGHT COLUMN: Preview and Export parameters (Moves as sticky pane)
                    Column(modifier = Modifier.weight(0.8f)) {
                        QrPreviewPanel(viewModel = viewModel)

                        Spacer(modifier = Modifier.height(24.dp))

                        HistoryPanel(
                            historyList = historyList,
                            onLoadHistory = { viewModel.loadFromHistory(it) },
                            onClearHistory = { viewModel.clearAllHistory() }
                        )
                    }
                }
            } else {
                // Stacked format for modern smartphones
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    TypeTabsSelector(
                        activeType = viewModel.activeTab,
                        onTabSelected = { viewModel.selectTab(it) }
                    )

                    FormInputsContainer(viewModel = viewModel)

                    CustomizerPanel(viewModel = viewModel)

                    QrPreviewPanel(viewModel = viewModel)

                    HistoryPanel(
                        historyList = historyList,
                        onLoadHistory = { viewModel.loadFromHistory(it) },
                        onClearHistory = { viewModel.clearAllHistory() }
                    )
                }
            }

            Spacer(modifier = Modifier.height(48.dp))

            // 4. FOOTER
            FooterSection()
        }
    }
}

@Composable
fun HeaderSection(isDark: Boolean, onToggleTheme: () -> Unit, onReset: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // EDITORIAL BRAND IDENTITY
        Column {
            Text(
                text = "SMART QR",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.5.sp,
                color = Color(0xFF3B82F6)
            )
            Text(
                text = "Studio.",
                fontSize = 22.sp,
                fontWeight = FontWeight.Light,
                letterSpacing = (-0.5).sp,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onReset,
                modifier = Modifier.testTag("reset_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Reset Form Fields",
                    tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f)
                )
            }

            IconButton(
                onClick = onToggleTheme,
                modifier = Modifier
                    .testTag("theme_toggle")
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.5f))
            ) {
                Icon(
                    imageVector = if (isDark) Icons.Default.LightMode else Icons.Default.DarkMode,
                    contentDescription = "Toggle Theme Selection",
                    tint = if (isDark) Color(0xFFFBBF24) else Color(0xFF475569)
                )
            }
        }
    }
}

@Composable
fun HeroSection() {
    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "Generate beautiful QR codes instantly.",
            fontSize = 32.sp,
            lineHeight = 40.sp,
            fontWeight = FontWeight.Black,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Fully customizable, production-ready, client-side studio. Adjust colors, margin padding, error levels and export in PNG or pure SVG vectors offline.",
            fontSize = 14.sp,
            lineHeight = 22.sp,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
        )
    }
}

@Composable
fun TypeTabsSelector(activeType: String, onTabSelected: (String) -> Unit) {
    val types = listOf(
        Pair("TEXT", Icons.Default.Create),
        Pair("URL", Icons.Default.Link),
        Pair("WIFI", Icons.Default.Wifi),
        Pair("EMAIL", Icons.Default.Email),
        Pair("PHONE", Icons.Default.Phone),
        Pair("WHATSAPP", Icons.Default.Send),
        Pair("CONTACT", Icons.Default.AccountBox)
    )

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "I. SELECT DESTINATION TYPE",
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 2.sp,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f),
            modifier = Modifier.padding(bottom = 8.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            types.forEach { (type, icon) ->
                val isSelected = activeType == type
                Button(
                    onClick = { onTabSelected(type) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSelected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                        contentColor = if (isSelected) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    ),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, if (isSelected) Color.Transparent else MaterialTheme.colorScheme.outline),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("tab_$type")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(14.dp))
                        Text(text = type, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
fun FormInputsContainer(viewModel: QrViewModel) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = "II. DESTINATION PARAMETERS",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f),
                modifier = Modifier.padding(bottom = 12.dp)
            )

            AnimatedContent(
                targetState = viewModel.activeTab,
                transitionSpec = {
                    fadeIn(animationSpec = tween(150)) togetherWith fadeOut(animationSpec = tween(150))
                },
                label = "InputsFormSwitch"
            ) { targetType ->
                when (targetType) {
                    "TEXT" -> {
                        ValidatedInputField(
                            value = viewModel.textInput,
                            onValueChange = {
                                viewModel.textInput = it
                                viewModel.triggerQrRebuild()
                            },
                            label = "Raw Text Content",
                            placeholder = "Enter custom message / code",
                            error = viewModel.validationErrors["text"],
                            testTag = "input_text"
                        )
                    }
                    "URL" -> {
                        ValidatedInputField(
                            value = viewModel.urlInput,
                            onValueChange = {
                                viewModel.urlInput = it
                                viewModel.triggerQrRebuild()
                            },
                            label = "URL Destination",
                            placeholder = "https://example.com/dest",
                            error = viewModel.validationErrors["url"],
                            testTag = "input_url"
                        )
                    }
                    "EMAIL" -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            ValidatedInputField(
                                value = viewModel.emailInput,
                                onValueChange = {
                                    viewModel.emailInput = it
                                    viewModel.triggerQrRebuild()
                                },
                                label = "Recipient Email",
                                placeholder = "hello@smartqr.studio",
                                error = viewModel.validationErrors["email"],
                                testTag = "input_email"
                            )
                            ValidatedInputField(
                                value = viewModel.emailSubject,
                                onValueChange = {
                                    viewModel.emailSubject = it
                                    viewModel.triggerQrRebuild()
                                },
                                label = "Subject Address (Optional)",
                                placeholder = "Client Feedback Summary"
                            )
                            ValidatedInputField(
                                value = viewModel.emailBody,
                                onValueChange = {
                                    viewModel.emailBody = it
                                    viewModel.triggerQrRebuild()
                                },
                                label = "Body Message (Optional)",
                                placeholder = "Greetings team!",
                                singleLine = false
                            )
                        }
                    }
                    "PHONE" -> {
                        ValidatedInputField(
                            value = viewModel.phoneInput,
                            onValueChange = {
                                viewModel.phoneInput = it
                                viewModel.triggerQrRebuild()
                            },
                            label = "Phone Number",
                            placeholder = "+1234567890",
                            keyboardType = KeyboardType.Phone,
                            error = viewModel.validationErrors["phone"],
                            testTag = "input_phone"
                        )
                    }
                    "WHATSAPP" -> {
                        ValidatedInputField(
                            value = viewModel.whatsappInput,
                            onValueChange = {
                                viewModel.whatsappInput = it
                                viewModel.triggerQrRebuild()
                            },
                            label = "WhatsApp Number (With Country Code)",
                            placeholder = "234567890 (no plus sign)",
                            keyboardType = KeyboardType.Phone,
                            error = viewModel.validationErrors["whatsapp"],
                            testTag = "input_whatsapp"
                        )
                    }
                    "WIFI" -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            ValidatedInputField(
                                value = viewModel.wifiSsid,
                                onValueChange = {
                                    viewModel.wifiSsid = it
                                    viewModel.triggerQrRebuild()
                                },
                                label = "WiFi SSID / Name",
                                placeholder = "My Home Network",
                                error = viewModel.validationErrors["wifi_ssid"],
                                testTag = "input_wifi_ssid"
                            )
                            ValidatedInputField(
                                value = viewModel.wifiPassword,
                                onValueChange = {
                                    viewModel.wifiPassword = it
                                    viewModel.triggerQrRebuild()
                                },
                                label = "Network Password (leave blank if Open)",
                                placeholder = "SecuredPasswordX12",
                                keyboardType = KeyboardType.Password,
                                testTag = "input_wifi_pass"
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Security Type: ",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                                )
                                listOf("WPA", "WEP", "nopass").forEach { enc ->
                                    val isCurrent = viewModel.wifiEncryption == enc
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.clickable {
                                            viewModel.wifiEncryption = enc
                                            viewModel.triggerQrRebuild()
                                        }
                                    ) {
                                        RadioButton(
                                            selected = isCurrent,
                                            onClick = {
                                                viewModel.wifiEncryption = enc
                                                viewModel.triggerQrRebuild()
                                            }
                                        )
                                        Text(text = if (enc == "nopass") "None" else enc, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                    "CONTACT" -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            ValidatedInputField(
                                value = viewModel.contactName,
                                onValueChange = {
                                    viewModel.contactName = it
                                    viewModel.triggerQrRebuild()
                                },
                                label = "Full Name",
                                placeholder = "John Doe",
                                error = viewModel.validationErrors["c_name"],
                                testTag = "input_contact_name"
                            )
                            ValidatedInputField(
                                value = viewModel.contactPhone,
                                onValueChange = {
                                    viewModel.contactPhone = it
                                    viewModel.triggerQrRebuild()
                                },
                                label = "Telephone Contact",
                                placeholder = "+1999222444",
                                keyboardType = KeyboardType.Phone
                            )
                            ValidatedInputField(
                                value = viewModel.contactEmail,
                                onValueChange = {
                                    viewModel.contactEmail = it
                                    viewModel.triggerQrRebuild()
                                },
                                label = "Work Email",
                                placeholder = "johndoe@work.com",
                                keyboardType = KeyboardType.Email
                            )
                            ValidatedInputField(
                                value = viewModel.contactWebsite,
                                onValueChange = {
                                    viewModel.contactWebsite = it
                                    viewModel.triggerQrRebuild()
                                },
                                label = "Business Website",
                                placeholder = "www.johndoe.corp"
                            )
                            ValidatedInputField(
                                value = viewModel.contactOrg,
                                onValueChange = {
                                    viewModel.contactOrg = it
                                    viewModel.triggerQrRebuild()
                                },
                                label = "Organization Name",
                                placeholder = "Doe Creative Ltd"
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ValidatedInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
    error: String? = null,
    testTag: String = ""
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            modifier = Modifier.padding(bottom = 4.dp)
        )

        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text(text = placeholder, fontSize = 13.sp) },
            singleLine = singleLine,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            shape = RoundedCornerShape(12.dp),
            isError = error != null,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                errorContainerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.2f),
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline
            ),
            modifier = Modifier
                .fillMaxWidth()
                .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
        )

        error?.let {
            Text(
                text = it,
                color = MaterialTheme.colorScheme.error,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
fun CustomizerPanel(viewModel: QrViewModel) {
    // Beautiful list of premium palette options to choose in one tap
    val palettes = listOf(
        Pair("Midnight Black", Pair("#000000", "#FFFFFF")),
        Pair("Vibrant Indigo", Pair("#6366F1", "#FFFFFF")),
        Pair("Ocean Royal", Pair("#2563EB", "#F1F5F9")),
        Pair("Deep Velvet", Pair("#312E81", "#EEF2F6")),
        Pair("Emerald Tech", Pair("#047857", "#ECFDF5")),
        Pair("Amber Sunset", Pair("#D97706", "#FFFBEB"))
    )

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "III. VISUAL GRAPHIC STYLING",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f)
            )

            // Dynamic palettes Selector (Stripe-like)
            Column {
                Text(
                    text = "Aesthetic Palettes",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.60f)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    palettes.forEach { (name, colors) ->
                        val (fg, bg) = colors
                        val isSelected = viewModel.fgColorHex.uppercase() == fg.uppercase() && viewModel.bgColorHex.uppercase() == bg.uppercase()
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else Color.Transparent)
                                .border(
                                    1.dp,
                                    if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable {
                                    viewModel.updateDesignParameters(fg = fg, bg = bg)
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            // Two mini color dots in card
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(Color(android.graphics.Color.parseColor(fg)))
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(Color(android.graphics.Color.parseColor(bg)))
                                    .border(0.5.dp, Color.Gray, CircleShape)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = name, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // Custom hex inputs side-by-side
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "Foreground Hex", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = viewModel.fgColorHex,
                        onValueChange = {
                            viewModel.updateDesignParameters(fg = it)
                        },
                        singleLine = true,
                        placeholder = { Text("#000000") },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "Background Hex", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = viewModel.bgColorHex,
                        onValueChange = {
                            viewModel.updateDesignParameters(bg = it)
                        },
                        singleLine = true,
                        placeholder = { Text("#FFFFFF") },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Margin and Size configurations
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(text = "Embed Quiet Zone Margin", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text(text = "Adds solid safe padding around QR", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                }
                Switch(
                    checked = viewModel.marginEnabled,
                    onCheckedChange = { viewModel.updateDesignParameters(margin = it) },
                    modifier = Modifier.testTag("margin_switch")
                )
            }

            Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))

            // Sizes
            Column {
                Text(
                    text = "Resolution Export Size",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(128, 256, 512).forEach { size ->
                        val isMatched = viewModel.qrSize == size
                        Button(
                            onClick = { viewModel.updateDesignParameters(size = size) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isMatched) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                contentColor = if (isMatched) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            ),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (isMatched) Color.Transparent else MaterialTheme.colorScheme.outline),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(text = "${size}px", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Error correction chip row
            Column {
                Text(
                    text = "Error Correction Capability Level",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.60f),
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("L", "M", "Q", "H").forEach { level ->
                        val isMatched = viewModel.errorCorrectionLevel.uppercase() == level.uppercase()
                        val expl = when (level) {
                            "L" -> "L (Low ~7%)"
                            "M" -> "M (Medium ~15%)"
                            "Q" -> "Q (Quartile ~25%)"
                            "H" -> "H (High ~30%)"
                            else -> level
                        }
                        Button(
                            onClick = { viewModel.updateDesignParameters(ecl = level) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isMatched) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                contentColor = if (isMatched) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            ),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (isMatched) Color.Transparent else MaterialTheme.colorScheme.outline),
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                        ) {
                            Text(text = expl, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QrPreviewPanel(viewModel: QrViewModel) {
    val context = LocalContext.current

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f)
        ),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "IV. LIVE GENERATOR PREVIEW",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f)
            )

            // Bitmap display card inside with gorgeous tech gradient backdrop radiating glow
            Box(
                modifier = Modifier
                    .size(280.dp)
                    .drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0x3B3B82F6), Color.Transparent),
                                center = center,
                                radius = size.width / 1.5f
                            ),
                            radius = size.width / 1.5f,
                            center = center
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(240.dp)
                        .clip(RoundedCornerShape(32.dp))
                        .background(Color.White)
                        .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(32.dp))
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val bitmap = viewModel.livePreviewBitmap
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = "Dynamic Smart QR Code Live Output",
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("qr_code_image")
                        )
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.5.dp)
                            Text(
                                text = "Awaiting correct details...",
                                fontSize = 11.sp,
                                color = Color.Gray,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }

            // Quick Data Meta Details & Smart Contrast/Payload Analyzer
            if (viewModel.livePreviewBitmap != null) {
                // Determine color luminance to advise contrast or inverted styles
                val fgLum = try {
                    val color = android.graphics.Color.parseColor(viewModel.fgColorHex)
                    0.299 * (android.graphics.Color.red(color) / 255.0) +
                    0.587 * (android.graphics.Color.green(color) / 255.0) +
                    0.114 * (android.graphics.Color.blue(color) / 255.0)
                } catch (e: Exception) { 0.0 }

                val bgLum = try {
                    val color = android.graphics.Color.parseColor(viewModel.bgColorHex)
                    0.299 * (android.graphics.Color.red(color) / 255.0) +
                    0.587 * (android.graphics.Color.green(color) / 255.0) +
                    0.114 * (android.graphics.Color.blue(color) / 255.0)
                } catch (e: Exception) { 1.0 }

                val isInverted = bgLum < fgLum
                val contrastRatio = if (bgLum > fgLum) {
                    (bgLum + 0.05) / (fgLum + 0.05)
                } else {
                    (fgLum + 0.05) / (bgLum + 0.05)
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // 1. SCANNABLE PAYLOAD SUMMARY
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.5f))
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                            .padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "SCANNER RESOLVES TO:",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.5.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = when (viewModel.activeTab) {
                                "TEXT" -> "\"${viewModel.textInput}\""
                                "URL" -> viewModel.currentRawContent
                                "EMAIL" -> "Email to: ${viewModel.emailInput}"
                                "PHONE" -> "Call: ${viewModel.phoneInput}"
                                "WHATSAPP" -> "WhatsApp: ${viewModel.whatsappInput}"
                                "WIFI" -> "Wi-Fi: \"${viewModel.wifiSsid}\""
                                "CONTACT" -> "Contact: \"${viewModel.contactName}\""
                                else -> viewModel.currentRawContent
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f)
                        )
                    }

                    if (isInverted) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFFEF3C7).copy(alpha = 0.15f))
                                .border(1.dp, Color(0xFFD97706).copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = "Warning",
                                tint = Color(0xFFF59E0B),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Light-on-dark QR code. Some basic scanner apps fail to read inverted QR codes. For 100% compatibility, use a dark code on light background.",
                                fontSize = 10.sp,
                                lineHeight = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFFFBBF24),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else if (contrastRatio < 2.5) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFFEE2E2).copy(alpha = 0.15f))
                                .border(1.dp, Color(0xFFEF4444).copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = "Error",
                                tint = Color(0xFFEF4444),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Low contrast detected! Adjust your palette colors to ensure standard phone cameras can resolve and read the QR code.",
                                fontSize = 10.sp,
                                lineHeight = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFFFCA5A5),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Text(
                        text = "Encoding: UTF-8 • Size: ${viewModel.currentRawContent.length} bytes",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                        fontFamily = FontFamily.Monospace
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFEF4444).copy(alpha = 0.1f))
                        .border(1.dp, Color(0xFFEF4444).copy(alpha = 0.2f), RoundedCornerShape(10.dp))
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = "Warning",
                        tint = Color(0xFFEF4444),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Validation Error: Complete the inputs first",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFCA5A5)
                    )
                }
            }

            // ACTION BUTTONS IN STACK
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Copy text contents
                    Button(
                        onClick = {
                            if (viewModel.currentRawContent.isNotEmpty()) {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val clip = ClipData.newPlainText("QR content", viewModel.currentRawContent)
                                clipboard.setPrimaryClip(clip)
                                Toast.makeText(context, "Content copied to clipboard", Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("copy_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(imageVector = Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(text = "Copy Data", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    // Share QR
                    Button(
                        onClick = {
                            val bmp = viewModel.livePreviewBitmap
                            if (bmp != null) {
                                ExportUtils.shareQrCode(context, bmp, "Smart QR Code")
                            } else {
                                Toast.makeText(context, "Please generate a valid QR code first", Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("share_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(text = "Share QR", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Download png and svg row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // PNG download
                    Button(
                        onClick = {
                            val bmp = viewModel.livePreviewBitmap
                            if (bmp != null) {
                                val ok = ExportUtils.saveBitmapToGallery(context, bmp, "QR_Export")
                                if (ok) {
                                    Toast.makeText(context, "Successfully exported QR as PNG to Gallery!", Toast.LENGTH_LONG).show()
                                } else {
                                    Toast.makeText(context, "Failed to export PNG.", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("download_png")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(text = "Export PNG", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    // SVG download
                    Button(
                        onClick = {
                            if (viewModel.currentRawContent.isNotEmpty()) {
                                val svgStr = ExportUtils.generateQrSvgString(
                                    content = viewModel.currentRawContent,
                                    errorCorrection = viewModel.errorCorrectionLevel,
                                    margin = viewModel.marginEnabled,
                                    fgColorHex = viewModel.fgColorHex,
                                    bgColorHex = viewModel.bgColorHex
                                )
                                val ok = ExportUtils.saveSvgToGallery(context, svgStr, "QR_Vector_Export")
                                if (ok) {
                                    Toast.makeText(context, "Vector SVG saved successfully to your Downloads directory!", Toast.LENGTH_LONG).show()
                                } else {
                                    Toast.makeText(context, "Failed to save SVG.", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("download_svg")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(text = "Export SVG", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Keep log button (Save to History)
                OutlinedButton(
                    onClick = {
                        if (viewModel.validationErrors.isEmpty() && viewModel.currentRawContent.trim().isNotEmpty()) {
                            viewModel.saveToHistory()
                            Toast.makeText(context, "Successfully saved config in local History log!", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "Review input validation errors first.", Toast.LENGTH_SHORT).show()
                        }
                    },
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_history_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Star, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(text = "Save Configuration to History Log", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun HistoryPanel(
    historyList: List<HistoryEntity>,
    onLoadHistory: (HistoryEntity) -> Unit,
    onClearHistory: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth().testTag("history_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "V. ARCHIVES & HISTORY",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f)
                )

                if (historyList.isNotEmpty()) {
                    TextButton(onClick = onClearHistory) {
                        Text(
                            text = "Clear All",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            if (historyList.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No history items recorded yet. Generate a QR code and tap 'Save to History' log above.",
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }
            } else {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    historyList.take(10).forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .border(0.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                                .clickable { onLoadHistory(item) }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // Dynamic background badge based on type
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val icon = when (item.type) {
                                        "TEXT" -> Icons.Default.Create
                                        "URL" -> Icons.Default.Link
                                        "WIFI" -> Icons.Default.Wifi
                                        "EMAIL" -> Icons.Default.Email
                                        "PHONE" -> Icons.Default.Phone
                                        "WHATSAPP" -> Icons.Default.Send
                                        else -> Icons.Default.AccountBox
                                    }
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }

                                Column {
                                    Text(
                                        text = item.title,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Correction level: ${item.errorCorrection.uppercase()} · ${item.size}px",
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                    )
                                }
                            }

                            Icon(
                                imageVector = Icons.Default.ArrowForward,
                                contentDescription = "Load Log configuration",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FooterSection() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Secure Connection",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
            )
            Box(modifier = Modifier.size(4.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)))
            Text(
                text = "100% Offline Generator",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
            )
        }
        Text(
            text = "Smart QR Studio © 2026. Designed with precision.",
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
            textAlign = TextAlign.Center
        )
    }
}
