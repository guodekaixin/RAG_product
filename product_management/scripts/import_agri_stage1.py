# -*- coding: utf-8 -*-
"""阶段A1：重建分类树 + 归类现有商品 + 迁入 agri 商品（幂等）。"""
import json
import os
import pymysql

AGRI = dict(host="localhost", port=3306, user="root", password=os.getenv("DB_PASSWORD", "123456"),
            database="agri_product_sales", charset="utf8mb4")
DEMO = dict(host="localhost", port=3306, user="root", password=os.getenv("DB_PASSWORD", "123456"),
            database="fullstack_demo", charset="utf8mb4")

# 一级类目
TOPS = [
    (1, "家用电器", "冰箱、洗衣机、电视等大家电与厨房小电", 1),
    (2, "手机数码", "手机通讯、电脑办公、数码配件", 2),
    (3, "家居生活", "家居日用与家具建材", 3),
    (4, "服饰鞋包", "女装、男装、鞋靴箱包", 4),
    (5, "美妆个护", "护肤彩妆与洗护清洁", 5),
    (6, "食品生鲜", "零食饮料、粮油生鲜与农产品", 6),
    (7, "运动户外", "运动服饰与健身户外", 7),
    (8, "母婴玩具", "奶粉尿裤与玩具乐器", 8),
    (9, "医药健康", "药品与保健器械", 9),
    (10, "汽车用品", "车载电器与内饰养护", 10),
    (11, "图书与服务", "图书文娱与生活服务", 11),
]
# 二级类目 (id, name, parentId)
LEAVES = [
    (101, "大家电", 1), (102, "厨卫电器", 1), (103, "生活小电", 1),
    (104, "手机通讯", 2), (105, "电脑办公", 2), (106, "数码配件", 2),
    (107, "家居日用", 3), (108, "家具建材", 3),
    (109, "女装", 4), (110, "男装", 4), (111, "鞋靴箱包", 4),
    (112, "护肤彩妆", 5), (113, "洗护清洁", 5),
    (114, "零食饮料", 6), (115, "粮油米面", 6), (116, "新鲜果蔬", 6),
    (117, "肉禽蛋", 6), (118, "水产鲜活", 6), (119, "干货山货", 6), (120, "农家加工品", 6),
    (121, "运动服饰", 7), (122, "健身户外", 7),
    (123, "奶粉尿裤", 8), (124, "玩具乐器", 8),
    (125, "药品", 9), (126, "保健器械", 9),
    (127, "车载电器", 10), (128, "内饰养护", 10),
    (129, "图书文娱", 11), (130, "生活服务", 11),
]
TOP_NAME = {t[0]: t[1] for t in TOPS}
# agri 农产品分类 -> 我们的叶子类目（把参考库分类“提炼”进食品生鲜）
AGRI_CAT_MAP = {1: 116, 2: 115, 3: 117, 4: 118, 5: 119, 6: 120, 7: 114}


def map_existing(name: str) -> int:
    if "手机" in name:
        return 104
    if "笔记本" in name:
        return 105
    if "耳机" in name:
        return 106
    if "空调" in name:
        return 101
    if "电饭煲" in name:
        return 102
    if any(k in name for k in ["吸尘器", "空气净化器", "扫地机器人", "吹风机"]):
        return 103
    if "牙刷" in name:
        return 113
    if "冲锋衣" in name or "卫衣" in name:
        return 121
    if "运动鞋" in name:
        return 111
    if "羽绒服" in name or "外套" in name:
        return 109
    return 107


def main():
    agri = pymysql.connect(**AGRI)
    demo = pymysql.connect(**DEMO, autocommit=False)
    ac = agri.cursor()
    dc = demo.cursor()

    # 1) 分类树
    dc.execute("DELETE FROM category")
    for cid, name, desc, sort in TOPS:
        dc.execute(
            "INSERT INTO category (id,name,description,parent_id,level,sort,status,create_time,update_time,create_by,update_by) "
            "VALUES (%s,%s,%s,0,1,%s,1,NOW(),NOW(),1,1)", (cid, name, desc, sort))
    for i, (cid, name, pid) in enumerate(LEAVES):
        dc.execute(
            "INSERT INTO category (id,name,description,parent_id,level,sort,status,create_time,update_time,create_by,update_by) "
            "VALUES (%s,%s,%s,%s,2,%s,1,NOW(),NOW(),1,1)",
            (cid, name, f"{TOP_NAME[pid]}-{name}", pid, i + 1))

    # 2) 现有 42 商品归类 + 富字段默认
    dc.execute("SELECT id,name FROM product WHERE id <= 42")
    existing = dc.fetchall()
    for pid, name in existing:
        dc.execute(
            "UPDATE product SET category_id=%s, unit='件', condition_grade=1, owner_user_id=1, "
            "view_count=0, want_count=0, collect_count=0, like_count=0, deleted=0 WHERE id=%s",
            (map_existing(name), pid))

    # 3) 迁入 agri 26 商品
    ac.execute("SELECT id,title,category_id,price,stock,unit,`condition`,description,origin,"
               "specification,shelf_life,shipping_place,shipping_desc,images,status,user_id,"
               "view_count,want_count,collect_count,like_count FROM product")
    rows = ac.fetchall()
    for r in rows:
        (pid, title, cat, price, stock, unit, cond, desc, origin, spec, shelf, ship_place,
         ship_desc, images, status, uid, vc, wc, cc, lc) = r
        try:
            arr = json.loads(images) if images else []
        except Exception:
            arr = []
        image_url = arr[0] if arr else ""
        our_status = 1 if status == 0 else 0  # agri 0上架 -> ours 1上架
        dc.execute(
            "INSERT INTO product (id,name,price,stock,unit,condition_grade,category_id,image_url,description,"
            "origin,specification,shelf_life,shipping_place,shipping_desc,images_json,owner_user_id,"
            "view_count,want_count,collect_count,like_count,deleted,status,create_time,update_time,create_by,update_by) "
            "VALUES (%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,0,%s,NOW(),NOW(),1,1) "
            "ON DUPLICATE KEY UPDATE name=VALUES(name),price=VALUES(price),stock=VALUES(stock),"
            "category_id=VALUES(category_id),status=VALUES(status),description=VALUES(description)",
            (pid, title, price, stock, unit or "件", cond or 1, AGRI_CAT_MAP.get(cat, 114),
             image_url, desc, origin, spec, shelf, ship_place, ship_desc, images, uid or 1,
             vc or 0, wc or 0, cc or 0, lc or 0, our_status))

    demo.commit()

    dc.execute("SELECT COUNT(*) FROM category")
    cat_n = dc.fetchone()[0]
    dc.execute("SELECT COUNT(*) FROM product")
    prod_n = dc.fetchone()[0]
    dc.execute("SELECT COUNT(*) FROM product WHERE id > 42")
    agri_n = dc.fetchone()[0]
    print(f"OK categories={cat_n} products={prod_n} (imported_agri={agri_n})")


if __name__ == "__main__":
    main()
