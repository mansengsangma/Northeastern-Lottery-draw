import re

with open("app/src/main/java/com/example/MainActivity.kt", "r") as f:
    content = f.read()

# Replace composable routes in MainScreen
old_composables = """            composable(Screen.Wallet.route) { WalletScreen() }
            composable(Screen.Referral.route) { ReferralScreen() }
            composable(Screen.Account.route) { AccountScreen(onLogout = onLogout) }"""

new_composables = """            composable(Screen.Tambola.route) { Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Tambola") } }
            composable(Screen.History.route) { Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("History") } }
            composable(Screen.Winners.route) { Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Winners") } }
            composable(Screen.Payouts.route) { Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Payouts") } }
            composable(Screen.Account.route) { AccountScreen(onLogout = onLogout) }
            composable(Screen.Export.route) { Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Export") } }"""

content = content.replace(old_composables, new_composables)

with open("app/src/main/java/com/example/MainActivity.kt", "w") as f:
    f.write(content)
