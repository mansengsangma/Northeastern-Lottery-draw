import re

with open("app/src/main/java/com/example/MainActivity.kt", "r") as f:
    content = f.read()

replacement = """            // Ticket Purchase Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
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
                                .weight(1f)
                                .height(56.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Button(
                            onClick = {
                                val num = selectedNumberStr.toIntOrNull()
                                val credits = userAccount?.credits ?: 0
                                if (num == null) {
                                    errorMessage = "Enter a number"
                                } else if (credits < LotteryViewModel.TICKET_COST) {
                                    errorMessage = "Not enough credits"
                                } else {
                                    viewModel.buyTicket(num)
                                    selectedNumberStr = ""
                                }
                            },
                            modifier = Modifier.height(56.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF131A26),
                                contentColor = Color.White
                            )
                        ) {
                            Text("Select", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }
                    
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
                    
                    AnimatedVisibility(visible = errorMessage != null) {
                        Text(
                            text = errorMessage ?: "",
                            color = Color.Red,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            }"""

# Find the start and end indices of the old Ticket Purchase Card block
start_marker = "            // Ticket Purchase Card"
end_marker = "            Spacer(modifier = Modifier.height(24.dp))\n            // Active Tickets"

start_idx = content.find(start_marker)
end_idx = content.find(end_marker)

if start_idx != -1 and end_idx != -1:
    new_content = content[:start_idx] + replacement + "\n" + content[end_idx:]
    with open("app/src/main/java/com/example/MainActivity.kt", "w") as f:
        f.write(new_content)
    print("Replaced successfully")
else:
    print("Could not find markers")
