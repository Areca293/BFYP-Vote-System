# BFYP-Vote-System
Undergraduate Graduation Project

An undergraduate capstone project for creating polls and collecting votes. The
WeChat Mini Program lets users view announcements and vote. A browser-based
admin dashboard manages poll questions, options, announcements, and results.

- Mini Program: `yuanma/front`
- Spring Boot backend and admin dashboard: `yuanma/tppxServer`
- MySQL schema and fictional demo data: `db/init.sql`

## Run locally

Start Docker Desktop, then run this command from the project root.

```sh
docker compose up --build --wait
```

Open the [admin login page](http://127.0.0.1:8888/end/page/login.html).
For the Mini Program, import `yuanma/front` into WeChat DevTools, select your own
AppID or a test account if prompted, and compile in the simulator. The simulator
uses `http://localhost:8888` for backend requests.

## Create a local administrator

A fresh database starts with sample polls and no administrator accounts.
After the backend starts, replace `local-admin` with your desired username and
enter a password when prompted.

```sh
python3 - local-admin <<'PY'
import getpass
import json
import sys
from urllib.request import Request, urlopen

username = sys.argv[1].strip()
password = getpass.getpass("Admin password: ")
if not username or not password:
    raise SystemExit("Username and password are required.")

data = json.dumps({
    "username": username, "mima": password,
    "nickName": username, "level": "管理员",
}).encode()
request = Request(
    "http://127.0.0.1:8888/adminInfo/register",
    data=data, headers={"Content-Type": "application/json"},
)
with urlopen(request, timeout=10) as response:
    result = json.load(response)
if result.get("code") != "0":
    raise SystemExit(result.get("msg", "Account creation failed."))
print("Administrator created.")
PY
```

Sign in with the new credentials and the verification code shown on the page.
