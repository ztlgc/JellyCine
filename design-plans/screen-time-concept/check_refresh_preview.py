"""校验实际 Compose 刷新预览与统计页面回归测试结果。"""
from pathlib import Path
from PIL import Image, ImageChops
import xml.etree.ElementTree as ET

repo = Path(__file__).resolve().parents[2]
root = repo / 'phone/src/screenshotTestDebug/reference/com/jellycine/app/ui/ScreenTimePreviewsKt'
normal_path = next(root.glob('ScreenTimeMonthPreview_Screen time month 412_*.png'))
refresh_path = next(root.glob('ScreenTimeRefreshingPreview_Screen time refreshing_*.png'))
normal = Image.open(normal_path).convert('RGB')
refreshing = Image.open(refresh_path).convert('RGB')
assert normal.size == refreshing.size, (normal.size, refreshing.size)
assert ImageChops.difference(normal, refreshing).getbbox() is None, '正常显示与刷新中的页面存在像素差异'
print(f'通过：正常显示与刷新中逐像素一致，尺寸 {normal.width} × {normal.height}。')
count = 0
for path in sorted((repo / 'phone/build/test-results/testDebugUnitTest').glob('TEST-*ScreenTime*Test.xml')):
    suite = ET.parse(path).getroot()
    assert suite.get('failures') == '0' and suite.get('errors') == '0', path
    count += int(suite.get('tests', '0'))
    print(f"通过：{suite.get('name')}，{suite.get('tests')} 项。")
assert count == 11, count
print(f'共 {count} 项测试通过。')
