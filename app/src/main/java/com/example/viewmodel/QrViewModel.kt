package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.HistoryEntity
import com.example.data.QrDatabase
import com.example.data.QrRepository
import com.example.utils.QrGeneratorUtils
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class QrViewModel(application: Application) : AndroidViewModel(application) {

    private val database = QrDatabase.getDatabase(application)
    private val repository = QrRepository(database.historyDao)
    private val prefs = application.getSharedPreferences("smart_qr_prefs", Context.MODE_PRIVATE)

    // Observable QR History Flow
    val qrHistory: StateFlow<List<HistoryEntity>> = repository.allHistory
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Active Tab
    var activeTab by mutableStateOf(prefs.getString("last_tab", "TEXT") ?: "TEXT")
        private set

    // Form inputs
    var textInput by mutableStateOf(prefs.getString("input_text", "") ?: "")
    var urlInput by mutableStateOf(prefs.getString("input_url", "https://") ?: "https://")
    var emailInput by mutableStateOf(prefs.getString("input_email", "") ?: "")
    var emailSubject by mutableStateOf(prefs.getString("input_email_subject", "") ?: "")
    var emailBody by mutableStateOf(prefs.getString("input_email_body", "") ?: "")
    var phoneInput by mutableStateOf(prefs.getString("input_phone", "") ?: "")
    var whatsappInput by mutableStateOf(prefs.getString("input_whatsapp", "") ?: "")
    var wifiSsid by mutableStateOf(prefs.getString("input_wifi_ssid", "") ?: "")
    var wifiPassword by mutableStateOf(prefs.getString("input_wifi_pass", "") ?: "")
    var wifiEncryption by mutableStateOf(prefs.getString("input_wifi_enc", "WPA") ?: "WPA")
    
    // Contact fields
    var contactName by mutableStateOf(prefs.getString("input_c_name", "") ?: "")
    var contactPhone by mutableStateOf(prefs.getString("input_c_phone", "") ?: "")
    var contactEmail by mutableStateOf(prefs.getString("input_c_email", "") ?: "")
    var contactWebsite by mutableStateOf(prefs.getString("input_c_web", "") ?: "")
    var contactOrg by mutableStateOf(prefs.getString("input_c_org", "") ?: "")

    // Customizer Style parameters
    var qrSize by mutableStateOf(prefs.getInt("style_size", 256))
    var fgColorHex by mutableStateOf(prefs.getString("style_fg", "#000000") ?: "#000000")
    var bgColorHex by mutableStateOf(prefs.getString("style_bg", "#FFFFFF") ?: "#FFFFFF")
    var marginEnabled by mutableStateOf(prefs.getBoolean("style_margin", true))
    var errorCorrectionLevel by mutableStateOf(prefs.getString("style_ecl", "M") ?: "M")

    // Theme (Light = false, Dark = true, default is true/dark for luxury tech vibe)
    var isDarkTheme by mutableStateOf(prefs.getBoolean("theme_dark", true))
        private set

    // Validation Errors
    val validationErrors = mutableStateMapOf<String, String>()

    // Current formatted QR Code text string
    var currentRawContent by mutableStateOf("")
        private set

    // Live preview bitmap state
    var livePreviewBitmap by mutableStateOf<Bitmap?>(null)
        private set

    init {
        restoreLastSession()
        triggerQrRebuild()
    }

    private fun restoreLastSession() {
        // Automatically restore raw contents or build default
        currentRawContent = prefs.getString("last_raw_content", "Hello World") ?: "Hello World"
        if (textInput.isEmpty() && activeTab == "TEXT") {
            textInput = "Hello World"
        }
    }

    fun selectTab(tab: String) {
        activeTab = tab
        prefs.edit().putString("last_tab", tab).apply()
        validationErrors.clear()
        triggerQrRebuild()
    }

    fun toggleTheme() {
        isDarkTheme = !isDarkTheme
        prefs.edit().putBoolean("theme_dark", isDarkTheme).apply()
    }

    /**
     * Compute current QR string based on active tab and validate inputs
     */
    fun triggerQrRebuild() {
        validationErrors.clear()
        val content = when (activeTab) {
            "TEXT" -> {
                if (textInput.isBlank()) {
                    validationErrors["text"] = "Text cannot be empty"
                }
                textInput
            }
            "URL" -> {
                var url = urlInput.trim()
                if (url.isBlank() || url == "https://" || url == "http://") {
                    validationErrors["url"] = "Please enter a valid URL"
                } else {
                    if (!url.startsWith("http://", ignoreCase = true) && !url.startsWith("https://", ignoreCase = true)) {
                        url = "https://$url"
                    }
                }
                url
            }
            "EMAIL" -> {
                val email = emailInput.trim()
                if (email.isBlank()) {
                    validationErrors["email"] = "Email cannot be empty"
                } else if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                    validationErrors["email"] = "Invalid email format"
                }
                QrGeneratorUtils.formatEmail(email, emailSubject, emailBody)
            }
            "PHONE" -> {
                val phone = phoneInput.trim()
                if (phone.isBlank()) {
                    validationErrors["phone"] = "Phone number cannot be empty"
                } else if (phone.length < 5) {
                    validationErrors["phone"] = "Invalid phone number"
                }
                QrGeneratorUtils.formatPhone(phone)
            }
            "WHATSAPP" -> {
                val phone = whatsappInput.trim()
                if (phone.isBlank()) {
                    validationErrors["whatsapp"] = "Phone number cannot be empty"
                } else if (phone.length < 5) {
                    validationErrors["whatsapp"] = "Invalid phone number"
                }
                QrGeneratorUtils.formatWhatsApp(phone)
            }
            "WIFI" -> {
                val ssid = wifiSsid.trim()
                if (ssid.isBlank()) {
                    validationErrors["wifi_ssid"] = "SSID name cannot be empty"
                }
                QrGeneratorUtils.formatWifi(ssid, wifiPassword, wifiEncryption)
            }
            "CONTACT" -> {
                val name = contactName.trim()
                if (name.isBlank()) {
                    validationErrors["c_name"] = "Name cannot be empty"
                }
                QrGeneratorUtils.formatContact(
                    name = name,
                    phone = contactPhone,
                    email = contactEmail,
                    website = contactWebsite,
                    org = contactOrg
                )
            }
            else -> ""
        }

        currentRawContent = content

        // Dynamically rebuild the live bitmap
        rebuildBitmap()
        saveSessionPreferences()
    }

    private fun rebuildBitmap() {
        val hasValidationErrors = validationErrors.isNotEmpty()
        val isContentBlank = currentRawContent.trim().isEmpty() || 
            (activeTab == "URL" && (currentRawContent == "https://" || currentRawContent == "http://")) ||
            (activeTab == "EMAIL" && currentRawContent.substringBefore("?").removePrefix("mailto:").isBlank()) ||
            (activeTab == "PHONE" && currentRawContent == "tel:") ||
            (activeTab == "WHATSAPP" && currentRawContent == "https://wa.me/") ||
            (activeTab == "WIFI" && (wifiSsid.isBlank() || currentRawContent.contains("S:;"))) ||
            (activeTab == "CONTACT" && contactName.isBlank())

        if (!hasValidationErrors && !isContentBlank) {
            livePreviewBitmap = QrGeneratorUtils.generateQrCodeBitmap(
                content = currentRawContent,
                size = qrSize,
                fgColorHex = fgColorHex,
                bgColorHex = bgColorHex,
                errorCorrection = errorCorrectionLevel,
                margin = marginEnabled
            )
        } else {
            livePreviewBitmap = null
        }
    }

    // Triggered on design parameter changes (color, size, ECL, margin)
    fun updateDesignParameters(
        size: Int = qrSize,
        fg: String = fgColorHex,
        bg: String = bgColorHex,
        margin: Boolean = marginEnabled,
        ecl: String = errorCorrectionLevel
    ) {
        qrSize = size
        fgColorHex = fg
        bgColorHex = bg
        marginEnabled = margin
        errorCorrectionLevel = ecl

        rebuildBitmap()
        saveSessionPreferences()
    }

    private fun saveSessionPreferences() {
        prefs.edit().apply {
            putString("input_text", textInput)
            putString("input_url", urlInput)
            putString("input_email", emailInput)
            putString("input_email_subject", emailSubject)
            putString("input_email_body", emailBody)
            putString("input_phone", phoneInput)
            putString("input_whatsapp", whatsappInput)
            putString("input_wifi_ssid", wifiSsid)
            putString("input_wifi_pass", wifiPassword)
            putString("input_wifi_enc", wifiEncryption)
            putString("input_c_name", contactName)
            putString("input_c_phone", contactPhone)
            putString("input_c_email", contactEmail)
            putString("input_c_web", contactWebsite)
            putString("input_c_org", contactOrg)

            putInt("style_size", qrSize)
            putString("style_fg", fgColorHex)
            putString("style_bg", bgColorHex)
            putBoolean("style_margin", marginEnabled)
            putString("style_ecl", errorCorrectionLevel)

            putString("last_raw_content", currentRawContent)
        }.apply()
    }

    /**
     * Store the currently generated QR code configuration to local history database (limit 10)
     */
    fun saveToHistory() {
        if (validationErrors.isNotEmpty() || currentRawContent.trim().isEmpty()) {
            return
        }

        val title = when (activeTab) {
            "TEXT" -> if (textInput.length > 15) "Text: ${textInput.take(15)}..." else "Text: $textInput"
            "URL" -> {
                val cleanUrl = urlInput.removePrefix("https://").removePrefix("http://")
                if (cleanUrl.length > 15) "URL: ${cleanUrl.take(15)}..." else "URL: $cleanUrl"
            }
            "EMAIL" -> "Email: $emailInput"
            "PHONE" -> "Call: $phoneInput"
            "WHATSAPP" -> "WA: $whatsappInput"
            "WIFI" -> "WiFi Ssid: $wifiSsid"
            "CONTACT" -> "vCard: $contactName"
            else -> "QR Code"
        }

        val entity = HistoryEntity(
            title = title,
            type = activeTab,
            content = currentRawContent,
            fgColor = fgColorHex,
            bgColor = bgColorHex,
            size = qrSize,
            margin = marginEnabled,
            errorCorrection = errorCorrectionLevel
        )

        viewModelScope.launch {
            repository.addHistory(entity)
        }
    }

    /**
     * Restore previous generated configuration from History item
     */
    fun loadFromHistory(history: HistoryEntity) {
        activeTab = history.type
        currentRawContent = history.content
        qrSize = history.size
        fgColorHex = history.fgColor
        bgColorHex = history.bgColor
        marginEnabled = history.margin
        errorCorrectionLevel = history.errorCorrection

        // Decode contents back to form fields depending on type
        when (history.type) {
            "TEXT" -> textInput = history.content
            "URL" -> urlInput = history.content
            "EMAIL" -> {
                emailInput = history.content.extractEmailAddress()
                emailSubject = history.content.extractEmailSubject()
                emailBody = history.content.extractEmailBody()
            }
            "PHONE" -> phoneInput = history.content.removePrefix("tel:")
            "WHATSAPP" -> whatsappInput = history.content.removePrefix("https://wa.me/")
            "WIFI" -> {
                wifiSsid = history.content.extractWifiSsid()
                wifiPassword = history.content.extractWifiPassword()
                wifiEncryption = history.content.extractWifiEncryption()
            }
            "CONTACT" -> {
                contactName = history.content.extractVcardField("N:") ?: history.content.extractVcardField("FN:") ?: ""
                contactPhone = history.content.extractVcardField("TEL:") ?: ""
                contactEmail = history.content.extractVcardField("EMAIL:") ?: ""
                contactWebsite = history.content.extractVcardField("URL:") ?: ""
                contactOrg = history.content.extractVcardField("ORG:") ?: ""
            }
        }

        rebuildBitmap()
        saveSessionPreferences()
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            repository.clearHistory()
        }
    }

    fun resetAllFields() {
        textInput = ""
        urlInput = "https://"
        emailInput = ""
        emailSubject = ""
        emailBody = ""
        phoneInput = ""
        whatsappInput = ""
        wifiSsid = ""
        wifiPassword = ""
        wifiEncryption = "WPA"
        contactName = ""
        contactPhone = ""
        contactEmail = ""
        contactWebsite = ""
        contactOrg = ""

        validationErrors.clear()
        triggerQrRebuild()
    }

    private fun String.extractVcardField(fieldPrefix: String): String? {
        val lines = this.split("\n")
        val line = lines.firstOrNull { it.startsWith(fieldPrefix, ignoreCase = true) } ?: return null
        return line.substring(fieldPrefix.length).trim()
    }

    private fun String.extractEmailAddress(): String {
        if (!startsWith("mailto:", ignoreCase = true)) return ""
        val withoutPrefix = removePrefix("mailto:")
        return withoutPrefix.split("?").firstOrNull() ?: ""
    }

    private fun String.extractEmailSubject(): String {
        if (!contains("?")) return ""
        val query = substringAfter("?")
        val params = query.split("&")
        val subParam = params.firstOrNull { it.startsWith("subject=", ignoreCase = true) } ?: return ""
        return android.net.Uri.decode(subParam.substringAfter("="))
    }

    private fun String.extractEmailBody(): String {
        if (!contains("?")) return ""
        val query = substringAfter("?")
        val params = query.split("&")
        val bodyParam = params.firstOrNull { it.startsWith("body=", ignoreCase = true) } ?: return ""
        return android.net.Uri.decode(bodyParam.substringAfter("="))
    }

    private fun String.extractWifiSsid(): String {
        if (!startsWith("WIFI:", ignoreCase = true)) return ""
        val parts = removePrefix("WIFI:").split(";")
        val ssidPart = parts.firstOrNull { it.startsWith("S:", ignoreCase = true) } ?: return ""
        return ssidPart.substring(2)
    }

    private fun String.extractWifiPassword(): String {
        if (!startsWith("WIFI:", ignoreCase = true)) return ""
        val parts = removePrefix("WIFI:").split(";")
        val pPart = parts.firstOrNull { it.startsWith("P:", ignoreCase = true) } ?: return ""
        return pPart.substring(2)
    }

    private fun String.extractWifiEncryption(): String {
        if (!startsWith("WIFI:", ignoreCase = true)) return ""
        val parts = removePrefix("WIFI:").split(";")
        val tPart = parts.firstOrNull { it.startsWith("T:", ignoreCase = true) } ?: return "WPA"
        return tPart.substring(2)
    }
}

class QrViewModelFactory(private val application: Application) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(QrViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return QrViewModel(application) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
