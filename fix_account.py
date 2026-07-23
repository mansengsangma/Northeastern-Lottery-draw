with open("app/src/main/java/com/example/MainActivity.kt", "r") as f:
    text = f.read()

text = text.replace("@Composable\nfun AccountScreen", "@OptIn(ExperimentalMaterial3Api::class)\n@Composable\nfun AccountScreen")

with open("app/src/main/java/com/example/MainActivity.kt", "w") as f:
    f.write(text)
