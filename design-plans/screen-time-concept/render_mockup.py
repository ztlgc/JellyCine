"""生成屏幕时间页面静态设计稿；数据均为示例，不修改应用源码。"""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont
import math

OUT = Path(__file__).resolve().parent
S = 2
BG = '#101315'
SURFACE = '#1A1A1A'
TEXT = '#F5F6F7'
SECONDARY = '#A9AFB4'
MUTED = '#91999E'
ACCENT = '#22D3EE'
BORDER = '#303234'
CN = 'C:/Windows/Fonts/msyh.ttc'
CN_BOLD = 'C:/Windows/Fonts/msyhbd.ttc'
NUM = 'C:/Windows/Fonts/segoeui.ttf'
NUM_BOLD = 'C:/Windows/Fonts/seguisb.ttf'


def font(size, bold=False, numeric=False):
    path = (NUM_BOLD if bold else NUM) if numeric else (CN_BOLD if bold else CN)
    return ImageFont.truetype(path, round(size * S))


def new_canvas(w, h, color):
    return Image.new('RGB', (w * S, h * S), color)


class Canvas:
    def __init__(self, image):
        self.im = image
        self.d = ImageDraw.Draw(image)

    def box(self, xy, fill, radius=0, outline=None, width=1):
        coords = tuple(round(n * S) for n in xy)
        if radius:
            self.d.rounded_rectangle(coords, radius=round(radius * S), fill=fill,
                                     outline=outline, width=round(width * S))
        else:
            self.d.rectangle(coords, fill=fill, outline=outline, width=round(width * S))

    def line(self, points, fill, width=1):
        self.d.line([(round(x * S), round(y * S)) for x, y in points], fill=fill,
                    width=round(width * S), joint='curve')

    def text(self, x, y, text, size=14, fill=TEXT, bold=False, numeric=False, align='left'):
        f = font(size, bold, numeric)
        length = self.d.textlength(text, font=f) / S
        if align == 'center':
            x -= length / 2
        elif align == 'right':
            x -= length
        self.d.text((round(x * S), round(y * S)), text, font=f, fill=fill, anchor='lt')
        return length

    def ellipsis(self, x, y, text, max_width, size=14, fill=TEXT, bold=False):
        f = font(size, bold)
        if self.d.textlength(text, font=f) > max_width * S:
            while text and self.d.textlength(text + '…', font=f) > max_width * S:
                text = text[:-1]
            text += '…'
        self.text(x, y, text, size, fill, bold)

    def circle(self, x, y, r, fill, outline=None, width=1):
        self.d.ellipse(tuple(round(v * S) for v in (x-r, y-r, x+r, y+r)),
                       fill=fill, outline=outline, width=round(width*S))

    def chevron(self, x, y, direction=1, color=SECONDARY, size=5):
        self.line([(x-direction*size/2, y-size), (x+direction*size/2, y),
                   (x-direction*size/2, y+size)], color, 1.6)


# 设计参数：黑色应用底、深灰卡片、青色数据标记；正文使用微软雅黑，数字使用 Segoe UI。
# 月视图采用单系列柱状图；高峰时段使用统一比例的水平条形图。
# 静态图片完整展示长页，因此不添加悬浮提示或虚假的可操作控件。
app = new_canvas(412, 1444, '#000000')
a = Canvas(app)
a.text(24, 14, '9:41', 13, TEXT, True, True)
for i in range(4):
    a.box((332+i*4, 26-i*2, 334+i*4, 29), TEXT, radius=0.7)
a.line([(356, 20), (361, 17), (366, 20)], TEXT, 1.6)
a.line([(358, 23), (361, 21), (364, 23)], TEXT, 1.6)
a.circle(361, 26, 1, TEXT)
a.box((375, 18, 394, 28), None, 3, TEXT)
a.box((377, 20, 390, 26), TEXT, 1)
a.box((395, 21, 397, 25), TEXT, 1)
a.chevron(27, 65, -1, TEXT, 7)
a.text(206, 52, '屏幕时间', 19, TEXT, True, align='center')

