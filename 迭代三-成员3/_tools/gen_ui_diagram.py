# -*- coding: utf-8 -*-
"""生成迭代三成员3的 UML 增量图（drawio）。

输出：
  迭代一-成员1/design/07-迭代三-UI层类图.drawio
  迭代一-成员1/design/08-迭代三-检索收藏时序图.drawio

只新增文件，不修改成员1的 03/04/05 原图；脚本可重复执行。
"""
import os
import xml.etree.ElementTree as ET

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, "..", ".."))
DESIGN = os.path.join(ROOT, "迭代一-成员1", "design")


def cell(parent, cid, value, style, x, y, w, h, vertex=True):
    c = ET.SubElement(parent, "mxCell", {
        "id": cid, "value": value, "style": style,
        "vertex": "1" if vertex else "0", "parent": "1",
    })
    ET.SubElement(c, "mxGeometry", {"x": str(x), "y": str(y), "width": str(w),
                                    "height": str(h), "as": "geometry"})
    return c


def edge(parent, eid, value, src, dst, dashed=False):
    style = ("endArrow=open;html=1;rounded=0;fontSize=10;"
             + ("dashed=1;" if dashed else ""))
    c = ET.SubElement(parent, "mxCell", {
        "id": eid, "value": value, "style": style, "edge": "1", "parent": "1",
        "source": src, "target": dst,
    })
    ET.SubElement(c, "mxGeometry", {"relative": "1", "as": "geometry"})
    return c


def class_style(fill):
    return ("rounded=0;whiteSpace=wrap;html=1;verticalAlign=top;align=center;"
            "spacingTop=4;fontSize=11;fillColor=" + fill + ";strokeColor=#6c8eae;")


def build_class_diagram(path):
    mxfile = ET.Element("mxfile", {"host": "app.diagrams.net", "version": "24.7.17"})
    diagram = ET.SubElement(mxfile, "diagram", {"id": "iter3-ui-class", "name": "迭代三UI层类图"})
    model = ET.SubElement(diagram, "mxGraphModel", {
        "dx": "1600", "dy": "1000", "grid": "1", "gridSize": "10", "guides": "1",
        "tooltips": "1", "connect": "1", "arrows": "1", "fold": "1", "page": "1",
        "pageScale": "1", "pageWidth": "1654", "pageHeight": "1200",
        "math": "0", "shadow": "0",
    })
    root = ET.SubElement(model, "root")
    ET.SubElement(root, "mxCell", {"id": "0"})
    ET.SubElement(root, "mxCell", {"id": "1", "parent": "0"})

    title = ET.SubElement(root, "mxCell", {
        "id": "title", "value": "迭代三 · 成员3 UI 层新增类（补充图，原 03 类图未改动）",
        "style": "text;html=1;fontSize=16;fontStyle=1;align=left;verticalAlign=middle;",
        "vertex": "1", "parent": "1"})
    ET.SubElement(title, "mxGeometry", {"x": "40", "y": "10", "width": "900",
                                        "height": "30", "as": "geometry"})

    ui = {
        "p_search": ("ItemSearchPanel", "检索面板：筛选/分页/双击详情", 40, 70),
        "p_detail": ("ItemDetailDialog", "详情对话框：加载详情、收藏切换", 40, 180),
        "p_fav": ("FavoritePanel", "收藏夹：列表/取消收藏/进详情", 40, 290),
        "p_my": ("MyItemPanel", "我的物品：多状态/编辑/下架", 40, 400),
        "p_publish": ("PublishItemDialog", "发布/修改对话框（含图片选择）", 40, 510),
        "p_admin": ("AdminPanel", "管理后台：审核/用户/分类/日志", 40, 620),
    }
    support = {
        "s_table": ("ItemTableModel", "表格模型（可选状态列）", 330, 70),
        "s_criteria": ("SearchCriteria", "表单 → ItemQuery 校验", 330, 170),
        "s_form": ("PublishForm", "表单 → Item 校验", 330, 270),
        "s_image": ("ImageStore", "图片落盘/校验/回滚", 330, 370),
        "s_task": ("UiTasks", "SwingWorker 封装/错误提示", 330, 470),
        "s_fmt": ("DisplayFormats", "编码/金额/时间展示", 330, 570),
        "s_opt": ("CategoryOption", "分类下拉项（record）", 330, 670),
    }
    controller = {
        "c_app": ("AppController", "会话态入口：登录/检索/发布/审核/统计", 620, 300),
        "c_main": ("MainFrame", "主导航 + CardLayout + 会话代次校验", 620, 180),
        "c_login": ("LoginFrame / RegisterDialog", "登录、注册（迭代一沿用）", 620, 70),
    }
    services = {
        "v_cat": ("CategoryService", "新增只读：listEnabled/listAll", 910, 70),
        "v_item": ("ItemService", "检索/发布/审核/下架", 910, 170),
        "v_user": ("UserService", "登录/注册/冻结/查询", 910, 270),
        "v_fav": ("FavoriteService", "收藏切换/列表", 910, 370),
        "v_trade": ("TradeService", "申请/同意/成交（UI 未接）", 910, 470),
        "v_review": ("ReviewService", "评价（UI 未接）", 910, 570),
        "v_stat": ("StatisticService", "统计/减排/导出（UI 未接）", 910, 670),
        "v_admin": ("AdminService", "分类维护/日志", 910, 770),
    }

    ids = {}
    for cid, (name, desc, x, y) in {**ui, **support, **controller, **services}.items():
        fill = ("#dae8fc" if cid in ui else "#e1d5e7" if cid in support
                else "#d5e8d4" if cid in controller else "#fff2cc")
        cell(root, cid, "<b>" + name + "</b><br><span style='font-size:10px'>" + desc + "</span>",
             class_style(fill), x, y, 240, 70)
        ids[cid] = cid

    for i, cid in enumerate(ui):
        edge(root, "e_ui_" + cid, "调用", cid, "c_app", dashed=True)
    for cid in ("c_main", "c_login"):
        edge(root, "e_ctl_" + cid, "", cid, "c_app", dashed=True)
    for cid in ("s_table", "s_criteria", "s_form", "s_image", "s_task", "s_fmt", "s_opt"):
        edge(root, "e_sup_" + cid, "被面板使用", cid, "c_app", dashed=True)
    for cid in services:
        edge(root, "e_svc_" + cid, "", "c_app", cid)

    ET.ElementTree(mxfile).write(path, encoding="utf-8", xml_declaration=True)
    print("written", path)


