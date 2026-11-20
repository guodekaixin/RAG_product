import json
from pathlib import Path

from docx import Document
from docx.enum.section import WD_SECTION
from docx.enum.style import WD_STYLE_TYPE
from docx.enum.table import WD_CELL_VERTICAL_ALIGNMENT, WD_TABLE_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Cm, Pt, RGBColor


ROOT = Path(__file__).resolve().parent
OUTPUT = ROOT / "简单图像分类识别系统设计与实现报告.docx"
ASSET_DIR = ROOT / "report_assets"
SUMMARY_PATH = ROOT / "models" / "training_summary.json"
TEST_REPORT_PATH = ROOT / "models" / "test_images_report.json"
PHONE_SAMPLE_PATH = ASSET_DIR / "phone_probability.json"


def load_metrics():
    """Read the training summary and evaluation outputs so the report matches the code."""
    summary = json.loads(SUMMARY_PATH.read_text(encoding="utf-8")) if SUMMARY_PATH.exists() else {}
    history = summary.get("history", [])
    metrics = {
        "classes": summary.get("classes", ["apple", "bottle", "keyboard", "phone"]),
        "best_accuracy": summary.get("best_val_accuracy", 0.0),
        "best_loss": summary.get("best_val_loss", history[-1]["val_loss"] if history else 0.0),
        "best_epoch": summary.get("best_epoch", len(history)),
        "epochs": len(history),
        "first_val_loss": history[0]["val_loss"] if history else 0.0,
        "first_val_accuracy": history[0]["val_accuracy"] if history else 0.0,
        "train_accuracy_saturated_epoch": next(
            (item["epoch"] for item in history if item["train_accuracy"] >= 1.0), 0
        ),
    }
    phone = json.loads(PHONE_SAMPLE_PATH.read_text(encoding="utf-8")) if PHONE_SAMPLE_PATH.exists() else {}
    metrics["phone"] = phone
    tests = json.loads(TEST_REPORT_PATH.read_text(encoding="utf-8")) if TEST_REPORT_PATH.exists() else {}
    metrics["tests"] = tests
    return metrics


def set_font(run, name="宋体", size=10.5, bold=False, color=None):
    run.font.name = name
    run._element.rPr.rFonts.set(qn("w:eastAsia"), name)
    run._element.rPr.rFonts.set(qn("w:ascii"), "Times New Roman")
    run._element.rPr.rFonts.set(qn("w:hAnsi"), "Times New Roman")
    run.font.size = Pt(size)
    run.font.bold = bold
    if color:
        run.font.color.rgb = RGBColor(*color)


def set_cell_shading(cell, fill):
    tc_pr = cell._tc.get_or_add_tcPr()
    shd = tc_pr.find(qn("w:shd"))
    if shd is None:
        shd = OxmlElement("w:shd")
        tc_pr.append(shd)
    shd.set(qn("w:fill"), fill)


def set_cell_margins(cell, top=100, start=120, bottom=100, end=120):
    tc = cell._tc
    tc_pr = tc.get_or_add_tcPr()
    tc_mar = tc_pr.first_child_found_in("w:tcMar")
    if tc_mar is None:
        tc_mar = OxmlElement("w:tcMar")
        tc_pr.append(tc_mar)
    for side, value in (("top", top), ("start", start), ("bottom", bottom), ("end", end)):
        node = tc_mar.find(qn(f"w:{side}"))
        if node is None:
            node = OxmlElement(f"w:{side}")
            tc_mar.append(node)
        node.set(qn("w:w"), str(value))
        node.set(qn("w:type"), "dxa")


def set_table_borders(table, color="BFBFBF", size="6"):
    tbl_pr = table._tbl.tblPr
    borders = tbl_pr.first_child_found_in("w:tblBorders")
    if borders is None:
        borders = OxmlElement("w:tblBorders")
        tbl_pr.append(borders)
    for edge in ("top", "left", "bottom", "right", "insideH", "insideV"):
        tag = qn(f"w:{edge}")
        element = borders.find(tag)
        if element is None:
            element = OxmlElement(f"w:{edge}")
            borders.append(element)
        element.set(qn("w:val"), "single")
        element.set(qn("w:sz"), size)
        element.set(qn("w:color"), color)


def set_repeat_table_header(row):
    tr_pr = row._tr.get_or_add_trPr()
    tbl_header = OxmlElement("w:tblHeader")
    tbl_header.set(qn("w:val"), "true")
    tr_pr.append(tbl_header)


def add_page_number(paragraph):
    run = paragraph.add_run()
    fld_char1 = OxmlElement("w:fldChar")
    fld_char1.set(qn("w:fldCharType"), "begin")
    instr_text = OxmlElement("w:instrText")
    instr_text.set(qn("xml:space"), "preserve")
    instr_text.text = "PAGE"
    fld_char2 = OxmlElement("w:fldChar")
    fld_char2.set(qn("w:fldCharType"), "end")
    run._r.append(fld_char1)
    run._r.append(instr_text)
    run._r.append(fld_char2)
    set_font(run, size=9)


