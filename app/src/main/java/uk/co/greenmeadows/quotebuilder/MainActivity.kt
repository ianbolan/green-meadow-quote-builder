package uk.co.greenmeadows.quotebuilder

import android.content.Intent
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.NumberFormat
import java.util.Locale

private data class QuoteLine(val title: String, val detail: String, val price: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { QuoteBuilderScreen() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuoteBuilderScreen() {
    val context = LocalContext.current
    var customer by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var quoteRef by remember { mutableStateOf("GM-001") }
    var markup by remember { mutableStateOf("30") }
    var notes by remember { mutableStateOf("") }
    val lines = remember {
        mutableStateListOf(
            QuoteLine("uPVC window", "White casement • 1200 × 1200 mm", "650"),
            QuoteLine("Composite door", "Standard size • supply and fit", "1450"),
            QuoteLine("Conservatory roof", "Tile-effect roof • estimated per m²", "2700")
        )
    }
    val money = NumberFormat.getCurrencyInstance(Locale.UK)
    val base = lines.sumOf { it.price.toDoubleOrNull() ?: 0.0 }
    val percent = markup.toDoubleOrNull() ?: 0.0
    val total = base * (1.0 + percent / 100.0)

    val pdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(createQuotePdf(customer, phone, email, address, quoteRef, lines.toList(), markup, notes, total))
                }
                Toast.makeText(context, "PDF quotation saved.", Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                Toast.makeText(context, "Could not save PDF: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Color(0xFF24543B),
            secondary = Color(0xFFB58A45),
            background = Color(0xFFF5F6F2),
            surface = Color.White
        )
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text("GREEN MEADOWS", fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                            Text("HOME IMPROVEMENTS • QUOTE BUILDER", fontSize = 10.sp, letterSpacing = 1.sp)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color(0xFF173D2B),
                        titleContentColor = Color.White
                    )
                )
            },
            containerColor = Color(0xFFF5F6F2)
        ) { padding ->
            LazyColumn(
                modifier = Modifier.padding(padding).fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Column {
                        Text("Create a quotation", fontSize = 25.sp, fontWeight = FontWeight.Bold, color = Color(0xFF173D2B))
                        Text("A first working estimate builder. All prices can be edited.", color = Color.DarkGray, fontSize = 13.sp)
                    }
                }
                item {
                    SectionCard("CUSTOMER DETAILS") {
                        Field("Customer name", customer) { customer = it }
                        Field("Telephone", phone, keyboard = KeyboardType.Phone) { phone = it }
                        Field("Email", email, keyboard = KeyboardType.Email) { email = it }
                        Field("Installation address", address, singleLine = false) { address = it }
                        Field("Quote reference", quoteRef) { quoteRef = it }
                    }
                }
                item {
                    SectionCard("PRODUCTS & ESTIMATES") {
                        Text("Enter an estimated supply-and-fit price for each item (£). Measurements and prices are editable.", fontSize = 12.sp, color = Color.DarkGray)
                    }
                }
                itemsIndexed(lines) { index, line ->
                    Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = line.title,
                                onValueChange = { lines[index] = line.copy(title = it) },
                                label = { Text("Product") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = line.detail,
                                onValueChange = { lines[index] = line.copy(detail = it) },
                                label = { Text("Style / measurements") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = line.price,
                                    onValueChange = { lines[index] = line.copy(price = it) },
                                    label = { Text("Estimated price (£)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f),
                                    singleLine = true
                                )
                                TextButton(onClick = { lines.removeAt(index) }) { Text("Remove") }
                            }
                        }
                    }
                }
                item {
                    OutlinedButton(onClick = { lines.add(QuoteLine("New product", "Add style and measurements", "0")) }, modifier = Modifier.fillMaxWidth()) {
                        Text("+ Add another product")
                    }
                }
                item {
                    SectionCard("PRICING") {
                        Field("Markup / margin allowance (%)", markup, keyboard = KeyboardType.Decimal) { markup = it }
                        PriceRow("Product estimate subtotal", money.format(base))
                        PriceRow("Markup (${percent.toInt()}%)", money.format(total - base))
                        Divider()
                        PriceRow("ESTIMATED QUOTATION TOTAL", money.format(total), true)
                        Text("These are editable guide estimates, not SunTrade trade prices or a supplier quotation.", fontSize = 11.sp, color = Color.DarkGray)
                    }
                }
                item {
                    SectionCard("NOTES") {
                        Field("Additional notes / work details", notes, singleLine = false) { notes = it }
                    }
                }
                item {
                    Button(
                        onClick = { pdfLauncher.launch("Green-Meadows-${quoteRef.ifBlank { "Quote" }}.pdf") },
                        modifier = Modifier.fillMaxWidth().height(54.dp)
                    ) { Text("CREATE PROFESSIONAL PDF QUOTATION", fontWeight = FontWeight.Bold) }
                    Text("The PDF can be saved, printed or shared from your Android device.", fontSize = 11.sp, color = Color.DarkGray)
                }
                item {
                    Text("Prototype 0.1.0 • Final company logo and approved brand assets to be added when supplied.", fontSize = 10.sp, color = Color.Gray)
                }
            }
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Text(title, fontWeight = FontWeight.Bold, color = Color(0xFF24543B), letterSpacing = 1.sp, fontSize = 12.sp)
            content()
        }
    }
}

