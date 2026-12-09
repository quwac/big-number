import base64
import hashlib
from pathlib import Path

for name in (
    "gradle/verification-metadata.xml",
    "kotlin-js-store/package-lock.json",
    "kotlin-js-store/wasm/package-lock.json",
):
    data = Path(name).read_bytes()
    encoded = base64.b64encode(data).decode("ascii")
    print(f"ORCA_GENERATED_BEGIN {name} {hashlib.sha256(data).hexdigest()}")
    for index in range(0, len(encoded), 4096):
        print(f"ORCA_GENERATED_CHUNK {index // 4096} {encoded[index:index + 4096]}")
    print(f"ORCA_GENERATED_END {name}")
