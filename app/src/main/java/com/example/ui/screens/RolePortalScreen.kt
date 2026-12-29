package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.DeliveryStaff
import com.example.ui.components.DropletLogoBadge
import com.example.ui.components.StatusPill
import com.example.ui.theme.DisplayFontFamily
import kotlinx.coroutines.launch

@Composable
fun RolePortalScreen(
    hasAdminPasscode: Boolean,
    isAdminAccount: Boolean,
    savedCustomerName: String,
    savedCustomerPhone: String,
    staffList: List<DeliveryStaff>,
    onCustomerLogin: (name: String, phone: String) -> Unit,
    onVerifyDeliveryPin: (staff: DeliveryStaff, pin: String) -> Boolean,
    onDeliveryUnlocked: (staffId: String) -> Unit,
    onSetupAdminPasscode: suspend (passcode: String) -> Result<Unit>,
    onVerifyAdminPasscode: suspend (passcode: String) -> Boolean,
    onAdminUnlocked: () -> Unit,
    onSignOut: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Customer, 1 = Delivery Boy, 2 = Admin

    // Customer Mobile fields (NO OTP required)
    var custName by remember(savedCustomerName) { mutableStateOf(savedCustomerName) }
    var custPhone by remember(savedCustomerPhone) { mutableStateOf(savedCustomerPhone) }
    var custError by remember { mutableStateOf<String?>(null) }

    // Delivery Boy PIN fields
    var selectedStaffId by remember(staffList) { mutableStateOf(staffList.firstOrNull()?.id.orEmpty()) }
    var staffPin by remember { mutableStateOf("") }
    var staffError by remember { mutableStateOf<String?>(null) }

    // Admin Passcode fields (device-private salted SHA-256)
    var adminPass by remember { mutableStateOf("") }
    var adminConfirm by remember { mutableStateOf("") }
    var showPass by remember { mutableStateOf(false) }
    var adminError by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_droplet_banner),
                    contentDescription = stringResource(R.string.cd_hero_banner),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF002B55).copy(alpha = 0.5f),
                                    Color.Transparent,
                                    MaterialTheme.colorScheme.background
                                )
                            )
                        )
                )
                IconButton(
                    onClick = onSignOut,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 40.dp, end = 12.dp)
                        .testTag("portal_sign_out")
                ) {
                    Surface(shape = RoundedCornerShape(50), color = Color.Black.copy(alpha = 0.3f)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = stringResource(R.string.action_sign_out),
                            tint = Color.White,
                            modifier = Modifier.padding(8.dp).size(20.dp)
                        )
                    }
                }
            }

            DropletLogoBadge(size = 76.dp, modifier = Modifier.offset(y = (-38).dp))

            Column(
                modifier = Modifier
                    .offset(y = (-24).dp)
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineLarge.copy(fontFamily = DisplayFontFamily),
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stringResource(R.string.brand_company),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        shape = SegmentedButtonDefaults.itemShape(0, 3),
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        modifier = Modifier.testTag("portal_tab_customer")
                    ) {
                        Text("ग्राहक", maxLines = 1)
                    }
                    SegmentedButton(
                        shape = SegmentedButtonDefaults.itemShape(1, 3),
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        modifier = Modifier.testTag("portal_tab_delivery")
                    ) {
                        Text("डिलीवरी", maxLines = 1)
                    }
                    SegmentedButton(
                        shape = SegmentedButtonDefaults.itemShape(2, 3),
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        modifier = Modifier.testTag("portal_tab_admin")
                    ) {
                        Text("एडमिन", maxLines = 1)
                    }
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    when (selectedTab) {
                        0 -> {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Text("ग्राहक लॉग इन (बिना OTP)", style = MaterialTheme.typography.titleMedium)
                                }
                                StatusPill(
                                    label = "कोई OTP नहीं • नाम और मोबाइल नंबर सहेजा जाएगा",
                                    backgroundColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                OutlinedTextField(
                                    value = custName,
                                    onValueChange = { custName = it; custError = null },
                                    label = { Text("आपका पूरा नाम") },
                                    leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("customer_name_input")
                                )
                                OutlinedTextField(
                                    value = custPhone,
                                    onValueChange = { custPhone = it.filter(Char::isDigit).take(10); custError = null },
                                    label = { Text("10-अंक मोबाइल नंबर") },
                                    leadingIcon = { Icon(Icons.Rounded.PhoneAndroid, contentDescription = null) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("customer_phone_input")
                                )
                                custError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelMedium) }
                                Button(
                                    onClick = {
                                        val cleanName = custName.trim()
                                        val cleanPhone = custPhone.trim()
                                        when {
                                            cleanName.length < 2 -> custError = "कृपया सही नाम दर्ज करें (कम से कम 2 अक्षर)।"
                                            cleanPhone.length != 10 -> custError = "कृपया सही 10-अंक का मोबाइल नंबर दर्ज करें।"
                                            else -> onCustomerLogin(cleanName, cleanPhone)
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("customer_continue_button")
                                ) {
                                    Text("आगे बढ़ें", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                }
                            }
                        }

                        1 -> {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Rounded.LocalShipping, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Text("डिलीवरी बॉय प्रवेश (PIN)", style = MaterialTheme.typography.titleMedium)
                                }
                                if (!isAdminAccount) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.errorContainer,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "सुरक्षा के लिए, डिलीवरी ऑर्डर खोलने हेतु पहले एडमिन Google खाते से डिवाइस लिंक करें।",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }
                                } else if (staffList.isEmpty()) {
                                    Text(
                                        text = "अभी कोई डिलीवरी स्टाफ जोड़ा नहीं गया है। पहले 'एडमिन' डैशबोर्ड → 'डिलीवरी' → 'स्टाफ व कैश' में 4-अंक PIN के साथ स्टाफ जोड़ें।",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    Text("अपना नाम चुनें:", style = MaterialTheme.typography.labelLarge)
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(staffList, key = { it.id }) { staff ->
                                            FilterChip(
                                                selected = selectedStaffId == staff.id,
                                                onClick = { selectedStaffId = staff.id; staffError = null },
                                                label = { Text(staff.name) }
                                            )
                                        }
                                    }
                                    OutlinedTextField(
                                        value = staffPin,
                                        onValueChange = { staffPin = it.filter(Char::isDigit).take(4); staffError = null },
                                        label = { Text("4-अंक सुरक्षा PIN") },
                                        leadingIcon = { Icon(Icons.Rounded.Pin, contentDescription = null) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                        visualTransformation = PasswordVisualTransformation(),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("delivery_boy_pin_input")
                                    )
                                    staffError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelMedium) }
                                    Button(
                                        onClick = {
                                            val staff = staffList.firstOrNull { it.id == selectedStaffId }
                                            when {
                                                staff == null -> staffError = "कृपया अपना नाम चुनें।"
                                                staffPin.length != 4 -> staffError = "पूरे 4-अंक का PIN दर्ज करें।"
                                                onVerifyDeliveryPin(staff, staffPin) -> onDeliveryUnlocked(staff.id)
                                                else -> staffError = "गलत PIN! कृपया पुनः जांचें।"
                                            }
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("delivery_boy_unlock_button")
                                    ) {
                                        Text("मेरी डिलीवरी खोलें", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                    }
                                }
                            }
                        }

                        else -> {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Text(
                                        text = if (hasAdminPasscode) "एडमिन पासवर्ड लॉग इन" else "एडमिन पासवर्ड सेट करें",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                                Text(
                                    text = if (hasAdminPasscode)
                                        "केवल एडमिन के लिए — डैशबोर्ड खोलने हेतु अपना सुरक्षित पासवर्ड दर्ज करें।"
                                    else
                                        "सुरक्षा के लिए पासवर्ड कोड में हार्डकोड नहीं किया जाता। कृपया अपना निजी एडमिन पासवर्ड सेट करें (यह सुरक्षित हैश के रूप में सहेजा जाएगा)।",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (!isAdminAccount) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.errorContainer,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "नोट: यह डिवाइस एडमिन Google खाते से जुड़ा नहीं है। डेटा संपादन अधिकार केवल एडमिन खाते को प्राप्त हैं।",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = adminPass,
                                    onValueChange = { adminPass = it; adminError = null },
                                    label = { Text(if (hasAdminPasscode) "एडमिन पासवर्ड" else "नया एडमिन पासवर्ड") },
                                    leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                                    trailingIcon = {
                                        IconButton(onClick = { showPass = !showPass }) {
                                            Icon(
                                                imageVector = if (showPass) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                contentDescription = "पासवर्ड दिखाएं/छुपाएं"
                                            )
                                        }
                                    },
                                    visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("admin_password_input")
                                )
                                if (!hasAdminPasscode) {
                                    OutlinedTextField(
                                        value = adminConfirm,
                                        onValueChange = { adminConfirm = it; adminError = null },
                                        label = { Text("पासवर्ड दोबारा दर्ज करें") },
                                        leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                                        visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("admin_password_confirm")
                                    )
                                }
                                adminError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelMedium) }
                                Button(
                                    onClick = {
                                        scope.launch {
                                            if (!hasAdminPasscode) {
                                                if (adminPass.trim().length < 4) {
                                                    adminError = "पासवर्ड कम से कम 4 अक्षर/अंक का होना चाहिए।"
                                                } else if (adminPass.trim() != adminConfirm.trim()) {
                                                    adminError = "दोनों पासवर्ड एक समान नहीं हैं।"
                                                } else {
                                                    val res = onSetupAdminPasscode(adminPass)
                                                    res.fold(
                                                        onSuccess = { onAdminUnlocked() },
                                                        onFailure = { adminError = it.message ?: "पासवर्ड सहेजा नहीं जा सका।" }
                                                    )
                                                }
                                            } else {
                                                val ok = onVerifyAdminPasscode(adminPass)
                                                if (ok) onAdminUnlocked()
                                                else adminError = "गलत एडमिन पासवर्ड। पुनः प्रयास करें।"
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("admin_unlock_button")
                                ) {
                                    Text(
                                        text = if (hasAdminPasscode) "एडमिन डैशबोर्ड खोलें" else "पासवर्ड सहेजें और खोलें",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
