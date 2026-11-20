# 简单图像分类识别系统

本项目是课程作业“简单图像分类识别系统设计与实现”的完整代码。系统使用 Python、PyTorch 和 MobileNetV3-Small 对日常物品图片分类，满足至少 3 类分类、图片预处理、模型训练、准确率评估，以及单张图片预测和置信度输出的要求。

## 1. 技术选型

- **Python 3.13**：项目开发语言（依赖已按 cp313 安装，见 `requirements.txt`）。
- **PyTorch / torchvision**：模型训练、数据加载和图像变换。
- **MobileNetV3-Small**：轻量级卷积神经网络，适合普通电脑训练和部署。
- **Pillow**：图片读取和 RGB 格式统一。
- **Streamlit**：可选的本地图形网页界面。

## 2. 系统架构

```text
图片数据集
    |
    v
读取图片 -> Resize(224x224) -> 归一化/数据增强 -> DataLoader
                                                   |
                                                   v
                                        MobileNetV3-Small 模型
                                                   |
                                                   v
                              Softmax 概率 -> 类别名称 + 置信度
                                                   |
                                                   v
                                验证集准确率 / 单张图片识别界面
```

## 3. 分类逻辑与评价指标

模型最后一层输出每一个类别的分数。Softmax 将分数转换为各类别的概率，概率最大的类别就是识别结果；该最大概率即为系统输出的置信度。

验证集准确率的计算公式为：

```text
准确率 = 预测正确的图片数量 / 验证集图片总数量
```

训练脚本在每一轮结束时计算验证准确率，并按 **（验证准确率, 验证损失）** 双键比较，保存指标最优的模型到 `models/best_model.pth`。只用准确率单键比较时，一旦准确率提前饱和（本项目第 1 轮即为 100%），后续更优的轮次不会被保存，因此加入验证损失作为第二判据。

## 4. 数据集

当前系统包含 `apple`、`bottle`、`keyboard` 和 `phone` 四个类别，共 **28 张**图片：

```text
data/
  train/            # 每类 5 张，共 20 张
    apple/  bottle/  keyboard/  phone/
  val/              # 每类 2 张，共 8 张
    apple/  bottle/  keyboard/  phone/
```

类别文件夹名称将作为最终输出的类别标签。图片可为 JPG、JPEG、PNG、BMP 或 WEBP。训练集与验证集下的类别文件夹必须完全相同。

### 4.1 数据来源与限制（重要）

- `apple`、`bottle`、`keyboard` 三类是 **2048×2048 的真实照片**。
- `phone` 类是由 `generate_phone_samples.py` **用程序绘制的示意图片**（512×512，渐变背景 + 圆角机身 + 图标），用于演示第四类接入流程，**不是真实手机照片**。

因此本项目在验证集上的准确率只能说明训练、数据读取、类别映射和推理链路可以正常工作，**不能作为真实场景泛化能力的依据**。真实评估需要补充每类更多、角度和背景更丰富的实拍图片，并保留独立测试集。

`test_images/` 下的 6 张外部图片（pexels 素材与网页截图）不参与训练和验证，仅用于人工观察模型在训练分布之外的输出。

## 5. 安装与运行

### 5.1 安装依赖

```powershell
py -m pip install -r requirements.txt
```

如需重新生成 Word 报告，再安装报告依赖：

```powershell
py -m pip install -r requirements-dev.txt
```

### 5.2 训练

```powershell
py train.py --epochs 8
```

如果网络环境无法下载预训练权重，可使用：

```powershell
py train.py --epochs 12 --no-pretrained
```

训练结束后会在 `models/` 下生成 `best_model.pth` 和 `training_summary.json`（含逐轮 loss/accuracy 与最佳轮次）。

### 5.3 单张图片识别

```powershell
py predict.py "test_images/phone_pexels.jpg"
```

输出预测类别、置信度以及四个类别的完整概率。

### 5.4 网页界面

```powershell
py -m streamlit run app.py
```

浏览器打开终端显示的地址，上传图片并点击“开始识别”即可。模型通过 `st.cache_resource` 只加载一次，重复点击不会重复读盘。

### 5.5 外部图片评测

```powershell
py evaluate_test_images.py
```

对 `test_images/` 下的图片逐张预测，期望类别取自文件名前缀（如 `apple_pexels.jpg` → `apple`），结果写入 `models/test_images_report.json`，报告第 6.5 节直接读取该文件。

### 5.6 重新生成报告

```powershell
py generate_report_assets.py   # 重新生成 report_assets/ 下的图表与 phone_probability.json
py build_report.py             # 生成 Word 报告
```

`build_report.py` 中的准确率、损失、最佳轮次、手机样例置信度、外部图片结果全部从 `models/training_summary.json`、`report_assets/phone_probability.json`、`models/test_images_report.json` 读取，重训后重新生成即可保持一致。

## 6. 源码说明

| 文件 | 作用 |
| --- | --- |
| `config.py` | 项目路径与训练参数配置 |
| `utils.py` | 图片读取、大小归一化、数据增强和随机种子 |
| `model.py` | MobileNetV3-Small 模型定义 |
| `train.py` | 读取数据、训练模型、验证准确率、保存最佳模型 |
| `predict.py` | 单张图片类别和置信度预测（`load_classifier` + `classify_image`） |
| `evaluate_test_images.py` | 在外部图片目录上批量评测并输出 JSON 结果 |
| `app.py` | Streamlit 上传图片识别界面 |
| `generate_phone_samples.py` | 生成 phone 类的示意样本（仅用于演示） |
| `generate_report_assets.py` | 生成报告所需图表 |
| `build_report.py` | 生成 Word 格式课程报告 |

## 7. 可写入报告的实验结论

本系统通过迁移学习使用在 ImageNet 上预训练的 MobileNetV3-Small 参数，降低了小规模数据集的训练难度。训练阶段对图片进行了统一尺寸、归一化、随机翻转和小角度旋转处理，以提升模型对拍摄角度与光照变化的适应能力。

选模采用（验证准确率，验证损失）双键比较。若只用准确率单键比较，由于第 1 轮验证准确率即达到 100%，后续更优轮次永远不会覆盖保存，最终留下的是验证损失最高（0.4795）、训练最不充分的那一轮参数。改为双键比较后，保存的是第 8 轮参数（验证损失 0.0121）。

实测结果：

| 评测对象 | 结果 |
| --- | --- |
| 验证集（8 张，参与选模） | 100.00% |
| 外部图片（6 张，未参与训练与验证） | 4/6 = 66.67% |

外部图片中两张真实键盘照片被以 95.37% 和 91.99% 的置信度误判为 phone，说明模型学到的更接近训练图片的构图、背景与色调特征，而不是类别本身的稳定判别特征。因此**验证集的 100% 不能外推为真实场景准确率**；受限于 28 张样本、每类仅 2 张验证图片以及 phone 类为程序生成样本，本项目结论应表述为"流程正确、泛化能力未经验证"。