# 周期与日期：先选择粒度，再浏览具体范围。
a.box((16, 102, 396, 144), '#17191A', 12)
a.box((144, 106, 268, 140), '#35393B', 9)
for x, label, selected in [(80, '周', False), (206, '月', True), (332, '年', False)]:
    a.text(x, 113, label, 14, TEXT if selected else SECONDARY, selected, align='center')
a.chevron(38, 172, -1, SECONDARY, 5)
a.chevron(374, 172, 1, SECONDARY, 5)
a.text(206, 160, '2026年10月', 19, TEXT, True, align='center')
a.text(206, 192, '普通视频 · 实际观看时长', 12, SECONDARY, align='center')

# 概览：一个主指标，三项辅助指标；比较说明不使用好坏颜色。
a.box((16, 228, 396, 428), SURFACE, 16, '#282A2C')
a.text(34, 246, '观看时长', 13, SECONDARY)
x = 34
x += a.text(x, 275, '12', 46, TEXT, True, True) + 5
x += a.text(x, 298, '小时', 15, SECONDARY) + 12
x += a.text(x, 275, '48', 46, TEXT, True, True) + 5
a.text(x, 298, '分', 15, SECONDARY)
a.text(35, 336, '较前31天多 1小时12分', 12, SECONDARY)
a.line([(34, 365), (378, 365)], '#303234')
for x, label, value in [(34, '日均时长', '24分46秒'), (162, '视频数', '18'), (282, '打开次数', '57')]:
    a.text(x, 380, label, 11, SECONDARY)
    a.text(x, 400, value, 17, TEXT, True)

# 趋势：每根柱子对应一个明确日期段，数值合计与概览一致。
a.box((16, 444, 396, 696), SURFACE, 16, '#282A2C')
a.text(34, 464, '观看趋势', 17, TEXT, True)
a.box((300, 462, 378, 487), '#262B2D', 7)
a.text(339, 468, '按周汇总', 11, SECONDARY, align='center')
a.text(34, 495, '10月1日—31日', 11, SECONDARY)
plot_left, plot_right, plot_top, baseline = 67, 377, 541, 642
for tick in (0, 120, 240):
    y = baseline - tick/240*(baseline-plot_top)
    a.line([(plot_left, y), (plot_right, y)], '#303234')
    a.text(56, y-5, '0' if tick == 0 else f'{tick//60}小时', 9, MUTED, align='right')
values = [108, 165, 240, 156, 99]
ranges = ['1—3日', '4—10日', '11—17日', '18—24日', '25—31日']
for i, value in enumerate(values):
    cx = 91 + i*63
    h = value/240*(baseline-plot_top)
    a.box((cx-10, baseline-h, cx+10, baseline), ACCENT, 4)
    a.box((cx-10, baseline-4, cx+10, baseline), ACCENT)
    a.text(cx, 653, ranges[i], 9, SECONDARY, align='center')
    if value == max(values):
        a.text(cx, baseline-h-23, '4小时', 11, TEXT, True, align='center')

# 高峰时段：四行共享比例；零值不绘制数据条。
a.box((16, 712, 396, 938), SURFACE, 16, '#282A2C')
a.text(34, 732, '高峰时段', 17, TEXT, True)
a.text(34, 762, '按一天中的观看时间汇总', 11, SECONDARY)
peaks = [('早上', '06—12时', 92), ('下午', '12—18时', 158),
         ('晚上', '18—24时', 428), ('夜间', '00—06时', 90)]
for i, (label, hours, value) in enumerate(peaks):
    cy = 801+i*33
    a.text(34, cy-5, label, 12, TEXT)
    a.text(72, cy-3, hours, 9, SECONDARY)
    bx, bw = 143, 148
    a.box((bx, cy, bx+bw, cy+7), '#253034', 3)
    length = bw*value/428
    a.box((bx, cy, bx+length, cy+7), ACCENT, 3)
    a.box((bx, cy, bx+3, cy+7), ACCENT)
    a.text(378, cy-5, f'{value//60}小时{value%60:02d}分', 11, TEXT, align='right')

