"""Check the 2.0 public Kotlin API and live Kotlin callers, including samples."""
from pathlib import Path
import re
import sys

root = Path(__file__).resolve().parents[2]
api = (root / 'gearui-kit/api/gearui-kit.klib.api').read_text()
expected = {
    'components.image': ('Image',),
    'foundation.primitives': ('LazyColumn', 'LazyRow'),
    'runtime': ('Window', 'WindowRuntime', 'LocalWindowRuntime'),
}
errors = []
for package, names in expected.items():
    for name in names:
        if not re.search(r'com\.gearui\.' + re.escape(package) + '/' + name + r'\b', api):
            errors.append(f'Missing public API {package}.{name}')
for line in api.splitlines():
    declaration = line.partition(' //')[0]
    if re.search(r'com\.gearui\.[\w.]+/(?:Local)?Gear[A-Z]', declaration):
        errors.append(declaration[:120])
old = re.compile(r'\b(?:Local)?Gear(?:Image|LazyColumn|LazyRow|Window|Runtime)\b')
for module in ('gearui-kit', 'sample'):
    for path in (root / module / 'src').rglob('*.kt'):
        if old.search(path.read_text()):
            errors.append(f'Stale component reference in {path.relative_to(root)}')
if errors:
    sys.exit('\n'.join(errors))
print('Public component names and sample imports checked')
