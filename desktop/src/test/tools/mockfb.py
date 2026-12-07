"""Підмінний Firebase Realtime Database (REST) у пам'яті + роздача веб-збірки."""
import json, sys, os
from http.server import ThreadingHTTPServer, SimpleHTTPRequestHandler

DB = {}
STATIC = sys.argv[1]

def get(path):
    node = DB
    for p in path:
        if not isinstance(node, dict) or p not in node: return None
        node = node[p]
    return node

def put(path, val):
    if not path:
        DB.clear(); DB.update(val or {}); return
    node = DB
    for p in path[:-1]:
        node = node.setdefault(p, {})
        if not isinstance(node, dict): raise Exception("bad")
    if val is None: node.pop(path[-1], None)
    else: node[path[-1]] = val

class H(SimpleHTTPRequestHandler):
    def __init__(self, *a, **k): super().__init__(*a, directory=STATIC, **k)
    def log_message(self, *a): pass
    def db_path(self):
        p = self.path.split("?")[0]
        if not p.startswith("/db/") or not p.endswith(".json"): return None
        return [x for x in p[4:-5].split("/") if x]
    def send(self, obj):
        b = json.dumps(obj).encode()
        self.send_response(200); self.send_header("Content-Type", "application/json")
        self.send_header("Access-Control-Allow-Origin", "*"); self.send_header("Content-Length", str(len(b))); self.end_headers(); self.wfile.write(b)
    def body(self):
        n = int(self.headers.get("Content-Length") or 0)
        return json.loads(self.rfile.read(n) or b"null")
    def do_GET(self):
        p = self.db_path()
        if p is None: return super().do_GET()
        self.send(get(p))
    def do_PUT(self):
        p = self.db_path(); v = self.body(); put(p, v); self.send(v)
    def do_PATCH(self):
        p = self.db_path(); v = self.body()
        for k, x in v.items(): put(p + [s for s in k.split("/") if s], x)
        self.send(v)
    def do_DELETE(self):
        put(self.db_path(), None); self.send(None)
    def do_OPTIONS(self):
        self.send_response(204)
        for h, v in [("Access-Control-Allow-Origin", "*"), ("Access-Control-Allow-Methods", "*"), ("Access-Control-Allow-Headers", "*")]: self.send_header(h, v)
        self.end_headers()

ThreadingHTTPServer(("127.0.0.1", 8765), H).serve_forever()