# 排行：切换展示同一视频集合的两种排序，本稿展示观看时长排序。
a.box((16, 954, 396, 1369), SURFACE, 16, '#282A2C')
a.text(34, 974, '视频排行', 17, TEXT, True)
a.text(378, 978, '前五名', 11, SECONDARY, align='right')
a.box((34, 1010, 378, 1046), '#101213', 9)
a.box((37, 1013, 205, 1043), '#35393B', 7)
a.text(121, 1020, '观看时长', 12, TEXT, True, align='center')
a.text(291, 1020, '打开次数', 12, SECONDARY, align='center')


def thumbnail(kind):
    im = new_canvas(58, 42, '#26353B')
    d = ImageDraw.Draw(im)
    def poly(points, color):
        d.polygon([(round(x*S), round(y*S)) for x, y in points], fill=color)
    if kind == 0:
        d.rectangle((0, 0, 58*S, 42*S), fill='#9FAEA3')
        poly([(0,34),(15,10),(34,36)], '#627C70')
        poly([(17,42),(38,14),(58,37),(58,42)], '#3D6255')
        poly([(0,35),(58,29),(58,42),(0,42)], '#29483B')
    elif kind == 1:
        d.rectangle((0, 0, 58*S, 42*S), fill='#35444B')
        d.ellipse((33*S, 5*S, 44*S, 16*S), fill='#C4C2A2')
        poly([(0,28),(58,24),(58,42),(0,42)], '#1B292B')
        for xx in (12,25,37,46):
            d.rectangle((xx*S, 24*S, (xx+4)*S, 34*S), fill='#9A8060')
    elif kind == 2:
        d.rectangle((0, 0, 58*S, 42*S), fill='#BE9B87')
        d.ellipse((35*S, 10*S, 44*S, 19*S), fill='#E1C3A0')
        d.rectangle((0, 25*S, 58*S, 42*S), fill='#4E7479')
        d.line((0,32*S,58*S,32*S), fill='#9DB4AA', width=S)
    elif kind == 3:
        d.rectangle((0,0,58*S,42*S), fill='#71868F')
        for xx, yy, ww in [(0,19,10),(12,9,12),(27,16,9),(39,5,12),(53,17,5)]:
            d.rectangle((xx*S,yy*S,(xx+ww)*S,42*S), fill='#31454F')
        for xx, yy in [(16,14),(20,20),(43,11),(47,18),(31,23),(6,27)]:
            d.rectangle((xx*S,yy*S,(xx+2)*S,(yy+3)*S), fill='#AFAC8B')
    else:
        d.rectangle((0,0,58*S,42*S), fill='#9D9381')
        poly([(0,42),(15,12),(33,42)], '#4C6354')
        poly([(23,42),(43,6),(58,42)], '#304D40')
        d.line((29*S,42*S,33*S,26*S), fill='#BEAB8A', width=4*S)
    mask = Image.new('L', im.size, 0)
    ImageDraw.Draw(mask).rounded_rectangle((0,0,58*S-1,42*S-1),radius=5*S,fill=255)
    return im, mask

rows = [('山野之间 · 秋天的第一次远行',156,8), ('2026 国庆家庭聚会',124,6),
        ('海边日落',102,5), ('城市漫步',86,7), ('周末的森林徒步',68,4)]
for i, (name, duration, opens) in enumerate(rows):
    y = 1065+i*58
    a.text(35, y+10, str(i+1), 13, SECONDARY, True, True)
    thumb, mask = thumbnail(i)
    app.paste(thumb, (55*S, y*S), mask)
    a.ellipsis(124, y+1, name, 250, 12, TEXT)
    a.text(124, y+23, f'{duration//60}小时{duration%60:02d}分', 12, TEXT, True)
    a.text(378, y+24, f'{opens}次打开', 10, SECONDARY, align='right')
    if i < 4:
        a.line([(124,y+49),(378,y+49)], '#2A2B2D')

a.text(206, 1390, '日均时长包含本月未观看的日期', 10, MUTED, align='center')
a.box((151, 1428, 261, 1432), '#D9DCDD', 2)

