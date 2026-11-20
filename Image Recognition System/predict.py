"""Predict the category and confidence of one local image."""

import argparse
from pathlib import Path

import torch

from config import DEFAULT_MODEL_PATH
from model import build_model
from utils import get_eval_transform, load_rgb_image


def load_classifier(model_path: Path):
    device = torch.device("cuda" if torch.cuda.is_available() else "cpu")
    checkpoint = torch.load(model_path, map_location=device, weights_only=False)
    classes = checkpoint["classes"]
    model = build_model(len(classes), use_pretrained=False)
    model.load_state_dict(checkpoint["model_state"])
    model.to(device).eval()
    return model, classes, device


def classify_image(model, classes, device, image_path: str | Path):
    """Run one image through an already loaded model."""
    image = load_rgb_image(image_path)
    tensor = get_eval_transform()(image).unsqueeze(0).to(device)
    with torch.no_grad():
        probabilities = torch.softmax(model(tensor), dim=1)[0].cpu()
    index = int(probabilities.argmax())
    return classes[index], float(probabilities[index]), list(zip(classes, probabilities.tolist()))


def predict_image(image_path: str | Path, model_path: str | Path = DEFAULT_MODEL_PATH):
    """Load the model from disk and classify one image.

    Callers that predict many images should load the classifier once with
    load_classifier() and reuse classify_image() instead.
    """
    model, classes, device = load_classifier(Path(model_path))
    return classify_image(model, classes, device, image_path)


def main():
    parser = argparse.ArgumentParser(description="Recognize one image")
    parser.add_argument("image", type=Path, help="Path to the image to recognize")
    parser.add_argument("--model", type=Path, default=DEFAULT_MODEL_PATH)
    args = parser.parse_args()
    if not args.model.exists():
        raise FileNotFoundError(f"Model not found: {args.model}. Train first with: python train.py")
    label, confidence, probabilities = predict_image(args.image, args.model)
    print(f"Recognition result: {label}")
    print(f"Confidence: {confidence:.2%}")
    print("All categories:")
    for category, score in sorted(probabilities, key=lambda pair: pair[1], reverse=True):
        print(f"  {category}: {score:.2%}")


if __name__ == "__main__":
    main()
