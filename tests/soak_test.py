# -*- coding: utf-8 -*-
"""10-minute soak: 5 concurrent workers, mixed endpoints; sample heap and DB connections."""
import json
import os
import statistics
import subprocess
import sys
import threading
import time
import urllib.error
import urllib.parse
import urllib.request

BASE = "http://127.0.0.1:8080/api/v1"
DURATION = int(sys.argv[1]) if len(sys.argv) > 1 else 600
WORKERS = 5
OUT = os.path.join(os.environ.get("EXAM_HOME", os.getcwd()), "train", "soak.json")
JAVA_HOME = r"C:\Users\27753\Documents\deepseek-harness\default-workspace\tools\jdk\jdk-17.0.2"
MYSQL = r"C:\Users\27753\Documents\deepseek-harness\default-workspace\tools\mysql\mysql-8.0.29-winx64\bin\mysql.exe"

lat = {}
errors = []
count = 0
lock = threading.Lock()


def call(method, path, body=None, token=None):
    data = json.dumps(body).encode() if body is not None else None
    headers = {"Content-Type": "application/json"} if data else {}
    if token:
        headers["Authorization"] = "Bearer " + token
    req = urllib.request.Request(BASE + path, data=data, headers=headers, method=method)
    t0 = time.perf_counter()
    try:
        with urllib.request.urlopen(req, timeout=30) as r:
            payload, status = r.read(), r.status
    except urllib.error.HTTPError as e:
        payload, status = e.read(), e.code
    return status, payload, (time.perf_counter() - t0) * 1000


def login():
    st, body, _ = call("POST", "/auth/login", {"username": "teacher", "password": "123456"})
    return json.loads(body)["data"]["token"]


def worker(tk, stop):
    global count
    seq = 0
    while not stop.is_set():
        seq += 1
        kind = seq % 5
        try:
            if kind == 0:
                st, _, ms = call("GET", "/questions?page=1&size=50&withOptions=true", token=tk)
                name = "page50"
            elif kind == 1:
                st, _, ms = call("POST", "/papers/draw", {"ratio": {"1": 8, "2": 4, "3": 8}}, token=tk)
                name = "draw"
            elif kind == 2:
                st, _, ms = call("POST", "/grade/preview",
                                 {"type": 2, "correct": "A,C", "student": "A", "fullScore": 10}, token=tk)
                name = "grade"
            elif kind == 3:
                st, _, ms = call("GET", "/questions?page=2&size=10&keyword=" + urllib.parse.quote("单选"), token=tk)
                name = "search"
            else:
                st, _, ms = call("GET", "/stats/exams/1", token=tk)
                name = "stats"
            with lock:
                lat.setdefault(name, []).append(ms)
                count += 1
                if st >= 400:
                    errors.append((name, st))
        except Exception as e:
            with lock:
                errors.append((name, type(e).__name__ + ": " + str(e)[:80]))
        time.sleep(0.02)


def jvm_heap():
    try:
        out = subprocess.run([os.path.join(JAVA_HOME, "bin", "jcmd.exe")], capture_output=True, text=True).stdout
        pid = [l.split()[0] for l in out.splitlines() if "ExamApplication" in l or "exam-backend" in l]
        if not pid:
            return None
        info = subprocess.run([os.path.join(JAVA_HOME, "bin", "jcmd.exe"), pid[0], "GC.heap_info"],
                              capture_output=True, text=True).stdout
        for line in info.splitlines():
            if "total" in line:
                return line.strip()
    except Exception as e:
        return f"err {e}"
    return None


def db_conns():
    try:
        out = subprocess.run([MYSQL, "--host=127.0.0.1", "--port=3307", "--user=root",
                              "--password=root123", "-N", "-B", "-e",
                              "show status like 'Threads_connected'; show status like 'Max_used_connections';"],
                             capture_output=True, text=True).stdout.strip().splitlines()
        return " ".join(out)
    except Exception as e:
        return f"err {e}"


def main():
    tk = login()
    stop = threading.Event()
    threads = [threading.Thread(target=worker, args=(tk, stop), daemon=True) for _ in range(WORKERS)]
    heap0, db0 = jvm_heap(), db_conns()
    t0 = time.time()
    for t in threads:
        t.start()
    samples = []
    while time.time() - t0 < DURATION:
        time.sleep(60)
        samples.append({"t": int(time.time() - t0), "heap": jvm_heap(), "db": db_conns()})
    stop.set()
    for t in threads:
        t.join(timeout=5)
    heap1, db1 = jvm_heap(), db_conns()

    summary = {"duration_s": round(time.time() - t0), "workers": WORKERS, "requests": count,
               "errors": len(errors), "error_samples": errors[:5]}
    for name, xs in lat.items():
        xs.sort()
        summary[name] = {"n": len(xs),
                         "p50": round(statistics.median(xs), 1),
                         "p95": round(xs[int(len(xs) * 0.95) - 1], 1),
                         "max": round(xs[-1], 1)}
    summary["heap_start"], summary["heap_end"] = heap0, heap1
    summary["db_start"], summary["db_end"] = db0, db1
    summary["samples"] = samples
    with open(OUT, "w", encoding="utf-8") as f:
        json.dump(summary, f, ensure_ascii=False, indent=2)
    print(json.dumps(summary, ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()
