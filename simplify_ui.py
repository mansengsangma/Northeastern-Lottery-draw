import re

with open("app/src/main/java/com/example/MainActivity.kt", "r") as f:
    content = f.read()

# 1. Remove BottomBar from MainScreen
content = re.sub(r'bottomBar = \{.*?\},\n        containerColor', 'containerColor', content, flags=re.DOTALL)
# Adjust padding in NavHost (remove innerPadding usage if it makes sense, or keep it)
# The current NavHost uses padding(innerPadding). Since bottomBar is gone, innerPadding will be empty or minimal.

# 2. Rewrite LotteryAppScreen to be minimal
start_marker = "@OptIn(ExperimentalMaterial3Api::class)\n@Composable\nfun LotteryAppScreen(viewModel: LotteryViewModel = viewModel()) {"
end_marker = "@OptIn(ExperimentalMaterial3Api::class)\n@Composable\nfun AccountScreen"

new_lottery_screen = """@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LotteryAppScreen(viewModel: LotteryViewModel = viewModel()) {
    val userAccount by viewModel.userAccount.collectAsStateWithLifecycle()
    var selectedNumberStr by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Scaffold(
        containerColor = Color(0xFFFAF9F6)
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
        ) {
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
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Grid Section
            Column(modifier = Modifier.padding(16.dp)) {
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
                            .height(450.dp),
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
"""

start_idx = content.find(start_marker)
end_idx = content.find(end_marker)

if start_idx != -1 and end_idx != -1:
    content = content[:start_idx] + new_lottery_screen + "\n" + content[end_idx:]
    with open("app/src/main/java/com/example/MainActivity.kt", "w") as f:
        f.write(content)
    print("Simplified successfully")
else:
    print("Failed to find boundaries")
