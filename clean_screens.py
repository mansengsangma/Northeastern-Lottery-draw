import re
with open("app/src/main/java/com/example/MainActivity.kt", "r") as f:
    text = f.read()

# Remove WalletScreen and ReferralScreen
idx = text.find("@Composable\nfun WalletScreen")
if idx != -1:
    idx2 = text.find("@Composable\nfun AccountScreen")
    if idx2 != -1:
        text = text[:idx] + text[idx2:]

with open("app/src/main/java/com/example/MainActivity.kt", "w") as f:
    f.write(text)
