# -*- coding: utf-8 -*-
"""Generate import fixtures: 1000 unique questions + a 6-row file with duplicates."""
import openpyxl
from openpyxl import Workbook

OUT = os.path.join(os.environ.get("EXAM_HOME", os.getcwd()), "train\fixtures"
import os
os.makedirs(OUT, exist_ok=True)

HEADER = ["type", "stem", "answer", "score", "categoryId"]


def make(path, rows):
    wb = Workbook()
    ws = wb.active
    ws.title = "questions"
    ws.append(HEADER)
    for r in rows:
        ws.append(r)
    wb.save(path)
    return len(rows)


def bulk_rows():
    rows = []
    # 400 单选 / 300 多选 / 200 判断 / 100 填空
    spec = [(1, 1001, 400), (2, 1002, 300), (3, 1003, 200), (4, 1004, 100)]
    idx = 0
    for type_id, cat, count in spec:
        for i in range(count):
            idx += 1
            if type_id == 1:
                answer, score, stem = "A", 2.0, f"单选第{i + 1}题：Spring Boot 自动装配的核心注解是哪一个？"
            elif type_id == 2:
                answer, score, stem = "A,C", 3.0, f"多选第{i + 1}题：下列哪些属于 Spring 事务传播行为？"
            elif type_id == 3:
                answer, score, stem = "T", 1.0, f"判断第{i + 1}题：MyBatis-Plus 的@TableLogic 用于逻辑删除。"
            else:
                answer, score, stem = "Spring Boot", 2.5, f"填空第{i + 1}题：《____》是 Spring 的快速开发脚手架。"
            rows.append([type_id, stem, answer, score, cat])
    return rows


def dup_rows():
    rows = []
    for i in range(1, 6):
        rows.append([1, f"查重测试第{i}题：下列说法正确的是？", "A", 2.0, 1001])
    return rows + [list(rows[1])]   # 6 行，其中 1 行与第 2 行完全重复


if __name__ == "__main__":
    n1 = make(os.path.join(OUT, "questions_1000.xlsx"), bulk_rows())
    n2 = make(os.path.join(OUT, "questions_dup.xlsx"), dup_rows())
    print("questions_1000.xlsx rows:", n1)
    print("questions_dup.xlsx rows:", n2)