def add_para(doc, text="", indent=True, before=0, after=6, line=1.5, align=None, english=False):
    p = doc.add_paragraph()
    fmt = p.paragraph_format
    fmt.space_before = Pt(before)
    fmt.space_after = Pt(after)
    fmt.line_spacing = line
    if indent:
        fmt.first_line_indent = Cm(0.74)
    if align is not None:
        p.alignment = align
    r = p.add_run(text)
    set_font(r, "Times New Roman" if english else "宋体")
    return p


def add_heading(doc, text, level):
    p = doc.add_paragraph(style=f"Heading {level}")
    p.paragraph_format.keep_with_next = True
    p.paragraph_format.space_before = Pt(13 if level == 1 else 9)
    p.paragraph_format.space_after = Pt(7 if level == 1 else 5)
    r = p.add_run(text)
    set_font(r, "黑体", 15 if level == 1 else 12, bold=True)
    return p


def add_keyword_line(doc, label, content, english=False):
    p = doc.add_paragraph()
    p.paragraph_format.space_before = Pt(2)
    p.paragraph_format.space_after = Pt(8)
    r = p.add_run(label)
    set_font(r, "宋体" if not english else "Times New Roman", 10.5, bold=True)
    r = p.add_run(content)
    set_font(r, "宋体" if not english else "Times New Roman", 10.5)
    return p


def add_data_table(doc, headers, rows, widths=None):
    table = doc.add_table(rows=1, cols=len(headers))
    table.alignment = WD_TABLE_ALIGNMENT.CENTER
    table.autofit = False
    set_table_borders(table)
    header = table.rows[0]
    set_repeat_table_header(header)
    for i, text in enumerate(headers):
        cell = header.cells[i]
        cell.text = ""
        set_cell_shading(cell, "1F4E79")
        set_cell_margins(cell)
        cell.vertical_alignment = WD_CELL_VERTICAL_ALIGNMENT.CENTER
        p = cell.paragraphs[0]
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        r = p.add_run(text)
        set_font(r, "宋体", 9.5, bold=True, color=(255, 255, 255))
        if widths:
            cell.width = Cm(widths[i])
    for row_idx, row_values in enumerate(rows):
        row = table.add_row()
        for i, text in enumerate(row_values):
            cell = row.cells[i]
            cell.text = ""
            if row_idx % 2 == 1:
                set_cell_shading(cell, "F3F7FA")
            set_cell_margins(cell)
            cell.vertical_alignment = WD_CELL_VERTICAL_ALIGNMENT.CENTER
            p = cell.paragraphs[0]
            p.alignment = WD_ALIGN_PARAGRAPH.CENTER if i == 0 else WD_ALIGN_PARAGRAPH.LEFT
            p.paragraph_format.space_after = Pt(0)
            r = p.add_run(str(text))
            set_font(r, size=9.5)
            if widths:
                cell.width = Cm(widths[i])
    doc.add_paragraph().paragraph_format.space_after = Pt(2)
    return table


def add_figure(doc, filename, caption, width=15.0):
    path = ASSET_DIR / filename
    if not path.exists():
        raise FileNotFoundError(f"Missing report asset: {path}")
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.paragraph_format.space_before = Pt(5)
    p.paragraph_format.space_after = Pt(3)
    picture = p.add_run().add_picture(str(path), width=Cm(width))
    picture._inline.docPr.set("descr", caption)
    picture._inline.docPr.set("title", caption)
    caption_p = doc.add_paragraph()
    caption_p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    caption_p.paragraph_format.space_after = Pt(8)
    r = caption_p.add_run(caption)
    set_font(r, size=9.5)


