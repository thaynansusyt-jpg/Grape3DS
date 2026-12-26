#!/usr/bin/env python3
"""Grape Lobby - backend leve custo zero (stdlib only). Hash scrypt, token HMAC, salas heartbeat."""
import hashlib, hmac, json, os, secrets, time
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
DB=os.environ.get("GRAPE_DB","grape_lobby.json"); SECRET=os.environ.get("GRAPE_SECRET","dev-change-me").encode()
def load():
    try: return json.load(open(DB))
    except Exception: return {"users":{},"rooms":{}}
def save(d): json.dump(d,open(DB,"w"))
def pw_hash(pw,salt=None):
    salt=salt or secrets.token_hex(16)
    return salt,hashlib.scrypt(pw.encode(),salt=bytes.fromhex(salt),n=16384,r=8,p=1).hex()
def token(u): return hmac.new(SECRET,u.encode(),hashlib.sha256).hexdigest()
def auth(d,h):
    u=h.get("X-Grape-User",""); t=h.get("X-Grape-Token","")
    return u if u in d["users"] and hmac.compare_digest(t,token(u)) else None
class H(BaseHTTPRequestHandler):
    def log_message(self,*a): pass
    def reply(self,code,obj):
        b=json.dumps(obj).encode(); self.send_response(code); self.send_header("Content-Type","application/json"); self.send_header("Content-Length",str(len(b))); self.end_headers(); self.wfile.write(b)
    def body(self):
        try: return json.loads(self.rfile.read(int(self.headers.get("Content-Length",0))) or b"{}")
        except Exception: return {}
    def do_GET(self):
        d=load(); now=time.time()
        d["rooms"]={k:v for k,v in d["rooms"].items() if now-v["seen"]<45}; save(d)
        if self.path=="/health": return self.reply(200,{"ok":True,"service":"grape-lobby"})
        if self.path=="/rooms": return self.reply(200,{"rooms":list(d["rooms"].values())})
        self.reply(404,{"error":"not found"})
    def do_POST(self):
        d=load(); b=self.body()
        if self.path in ("/register","/login"):
            u=str(b.get("username","")).strip(); pw=str(b.get("password",""))
            if len(u)<3 or len(pw)<6: return self.reply(400,{"error":"usuario 3+ e senha 6+"})
            if self.path=="/register":
                if u in d["users"]: return self.reply(409,{"error":"usuario ja existe"})
                salt,h=pw_hash(pw); code="GRAPE-"+"-".join(secrets.token_hex(2).upper() for _ in range(2))
                d["users"][u]={"salt":salt,"hash":h,"friend_code":code}; save(d)
            else:
                rec=d["users"].get(u)
                if not rec or not hmac.compare_digest(pw_hash(pw,rec["salt"])[1],rec["hash"]): return self.reply(401,{"error":"login invalido"})
                code=rec["friend_code"]
            return self.reply(200,{"username":u,"friend_code":code,"token":token(u)})
        u=auth(d,self.headers)
        if not u: return self.reply(401,{"error":"sem login"})
        if self.path=="/rooms":
            rid=secrets.token_hex(4); room={"id":rid,"game":str(b.get("game","SSB 3DS"))[:40],"name":str(b.get("name","Sala Grape"))[:60],"host":u,"players":1,"max":4,"seen":time.time()}
            d["rooms"][rid]=room; save(d); return self.reply(200,room)
        if self.path.startswith("/rooms/") and self.path.endswith("/heartbeat"):
            rid=self.path.split("/")[2]; room=d["rooms"].get(rid)
            if not room or room["host"]!=u: return self.reply(404,{"error":"sala nao encontrada"})
            room["seen"]=time.time(); save(d); return self.reply(200,{"ok":True})
        if self.path.startswith("/rooms/") and self.path.endswith("/close"):
            rid=self.path.split("/")[2]; d["rooms"].pop(rid,None); save(d); return self.reply(200,{"ok":True})
        self.reply(404,{"error":"not found"})
if __name__=="__main__":
    port=int(os.environ.get("PORT","8765")); print(f"grape-lobby :{port}"); ThreadingHTTPServer(("0.0.0.0",port),H).serve_forever()
