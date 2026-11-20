"""Generate report figures from the current dataset, model, and training outputs."""

import json
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

from predict import predict_image


ROOT = Path(__file__).resolve().parent
ASSET_DIR = ROOT / "report_assets"
FONT_PATH = Path(r"C:\Windows\Fonts\msyh.ttc")
COLORS = {
    "navy": "#1F4E79",
    "blue": "#2F75B5",
    "green": "#548235",
    "orange": "#C55A11",
    "light": "#EEF4F8",
    "grid": "#C9D5E3",
    "text": "#243447",
    "white": "#FFFFFF",
}


def font(size, bold=False):
    index = 1 if bold else 0
    return ImageFont.truetype(str(FONT_PATH), size=size, index=index)


def centered(draw, xy, text, text_font, fill=COLORS["text"]):
    box = draw.textbbox((0, 0), text, font=text_font)
    x, y = xy
    draw.text((x - (box[2] - box[0]) / 2, y - (box[3] - box[1]) / 2), text, font=text_font, fill=fill)


def rounded_box(draw, box, fill, outline=COLORS["navy"], radius=20, width=3):
    draw.rounded_rectangle(box, radius=radius, fill=fill, outline=outline, width=width)


def arrow(draw, start, end, fill=COLORS["navy"], width=5):
    draw.line([start, end], fill=fill, width=width)
    x1, y1 = start
    x2, y2 = end
    if abs(x2 - x1) >= abs(y2 - y1):
        points = [(x2, y2), (x2 - 18, y2 - 10), (x2 - 18, y2 + 10)] if x2 > x1 else [(x2, y2), (x2 + 18, y2 - 10), (x2 + 18, y2 + 10)]
    else:
        points = [(x2, y2), (x2 - 10, y2 - 18), (x2 + 10, y2 - 18)] if y2 > y1 else [(x2, y2), (x2 - 10, y2 + 18), (x2 + 10, y2 + 18)]
    draw.polygon(points, fill=fill)


def chart_base(title, y_label):
    image = Image.new("RGB", (1600, 920), COLORS["white"])
    draw = ImageDraw.Draw(image)
    centered(draw, (800, 58), title, font(36, True), COLORS["navy"])
    draw.text((85, 112), y_label, font=font(24), fill=COLORS["text"])
    return image, draw


def save_dataset_distribution():
    counts = {}
    for split in ("train", "val"):
        counts[split] = {d.name: len(list(d.glob("*"))) for d in sorted((ROOT / "data" / split).iterdir()) if d.is_dir()}
    classes = sorted(counts["train"])
    image, draw = chart_base("图 4-2 四类物品数据集样本分布", "图片数量")
    left, top, right, bottom = 170, 180, 1510, 760
    for step in range(0, 7):
        y = bottom - step * (bottom - top) / 6
        draw.line((left, y, right, y), fill=COLORS["grid"], width=2)
        centered(draw, (120, y), str(step), font(20), COLORS["text"])
    train_color, val_color = COLORS["blue"], COLORS["orange"]
    group_width = (right - left) / len(classes)
    for i, cls in enumerate(classes):
        cx = left + group_width * (i + 0.5)
        for offset, split, color in ((-54, "train", train_color), (54, "val", val_color)):
            value = counts[split][cls]
            bar_w = 78
            bar_h = (bottom - top) * value / 6
            draw.rounded_rectangle((cx + offset - bar_w / 2, bottom - bar_h, cx + offset + bar_w / 2, bottom), radius=8, fill=color)
            centered(draw, (cx + offset, bottom - bar_h - 28), str(value), font(23, True), color)
        centered(draw, (cx, 805), cls, font(26, True), COLORS["text"])
    for x, label, color in ((620, "训练集", train_color), (870, "验证集", val_color)):
        draw.rounded_rectangle((x, 853, x + 30, 880), radius=4, fill=color)
        draw.text((x + 42, 848), label, font=font(22), fill=COLORS["text"])
    image.save(ASSET_DIR / "dataset_distribution.png")


