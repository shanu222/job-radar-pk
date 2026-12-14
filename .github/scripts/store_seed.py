"""Prepares a local JobRadar backend for store screenshots: waits for real jobs from the public
sources, creates a demo Pro account, uploads a sample CV and saves a few jobs to the tracker.
Writes the picked job ids to shots/ids.json for store_shots.py. Demo values only; local backend."""
import json, os, subprocess, sys, time, urllib.request

API = "http://localhost:4000/api"
EMAIL, PASSWORD = "ayesha.demo@example.com", "DemoPass2026"
DB = os.environ["DATABASE_URL"]

def psql(sql):
    return subprocess.run(["psql", DB, "-At", "-c", sql], capture_output=True, text=True, check=True).stdout.strip()

def call(method, path, body=None, token=None, raw=None, ctype="application/json"):
    data = raw if raw is not None else (json.dumps(body).encode() if body is not None else None)
    req = urllib.request.Request(API + path, data=data, method=method)
    if data is not None: req.add_header("content-type", ctype)
    if token: req.add_header("authorization", f"Bearer {token}")
    try:
        with urllib.request.urlopen(req, timeout=120) as r: return json.loads(r.read() or b"{}")
    except urllib.error.HTTPError as e:
        print(method, path, e.code, e.read()[:300]); raise

# 1. Wait for the ingest to bring in current jobs (up to 15 min)
end = time.time() + 900
while time.time() < end:
    try:
        n = int(psql("SELECT count(*) FROM jobs WHERE deadline IS NULL OR deadline >= current_date"))
        g = int(psql("SELECT count(*) FROM jobs WHERE category='govt' AND deadline >= current_date"))
        runs = psql("SELECT count(DISTINCT source) FROM ingest_runs")
    except Exception as e:
        n = g = 0; runs = "0"
    print(f"jobs open: {n}, govt with deadline: {g}, finished runs: {runs}", flush=True)
    if n >= 150 and g >= 15: break
    if int(runs or 0) >= 4 and n >= 40 and time.time() > end - 600: break
    time.sleep(20)

# Drop generic "Jobs in <city>" roundup posts so the demo feed shows real openings
print("pruned:", psql("WITH d AS (DELETE FROM jobs WHERE title ~* '^(latest )?(jobs|vacancies) (in|at) ' OR title ~* 'jobs 20[0-9][0-9]$' RETURNING 1) SELECT count(*) FROM d"))

# 2. Demo account with Pro, verified, Islamabad domicile
r = call("POST", "/auth/register", {"email": EMAIL, "password": PASSWORD, "name": "Ayesha Khan", "country": "PK", "domicile": "punjab"})
psql(f"UPDATE users SET is_free = TRUE, email_verified = TRUE WHERE email = '{EMAIL}'")
tok = call("POST", "/auth/login", {"email": EMAIL, "password": PASSWORD})["token"]

# 3. Upload the sample CV (multipart)
cv = open(os.path.join(os.path.dirname(__file__), "sample_cv.txt"), "rb").read()
b = "----jobradarshots"
body = (f"--{b}\r\nContent-Disposition: form-data; name=\"cv\"; filename=\"Ayesha_Khan_CV.txt\"\r\nContent-Type: text/plain\r\n\r\n").encode() + cv + f"\r\n--{b}--\r\n".encode()
print("cv:", str(call("POST", "/me/cv", raw=body, token=tok, ctype=f"multipart/form-data; boundary={b}"))[:300])

# 4. Pick jobs: best matches for the tracker, a government job for the detail screen
m = call("GET", "/me/matches", token=tok)
matches = m.get("jobs") or m.get("matches") or m.get("items") or []
print("matches:", len(matches))
clean = [j for j in matches if isinstance(j, dict) and "jobz" not in (j.get("company") or "").lower()]
ids = [j["id"] for j in (clean or matches)[:12]]
govt = psql("SELECT id FROM jobs WHERE category='govt' AND deadline >= current_date + 2 ORDER BY length(coalesce(description,'')) DESC LIMIT 5").split()
more = psql("SELECT id FROM jobs WHERE deadline BETWEEN current_date AND current_date + 6 ORDER BY deadline LIMIT 10").split()
pool = list(dict.fromkeys(ids + [int(x) for x in govt] + [int(x) for x in more]))
statuses = ["saved", "saved", "saved", "applied", "applied", "interview", "saved", "saved"]
for jid, st in zip(pool, statuses):
    call("POST", f"/me/saved/{jid}", {}, token=tok)
    if st != "saved": call("PATCH", f"/me/saved/{jid}", {"status": st}, token=tok)
detail = ids[1] if len(ids) > 1 else (int(govt[0]) if govt else pool[0])
os.makedirs("shots", exist_ok=True)
json.dump({"email": EMAIL, "password": PASSWORD, "detail": detail, "match": ids[0] if ids else detail}, open("shots/ids.json", "w"))
print("ready", open("shots/ids.json").read())