@Composable
private fun Field(
    label: String,
    value: String,
    keyboard: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
    onChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = singleLine,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard)
    )
}

@Composable
private fun PriceRow(label: String, value: String, bold: Boolean = false) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal, fontSize = if (bold) 15.sp else 13.sp)
        Text(value, fontWeight = FontWeight.Bold, color = Color(0xFF173D2B), fontSize = if (bold) 17.sp else 13.sp)
    }
}

private fun createQuotePdf(
    customer: String,
    phone: String,
    email: String,
    address: String,
    reference: String,
    lines: List<QuoteLine>,
    markup: String,
    notes: String,
    total: Double
): ByteArray {
    val document = PdfDocument()
    val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
    val page = document.startPage(pageInfo)
    val canvas = page.canvas
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    var y = 55f

    paint.color = android.graphics.Color.rgb(23, 61, 43)
    paint.textSize = 22f
    paint.typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
    canvas.drawText("GREEN MEADOWS", 40f, y, paint)
    y += 22f
    paint.textSize = 10f
    paint.typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.NORMAL)
    canvas.drawText("HOME IMPROVEMENTS", 40f, y, paint)
    y += 28f
    paint.color = android.graphics.Color.DKGRAY
    paint.textSize = 18f
    paint.typeface = android.graphics.Typeface.DEFAULT_BOLD
    canvas.drawText("QUOTATION", 40f, y, paint)
    y += 22f
    paint.textSize = 10f
    paint.typeface = android.graphics.Typeface.DEFAULT
    canvas.drawText("Quote reference: $reference", 40f, y, paint)
    y += 24f
    canvas.drawText("CUSTOMER", 40f, y, paint); y += 16f
    listOf("Name: $customer", "Telephone: $phone", "Email: $email", "Installation address: $address").forEach {
        canvas.drawText(it.take(95), 40f, y, paint); y += 15f
    }
    y += 14f
    paint.typeface = android.graphics.Typeface.DEFAULT_BOLD
    canvas.drawText("DESCRIPTION", 40f, y, paint)
    canvas.drawText("ESTIMATE", 480f, y, paint)
    y += 10f
    canvas.drawLine(40f, y, 555f, y, paint)
    y += 20f
    paint.typeface = android.graphics.Typeface.DEFAULT
    lines.forEach { line ->
        if (y > 700f) return@forEach
        paint.typeface = android.graphics.Typeface.DEFAULT_BOLD
        canvas.drawText(line.title.take(65), 40f, y, paint)
        canvas.drawText("£${line.price}", 480f, y, paint)
        y += 15f
        paint.typeface = android.graphics.Typeface.DEFAULT
        canvas.drawText(line.detail.take(85), 40f, y, paint)
        y += 22f
    }
    y += 8f
    canvas.drawLine(330f, y, 555f, y, paint); y += 22f
    paint.typeface = android.graphics.Typeface.DEFAULT_BOLD
    paint.textSize = 14f
    canvas.drawText("ESTIMATED TOTAL", 330f, y, paint)
    canvas.drawText("£${"%.2f".format(Locale.UK, total)}", 480f, y, paint)
    y += 28f
    paint.textSize = 10f
    paint.typeface = android.graphics.Typeface.DEFAULT
    canvas.drawText("Markup allowance: $markup%", 40f, y, paint); y += 18f
    if (notes.isNotBlank()) {
        canvas.drawText("Additional notes: ${notes.take(90)}", 40f, y, paint); y += 18f
    }
    y += 12f
    canvas.drawText("This is an estimate based on the details supplied and is subject to final survey", 40f, y, paint)
    y += 14f
    canvas.drawText("and confirmation of specification, measurements and installation requirements.", 40f, y, paint)
    y += 28f
    canvas.drawText("Customer acceptance: __________________________    Date: ______________", 40f, y, paint)

    document.finishPage(page)
    val output = java.io.ByteArrayOutputStream()
    document.writeTo(output)
    document.close()
    return output.toByteArray()
}