def add_architecture(doc):
    rows = [
        ("应用层", "Streamlit 网页界面\n命令行预测程序", "上传或指定单张图片，展示类别、置信度和概率图表。", "1F4E79"),
        ("服务层", "图片读取与 RGB 转换\n训练与预测入口", "组织训练、模型加载和结果输出，并校验文件和类别目录。", "2F75B5"),
        ("模型层", "图像预处理\nMobileNetV3-Small\nSoftmax 概率", "完成 224×224 变换、特征提取和四类物品概率计算。", "548235"),
        ("数据与模型资源层", "data/train 与 data/val\nbest_model.pth", "保存 apple、bottle、keyboard、phone 图片及最佳模型参数。", "7F6000"),
    ]
    table = doc.add_table(rows=1, cols=3)
    table.alignment = WD_TABLE_ALIGNMENT.CENTER
    table.autofit = False
    set_table_borders(table, color="D9E2F3", size="6")
    set_repeat_table_header(table.rows[0])
    headers = ["系统层级", "主要模块", "核心职责"]
    widths = [2.75, 5.0, 7.05]
    for i, text in enumerate(headers):
        cell = table.rows[0].cells[i]
        cell.width = Cm(widths[i])
        cell.text = ""
        set_cell_shading(cell, "1F4E79")
        set_cell_margins(cell, top=120, bottom=120)
        p = cell.paragraphs[0]
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        r = p.add_run(text)
        set_font(r, "宋体", 9.5, bold=True, color=(255, 255, 255))
    for layer, modules, duty, accent in rows:
        row = table.add_row()
        values = [layer, modules, duty]
        for i, text in enumerate(values):
            cell = row.cells[i]
            cell.width = Cm(widths[i])
            cell.text = ""
            set_cell_margins(cell, top=150, bottom=150)
            cell.vertical_alignment = WD_CELL_VERTICAL_ALIGNMENT.CENTER
            if i == 0:
                set_cell_shading(cell, accent)
            elif i == 1:
                set_cell_shading(cell, "EEF4F8")
            p = cell.paragraphs[0]
            p.alignment = WD_ALIGN_PARAGRAPH.CENTER if i < 2 else WD_ALIGN_PARAGRAPH.LEFT
            p.paragraph_format.space_after = Pt(0)
            r = p.add_run(text)
            set_font(r, "黑体" if i == 0 else "宋体", 9.5, bold=i == 0, color=(255, 255, 255) if i == 0 else None)
    caption = doc.add_paragraph()
    caption.alignment = WD_ALIGN_PARAGRAPH.CENTER
    caption.paragraph_format.space_before = Pt(4)
    caption.paragraph_format.space_after = Pt(8)
    r = caption.add_run("图 4-1 系统总体分层架构")
    set_font(r, size=9.5)


