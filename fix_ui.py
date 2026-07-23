import re

with open("app/src/main/java/com/example/MainActivity.kt", "r") as f:
    content = f.read()

# Replace Screen sealed class
old_screen = """sealed class Screen(val route: String, val title: String, val selectedIcon: ImageVector, val unselectedIcon: ImageVector) {
    object Home : Screen("home", "Home", Icons.Filled.Home, Icons.Outlined.Home)
    object Wallet : Screen("wallet", "Wallet", Icons.Filled.Wallet, Icons.Outlined.Wallet)
    object Referral : Screen("referral", "Referral", Icons.Filled.Group, Icons.Outlined.Group)
    object Account : Screen("account", "Account", Icons.Filled.AccountCircle, Icons.Outlined.AccountCircle)
}"""

new_screen = """sealed class Screen(val route: String, val title: String, val selectedIcon: ImageVector, val unselectedIcon: ImageVector) {
    object Raffle : Screen("raffle", "Raffle", Icons.Filled.Star, Icons.Outlined.Star)
    object Tambola : Screen("tambola", "Tambola", Icons.Filled.GridOn, Icons.Outlined.GridOn)
    object History : Screen("history", "History", Icons.Filled.History, Icons.Outlined.History)
    object Winners : Screen("winners", "Winners", Icons.Filled.EmojiEvents, Icons.Outlined.EmojiEvents)
    object Payouts : Screen("payouts", "Payouts", Icons.Filled.Receipt, Icons.Outlined.Receipt)
    object Account : Screen("account", "Account", Icons.Filled.AccountCircle, Icons.Outlined.AccountCircle)
    object Export : Screen("export", "Export & APK", Icons.Filled.Download, Icons.Outlined.Download)
}"""

content = content.replace(old_screen, new_screen)

# Replace MainScreen items
old_items = "val items = listOf(Screen.Home, Screen.Wallet, Screen.Referral, Screen.Account)"
new_items = "val items = listOf(Screen.Raffle, Screen.Tambola, Screen.History, Screen.Winners, Screen.Payouts, Screen.Account, Screen.Export)"
content = content.replace(old_items, new_items)

# Update MainScreen colors and routes
content = content.replace("containerColor = Color(0xAA1E1E2C)", "containerColor = Color.White")
content = content.replace("contentColor = Color.White", "contentColor = Color.Black")
content = content.replace("selectedIconColor = Color.Black", "selectedIconColor = Color(0xFFC2185B)")
content = content.replace("selectedTextColor = Color(0xFFFFD700)", "selectedTextColor = Color(0xFFC2185B)")
content = content.replace("indicatorColor = Color(0xFFFFD700)", "indicatorColor = Color(0x22C2185B)")
content = content.replace("unselectedIconColor = Color.Gray", "unselectedIconColor = Color.Gray")
content = content.replace("unselectedTextColor = Color.Gray", "unselectedTextColor = Color.Gray")
content = content.replace("startDestination = Screen.Home.route", "startDestination = Screen.Raffle.route")

content = content.replace("composable(Screen.Home.route) { LotteryAppScreen() }", "composable(Screen.Raffle.route) { LotteryAppScreen() }")

# Now rewrite LotteryAppScreen entirely
start_idx = content.find("@OptIn(ExperimentalMaterial3Api::class)\n@Composable\nfun LotteryAppScreen(viewModel: LotteryViewModel = viewModel()) {")
end_idx = content.find("@Composable\nfun WalletScreen")

