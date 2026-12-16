import os
import shutil
import zipfile

BASE_DIR = os.path.dirname(os.path.abspath(__file__))
DOCS_DIR = os.path.join(BASE_DIR, "docs")


# Create ZIP archive
zip_filename = os.path.join(BASE_DIR, "Flipkart_Distributed_MiniProject_Submission.zip")
with zipfile.ZipFile(zip_filename, 'w', zipfile.ZIP_DEFLATED) as zipf:
    for root, dirs, files in os.walk(BASE_DIR):
        # Skip existing zip file and temporary directories
        if ".git" in root or "__pycache__" in root or ".system_generated" in root:
            continue
        for file in files:
            if file.endswith(".zip") or file.startswith("~$") or file.endswith(".tmp"):
                continue
            abs_path = os.path.join(root, file)
            rel_path = os.path.relpath(abs_path, BASE_DIR)
            zipf.write(abs_path, rel_path)

print(f"\n[SUCCESS] Packaged full submission archive: {zip_filename}")
print(f"Size: {os.path.getsize(zip_filename) / 1024:.2f} KB")
