"""Model creation helpers."""

import torch.nn as nn
from torchvision.models import MobileNet_V3_Small_Weights, mobilenet_v3_small


def build_model(num_classes: int, use_pretrained: bool = True) -> nn.Module:
    """Create a MobileNetV3-Small classifier for the requested categories."""
    weights = MobileNet_V3_Small_Weights.DEFAULT if use_pretrained else None
    model = mobilenet_v3_small(weights=weights)
    in_features = model.classifier[3].in_features
    model.classifier[3] = nn.Linear(in_features, num_classes)
    return model
