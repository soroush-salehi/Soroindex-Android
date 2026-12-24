"""Reject new permissions until explicitly reviewed; AndroidX may add its own signature-only permission."""
import re
import sys
from pathlib import Path
allowed = {
    'android.permission.INTERNET',
    'android.permission.ACCESS_NETWORK_STATE',
    'android.permission.POST_NOTIFICATIONS',
    'ir.soroindex.app.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION',
}
text = Path(sys.argv[1]).read_text()
permissions = set(re.findall(r"uses-permission(?:-sdk-\d+)?(?::)?\s+(?:name=)?'([^']+)'", text))
required = {'android.permission.INTERNET', 'android.permission.ACCESS_NETWORK_STATE', 'android.permission.POST_NOTIFICATIONS'}
if permissions - allowed or required - permissions:
    sys.exit(f'Permission review failed: unexpected {sorted(permissions - allowed)}, missing {sorted(required - permissions)}')
print('Permissions verified:', ', '.join(sorted(permissions)))