def save_training_metrics():
    summary = json.loads((ROOT / "models" / "training_summary.json").read_text(encoding="utf-8"))
    history = summary["history"]
    image = Image.new("RGB", (1600, 920), COLORS["white"])
    draw = ImageDraw.Draw(image)
    centered(draw, (800, 52), "图 6-1 四分类模型训练过程", font(36, True), COLORS["navy"])
    panels = [(100, 145, 770, 780, "训练损失与验证损失", "loss", "train_loss", "val_loss"), (840, 145, 1510, 780, "训练准确率与验证准确率", "accuracy", "train_accuracy", "val_accuracy")]
    for left, top, right, bottom, title, kind, train_key, val_key in panels:
        draw.rounded_rectangle((left, top, right, bottom), radius=18, outline=COLORS["grid"], width=3, fill="#FCFDFE")
        centered(draw, ((left + right) / 2, top + 35), title, font(25, True), COLORS["text"])
        plot_left, plot_top, plot_right, plot_bottom = left + 78, top + 80, right - 32, bottom - 74
        values = [item[train_key] for item in history] + [item[val_key] for item in history]
        vmin, vmax = (0, 1) if kind == "accuracy" else (0, max(values) * 1.12)
        for step in range(6):
            ratio = step / 5
            y = plot_bottom - ratio * (plot_bottom - plot_top)
            value = vmin + ratio * (vmax - vmin)
            draw.line((plot_left, y, plot_right, y), fill=COLORS["grid"], width=1)
            label = f"{value:.1f}" if kind == "loss" else f"{value:.0%}"
            draw.text((left + 12, y - 12), label, font=font(17), fill=COLORS["text"])
        for index, item in enumerate(history):
            x = plot_left + index * (plot_right - plot_left) / max(len(history) - 1, 1)
            centered(draw, (x, plot_bottom + 28), str(item["epoch"]), font(17), COLORS["text"])
        for key, color, label in ((train_key, COLORS["blue"], "训练"), (val_key, COLORS["orange"], "验证")):
            points = []
            for index, item in enumerate(history):
                x = plot_left + index * (plot_right - plot_left) / max(len(history) - 1, 1)
                y = plot_bottom - (item[key] - vmin) / max(vmax - vmin, 1e-9) * (plot_bottom - plot_top)
                points.append((x, y))
            draw.line(points, fill=color, width=5)
            for point in points:
                draw.ellipse((point[0] - 5, point[1] - 5, point[0] + 5, point[1] + 5), fill=color)
            legend_x = left + 160 if key == train_key else left + 340
            draw.line((legend_x, bottom - 35, legend_x + 35, bottom - 35), fill=color, width=5)
            draw.text((legend_x + 45, bottom - 50), label, font=font(19), fill=COLORS["text"])
    image.save(ASSET_DIR / "training_metrics.png")


def save_phone_probability():
    sample = ROOT / "data" / "val" / "phone" / "phone_06.png"
    predicted, confidence, scores = predict_image(sample)
    probabilities = dict(scores)
    image, draw = chart_base("图 6-2 手机验证图片的类别概率", "预测概率")
    left, top, right, bottom = 260, 190, 1490, 755
    for step in range(0, 6):
        y = bottom - step * (bottom - top) / 5
        draw.line((left, y, right, y), fill=COLORS["grid"], width=2)
        centered(draw, (190, y), f"{step * 20}%", font(20), COLORS["text"])
    colors = [COLORS["blue"], COLORS["orange"], COLORS["green"], COLORS["navy"]]
    classes = sorted(probabilities)
    group_width = (right - left) / len(classes)
    for i, cls in enumerate(classes):
        value = probabilities[cls]
        cx = left + group_width * (i + 0.5)
        bar_h = (bottom - top) * value
        color = COLORS["green"] if cls == "phone" else colors[i]
        draw.rounded_rectangle((cx - 72, bottom - bar_h, cx + 72, bottom), radius=8, fill=color)
        value_label = f"{value:.2%}" if value >= 0.005 else f"{value * 100:.4f}%"
        centered(draw, (cx, bottom - bar_h - 32), value_label, font(23, True), color)
        centered(draw, (cx, 807), cls, font(26, True), COLORS["text"])
    centered(draw, (800, 870), f"最终预测类别：{predicted}    置信度：{confidence * 100:.4f}%", font(25, True), COLORS["navy"])
    image.save(ASSET_DIR / "phone_probability.png")
    (ASSET_DIR / "phone_probability.json").write_text(json.dumps({
        "sample": sample.relative_to(ROOT).as_posix(),
        "predicted": predicted,
        "confidence": confidence,
        "probabilities": probabilities,
    }, ensure_ascii=False, indent=2), encoding="utf-8")


