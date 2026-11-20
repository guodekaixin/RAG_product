"""Streamlit user interface for image classification."""

import tempfile
from pathlib import Path

import streamlit as st
from PIL import Image

from config import DEFAULT_MODEL_PATH
from predict import classify_image, load_classifier

st.set_page_config(page_title="日常物品图像识别", page_icon=":camera:", layout="wide")
st.title("日常物品图像识别系统")
st.caption("上传一张图片，系统将输出预测类别与置信度。")


@st.cache_resource(show_spinner=False)
def get_classifier(model_path: str):
    """Load the checkpoint once per session instead of once per click."""
    return load_classifier(Path(model_path))


if not DEFAULT_MODEL_PATH.exists():
    st.warning("尚未检测到训练好的模型。请先按 README.md 准备数据并执行 python train.py。")
    st.stop()

image_column, result_column = st.columns([1, 1], gap="large")

with image_column:
    uploaded_file = st.file_uploader("选择图片", type=["jpg", "jpeg", "png", "bmp", "webp"])
    recognize = st.button("开始识别", type="primary", disabled=uploaded_file is None)
    if uploaded_file is not None:
        image = Image.open(uploaded_file).convert("RGB")
        preview_image = image.copy()
        preview_image.thumbnail((560, 360))
        st.image(preview_image, caption="待识别图片")

with result_column:
    st.subheader("识别结果")
    if uploaded_file is None:
        st.info("请选择一张图片后开始识别。")
    elif recognize:
        suffix = Path(uploaded_file.name).suffix or ".jpg"
        with tempfile.NamedTemporaryFile(suffix=suffix, delete=False) as temporary_file:
            temporary_file.write(uploaded_file.getvalue())
            temporary_path = temporary_file.name
        try:
            with st.spinner("正在分析图片..."):
                model, classes, device = get_classifier(str(DEFAULT_MODEL_PATH))
                label, confidence, scores = classify_image(model, classes, device, temporary_path)
            st.success(f"识别结果：{label}")
            st.metric("置信度", f"{confidence:.2%}")
            st.bar_chart({category: score for category, score in scores})
        finally:
            Path(temporary_path).unlink(missing_ok=True)
