import re

with open("app/src/main/java/com/example/MainActivity.kt", "r") as f:
    content = f.read()

old_banner_block = """            // Banner Image
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .background(Brush.verticalGradient(listOf(Color(0xFF4A148C), Color(0xFF880E4F))))
                    .padding(16.dp)
            ) {"""

new_banner_block = """            // Banner Image
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.lottery_banner),
                    contentDescription = "Lottery Banner",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.FillBounds
                )
                
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.6f)),
                                startY = 300f
                            )
                        )
                        .padding(16.dp)
                ) {"""

# Also need to adjust the closing brace of the inner Column/Box structure if I change the nesting
# The previous code had a Column inside the Box.
# Let's see the full block again to be sure.

# Current block:
#            // Banner Image
#            Box(
#                modifier = Modifier
#                    .fillMaxWidth()
#                    .height(200.dp)
#                    .background(Brush.verticalGradient(listOf(Color(0xFF4A148C), Color(0xFF880E4F))))
#                    .padding(16.dp)
#            ) {
#                Column {
#                    ...
#                }
#                
#                // Draw In Box
#                Box(...) { ... }
#            }

# My proposed change:
#            // Banner Image
#            Box(
#                modifier = Modifier
#                    .fillMaxWidth()
#                    .height(220.dp)
#            ) {
#                Image(...)
#                
#                Box(
#                    modifier = Modifier
#                        .fillMaxSize()
#                        .background(...)
#                        .padding(16.dp)
#                ) {
#                    Column { ... }
#                    Box(modifier = Modifier.align(Alignment.TopEnd)) { ... }
#                }
#            }

# Let's use a simpler replacement that just swaps the Box header and keeps the rest mostly same.

old_block_full = """            // Banner Image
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
            }"""

new_block_full = """            // Banner Image
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.lottery_banner),
                    contentDescription = "Lottery Banner",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.FillBounds
                )
                
                // Content Overlay
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.5f)),
                                startY = 100f
                            )
                        )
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
                }
            }"""

if old_block_full in content:
    content = content.replace(old_block_full, new_block_full)
    with open("app/src/main/java/com/example/MainActivity.kt", "w") as f:
        f.write(content)
    print("Banner updated successfully")
else:
    print("Could not find the banner block")