def save_sample_grid():
    classes = ["apple", "bottle", "keyboard", "phone"]
    image = Image.new("RGB", (1600, 980), COLORS["white"])
    draw = ImageDraw.Draw(image)
    centered(draw, (800, 48), "图 4-3 四类物品训练样本示例", font(36, True), COLORS["navy"])
    card_w, card_h = 330, 720
    for i, cls in enumerate(classes):
        x = 105 + i * 375
        y = 130
        rounded_box(draw, (x, y, x + card_w, y + card_h), COLORS["light"], outline=COLORS["grid"], radius=18, width=3)
        source = next((ROOT / "data" / "train" / cls).glob("*"))
        sample = Image.open(source).convert("RGB")
        sample.thumbnail((285, 590))
        px = x + (card_w - sample.width) // 2
        py = y + 55 + (590 - sample.height) // 2
        image.paste(sample, (px, py))
        centered(draw, (x + card_w / 2, y + 32), cls, font(26, True), COLORS["text"])
        centered(draw, (x + card_w / 2, y + 675), "训练样本", font(21), COLORS["text"])
    centered(draw, (800, 915), "每类当前包含 5 张训练图片与 2 张验证图片", font(25), COLORS["text"])
    image.save(ASSET_DIR / "sample_grid.png")


def save_pipeline():
    image = Image.new("RGB", (1600, 620), COLORS["white"])
    draw = ImageDraw.Draw(image)
    centered(draw, (800, 46), "图 1-1 图像分类训练与预测流程", font(36, True), COLORS["navy"])
    boxes = [
        (70, 190, 325, 400, "图片数据", "训练集与验证集"),
        (415, 190, 670, 400, "预处理", "缩放、增强、归一化"),
        (760, 190, 1015, 400, "模型计算", "MobileNetV3-Small"),
        (1105, 190, 1360, 400, "结果输出", "类别、置信度、图表"),
    ]
    accents = [COLORS["blue"], COLORS["green"], COLORS["orange"], COLORS["navy"]]
    for i, (left, top, right, bottom, title, note) in enumerate(boxes):
        rounded_box(draw, (left, top, right, bottom), COLORS["light"], accents[i], 20, 4)
        centered(draw, ((left + right) / 2, 255), title, font(28, True), accents[i])
        centered(draw, ((left + right) / 2, 320), note, font(21), COLORS["text"])
        if i < len(boxes) - 1:
            arrow(draw, (right + 15, 295), (boxes[i + 1][0] - 15, 295), COLORS["navy"], 5)
    centered(draw, (800, 500), "训练阶段保存验证准确率最高的模型；预测阶段使用同一套评估预处理。", font(24), COLORS["text"])
    image.save(ASSET_DIR / "pipeline.png")


def save_model_structure():
    image = Image.new("RGB", (1600, 720), COLORS["white"])
    draw = ImageDraw.Draw(image)
    centered(draw, (800, 48), "图 4-4 MobileNetV3-Small 四分类模型推理结构", font(36, True), COLORS["navy"])
    boxes = [
        (85, 250, 320, 470, "输入图像", "3×224×224"),
        (415, 250, 650, 470, "特征提取", "MobileNetV3-Small\n预训练权重"),
        (745, 250, 980, 470, "分类器", "1024 维特征\n线性层输出 4 类"),
        (1075, 250, 1310, 470, "Softmax", "四类概率分布"),
    ]
    accents = [COLORS["blue"], COLORS["green"], COLORS["orange"], COLORS["navy"]]
    for i, (left, top, right, bottom, title, note) in enumerate(boxes):
        rounded_box(draw, (left, top, right, bottom), COLORS["light"], accents[i], 20, 4)
        centered(draw, ((left + right) / 2, 310), title, font(27, True), accents[i])
        for j, line in enumerate(note.split("\n")):
            centered(draw, ((left + right) / 2, 370 + j * 33), line, font(21), COLORS["text"])
        if i < len(boxes) - 1:
            arrow(draw, (right + 15, 360), (boxes[i + 1][0] - 15, 360), COLORS["navy"], 5)
    rounded_box(draw, (395, 555, 1205, 650), "#F9F3E7", COLORS["orange"], 16, 2)
    centered(draw, (800, 602), "预测结果：apple、bottle、keyboard、phone 中概率最高的类别", font(25, True), COLORS["text"])
    image.save(ASSET_DIR / "model_structure.png")


def main():
    ASSET_DIR.mkdir(exist_ok=True)
    save_pipeline()
    save_dataset_distribution()
    save_sample_grid()
    save_model_structure()
    save_training_metrics()
    save_phone_probability()
    print(f"Generated report assets in {ASSET_DIR}")


if __name__ == "__main__":
    main()
