
package com.dkcommunication.covercollection

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CoverCollectionApp()
        }
    }
}

@Composable
fun CoverCollectionApp() {
    var selectedTab by remember { mutableStateOf("Home") }

    val dark = Color(0xFF171717)
    val gold = Color(0xFFD6A94D)

    MaterialTheme {
        Scaffold(
            bottomBar = {
                NavigationBar(
                    containerColor = dark
                ) {
                    NavigationBarItem(
                        selected = selectedTab == "Home",
                        onClick = { selectedTab = "Home" },
                        icon = { Text("⌂", fontSize = 22.sp) },
                        label = { Text("Home") }
                    )
                    NavigationBarItem(
                        selected = selectedTab == "Contact",
                        onClick = { selectedTab = "Contact" },
                        icon = { Text("☎", fontSize = 20.sp) },
                        label = { Text("Contact") }
                    )
                }
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFF4F5F9))
                    .padding(padding)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(dark)
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "Cover Collection",
                        color = Color.White,
                        fontSize = 25.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "DK communication",
                        color = gold,
                        fontSize = 13.sp
                    )
                }

                if (selectedTab == "Home") {
                    Text(
                        "Find Your Mobile Cover",
                        modifier = Modifier.padding(18.dp),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = "",
                        onValueChange = {},
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        placeholder = { Text("Search mobile model...") },
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "Mobile covers will appear here",
                            color = Color.Gray
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.padding(20.dp)
                    ) {
                        Text("Contact Us", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(20.dp))
                        Text("Dharmendra Singh")
                        Text("8979904839")
                        Spacer(Modifier.height(16.dp))
                        Text("Sagar Kumar")
                        Text("9756406717")
                        Spacer(Modifier.height(16.dp))
                        Text("Instagram: Dk_communacation3")
                    }
                }
            }
        }
    }
}
