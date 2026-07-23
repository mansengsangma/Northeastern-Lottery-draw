import re
with open("app/src/main/java/com/example/MainActivity.kt", "r") as f:
    text = f.read()

# Replace icon imports
icon_imports = """import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*"""
text = re.sub(r'import androidx\.compose\.material\.icons\..*\n', '', text)
text = text.replace('import androidx.compose.material3.*', icon_imports + '\nimport androidx.compose.material3.*')

with open("app/src/main/java/com/example/MainActivity.kt", "w") as f:
    f.write(text)
