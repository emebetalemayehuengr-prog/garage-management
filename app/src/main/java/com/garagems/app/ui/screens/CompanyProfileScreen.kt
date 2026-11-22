package com.garagems.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.garagems.app.data.local.CompanyProfileEntity
import com.garagems.app.viewmodel.GarageViewModel

@Composable
fun CompanyProfileScreen(
    viewModel: GarageViewModel
) {
    val savedProfile by viewModel.companyProfile.collectAsStateWithLifecycle()

    var companyName by remember { mutableStateOf("") }
    var ownerManagerName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var taxNumber by remember { mutableStateOf("") }
    var registrationNumber by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var bankInformation by remember { mutableStateOf("") }
    var invoiceFooter by remember { mutableStateOf("") }
    var logoUri by remember { mutableStateOf("") }
    var stampUri by remember { mutableStateOf("") }

    LaunchedEffect(savedProfile) {
        savedProfile?.let { p ->
            companyName = p.companyName
            ownerManagerName = p.ownerManagerName
            phone = p.phone
            email = p.email
            taxNumber = p.taxNumber
            registrationNumber = p.registrationNumber
            address = p.address
            bankInformation = p.bankInformation
            invoiceFooter = p.invoiceFooter
            logoUri = p.logoUri
            stampUri = p.stampUri
        }
    }

    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) logoUri = uri.toString()
    }
    val stampPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) stampUri = uri.toString()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Details saved here are automatically used on invoices, receipts, and printed job cards.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BrandingImageCard(
                    title = "Company Logo",
                    uri = logoUri,
                    placeholderIcon = Icons.Rounded.Business,
                    onPick = { logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.weight(1f)
                )
                BrandingImageCard(
                    title = "Official Stamp",
                    uri = stampUri,
                    placeholderIcon = Icons.Rounded.Verified,
                    onPick = { stampPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(value = companyName, onValueChange = { companyName = it }, label = { Text("Garage / Company Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = ownerManagerName, onValueChange = { ownerManagerName = it }, label = { Text("Owner / Manager Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone Number *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = taxNumber, onValueChange = { taxNumber = it }, label = { Text("Tax / VAT Number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = registrationNumber, onValueChange = { registrationNumber = it }, label = { Text("Registration / License Number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Garage Address *") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = bankInformation, onValueChange = { bankInformation = it }, label = { Text("Bank / Payment Information") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = invoiceFooter, onValueChange = { invoiceFooter = it }, label = { Text("Invoice Footer Message") }, minLines = 2, modifier = Modifier.fillMaxWidth())

                    Button(
                        onClick = {
                            if (companyName.isBlank()) {
                                viewModel.notify("Company name is required")
                            } else {
                                viewModel.saveCompanyProfile(
                                    CompanyProfileEntity(
                                        id = 1,
                                        companyName = companyName.trim(),
                                        ownerManagerName = ownerManagerName.trim(),
                                        phone = phone.trim(),
                                        email = email.trim(),
                                        taxNumber = taxNumber.trim(),
                                        registrationNumber = registrationNumber.trim(),
                                        address = address.trim(),
                                        bankInformation = bankInformation.trim(),
                                        invoiceFooter = invoiceFooter.trim(),
                                        logoUri = logoUri,
                                        stampUri = stampUri
                                    )
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("save_company_profile_button")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Save Profile")
                    }
                }
            }
        }
    }
}

@Composable
private fun BrandingImageCard(
    title: String,
    uri: String,
    placeholderIcon: androidx.compose.ui.graphics.vector.ImageVector,
    onPick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = MaterialTheme.shapes.large,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                if (uri.isNotBlank()) {
                    AsyncImage(
                        model = uri,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(placeholderIcon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(30.dp))
                }
            }
            OutlinedButton(onClick = onPick, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (uri.isBlank()) "Upload" else "Change", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}