if start_idx != -1 and end_idx != -1:
    new_lottery_app_screen = """@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LotteryAppScreen(viewModel: LotteryViewModel = viewModel()) {
    val userAccount by viewModel.userAccount.collectAsStateWithLifecycle()
    var selectedNumberStr by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var voiceChecked by remember { mutableStateOf(true) }
    var alertsChecked by remember { mutableStateOf(true) }

    Scaffold(
        containerColor = Color(0xFFFAF9F6)
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            item {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Profile Image
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFFF0F5)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("M", color = Color(0xFFC2185B), fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "Hi,\\nManseng sangma",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = Color.Black,
                                lineHeight = 18.sp
                            )
                        }
                        Text(
                            "ID: 01 • +91 81320 36111",
                            color = Color(0xFFC2185B),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    
                    // Badges & Actions
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFFE91E63))
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            Text("OWNER", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("🌺", fontSize = 16.sp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .border(1.dp, Color(0xFF4CAF50), RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Wallet, contentDescription = "Wallet", tint = Color(0xFF4CAF50), modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("₹5000.00", color = Color(0xFF4CAF50), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Box {
                            Icon(Icons.Outlined.Notifications, contentDescription = "Notifications", tint = Color(0xFFC2185B), modifier = Modifier.size(24.dp))
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(Color.Red)
                                    .align(Alignment.TopEnd),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("4", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(Icons.Outlined.Security, contentDescription = "Security", tint = Color(0xFFC2185B), modifier = Modifier.size(24.dp))
                    }
                }

                // Notice Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFFCE4EC))
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .background(Color.White, RoundedCornerShape(12.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Notifications, contentDescription = null, tint = Color(0xFFE57373), modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("NOTICE", color = Color(0xFFC2185B), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "🎟️ Mega Draw Starting! Double your chances by joining...",
                        color = Color.Black,
                        fontSize = 12.sp,
                        maxLines = 1
                    )
                }

                // Banner Image
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .background(Brush.verticalGradient(listOf(Color(0xFF4A148C), Color(0xFF880E4F))))
                        .padding(16.dp)
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Star, contentDescription = null, tint = Color(0xFFFFD700), modifier = Modifier.size(12.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("GRANDROSE NORTHEASTERN", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Raffle Ticket (00-99) 🎟️", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Choose your lucky number. Match the live draw\\nperfectly to win the grand 85x (₹4,250.00) prize\\npot!",
                            color = Color(0xDDFFFFFF),
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    }
                    
                    // Draw In Box
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xAA3E2723))
                            .padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("DRAW IN", color = Color(0xFFFFD700), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text("00:00", color = Color(0xFFFFD700), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    
                    // Latest Result
                    Row(
                        modifier = Modifier.align(Alignment.BottomStart),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.border(1.dp, Color(0xFF4DB6AC), RoundedCornerShape(16.dp)).padding(horizontal = 8.dp, vertical = 4.dp)) {
                            Text("LATEST RESULT", color = Color(0xFF4DB6AC), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(Color(0xFF4DB6AC)).padding(horizontal = 8.dp, vertical = 4.dp)) {
                            Text("#05", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("won by Cheo (₹4250)", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // Balance Card
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF9E5C6B)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("AVAILABLE CASH BALANCE", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text("₹5000.00", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { /* TODO */ },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF9E5C6B)),
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Text("✨ DEPOSIT", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Choose Lucky Number Section
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Receipt, contentDescription = null, tint = Color(0xFFC2185B), modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Choose Lucky\\nNumber", color = Color.Black, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            
                            // Checkboxes
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                androidx.compose.material3.Checkbox(
                                    checked = voiceChecked,
                                    onCheckedChange = { voiceChecked = it },
                                    colors = androidx.compose.material3.CheckboxDefaults.colors(checkedColor = Color(0xFF1976D2))
                                )
                                Icon(Icons.Filled.Notifications, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.Gray)
                                Text("Voice", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                androidx.compose.material3.Checkbox(
                                    checked = alertsChecked,
                                    onCheckedChange = { alertsChecked = it },
                                    colors = androidx.compose.material3.CheckboxDefaults.colors(checkedColor = Color(0xFF1976D2))
                                )
                                Icon(Icons.Filled.Notifications, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color(0xFFFFC107))
                                Text("Alerts", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            
                            Spacer(modifier = Modifier.width(16.dp))
                            // Ticket Price Box
                            Box(modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(Color(0xFFFFF0F5)).padding(12.dp)) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Ticket", color = Color.Gray, fontSize = 12.sp)
                                    Text("Price:", color = Color.Gray, fontSize = 12.sp)
                                    Text("₹50.00", color = Color.Gray, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        // Sales Stopped Box
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFFFF0F5))
                                .padding(16.dp)
                        ) {
                            Row(verticalAlignment = Alignment.Top) {
                                Icon(Icons.Outlined.History, contentDescription = null, tint = Color(0xFFC2185B), modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text("SALES STOPPED", color = Color(0xFFC2185B), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    Text(
                                        "Ticket purchases are closed 20 minutes before\\nthe draw results declaration.",
                                        color = Color(0xFFC2185B),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        // Ticket Price Select Banner
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, Color(0xFFEEEEEE), RoundedCornerShape(12.dp))
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.size(24.dp).border(1.dp, Color(0xFFC2185B), CircleShape))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("TICKET PRICE / BUY OPTION (₹50 - ₹1000)", color = Color.DarkGray, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            Text("SELECT PRICE", color = Color(0xFFC2185B), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        
                        // Search Box
                        OutlinedTextField(
                            value = selectedNumberStr,
                            onValueChange = { newValue ->
                                if (newValue.length <= 2 && newValue.all { it.isDigit() }) {
                                    selectedNumberStr = newValue
                                    errorMessage = null
                                }
                            },
                            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = "Search", tint = Color(0xFFE91E63)) },
                            placeholder = { Text("Type any number 00 - 99", color = Color.Gray, fontSize = 14.sp) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color.LightGray,
                                unfocusedBorderColor = Color.LightGray,
                                focusedTextColor = Color.Black,
                                unfocusedTextColor = Color.Black,
                                focusedContainerColor = Color.White,
                                unfocusedContainerColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp),
                            trailingIcon = {
                                Button(
                                    onClick = {
                                        val num = selectedNumberStr.toIntOrNull()
                                        if (num == null) {
                                            errorMessage = "Enter a number"
                                        } else {
                                            viewModel.buyTicket(num)
                                            selectedNumberStr = ""
                                        }
                                    },
                                    modifier = Modifier.padding(end = 4.dp).height(48.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF131A26),
                                        contentColor = Color.White
                                    )
                                ) {
                                    Text("Select", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                }
                            }
                        )
                        
                        Spacer(modifier = Modifier.height(24.dp))
                        
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "SELECT A NUMBER (00 - 99)",
                                color = Color.Gray,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(Color(0xFFE91E63)))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    "COLOURFUL GRID",
                                    color = Color(0xFFE91E63),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, Color(0xFFEEEEEE), RoundedCornerShape(16.dp))
                                .padding(12.dp)
                        ) {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(7),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(320.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(100) { num ->
                                    val numStr = String.format("%02d", num)
                                    val isSelected = selectedNumberStr == numStr
                                    val colorsList = listOf(
                                        Pair(Color(0xFFFFF0F5), Color(0xFFC2185B)),
                                        Pair(Color(0xFFFFF9C4), Color(0xFF37474F)),
                                        Pair(Color(0xFFE0F2F1), Color(0xFF37474F)),
                                        Pair(Color(0xFFE3F2FD), Color(0xFF37474F)),
                                        Pair(Color(0xFFF3E5F5), Color(0xFF37474F)),
                                        Pair(Color(0xFFFFF3E0), Color(0xFF37474F)),
                                        Pair(Color(0xFFE0F7FA), Color(0xFF37474F)),
                                        Pair(Color(0xFFFCE4EC), Color(0xFF37474F)),
                                        Pair(Color(0xFFF1F8E9), Color(0xFF37474F)),
                                        Pair(Color(0xFFEFEBE9), Color(0xFF37474F)) 
                                    )
                                    val colorPair = colorsList[num / 10]
                                    Box(
                                        modifier = Modifier
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (isSelected) Color(0xFF131A26) else colorPair.first)
                                            .border(
                                                if (isSelected) 0.dp else 1.dp,
                                                if (isSelected) Color.Transparent else colorPair.second.copy(alpha = 0.1f),
                                                RoundedCornerShape(12.dp)
                                            )
                                            .clickable {
                                                selectedNumberStr = numStr
                                                errorMessage = null
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            numStr,
                                            color = if (isSelected) Color.White else colorPair.second,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold
                                        )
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
"""
    new_content = content[:start_idx] + new_lottery_app_screen + "\n" + content[end_idx:]
    with open("app/src/main/java/com/example/MainActivity.kt", "w") as f:
        f.write(new_content)
    print("Replaced LotteryAppScreen successfully")
else:
    print("Could not find LotteryAppScreen boundaries")
