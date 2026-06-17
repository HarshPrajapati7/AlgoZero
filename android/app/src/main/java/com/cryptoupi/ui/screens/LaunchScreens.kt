package com.cryptoupi.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cryptoupi.R
import kotlinx.coroutines.delay

private val AlgoZeroLavender = Color(0xFFD8D3F4)
private val AlgoZeroBg = Color(0xFFFBF9F7)
private val AlgoZeroInk = Color(0xFF171717)
private val AlgoZeroMuted = Color(0xFF4A4A4A)

@Composable
fun SwiftPaySplashScreen(onFinished: () -> Unit) {
    LaunchedEffect(Unit) {
        delay(1500)
        onFinished()
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AlgoZeroBg),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = ImageVector.vectorResource(id = R.drawable.ic_algorand_mark),
                contentDescription = null,
                modifier = Modifier.size(100.dp),
                tint = AlgoZeroInk
            )
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                "AlgoZero",
                style = MaterialTheme.typography.displayLarge,
                fontSize = 32.sp,
                color = AlgoZeroInk,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(64.dp))
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(AlgoZeroLavender.copy(alpha = 0.4f)),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(AlgoZeroLavender),
                )
            }
        }
    }
}

@Composable
fun SwiftPayOnboardingScreen(onFinished: () -> Unit) {
    val pages = remember {
        listOf(
            "Send Money Across Borders with Ease" to "Offline transfers stay simple even when connectivity drops.",
            "Safe and Secure Transactions" to "Cryptographic claims plus escrow-backed settlement protect every handoff.",
            "Manage and Track Your Money" to "Follow balance, pending claims, and activity from one wallet screen.",
        )
    }
    var page by rememberSaveable { mutableIntStateOf(0) }
    val (title, subtitle) = pages[page]

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AlgoZeroBg),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 64.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            PhonePreviewCard(page = page)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                Spacer(modifier = Modifier.height(10.dp))
                Text(subtitle, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
                Spacer(modifier = Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(pages.size) { index ->
                        Box(
                            modifier = Modifier
                                .width(if (index == page) 26.dp else 8.dp)
                                .height(8.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (index == page) AlgoZeroLavender else Color(0xFFD9D9D2)),
                        )
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = onFinished,
                    modifier = Modifier.weight(1f).height(56.dp),
                    shape = RoundedCornerShape(18.dp),
                ) { Text("Skip", color = AlgoZeroInk) }
                Button(
                    onClick = { if (page == pages.lastIndex) onFinished() else page += 1 },
                    modifier = Modifier.weight(1f).height(56.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AlgoZeroInk, contentColor = Color.White),
                ) { Text(if (page == pages.lastIndex) "Get Started" else "Continue", fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@Composable
fun SwiftPayGetStartedScreen(onSignIn: () -> Unit, onSignUp: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AlgoZeroBg),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 64.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = ImageVector.vectorResource(id = R.drawable.ic_algorand_mark),
                contentDescription = null,
                modifier = Modifier.size(120.dp),
                tint = AlgoZeroInk
            )
            Spacer(modifier = Modifier.height(32.dp))
            Text("Let's Get Started!", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                "AlgoZero helps you move money fast with a wallet experience that stays elegant even offline.",
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                color = AlgoZeroMuted
            )
            Spacer(modifier = Modifier.height(48.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = onSignIn,
                    modifier = Modifier.weight(1f).height(56.dp),
                    shape = RoundedCornerShape(18.dp),
                ) { Text("Sign In", color = AlgoZeroInk) }
                Button(
                    onClick = onSignUp,
                    modifier = Modifier.weight(1f).height(56.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AlgoZeroInk, contentColor = Color.White),
                ) { Text("Sign Up", fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@Composable
fun SwiftPaySignInScreen(onContinue: () -> Unit) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AlgoZeroBg)
            .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 64.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Spacer(modifier = Modifier.height(32.dp))
            Text("Welcome back", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text("Sign in to continue to your AlgoZero wallet.", style = MaterialTheme.typography.bodyLarge, color = AlgoZeroMuted)
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = email, 
                onValueChange = { email = it }, 
                modifier = Modifier.fillMaxWidth(), 
                label = { Text("Email") },
                shape = RoundedCornerShape(16.dp)
            )
            OutlinedTextField(
                value = password, 
                onValueChange = { password = it }, 
                modifier = Modifier.fillMaxWidth(), 
                label = { Text("Password") },
                shape = RoundedCornerShape(16.dp)
            )
        }
        Button(
            onClick = onContinue,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AlgoZeroInk, contentColor = Color.White),
        ) {
            Text("Sign In", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun PhonePreviewCard(page: Int) {
    Card(
        modifier = Modifier.fillMaxWidth().height(360.dp),
        shape = RoundedCornerShape(34.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(28.dp))
                    .background(AlgoZeroLavender),
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(if (page == 1) "250.00" else "9,645.50", style = MaterialTheme.typography.displayLarge, fontSize = 32.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("ALGO", style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.height(24.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        repeat(4) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.5f)),
                            )
                        }
                    }
                }
            }
            repeat(3) {
                Surface(
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = AlgoZeroBg,
                ) {}
            }
        }
    }
}
