# BFYP Vote System

BFYP 是本科毕业设计投票系统。成员可以发起和分享投票、提交单选或多选选票，以及按发起人设置查看结果。管理员可以在网页后台管理投票、公告和统计。

| 目录 | 内容 |
| --- | --- |
| `front/` | 原生微信小程序 |
| `tppxServer/` | Spring Boot、Maven、网页后台与 Flyway 迁移 |
| `db/` | MySQL 初始结构与演示数据 |

## 本地启动

先启动 Docker Desktop，再从仓库根目录执行以下命令。

```sh
docker compose up --build --wait
```

- 网页后台入口为 [BFYP 管理后台](http://127.0.0.1:8888/end/page/login.html)。
- 微信开发者工具导入 `front/`，项目配置沿用原 AppID。若当前微信账号无该 AppID 的权限，请在导入时改用有权访问的 AppID，再允许模拟器发起本地请求并普通编译。模拟器默认访问 `http://127.0.0.1:8888`。首次进入可在「我的」注册两个不同的本地投票账号，分别用来发起和参与。
- 需要更换宿主端口时可设置 `BFYP_HTTP_PORT`，并同步修改 `front/request/vote-config.js` 的 `developmentUrl`。真机版还需填写 `httpsUrl`，并在微信后台登记请求域名。
- 演示数据包含已归档的样例投票。通过「发起投票」创建草稿，保存并预览，再发布一项可参与的投票。

## 创建首位管理员

已有管理员可直接用原账号和密码登录。首次启动的数据库没有管理员时，在终端生成一次设置令牌并传入服务。将下面的 `local-admin` 改为你选定的管理员用户名。

```sh
export BFYP_ADMIN_SETUP_TOKEN="$(python3 -c 'import secrets; print(secrets.token_urlsafe(32))')"
docker compose up --wait backend
BFYP_ADMIN_NAME=local-admin python3 - <<'PY'
import getpass
import json
import os
from urllib.request import Request, urlopen

name = os.environ["BFYP_ADMIN_NAME"].strip()
if not name:
    raise SystemExit("请设置管理员用户名")
password = getpass.getpass("管理员密码（至少 8 字符）: ")
port = os.environ.get("BFYP_HTTP_PORT", "8888")
payload = json.dumps({"username": name, "mima": password, "nickName": name}).encode()
headers = {
    "Content-Type": "application/json",
    "X-BFYP-Setup": os.environ["BFYP_ADMIN_SETUP_TOKEN"],
}
req = Request(f"http://127.0.0.1:{port}/adminInfo/register", data=payload, headers=headers)
with urlopen(req, timeout=10) as response:
    result = json.load(response)
if result["code"] != "0":
    raise SystemExit(result["msg"])
print("管理员已创建")
PY
```

管理员成功创建后，可以从后端容器配置移除设置令牌。

```sh
unset BFYP_ADMIN_SETUP_TOKEN
docker compose up --wait backend
```

## 投票规则和数据库升级

- 已登录成员可参与任何已发布且已开始的投票。每个账号每个投票只能提交一张选票。同一组选项重试会得到已保存的选票。
- 草稿仅管理者可见。草稿可编辑，发布后锁定内容与规则。发起人和管理员可提前结束投票。
- 支持公开、提交后、结束后和仅管理者四种结果可见性。发起人和管理员可查看已发布投票的汇总。匿名结果隐藏参与者姓名。
- 每个选项的占比为该选项票数除以总选择数。多选时参与人数与选择数分别统计，相同最高票会显示并列。
- 保留现有同名 Compose 项目和数据卷，直接执行 `docker compose up --build --wait` 即可升级。Flyway 自动记录迁移版本。已有库的历史票据缺少账号关联，升级后以只读归档展示可核对的历史结果，原始记录保留。
- 可运行下列命令检查迁移。正常情况下版本 `0`（基线）和 `1`（投票数据结构）的 `success` 均为 `1`。

```sh
docker compose exec -T db sh -c 'MYSQL_PWD="$MYSQL_PASSWORD" mysql -u "$MYSQL_USER" "$MYSQL_DATABASE" -e "SELECT version,success FROM flyway_schema_history ORDER BY installed_rank;"'
```

## 验收

查看[功能对照与重复验收步骤](docs/acceptance.md)。