def make_document():
    metrics = load_metrics()
    best_acc = metrics["best_accuracy"]
    best_epoch = metrics["best_epoch"]
    best_loss = metrics["best_loss"]
    first_val_loss = metrics["first_val_loss"]
    ext_correct = metrics["tests"].get("correct", 0)
    ext_total = metrics["tests"].get("evaluated", 0)
    ext_acc = metrics["tests"].get("accuracy") or 0.0
    phone = metrics["phone"]
    phone_conf = phone.get("confidence", 0.0)
    phone_scores = phone.get("probabilities", {})
    phone_top = sorted(phone_scores.items(), key=lambda item: item[1], reverse=True)
    phone_second = phone_top[1] if len(phone_top) > 1 else ("-", 0.0)
    doc = Document()
    section = doc.sections[0]
    section.top_margin = Cm(2.4)
    section.bottom_margin = Cm(2.3)
    section.left_margin = Cm(2.5)
    section.right_margin = Cm(2.5)

    normal = doc.styles["Normal"]
    normal.font.name = "宋体"
    normal._element.rPr.rFonts.set(qn("w:eastAsia"), "宋体")
    normal.font.size = Pt(10.5)
    for style_name in ("Heading 1", "Heading 2"):
        style = doc.styles[style_name]
        style.font.color.rgb = RGBColor(0, 0, 0)
        style.font.name = "黑体"
        style._element.rPr.rFonts.set(qn("w:eastAsia"), "黑体")

    # Cover
    for _ in range(5):
        doc.add_paragraph()
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.paragraph_format.space_after = Pt(20)
    r = p.add_run("课程作业报告")
    set_font(r, "黑体", 22, bold=True)
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.paragraph_format.space_after = Pt(18)
    r = p.add_run("简单图像分类识别系统设计与实现")
    set_font(r, "黑体", 24, bold=True)
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    r = p.add_run("基于 Python 与 MobileNetV3-Small")
    set_font(r, "Times New Roman", 14)
    doc.add_page_break()

    # Abstracts
    add_heading(doc, "摘  要", 1)
    add_para(doc, f"本项目设计并实现了一个面向日常物品图片的分类识别系统。系统以苹果、瓶子、键盘和手机四类图片为识别对象，采用 Python、PyTorch 和 MobileNetV3-Small 完成数据读取、图像预处理、模型训练、验证评估和单图推理。训练阶段将图片统一调整为 224×224 像素，并对训练集应用随机水平翻转和随机旋转，以减少拍摄角度变化带来的影响。模型采用 ImageNet 预训练权重进行迁移学习，并将分类器末层替换为与当前类别数一致的输出层。系统根据 Softmax 概率最大的类别给出识别结果，同时输出对应置信度。项目提供命令行预测程序和 Streamlit 页面，能够完成图片上传、结果展示及各类别分数可视化。现有数据集包含 20 张训练图片和 8 张验证图片，保存的最佳模型（第 {best_epoch} 轮）在该验证集上达到 {best_acc:.2%} 准确率；但在 6 张未参与训练的外部图片上，该模型只识别正确 {ext_correct} 张（{ext_acc:.2%}）。手机类别当前使用程序生成的示意样本，因此验证集结果仅反映当前样本集上的识别效果，真实场景的泛化能力仍需通过扩充实拍数据验证。")
    add_keyword_line(doc, "关键词：", "图像分类；PyTorch；MobileNetV3-Small；迁移学习；Streamlit")

    add_heading(doc, "Abstract", 1)
    add_para(doc, f"This project implements an image classification system for common daily objects. Apple, bottle, keyboard, and phone images are classified through a workflow built with Python, PyTorch, and MobileNetV3-Small. The workflow covers data loading, image preprocessing, model training, validation, and single-image inference. Images are resized to 224 by 224 pixels, while random horizontal flipping and random rotation are applied to the training set. Transfer learning is used with ImageNet pretrained weights, and the final classifier layer is replaced according to the number of categories. The system returns the category with the highest Softmax probability and its confidence score. A command-line predictor and a Streamlit interface support image upload, result display, and probability visualization. The current dataset contains 20 training images and 8 validation images. The saved best model (epoch {best_epoch}) reached {best_acc * 100:.2f} percent accuracy on this validation set, but only {ext_correct} of {ext_total} unseen external images ({ext_acc * 100:.2f} percent) were classified correctly. Both figures must be read together with the small sample size and the illustrative phone samples.", english=True)
    add_keyword_line(doc, "Key words: ", "image classification; PyTorch; MobileNetV3-Small; transfer learning; Streamlit", english=True)

    add_heading(doc, "1 绪论", 1)
    add_heading(doc, "1.1 研究背景", 2)
    add_para(doc, "图像分类是计算机视觉中的基础任务，其目标是根据图片内容将对象划分到预先定义的类别中。生活物品识别可用于物品检索、辅助盘点和教学演示等场景。对于课程项目而言，系统需要形成从图片数据准备、模型训练到识别结果输出的完整闭环，同时保证代码结构清晰、运行入口明确。")
    add_heading(doc, "1.2 研究内容与技术路线", 2)
    add_para(doc, "本项目围绕简单图像分类识别任务开展实现工作。首先按类别组织训练集和验证集，再对输入图片进行尺寸统一、张量转换和归一化；随后使用 MobileNetV3-Small 训练分类器，并以验证准确率选择最佳模型；最后通过命令行脚本和网页界面对单张图片进行预测。系统输出预测类别、置信度以及全部类别的概率分布。")
    add_para(doc, "训练与预测共用图像读取和评估预处理规则，以避免同一张图片在不同入口中因尺寸或颜色模式不同而产生不一致结果。训练阶段还会固定随机种子，对训练集进行随机水平翻转和旋转；验证阶段不引入随机变换，从而使验证结果可重复比较。")
    add_figure(doc, "pipeline.png", "图 1-1 图像分类训练与预测流程", width=15.0)
    add_heading(doc, "1.3 本文组织", 2)
    add_para(doc, "第 2 章介绍系统所使用的开发框架、分类模型和训练方法；第 3 章分析系统需求与边界；第 4 章说明总体架构、数据处理和模型设计；第 5 章介绍主要模块实现；第 6 章给出训练配置和验证结果；第 7 章总结项目完成情况，并提出后续改进方向。")

    add_heading(doc, "2 相关技术", 1)
    add_heading(doc, "2.1 Python、Pillow 与 PyTorch", 2)
    add_para(doc, "Python 负责组织项目逻辑和运行入口。Pillow 用于读取本地图片并统一转换为 RGB 格式，避免灰度图或带透明通道图片在推理时造成输入格式不一致。PyTorch 提供数据加载、张量计算、网络训练和模型保存能力，torchvision 中的 ImageFolder 能够直接按文件夹名称生成类别标签。")
    add_para(doc, "系统不依赖远程推理服务。数据准备、训练、模型保存和预测均可在本地 Python 环境中完成。网页端仅承担文件上传和结果展示，核心预测仍调用与命令行相同的 predict_image 函数，因此两个入口的类别映射和概率计算保持一致。")
    add_data_table(doc, ["技术", "项目中承担的任务", "对应模块"], [["Python", "组织配置、训练、预测和网页程序。", "全部 Python 文件"], ["Pillow", "读取图片并转换为 RGB 格式。", "utils.py、app.py"], ["PyTorch", "张量计算、模型训练、权重保存和推理。", "model.py、train.py、predict.py"], ["torchvision", "提供 MobileNetV3-Small、ImageFolder 和图像变换。", "model.py、train.py、utils.py"], ["Streamlit", "提供图片上传、结果和概率图表界面。", "app.py"]], [2.8, 7.2, 5.0])
    add_heading(doc, "2.2 卷积神经网络与 Softmax 输出", 2)
    add_para(doc, "卷积神经网络通过卷积层从图像中提取局部纹理、边缘和形状等特征，再逐步形成用于分类的高层特征表示。本项目使用 MobileNetV3-Small，它是一种参数量较小的卷积神经网络，适合在普通设备上完成课程实验。模型输出四个类别的得分，Softmax 函数将得分转换为概率，最大概率对应的类别即为最终识别结果。")
    add_para(doc, "本项目采用迁移学习方式初始化网络，即先使用 ImageNet 预训练权重初始化特征提取部分，再将分类器最后一层替换为四个输出节点。这样可在训练样本较少时利用预训练模型中已有的通用视觉特征。分类器的最后一层接受 1024 维特征并输出四个 logits，分别对应 apple、bottle、keyboard 和 phone。")
    add_heading(doc, "2.3 交叉熵、Adam 与分类指标", 2)
    add_para(doc, "训练使用交叉熵损失函数衡量模型预测分布与真实标签之间的差异，并使用 Adam 优化器更新模型参数。系统在每个训练轮次结束后计算验证集损失和验证准确率。准确率定义为预测正确的图片数量除以验证集图片总数量，验证准确率最高的模型会被保存为 best_model.pth。")
    add_para(doc, "除最佳验证准确率外，训练脚本还保存每轮的训练损失、训练准确率、验证损失和验证准确率。该历史记录用于观察模型是否在训练过程中收敛，并为报告中的训练曲线提供原始数据。由于当前验证集仅 8 张图片，准确率的最小变化步长为 12.5%，因此需要结合样本数量解释该指标。")

    add_heading(doc, "3 系统需求分析", 1)
    add_heading(doc, "3.1 功能需求", 2)
    add_para(doc, "系统应支持至少三类物品图片分类，并能从按类别划分的文件夹读取训练集和验证集。训练模块需要对图片进行预处理，完成模型训练、验证评估和最佳权重保存。预测模块需要接受单张图片，输出类别名称、置信度和各类别概率。网页界面需要支持常见图片格式上传，并将识别结果以文字和图表形式展示。")
    add_data_table(doc, ["编号", "功能需求", "本项目实现"], [["F01", "多类别图片读取", "通过 ImageFolder 按文件夹名称读取四类训练集和验证集。"], ["F02", "图像预处理", "统一为 RGB，并完成缩放、训练增强、张量转换与归一化。"], ["F03", "模型训练与选模", "使用 MobileNetV3-Small、交叉熵和 Adam，保存最佳验证准确率模型。"], ["F04", "单图识别", "命令行与网页端均能输出类别、置信度和完整概率。"], ["F05", "结果记录", "保存最佳模型、类别列表、输入尺寸和逐轮训练历史。"]], [1.7, 4.3, 9.0])
    add_heading(doc, "3.2 质量与边界需求", 2)
    add_para(doc, "训练集和验证集必须使用完全一致的类别文件夹名称，系统会在类别不足三类或两部分数据类别不一致时终止训练并提示错误。输入图片在读取时转换为 RGB，以提升对不同来源图片的兼容性。当前系统服务于四类日常物品识别，训练样本总数较少，不适合直接用于复杂背景、遮挡严重或未定义类别的实际场景。")
    add_para(doc, "系统输出的是已定义类别中的相对概率，不具备“未知物体”拒识能力。例如，当用户上传未包含在训练集中的物品时，模型仍会在四个已知类别中选择概率最高的一类。因此，界面中的置信度应理解为四类之间的相对判断依据，而不是对物体真实性或实际可用性的保证。")

    add_heading(doc, "4 系统总体设计", 1)
    add_heading(doc, "4.1 总体架构", 2)
    add_para(doc, "系统采用四层架构：应用层负责网页和命令行交互；服务层负责图片读取、训练与预测入口；模型层负责预处理、分类计算和概率输出；数据与模型资源层负责保存分类图片、类别目录和最佳模型参数。训练数据通过 ImageFolder 读取，模型选择以验证准确率为依据，最终结果由应用层展示给用户。")
    add_architecture(doc)
    add_heading(doc, "4.2 数据集设计与预处理", 2)
    add_para(doc, "数据目录分为 data/train 和 data/val 两部分，每部分均包含 apple、bottle、keyboard 和 phone 四个类别。训练集中每类 5 张图片，共 20 张；验证集中每类 2 张图片，共 8 张。phone 类别图片由项目内脚本生成，用于演示第四类接入流程。训练时，图片先缩放到 224×224 像素，再随机进行水平翻转和最多 10 度旋转，随后转换为张量并按 ImageNet 均值和标准差归一化。验证和单图预测只进行缩放、张量转换和归一化，以保证评价过程稳定。")
    add_data_table(doc, ["数据划分", "apple", "bottle", "keyboard", "phone", "合计"], [["训练集", "5", "5", "5", "5", "20"], ["验证集", "2", "2", "2", "2", "8"]], [2.5, 1.8, 1.8, 2.0, 1.8, 1.8])
    add_figure(doc, "dataset_distribution.png", "图 4-2 四类物品数据集样本分布", width=15.0)
    add_para(doc, "数据分布在类别之间保持一致，避免某一类因样本数量显著更多而主导训练结果。当前每类图片数量相同，便于检查训练、验证和类别映射是否正常；但总样本数仍然很少，且 phone 类别采用程序生成的示意图片，因此该数据集主要用于验证端到端流程而非评估真实场景性能。")
    add_figure(doc, "sample_grid.png", "图 4-3 四类物品训练样本示例", width=15.0)
    add_heading(doc, "4.3 模型与推理设计", 2)
    add_para(doc, "模型构建函数默认加载 ImageNet 预训练的 MobileNetV3-Small 权重，并将 classifier 的最后一层替换为输出维度等于类别数的全连接层。训练完成后，权重、类别名称、输入尺寸、验证准确率、验证损失和最佳轮次一并保存在模型文件中。推理时，系统读取模型保存的类别列表，复原网络结构，计算 Softmax 概率，并返回概率最大的类别及其置信度。")
    add_figure(doc, "model_structure.png", "图 4-4 MobileNetV3-Small 四分类模型推理结构", width=15.0)
    add_data_table(doc, ["项目", "实现情况"], [["输入张量", "RGB 三通道图片，统一变换为 3×224×224 张量。"], ["特征提取网络", "MobileNetV3-Small，使用 ImageNet 预训练权重初始化。"], ["分类器", "576 维输入经 1024 维隐藏层后，输出 4 类 logits。"], ["可训练参数量", "约 1,521,956 个；分类器部分约 594,948 个。"], ["输出解释", "Softmax 将 logits 转换为四类概率，最大值为预测类别。"]], [4.2, 10.8])

    add_heading(doc, "5 系统实现与工程化实践", 1)
    add_heading(doc, "5.1 项目结构与运行入口", 2)
    add_para(doc, "项目将配置、模型、训练、预测和网页界面分离，使各模块职责明确。训练入口为 train.py，单图预测入口为 predict.py，网页入口为 app.py。关键文件与职责如表 5-1 所示。")
    add_data_table(doc, ["文件", "主要职责"], [["config.py", "定义数据目录、模型目录、图像尺寸、批大小、学习率和随机种子。"], ["utils.py", "提供随机种子设置、图像变换、RGB 图片读取和目录创建函数。"], ["model.py", "创建 MobileNetV3-Small 模型并按类别数替换分类器末层。"], ["train.py", "读取数据、训练模型、计算验证指标并保存最佳模型。"], ["predict.py", "加载模型，对单张图片输出类别、置信度和完整概率列表。"], ["app.py", "提供 Streamlit 上传识别页面与概率柱状图。"]], [4.1, 10.1])
    add_para(doc, "训练程序支持通过命令行参数修改训练轮数、批大小、学习率、数据目录和是否使用预训练权重。预测程序接受图片路径和可选模型路径，因此在保留默认模型的同时也可以测试其他训练产生的检查点。网页入口会先检查模型文件是否存在，防止用户在未训练完成时进入无效预测流程。")
    add_heading(doc, "5.2 单图预测实现", 2)
    add_para(doc, "单图预测函数先检查模型文件是否存在，然后将输入图片读取为 RGB 图像并执行评估阶段预处理。经过模型前向计算后，系统对输出向量执行 Softmax，按概率从高到低得到各类别得分。命令行程序会打印识别结果和全部类别概率；网页界面则在用户上传图片并点击识别后显示预览图、预测类别、置信度和柱状图。")
    add_para(doc, "网页界面使用临时文件将上传内容交给统一的预测函数，并在预测结束后删除临时文件。这样既能避免重复实现图像读取逻辑，也不会在项目目录中长期保存用户每次上传的图片。输出概率列表保留所有类别分数，使用户不仅能看到最终标签，也能判断第二高概率类别与最终结果的差距。")
    add_heading(doc, "5.3 自动化测试实践", 2)
    add_para(doc, "项目在训练代码中加入了数据集结构检查，包括训练集与验证集是否存在、类别数是否不少于三类、两部分的类别名称是否一致。训练开始前固定随机种子 42，以降低重复实验中随机因素的影响。每轮训练结束后自动计算验证集指标，并以（验证准确率，验证损失）作为双键比较：准确率相同时保留验证损失更低的轮次。若只用准确率单键比较，本项目第 1 轮验证准确率即达到 100%，后续轮次永远不会覆盖保存，最终留下的将是验证损失最高（0.4795）、训练最不充分的那一轮参数。训练结束后另行写入 training_summary.json，记录类别、最佳验证准确率、最佳验证损失、最佳轮次和逐轮训练历史。")
    add_data_table(doc, ["检查点", "程序处理", "目的"], [["数据目录不存在", "抛出 FileNotFoundError。", "避免在不完整数据集上开始训练。"], ["类别数量不足", "抛出 ValueError。", "保证任务满足至少三类分类要求。"], ["训练与验证类别不一致", "抛出 ValueError。", "避免标签索引错位。"], ["模型文件不存在", "预测端提示先执行训练。", "避免加载失败后继续推理。"], ["非 RGB 图片", "读取时转换为 RGB。", "统一模型的三通道输入格式。"]], [3.2, 4.7, 7.0])

    add_heading(doc, "6 系统测试与结果分析", 1)
    add_heading(doc, "6.1 实验环境与训练配置", 2)
    add_para(doc, "系统以 Python 和 PyTorch 为运行基础，训练时自动检测 CUDA 是否可用，不可用时使用 CPU。默认训练轮数为 8，批大小为 16，学习率为 0.001，损失函数为交叉熵损失，优化器为 Adam。模型采用预训练权重时可降低小规模数据集的训练难度；在无法下载预训练权重的环境中，也可通过 --no-pretrained 参数进行从头训练。")
    add_data_table(doc, ["项目", "配置"], [["输入尺寸", "224×224"], ["默认训练轮数", "8"], ["批大小", "16"], ["学习率", "0.001"], ["随机种子", "42"], ["优化器", "Adam"], ["损失函数", "交叉熵损失"], ["模型", "MobileNetV3-Small"]], [5.0, 9.2])
    add_figure(doc, "training_metrics.png", "图 6-1 四分类模型训练过程", width=15.0)
    add_para(doc, f"从训练曲线可以看到，训练损失总体下降，验证损失从第 1 轮的 {first_val_loss:.4f} 下降到第 8 轮的 {best_loss:.4f}。训练准确率在第 {metrics['train_accuracy_saturated_epoch']} 轮首次达到 100.00%，验证准确率从第 1 轮起即为 100.00%。由于验证准确率提前饱和，模型选择改用（验证准确率，验证损失）双键比较，最终保存的是第 {best_epoch} 轮的参数，而不是第 1 轮。这一现象与数据集规模很小、类别样本风格较固定有关，因此曲线更适合用于说明训练流程已正常收敛，不足以证明模型对真实环境具有稳定泛化能力。")
    add_heading(doc, "6.2 分类结果", 2)
    add_para(doc, f"训练结果摘要文件记录的最佳验证准确率为 {best_acc:.4f}，即 {best_acc:.2%}。验证集包含 8 张图片，四个类别各 2 张，因此该结果表示该模型正确识别了当前验证集中的全部样本。对 phone 验证图片的单图推理结果为 phone，置信度为 {phone_conf * 100:.4f}%。由于验证样本数量有限，且手机样本为程序生成的示意图片，不能将该数值直接视为模型在真实场景中的稳定准确率；它主要说明当前训练流程、数据读取、类别映射和推理输出能够正常协同工作。")
    add_data_table(doc, ["指标", "结果", "说明"], [["训练集图片数", "20", "四个类别各 5 张。"], ["验证集图片数", "8", "四个类别各 2 张。"], ["最佳验证准确率", f"{best_acc:.2%}", "来自 models/training_summary.json。"], ["最佳验证损失", f"{best_loss:.4f}", f"第 {best_epoch} 轮取得，为 8 轮中最低。"], ["手机单图预测", f"phone {phone_conf:.2%}", "使用验证图片 phone_06.png。"], ["外部图片准确率", f"{ext_correct}/{ext_total}（{ext_acc:.2%}）", "test_images/ 中未参与训练的图片。"], ["保存模型", "best_model.pth", "保存（准确率，损失）双键最优时的模型参数和类别信息。"]], [3.2, 3.1, 7.9])
    add_para(doc, "验证准确率为 100.00% 表示当前模型在 8 张验证图片上均预测正确。由于每个类别仅有 2 张验证图片，任意一张预测错误都会使准确率下降 12.5 个百分点。报告因此保留该指标作为运行结果，同时将数据量限制、手机示意样本和外部图片测试结果作为结果解释的一部分。")
    add_heading(doc, "6.3 单图预测样例", 2)
    add_para(doc, f"当用户输入一张图片时，系统会返回 apple、bottle、keyboard 和 phone 四个类别的概率，其中概率最大的类别作为最终结果。例如，对验证图片 phone_06.png 的预测结果为 phone，置信度为 {phone_conf:.2%}。网页界面会同时以柱状图显示其余类别分数，使用户能够看到模型的主要判断及不同类别之间的相对差异。")
    add_figure(doc, "phone_probability.png", "图 6-2 手机验证图片的类别概率", width=15.0)
    add_para(doc, f"该样例中 phone 的概率为 {phone_conf * 100:.4f}%，第二高类别为 {phone_second[0]}，概率仅为 {phone_second[1] * 100:.4f}%。经过（准确率，损失）双键选择后的模型在这张验证图片上给出了接近饱和的判断，说明验证图片与训练图片的风格高度接近。作为对比，同一模型在 6.5 节的外部图片上概率分布明显更平缓，其中一张外部苹果图片的最高概率只有 44.62%。若实际使用中出现多个类别概率接近的情况，应将该结果视为低确定性判断，并通过增加相似类别的真实训练图片进行改进。")
    add_heading(doc, "6.4 边界与异常测试", 2)
    add_para(doc, "对于未准备训练数据、类别不足、训练集与验证集类别不一致等情况，训练脚本会抛出明确错误，避免在错误数据结构上继续训练。网页界面会在未检测到模型文件时提示用户先完成训练，并限制上传文件格式为 JPG、JPEG、PNG、BMP 和 WEBP。推理临时文件在预测结束后删除，避免界面多次使用造成临时文件持续堆积。")
    add_data_table(doc, ["场景", "预期处理", "当前实现"], [["缺少 data/train 或 data/val", "停止训练并说明缺失目录。", "训练入口检查目录存在性。"], ["训练集类别少于三类", "停止训练。", "ImageFolder 读取后检查类别数量。"], ["两部分的类别名称不同", "停止训练，防止标签错位。", "比较 train_set.classes 与 val_set.classes。"], ["未训练模型即打开网页", "展示训练提示，不执行推理。", "检查 best_model.pth 是否存在。"], ["上传灰度或透明图片", "统一为三通道图片后再预测。", "Pillow convert(\"RGB\")。"]], [3.8, 5.4, 5.0])

    add_heading(doc, "6.5 外部图片泛化测试", 2)
    add_para(doc, "验证集只有 8 张图片，且验证准确率从第 1 轮起即饱和，因此该指标不足以说明模型的泛化能力。为观察模型在训练分布之外的输出，项目在 test_images/ 中另外准备了 6 张未参与训练与验证的图片（3 张 pexels 素材、3 张网页截图），并用 evaluate_test_images.py 统一评测，期望类别由文件名前缀给出。")
    test_rows = []
    for item in metrics["tests"].get("items", []):
        expected = item.get("expected") or "—"
        if item.get("correct") is None:
            verdict = "未评估"
        else:
            verdict = "正确" if item["correct"] else "错误"
        test_rows.append([item["file"], expected, item["predicted"], f"{item['confidence']:.2%}", verdict])
    if test_rows:
        add_data_table(doc, ["图片", "期望类别", "预测类别", "置信度", "结果"], test_rows, [5.2, 2.2, 2.2, 2.2, 2.2])
        add_para(doc, f"该模型在 6 张外部图片上识别正确 {ext_correct} 张，准确率为 {ext_acc:.2%}，明显低于验证集上的 {best_acc:.2%}。其中两张真实键盘照片被以超过 90% 的置信度误判为 phone，说明模型学到的更接近训练图片的构图、背景与色调特征，而不是类别本身稳定的判别特征。这一对比说明：小样本下的验证准确率不能外推为真实场景准确率，也是本报告最重要的结论之一。")
    else:
        add_para(doc, "尚未运行 evaluate_test_images.py，本节暂无外部图片测试结果。")

    add_heading(doc, "7 总结与展望", 1)
    add_heading(doc, "7.1 工作总结", 2)
    add_para(doc, f"本项目完成了一个可训练、可验证、可预测的简单图像分类识别系统。系统能够读取按类别组织的图片数据，对训练图片进行增强，使用 MobileNetV3-Small 完成分类训练，并以（验证准确率，验证损失）双键比较保存最佳模型。用户既可以通过命令行识别本地图片，也可以通过 Streamlit 页面上传图片获得类别、置信度和概率图表。")
    add_para(doc, f"项目已形成从数据目录规范、预处理、模型定义、训练选模、模型保存到交互式预测的完整闭环。训练摘要同时保存类别列表、最佳验证准确率、最佳验证损失、最佳轮次和逐轮指标，可用于复查模型输出与报告中的训练曲线。新增 phone 类别后，模型分类器的输出层已同步调整为四类，命令行预测和网页端无需额外修改即可显示新增类别。最终保存的模型为第 {best_epoch} 轮参数，验证集准确率 {best_acc:.2%}，验证损失 {best_loss:.4f}。")
    add_heading(doc, "7.2 局限与改进方向", 2)
    add_para(doc, f"当前数据集规模较小，且图片类别和背景较为有限，模型可能对拍摄距离、光照、遮挡和背景变化敏感。phone 类别采用程序生成的示意图片，与真实拍摄照片之间仍存在风格差异。这一点在外部图片测试中已经显现：6 张未参与训练的图片只识别正确 {ext_correct} 张（{ext_acc:.2%}），明显低于验证集的 {best_acc:.2%}。后续应优先采集每类数量更多、角度和背景更丰富的真实图片，并保留独立测试集，以获得更可靠的泛化评估。")
    add_para(doc, "在评估方面，可在独立测试集上计算混淆矩阵、每类精确率、召回率和 F1 值，分析相似物品之间的误判情况。在训练方面，可比较不同数据增强组合、冻结预训练特征层和逐步解冻策略的影响。在交互方面，可增加批量预测、预测历史保存、低置信度提示和错误样本回收，使系统更便于后续迭代。")

    add_heading(doc, "谢  辞", 1)
    add_para(doc, "感谢课程教学过程中提供的图像分类、深度学习与工程实现指导。本项目在完成数据准备、模型训练和界面实现的过程中，加深了对 PyTorch 图像分类流程和迁移学习方法的理解。", indent=True, after=0)

    footer = section.footer
    p = footer.paragraphs[0]
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    r = p.add_run("简单图像分类识别系统设计与实现  |  第 ")
    set_font(r, size=9)
    add_page_number(p)
    r = p.add_run(" 页")
    set_font(r, size=9)

    core = doc.core_properties
    core.title = "简单图像分类识别系统设计与实现报告"
    core.subject = "人工智能课程作业"
    core.author = ""
    core.comments = ""
    doc.save(OUTPUT)


if __name__ == "__main__":
    make_document()
    print(OUTPUT)