# 画板：左侧为完整长页，右侧为设计注释，确保提案和真实应用截图可区分。
board = new_canvas(1200, 1750, BG)
b = Canvas(board)
b.text(88, 49, '屏幕时间', 32, TEXT, True)
b.text(88, 100, 'Android 手机端 / 页面设计提案', 14, SECONDARY)
b.text(1112, 65, 'JellyCine', 20, TEXT, True, True, align='right')
b.text(1112, 102, '月视图 · 示例数据', 12, SECONDARY, align='right')
b.line([(88,132),(1112,132)], '#30383D')
b.box((87, 155, 521, 1621), '#08090A', 27, '#3D4448', 1)
b.box((94, 162, 514, 1614), '#000000', 22)
mask = Image.new('L', app.size, 0)
ImageDraw.Draw(mask).rounded_rectangle((0,0,app.width-1,app.height-1),radius=18*S,fill=255)
board.paste(app, (98*S,173*S), mask)

b.box((620, 192, 654, 196), ACCENT, 2)
b.text(620, 218, '先看懂，再深入', 30, TEXT, True)
for i, line in enumerate(['沿用黑灰底色与青色图表，', '让时长、统计范围和观看习惯更清楚。']):
    b.text(620, 271+i*25, line, 15, SECONDARY)


def note(y, title, lines):
    b.line([(620,y),(1112,y)], '#30383D')
    b.text(620, y+24, title, 20, TEXT, True)
    for i, line in enumerate(lines):
        b.text(620, y+64+i*26, line, 14, SECONDARY)

note(391, '主次更明确', ['观看时长作为主指标。', '日均、视频数和打开次数集中呈现，', '比较文案说明参照时段，不判断增减好坏。'])
note(603, '图表说清楚每根柱子', ['月视图明确显示“按周汇总”，', '横轴直接给出对应日期段。', '保留统一基线，只标出最高值。'])
note(815, '数据范围表达准确', ['使用“普通视频 · 实际观看时长”，', '去掉固定的“本机”限定，', '兼容已同步到本地的跨设备观看记录。'])
note(1027, '排行集中，切换比较', ['尝试将两份排行整合到一个区域，', '通过“观看时长 / 打开次数”切换。', '标题、主指标与打开次数各有明确位置。'])

b.text(620, 1299, '沿用现有视觉基础', 16, TEXT, True)
for i, (color, label) in enumerate([('#000000','页面'),(SURFACE,'卡片'),(ACCENT,'图表'),(TEXT,'主文字')]):
    x = 620+i*118
    b.box((x, 1341, x+92, 1389), color, 8, '#394046' if i<2 else None)
    b.text(x, 1402, label, 12, SECONDARY)
b.text(620, 1472, '静态长页稿', 13, TEXT, True)
b.text(620, 1500, '页面内容按滚动顺序完整展开。', 13, SECONDARY)
b.text(620, 1526, '此图为设计提案，尚未修改 Android 页面。', 13, SECONDARY)
b.line([(88,1660),(1112,1660)], '#30383D')
b.text(88, 1682, '示例数据：2026年10月，共31天；累计观看12小时48分。', 12, SECONDARY)
b.text(1112, 1682, '界面设计稿 / 01', 12, SECONDARY, align='right')

# 数值与基本配色验证：单系列不需要分类色差校验，检查标记和文本对比度。
assert sum(values) == 768
assert sum(p[2] for p in peaks) == 768
assert sum(r[1] for r in rows) < 768
assert round(768*60/31) == 1486

def luminance(color):
    rgb = [int(color[i:i+2],16)/255 for i in (1,3,5)]
    channels = [v/12.92 if v<=0.04045 else ((v+0.055)/1.055)**2.4 for v in rgb]
    return sum(v*w for v,w in zip(channels,(0.2126,0.7152,0.0722)))

def contrast(c1,c2):
    hi,lo = sorted([luminance(c1),luminance(c2)], reverse=True)
    return (hi+0.05)/(lo+0.05)

for fg, bg, minimum in [(ACCENT,SURFACE,3),(TEXT,SURFACE,4.5),(SECONDARY,SURFACE,4.5),
                         (MUTED,SURFACE,4.5),(SECONDARY,BG,4.5)]:
    ratio = contrast(fg,bg)
    assert ratio >= minimum, (fg,bg,ratio)
    print(f'对比度 {fg} / {bg}: {ratio:.2f}:1，通过')

path = OUT / 'screen-time-design.png'
board.save(path, optimize=True)
print(f'已生成：{path}')
print(f'尺寸：{board.width} × {board.height}')
