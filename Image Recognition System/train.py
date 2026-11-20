"""Train and evaluate the image classification model.

Dataset layout:
data/
  train/apple/*.jpg
  train/bottle/*.jpg
  train/keyboard/*.jpg
  train/phone/*.jpg
  val/apple/*.jpg
  val/bottle/*.jpg
  val/keyboard/*.jpg
  val/phone/*.jpg

Model selection uses (validation accuracy, -validation loss) as the comparison
key, so that among epochs with identical accuracy the one with the lower
validation loss is kept. Comparing accuracy alone would keep the first epoch
whenever accuracy saturates early.
"""

import argparse
import json
from pathlib import Path

import torch
from torch import nn, optim
from torch.utils.data import DataLoader
from torchvision.datasets import ImageFolder
from tqdm import tqdm

from config import (DATA_DIR, DEFAULT_BATCH_SIZE, DEFAULT_EPOCHS,
                    DEFAULT_LEARNING_RATE, DEFAULT_MODEL_PATH, RANDOM_SEED)
from model import build_model
from utils import ensure_dir, get_eval_transform, get_train_transform, set_seed


def evaluate(model: nn.Module, loader: DataLoader, criterion: nn.Module, device: torch.device):
    model.eval()
    total_loss = 0.0
    correct = 0
    total = 0
    with torch.no_grad():
        for images, labels in loader:
            images, labels = images.to(device), labels.to(device)
            logits = model(images)
            total_loss += criterion(logits, labels).item() * labels.size(0)
            correct += (logits.argmax(dim=1) == labels).sum().item()
            total += labels.size(0)
    return total_loss / total, correct / total


def parse_args():
    parser = argparse.ArgumentParser(description="Train a simple image classifier")
    parser.add_argument("--data-dir", type=Path, default=DATA_DIR)
    parser.add_argument("--epochs", type=int, default=DEFAULT_EPOCHS)
    parser.add_argument("--batch-size", type=int, default=DEFAULT_BATCH_SIZE)
    parser.add_argument("--lr", type=float, default=DEFAULT_LEARNING_RATE)
    parser.add_argument("--no-pretrained", action="store_true", help="Do not download ImageNet weights")
    return parser.parse_args()


def main():
    args = parse_args()
    set_seed(RANDOM_SEED)
    train_dir, val_dir = args.data_dir / "train", args.data_dir / "val"
    if not train_dir.exists() or not val_dir.exists():
        raise FileNotFoundError("Missing data/train or data/val. See README.md for the required folder layout.")

    train_set = ImageFolder(train_dir, transform=get_train_transform())
    val_set = ImageFolder(val_dir, transform=get_eval_transform())
    if len(train_set.classes) < 3:
        raise ValueError("At least three category folders are required.")
    if train_set.classes != val_set.classes:
        raise ValueError("Training and validation category folders must match exactly.")

    device = torch.device("cuda" if torch.cuda.is_available() else "cpu")
    train_loader = DataLoader(train_set, batch_size=args.batch_size, shuffle=True, num_workers=0)
    val_loader = DataLoader(val_set, batch_size=args.batch_size, shuffle=False, num_workers=0)
    model = build_model(len(train_set.classes), not args.no_pretrained).to(device)
    criterion = nn.CrossEntropyLoss()
    optimizer = optim.Adam(model.parameters(), lr=args.lr)

    ensure_dir(DEFAULT_MODEL_PATH.parent)
    best_accuracy = -1.0
    best_loss = float("inf")
    best_epoch = 0
    history = []
    print(f"Device: {device}; classes: {train_set.classes}")
    for epoch in range(1, args.epochs + 1):
        model.train()
        running_loss = 0.0
        correct = 0
        total = 0
        progress = tqdm(train_loader, desc=f"Epoch {epoch}/{args.epochs}")
        for images, labels in progress:
            images, labels = images.to(device), labels.to(device)
            optimizer.zero_grad()
            logits = model(images)
            loss = criterion(logits, labels)
            loss.backward()
            optimizer.step()
            running_loss += loss.item() * labels.size(0)
            correct += (logits.argmax(dim=1) == labels).sum().item()
            total += labels.size(0)
            progress.set_postfix(loss=f"{loss.item():.4f}")

        train_loss = running_loss / total
        train_accuracy = correct / total
        val_loss, val_accuracy = evaluate(model, val_loader, criterion, device)
        history.append({
            "epoch": epoch,
            "train_loss": train_loss,
            "train_accuracy": train_accuracy,
            "val_loss": val_loss,
            "val_accuracy": val_accuracy,
        })
        print(
            f"Epoch {epoch}: train_loss={train_loss:.4f}, "
            f"train_accuracy={train_accuracy:.2%}, val_loss={val_loss:.4f}, val_accuracy={val_accuracy:.2%}"
        )
        if (val_accuracy, -val_loss) > (best_accuracy, -best_loss):
            best_accuracy = val_accuracy
            best_loss = val_loss
            best_epoch = epoch
            torch.save({
                "model_state": model.state_dict(),
                "classes": train_set.classes,
                "image_size": 224,
                "val_accuracy": val_accuracy,
                "val_loss": val_loss,
                "epoch": epoch,
            }, DEFAULT_MODEL_PATH)
            print(f"Saved best model to {DEFAULT_MODEL_PATH} (epoch {epoch})")

    metadata_path = DEFAULT_MODEL_PATH.parent / "training_summary.json"
    metadata_path.write_text(json.dumps({
        "classes": train_set.classes,
        "best_val_accuracy": best_accuracy,
        "best_val_loss": best_loss,
        "best_epoch": best_epoch,
        "history": history,
    }, ensure_ascii=False, indent=2), encoding="utf-8")
    print(f"Training complete. Best validation accuracy: {best_accuracy:.2%}")


if __name__ == "__main__":
    main()