def build_sequence_diagram(path):
    mxfile = ET.Element("mxfile", {"host": "app.diagrams.net", "version": "24.7.17"})
    diagram = ET.SubElement(mxfile, "diagram", {"id": "iter3-seq-ui", "name": "检索→详情→收藏"})
    model = ET.SubElement(diagram, "mxGraphModel", {
        "dx": "1600", "dy": "1000", "grid": "1", "gridSize": "10", "guides": "1",
        "tooltips": "1", "connect": "1", "arrows": "1", "fold": "1", "page": "1",
        "pageScale": "1", "pageWidth": "1400", "pageHeight": "900",
        "math": "0", "shadow": "0",
    })
    root = ET.SubElement(model, "root")
    ET.SubElement(root, "mxCell", {"id": "0"})
    ET.SubElement(root, "mxCell", {"id": "1", "parent": "0"})

    title = ET.SubElement(root, "mxCell", {
        "id": "seq_title", "value": "迭代三 · 检索 → 详情 → 收藏（UI 时序，补充图）",
        "style": "text;html=1;fontSize=16;fontStyle=1;align=left;", "vertex": "1", "parent": "1"})
    ET.SubElement(title, "mxGeometry", {"x": "40", "y": "10", "width": "800",
                                        "height": "30", "as": "geometry"})

    actors = [("用户", 80), ("ItemSearchPanel", 290), ("ItemDetailDialog", 520),
              ("AppController", 760), ("ItemService", 990), ("ItemDao/SQLite", 1210)]

    for name, x in actors:
        head = ET.SubElement(root, "mxCell", {
            "id": "h_" + str(x), "value": name,
            "style": "rounded=0;whiteSpace=wrap;html=1;fillColor=#dae8fc;strokeColor=#6c8eae;fontSize=11;",
            "vertex": "1", "parent": "1"})
        ET.SubElement(head, "mxGeometry", {"x": str(x - 70), "y": "60", "width": "140",
                                           "height": "34", "as": "geometry"})
        line = ET.SubElement(root, "mxCell", {
            "id": "l_" + str(x), "value": "",
            "style": "endArrow=none;dashed=1;html=1;",
            "edge": "1", "parent": "1"})
        ET.SubElement(line, "mxGeometry", {"relative": "1", "as": "geometry"})
        line.find("mxGeometry").append(ET.Element("mxPoint", {"x": str(x), "y": "94", "as": "sourcePoint"}))
        line.find("mxGeometry").append(ET.Element("mxPoint", {"x": str(x), "y": "760", "as": "targetPoint"}))

    messages = [
        (80, 290, "输入筛选条件并点击查询", 130),
        (290, 760, "searchItems(ItemQuery)", 170),
        (760, 990, "search(query)", 210),
        (990, 1210, "SQL 分页查询（ON_SALE）", 250),
        (1210, 990, "rows", 290),
        (990, 760, "PageResult<Item>", 330),
        (760, 290, "PageResult<Item>", 370),
        (290, 520, "双击行 → itemDetail(id)", 420),
        (520, 760, "itemDetail(itemId)", 460),
        (760, 990, "detailForViewer(itemId, viewerId)", 500),
        (990, 1210, "findById(id)", 540),
        (520, 760, "toggleFavorite(itemId)", 600),
        (760, 990, "favoriteService.toggle(userId, itemId)", 640),
        (990, 520, "true / false → 提示并刷新收藏数", 690),
    ]

    for i, (sx, tx, label, y) in enumerate(messages):
        m = ET.SubElement(root, "mxCell", {
            "id": "m" + str(i), "value": label,
            "style": "endArrow=block;html=1;rounded=0;fontSize=10;labelBackgroundColor=#ffffff;",
            "edge": "1", "parent": "1"})
        geo = ET.SubElement(m, "mxGeometry", {"relative": "1", "as": "geometry"})
        ET.SubElement(geo, "mxPoint", {"x": str(sx), "y": str(y), "as": "sourcePoint"})
        ET.SubElement(geo, "mxPoint", {"x": str(tx), "y": str(y), "as": "targetPoint"})

    ET.ElementTree(mxfile).write(path, encoding="utf-8", xml_declaration=True)
    print("written", path)


if __name__ == "__main__":
    os.makedirs(DESIGN, exist_ok=True)
    build_class_diagram(os.path.join(DESIGN, "07-迭代三-UI层类图.drawio"))
    build_sequence_diagram(os.path.join(DESIGN, "08-迭代三-检索收藏时序图.drawio"))
