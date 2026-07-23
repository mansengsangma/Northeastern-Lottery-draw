import re
with open("app/src/main/java/com/example/MainActivity.kt", "r") as f:
    text = f.read()

text = re.sub(r'([a-zA-Z0-9_*;])import ', r'\1\nimport ', text)
text = text.replace('package com.example', 'package com.example\n')

with open("app/src/main/java/com/example/MainActivity.kt", "w") as f:
    f.write(text)
