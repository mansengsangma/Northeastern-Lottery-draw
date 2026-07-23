import re

with open("app/src/main/java/com/example/MainActivity.kt", "r") as f:
    content = f.read()

old_nav = """                        label = { Text(screen.title) },"""
new_nav = """                        label = { 
                            Text(
                                screen.title, 
                                fontSize = 9.sp, 
                                maxLines = 1, 
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            ) 
                        },"""
content = content.replace(old_nav, new_nav)

with open("app/src/main/java/com/example/MainActivity.kt", "w") as f:
    f.write(content)
