
package com.dkcommunication.covercollection

import android.os.Bundle
import android.content.Intent
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

private val Dark = Color(0xFF171717)
private val Gold = Color(0xFFD6A94D)
private const val ADMIN_UID = "2ehRN7G3EtbVa5FiXuupOwBNPqv2"

data class CoverProduct(
    val id: String,
    val model: String,
    val price: Double,
    val quantity: Long,
    val imageUrl: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        FirebaseApp.initializeApp(this)
        setContent {
            CoverCollectionApp()
        }
    }
}

@Composable
fun CoverCollectionApp() {
    val context = LocalContext.current
    val db = remember { FirebaseFirestore.getInstance() }
    val auth = remember { FirebaseAuth.getInstance() }
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableStateOf("Home") }
    var products by remember { mutableStateOf(listOf<CoverProduct>()) }
    var search by remember { mutableStateOf("") }
    var adminLoggedIn by remember {
        mutableStateOf(auth.currentUser?.uid == ADMIN_UID)
    }

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var model by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var quantity by remember { mutableStateOf("") }
    var imageUrl by remember { mutableStateOf("") }
    var selectedImage by remember { mutableStateOf<Uri?>(null) }
    var editingId by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }

    val gallery = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        selectedImage = uri
    }

    DisposableEffect(Unit) {
        val registration = db.collection("Cover")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    message = error.localizedMessage ?: "Data load error"
                } else {
                    products = snapshot?.documents?.map { doc ->
                        CoverProduct(
                            id = doc.id,
                            model = doc.getString("Model") ?: "",
                            price = doc.getDouble("Price")
                                ?: doc.getLong("Price")?.toDouble() ?: 0.0,
                            quantity = doc.getLong("Quantity") ?: 0L,
                            imageUrl = doc.getString("ImageUrl") ?: ""
                        )
                    } ?: emptyList()
                }
            }
        onDispose { registration.remove() }
    }

    fun clearForm() {
        model = ""
        price = ""
        quantity = ""
        imageUrl = ""
        selectedImage = null
        editingId = null
    }

    suspend fun uploadImage(uri: Uri): String =
        withContext(Dispatchers.IO) {
            val bytes = context.contentResolver.openInputStream(uri)
                ?.use { it.readBytes() }
                ?: throw Exception("Photo read nahi ho payi")

            val body = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart(
                    "file",
                    "cover.jpg",
                    bytes.toRequestBody("image/*".toMediaType())
                )
                .addFormDataPart("upload_preset", "cover_collection")
                .build()

            val request = Request.Builder()
                .url("https://api.cloudinary.com/v1_1/hsdjlj6p/image/upload")
                .post(body)
                .build()

            OkHttpClient().newCall(request).execute().use { response ->
                val result = response.body?.string() ?: ""
                if (!response.isSuccessful) {
                    throw Exception("Photo upload failed: $result")
                }
                JSONObject(result).getString("secure_url")
            }
        }

    fun saveProduct() {
        if (model.isBlank() ||
            price.toDoubleOrNull() == null ||
            quantity.toLongOrNull() == null
        ) {
            message = "Model, sahi price aur quantity bharo"
            return
        }

        busy = true
        message = ""

        scope.launch {
            try {
                val finalImage = if (selectedImage != null) {
                    uploadImage(selectedImage!!)
                } else {
                    imageUrl
                }

                val data = hashMapOf<String, Any>(
                    "Model" to model.trim(),
                    "Price" to price.toDouble(),
                    "Quantity" to quantity.toLong(),
                    "ImageUrl" to finalImage
                )

                withContext(Dispatchers.IO) {
                    if (editingId == null) {
                        db.collection("Cover").add(data).awaitResult()
                    } else {
                        db.collection("Cover")
                            .document(editingId!!)
                            .update(data).awaitResult()
                    }
                }

                clearForm()
                message = "Product save ho gaya"
            } catch (e: Exception) {
                message = e.localizedMessage ?: "Save nahi hua"
            } finally {
                busy = false
            }
        }
    }

    MaterialTheme {
        Scaffold(
            containerColor = Color(0xFFF5F5F5),
            bottomBar = {
                NavigationBar(containerColor = Dark) {
                    NavigationBarItem(
                        selected = selectedTab == "Home",
                        onClick = { selectedTab = "Home" },
                        icon = { Text("⌂", color = Gold, fontSize = 22.sp) },
                        label = { Text("Home", color = Color.White) }
                    )
                    NavigationBarItem(
                        selected = selectedTab == "Contact",
                        onClick = { selectedTab = "Contact" },
                        icon = { Text("☎", color = Gold) },
                        label = { Text("Contact", color = Color.White) }
                    )
                }
            }
        ) { padding ->
            Column(
                Modifier.fillMaxSize().padding(padding)
            ) {
                Row(
                    Modifier.fillMaxWidth()
                        .background(Dark)
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Cover Collection",
                            color = Color.White,
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text("DK communication", color = Gold)
                    }
                    TextButton(onClick = {
                        selectedTab = "Admin"
                    }) {
                        Text("ADMIN", color = Gold, fontWeight = FontWeight.Bold)
                    }
                }

                when (selectedTab) {
                    "Home" -> {
                        Text(
                            "Find Your Mobile Cover",
                            modifier = Modifier.padding(16.dp),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )

                        OutlinedTextField(
                            value = search,
                            onValueChange = { search = it },
                            modifier = Modifier.fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            placeholder = { Text("Search mobile model...") },
                            singleLine = true
                        )

                        val filtered = products.filter {
                            it.model.contains(search, ignoreCase = true)
                        }

                        LazyColumn(
                            contentPadding = PaddingValues(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(filtered, key = { it.id }) { product ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(
                                        containerColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Row(Modifier.padding(10.dp)) {
                                        AsyncImage(
                                            model = product.imageUrl,
                                            contentDescription = product.model,
                                            modifier = Modifier.size(110.dp)
                                        )
                                        Column(
                                            Modifier.padding(start = 14.dp)
                                                .weight(1f)
                                        ) {
                                            Text(
                                                product.model,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 17.sp
                                            )
                                            Text(
                                                "₹${product.price}",
                                                color = Color(0xFF16833A),
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text("Quantity: ${product.quantity}")
                                        }
                                    }
                                }
                            }

                            if (filtered.isEmpty()) {
                                item {
                                    Text(
                                        "Abhi koi cover nahi mila",
                                        modifier = Modifier.padding(20.dp),
                                        color = Color.Gray
                                    )
                                }
                            }
                        }
                    }

                    "Contact" -> {
                        Column(Modifier.padding(20.dp)) {
                            Text(
                                "Contact Us",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(18.dp))
                            Text("Dharmendra Singh")
                            Text(
                                "8979904839",
                                color = Gold,
                                modifier = Modifier.clickable {
                                    context.startActivity(
                                        Intent(
                                            Intent.ACTION_DIAL,
                                            Uri.parse("tel:8979904839")
                                        )
                                    )
                                }
                            )
                            Spacer(Modifier.height(18.dp))
                            Text("Sagar Kumar")
                            Text(
                                "9756406717",
                                color = Gold,
                                modifier = Modifier.clickable {
                                    context.startActivity(
                                        Intent(
                                            Intent.ACTION_DIAL,
                                            Uri.parse("tel:9756406717")
                                        )
                                    )
                                }
                            )
                            Spacer(Modifier.height(18.dp))
                            Text(
                                "WhatsApp: 9756406717",
                                modifier = Modifier.clickable {
                                    context.startActivity(
                                        Intent(
                                            Intent.ACTION_VIEW,
                                            Uri.parse("https://wa.me/919756406717")
                                        )
                                    )
                                }
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(
                                "Instagram: Dk_communacation3",
                                modifier = Modifier.clickable {
                                    context.startActivity(
                                        Intent(
                                            Intent.ACTION_VIEW,
                                            Uri.parse("https://instagram.com/Dk_communication3")
                                        )
                                    )
                                }
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(
                                "Google Location / Review",
                                color = Gold,
                                modifier = Modifier.clickable {
                                    context.startActivity(
                                        Intent(
                                            Intent.ACTION_VIEW,
                                            Uri.parse("https://g.page/r/CTJ2FHchPsl-EBI/review")
                                        )
                                    )
                                }
                            )
                        }
                    }

                    "Admin" -> {
                        if (!adminLoggedIn) {
                            Column(Modifier.padding(20.dp)) {
                                Text(
                                    "Admin Login",
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(16.dp))
                                OutlinedTextField(
                                    value = email,
                                    onValueChange = { email = it },
                                    label = { Text("Admin Email") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = password,
                                    onValueChange = { password = it },
                                    label = { Text("Password") },
                                    visualTransformation =
                                        PasswordVisualTransformation(),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = {
                                        busy = true
                                        auth.signInWithEmailAndPassword(
                                            email.trim(), password
                                        ).addOnCompleteListener { task ->
                                            busy = false
                                            if (task.isSuccessful &&
                                                auth.currentUser?.uid == ADMIN_UID
                                            ) {
                                                adminLoggedIn = true
                                                message = "Admin login successful"
                                            } else {
                                                auth.signOut()
                                                message = "Login failed: check admin account"
                                            }
                                        }
                                    },
                                    enabled = !busy,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Dark
                                    ),
                                    modifier = Modifier.padding(top = 16.dp)
                                ) {
                                    Text("Login", color = Gold)
                                }
                                if (message.isNotBlank()) {
                                    Text(message)
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(16.dp)
                            ) {
                                item {
                                    Text(
                                        "Admin Panel",
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(Modifier.height(12.dp))

                                    OutlinedTextField(
                                        value = model,
                                        onValueChange = { model = it },
                                        label = { Text("Mobile Model") },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                
value = price,
                                        onValueChange = { price = it },
                                        label = { Text("Price") },
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    OutlinedTextField(
                                        value = quantity,
                                        onValueChange = { quantity = it },
                                        label = { Text("Quantity") },
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    Button(
                                        onClick = { gallery.launch("image/*") },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Dark
                                        ),
                                        modifier = Modifier.padding(top = 10.dp)
                                    ) {
                                        Text("Choose Photo from Gallery", color = Gold)
                                    }

                                    if (selectedImage != null) {
                                        Text("Photo selected")
                                    }

                                    Button(
                                        onClick = { saveProduct() },
                                        enabled = !busy,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Dark
                                        ),
                                        modifier = Modifier.padding(top = 10.dp)
                                    ) {
                                        Text(
                                            if (editingId == null) "Add Product"
                                            else "Update Product",
                                            color = Gold
                                        )
                                    }

                                    if (editingId != null) {
                                        TextButton(onClick = { clearForm() }) {
                                            Text("Cancel Edit")
                                        }
                                    }

                                    if (message.isNotBlank()) {
                                        Text(message)
                                    }

                                    HorizontalDivider(
                                        Modifier.padding(vertical = 16.dp)
                                    )

                                    Text(
                                        "Products",
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                items(products, key = { it.id }) { product ->
                                    Card(
                                        Modifier.fillMaxWidth()
                                            .padding(vertical = 6.dp)
                                    ) {
                                        Column(Modifier.padding(12.dp)) {
                                            Text(product.model, fontWeight = FontWeight.Bold)
                                            Text("₹${product.price} • Qty ${product.quantity}")

                                            Row {
                                                TextButton(onClick = {
                                                    model = product.model
                                                    price = product.price.toString()
                                                    quantity = product.quantity.toString()
                                                    imageUrl = product.imageUrl
                                                    selectedImage = null
                                                    editingId = product.id
                                                }) {
                                                    Text("Edit")
                                                }

                                                TextButton(onClick = {
                                                    db.collection("Cover")
                                                        .document(product.id)
                                                        .delete()
                                                        .addOnSuccessListener {
                                                            message = "Product deleted"
                                                        }
                                                        .addOnFailureListener {
                                                            message = it.localizedMessage ?: "Delete failed"
                                                        }
                                                }) {
                                                    Text("Delete", color = Color.Red)
                                                }
                                            }
                                        }
                                    }
                                }

                                item {
                                    TextButton(onClick = {
                                        auth.signOut()
                                        adminLoggedIn = false
                                        selectedTab = "Home"
                                    }) {
                                        Text("Logout", color = Color.Red)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private suspend fun com.google.android.gms.tasks.Task<*>.awaitResult() {
    kotlinx.coroutines.suspendCancellableCoroutine<Unit> { continuation ->
        addOnSuccessListener {
            if (continuation.isActive) {
                continuation.resumeWith(Result.success(Unit))
            }
        }
        addOnFailureListener {
            if (continuation.isActive) {
                continuation.resumeWith(Result.failure(it))
            }
        }
    }
}

