"""Evaluate the trained model on a folder of images outside the train/val split.

Usage:
    py evaluate_test_images.py
    py evaluate_test_images.py --image-dir test_images --output models/test_images_report.json

The expected label is taken from the filename prefix before the first "_",
e.g. ``apple_pexels.jpg`` -> ``apple``. Files whose prefix is not a known class
are reported with ``expected: null`` and are excluded from the accuracy count.
"""

import argparse
import json
from pathlib import Path

from config import DEFAULT_MODEL_PATH
from predict import classify_image, load_classifier

IMAGE_SUFFIXES = {".jpg", ".jpeg", ".png", ".bmp", ".webp"}


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--image-dir", type=Path, default=Path("test_images"))
    parser.add_argument("--model", type=Path, default=DEFAULT_MODEL_PATH)
    parser.add_argument("--output", type=Path, default=Path("models/test_images_report.json"))
    args = parser.parse_args()

    if not args.image_dir.is_dir():
        raise FileNotFoundError(f"图片目录不存在：{args.image_dir}")
    if not args.model.exists():
        raise FileNotFoundError(f"模型文件不存在：{args.model}")

    model, classes, device = load_classifier(args.model)
    known = set(classes)

    items = []
    for path in sorted(args.image_dir.iterdir()):
        if not path.is_file() or path.suffix.lower() not in IMAGE_SUFFIXES:
            continue
        prefix = path.stem.split("_")[0].lower()
        expected = prefix if prefix in known else None
        label, confidence, scores = classify_image(model, classes, device, path)
        items.append({
            "file": path.name,
            "expected": expected,
            "predicted": label,
            "confidence": confidence,
            "correct": None if expected is None else label == expected,
            "scores": {name: float(score) for name, score in scores},
        })

    evaluated = [item for item in items if item["correct"] is not None]
    correct = sum(1 for item in evaluated if item["correct"])
    accuracy = correct / len(evaluated) if evaluated else None

    report = {
        "model": str(args.model),
        "image_dir": str(args.image_dir),
        "classes": classes,
        "evaluated": len(evaluated),
        "correct": correct,
        "accuracy": accuracy,
        "items": items,
    }
    args.output.parent.mkdir(parents=True, exist_ok=True)
    args.output.write_text(json.dumps(report, ensure_ascii=False, indent=2), encoding="utf-8")

    print(f"{'文件':<26}{'期望':<12}{'预测':<12}{'置信度':>9}  结果")
    for item in items:
        expected = item["expected"] or "-"
        if item["correct"] is None:
            verdict = "跳过（无期望标签）"
        else:
            verdict = "正确" if item["correct"] else "错误"
        print(f"{item['file']:<26}{expected:<12}{item['predicted']:<12}{item['confidence']:>9.2%}  {verdict}")

    if accuracy is None:
        print("\n没有可评估的图片。")
    else:
        print(f"\n外部图片准确率：{correct}/{len(evaluated)} = {accuracy:.2%}")
    print(f"详细结果已写入 {args.output}")


if __name__ == "__main__":
    main()
