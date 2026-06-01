import os
import re

warehouse_dir = 'src/modules/warehouse/pages'
inventory_dir = 'src/modules/inventory'

def fix_file(filepath):
    if not os.path.exists(filepath):
        return
        
    with open(filepath, 'r', encoding='utf-8') as f:
        content = f.read()
        
    original_content = content
    
    # 1. Fix parseInt for e.target.value
    # e.g., onChange={(e) => setLocationId(parseInt(e.target.value))}
    # to onChange={(e) => setLocationId(e.target.value)}
    content = re.sub(r'parseInt\((e\.target\.value)\)', r'\1', content)
    content = re.sub(r'Number\((e\.target\.value)\)', r'\1', content)
    
    # 2. Fix parseInt for URL params
    # e.g., const id = parseInt(idParam || '0'); -> const id = idParam || '';
    content = re.sub(r'parseInt\(([^)]+)\s*\|\|\s*\'0\'\)', r'(\1 || "")', content)
    content = re.sub(r'parseInt\(([^)]+)\s*\|\|\s*"0"\)', r'(\1 || "")', content)
    
    # fix Number(val) in selects
    content = re.sub(r'Number\((val(?:ue)?)\)', r'\1', content)
    
    # 3. Fix actionLoading types and other state types that were numbers
    content = re.sub(r'useState<number \| null>', r'useState<string | null>', content)
    
    # 4. Remove or comment out batch.quantity and batch.locationId
    # Since these are in JSX, we need to be careful.
    content = re.sub(r'\{batch\.quantity\}', r'{/* FIXME: Wire to WarehouseStock */ "—"}', content)
    content = re.sub(r'\{batch\.locationName\}', r'{/* removed */}', content)
    content = re.sub(r'batch\.quantity', r'0 /* batch.quantity removed */', content)
    content = re.sub(r'batch\.locationId', r'"" /* batch.locationId removed */', content)
    
    # 5. Fix typical string to number assignments like item.productId = parseInt(...)
    content = re.sub(r'productId:\s*parseInt\(([^)]+)\)', r'productId: \1', content)
    
    # 6. Fix `id: number` in mapped items to `id: string` if it's explicitly typed in inline functions
    content = re.sub(r'\(id:\s*number\)', r'(id: string)', content)
    
    if content != original_content:
        with open(filepath, 'w', encoding='utf-8') as f:
            f.write(content)
        print(f"Fixed: {filepath}")

for root, _, files in os.walk('src/modules'):
    if 'ui' in root.split(os.sep):
        continue
    for file in files:
        if file.endswith('.tsx') or file.endswith('.ts'):
            fix_file(os.path.join(root, file))

print("Done")
