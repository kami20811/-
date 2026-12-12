# -*- coding: utf-8 -*-
"""Week-3 edge case probes: record actual behaviour, defects show up here."""
import json
import sys
import urllib.error
import urllib.request

BASE = "http://127.0.0.1:8080/api/v1"


def call(method, path, body=None, token=None, raw=None, ctype=None):
    data = None
    headers = {}
    if body is not None:
        data = json.dumps(body).encode()
        headers["Content-Type"] = "application/json"
    if raw is not None:
        data = raw
        headers["Content-Type"] = ctype or "application/octet-stream"
    if token:
        headers["Authorization"] = "Bearer " + token
    req = urllib.request.Request(BASE + path, data=data, headers=headers, method=method)
    try:
        with urllib.request.urlopen(req, timeout=60) as r:
            return r.status, r.read().decode()
    except urllib.error.HTTPError as e:
        return e.code, e.read().decode()


def login(user="teacher"):
    st, body = call("POST", "/auth/login", {"username": user, "password": "123456"})
    return json.loads(body)["data"]["token"]


def main():
    tk = login()
    cases = []

    cases.append(("E-01", "分页 page=0&size=0", call("GET", "/questions?page=0&size=0", token=tk)))
    cases.append(("E-02", "分页 page=-1&size=-5", call("GET", "/questions?page=-1&size=-5", token=tk)))
    cases.append(("E-03", "分页 size=100000", call("GET", "/questions?page=1&size=100000", token=tk)))
    cases.append(("E-04", "关键字含 SQL 注入 ' OR 1=1--",
                  call("GET", "/questions?page=1&size=5&keyword=" + urllib.parse.quote("' OR 1=1--"), token=tk)))
    cases.append(("E-05", "关键字 2000 字符",
                  call("GET", "/questions?page=1&size=5&keyword=" + "a" * 2000, token=tk)))
    cases.append(("E-06", "新增题目缺字段", call("POST", "/questions", {"stem": ""}, token=tk)))
    cases.append(("E-07", "判分未知题型 type=99",
                  call("POST", "/grade/preview", {"type": 99, "correct": "A", "student": "A", "fullScore": 10}, token=tk)))
    cases.append(("E-08", "抽题比例含负数",
                  call("POST", "/papers/draw", {"ratio": {"1": -5}}, token=tk)))
    cases.append(("E-09", "抽题比例含非数字键",
                  call("POST", "/papers/draw", {"ratio": {"abc": 1}}, token=tk)))
    cases.append(("E-10", "导入伪造 xlsx（纯文本）",
                  call("POST", "/questions/import?batchSize=500", raw=b"not an excel file",
                       ctype="multipart/form-data; boundary=x", token=tk)))
    cases.append(("E-11", "统计接口 examId 不存在",
                  call("GET", "/stats/exams/999999", token=tk)))
    cases.append(("E-12", "篡改 token 末位",
                  call("GET", "/questions?page=1&size=1", token=tk[:-4] + "abcd")))

    for cid, desc, (st, body) in cases:
        print(f"{cid}\t{st}\t{desc}\t{body[:110].replace(chr(10),' ')}")


if __name__ == "__main__":
    import urllib.parse
    main()
