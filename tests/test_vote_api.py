"""Integration suite for a disposable BFYP Compose deployment.

Run from the repository root with BFYP_TEST_URL and BFYP_TEST_SETUP_TOKEN set.
The suite creates fictional accounts, polls and announcements in that deployment.
"""
import base64
import concurrent.futures
import http.cookiejar
import json
import os
import time
import unittest
import urllib.error
import urllib.request
import uuid

BASE = os.environ.get("BFYP_TEST_URL", "http://127.0.0.1:18888")
SETUP = os.environ.get("BFYP_TEST_SETUP_TOKEN", "")
PASSWORD = "TestOnly!2026"


def request(path, method="GET", body=None, token=None, expected="0", opener=None, headers=None):
    headers = dict(headers or {})
    if token:
        headers["Authorization"] = "Bearer " + token
    data = None
    if body is not None:
        data = json.dumps(body).encode()
        headers["Content-Type"] = "application/json"
    req = urllib.request.Request(BASE + path, data=data, method=method, headers=headers)
    send = urllib.request.urlopen if opener is None else opener.open
    with send(req, timeout=15) as response:
        payload = json.load(response)
    if payload["code"] != expected:
        raise AssertionError(f"{method} {path}: expected {expected}, got {payload['code']} ({payload['msg']})")
    return payload["data"]


def now_ms():
    return time.time_ns() // 1_000_000


def member(name):
    return request("/api/members/register", "POST", {"name": name, "password": PASSWORD})["token"]


class VoteApi(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.prefix = "qa-" + uuid.uuid4().hex[:8]
        cls.owner = member(cls.prefix + "-owner")
        cls.voter = member(cls.prefix + "-voter")
        cls.other = member(cls.prefix + "-other")
        cls.admin = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()))
        credentials = dict(username="vote-qa-admin", mima=PASSWORD, level="管理员")
        request("/adminInfo/register", "POST", credentials, expected="FORBIDDEN")
        try:
            request("/login", "POST", credentials, opener=cls.admin)
        except AssertionError:
            request("/adminInfo/register", "POST", credentials, headers={"X-BFYP-Setup": SETUP})
            request("/login", "POST", credentials, opener=cls.admin)

    def draft(self, **overrides):
        data = dict(draftKey=str(uuid.uuid4()), title=self.prefix + " 活动安排", description="测试投票",
                    options=["周五", "周六", "周日"], maxChoices=1, anonymous=True,
                    visibility="PUBLIC", startsAt=None, endsAt=now_ms() + 600_000)
        data.update(overrides)
        return data

    def create(self, **overrides):
        return request("/api/votes", "POST", self.draft(**overrides), self.owner)

    def publish(self, draft):
        return request(self.path(draft) + "/publish", "POST", {}, self.owner)

    def path(self, detail):
        return "/api/votes/" + str(detail["poll"]["id"])

    def choices(self, detail):
        return [item["id"] for item in detail["options"]]

    def submit(self, detail, ids, token, expected="0"):
        return request(self.path(detail) + "/ballots", "POST", {"optionIds": ids}, token, expected)

    def test_account_identity_and_logout(self):
        name = self.prefix + "-logout"
        token = member(name)
        request("/api/members/login", "POST", dict(name=name, password="wrong"), expected="BAD_CREDENTIALS")
        request("/api/members/register", "POST", dict(name=name, password=PASSWORD), expected="ACCOUNT_EXISTS")
        self.assertEqual(request("/api/members/me", token=token)["name"], name)
        request("/api/members/logout", "POST", {}, token)
        request("/api/members/me", token=token, expected="SIGN_IN")
        request("/login", "POST", dict(username=name, mima=PASSWORD, level="用户"), expected="2002")

    def test_draft_lifecycle_and_permissions(self):
        data = self.draft()
        request("/api/votes", "POST", data, expected="SIGN_IN")
        request("/api/votes", "POST", dict(data, options=["周五", " 周五 "]), self.owner, "INVALID_DRAFT")
        draft = request("/api/votes", "POST", data, self.owner)
        path = self.path(draft)
        self.assertEqual(self.path(request("/api/votes", "POST", data, self.owner)), path)
        request(path, token=self.voter, expected="POLL_NOT_FOUND")
        request(path + "/publish", "POST", {}, self.voter, "POLL_NOT_FOUND")
        request(path + "/close", "POST", {}, self.owner, "NOT_PUBLISHED")
        edited = request(path, "PUT", dict(data, title="新标题"), self.owner)
        self.assertEqual(edited["poll"]["title"], "新标题")
        owned = request("/api/votes?scope=mine", token=self.owner)["items"]
        self.assertIn(draft["poll"]["id"], [item["id"] for item in owned])
        opened = self.publish(draft)
        self.assertEqual(opened["poll"]["state"], "OPEN")
        request(path, "PUT", data, self.owner, "NOT_DRAFT")
        request(path + "/close", "POST", {}, self.voter, "FORBIDDEN")
        closed = request(path + "/close", "POST", {}, self.owner)
        self.assertEqual(closed["poll"]["state"], "CLOSED")
        self.submit(closed, self.choices(closed)[:1], self.voter, "POLL_NOT_OPEN")

    def test_illegal_options_and_single_choice(self):
        opened = self.publish(self.create())
        ids = self.choices(opened)
        foreign = self.choices(self.create())[0]
        self.submit(opened, [], self.voter, "INVALID_CHOICES")
        self.submit(opened, [foreign], self.voter, "INVALID_CHOICES")
        self.submit(opened, ids[:2], self.voter, "INVALID_CHOICES")
        self.submit(opened, [None], self.voter, "INVALID_CHOICES")
        self.submit(opened, [ids[0] + .1], self.voter, "INVALID_REQUEST")
        self.submit(opened, ids[:1], None, "SIGN_IN")
        accepted = self.submit(opened, ids[:1], self.voter)
        self.assertEqual(accepted["ballots"], 1)
        self.assertEqual(accepted["selections"], 1)
        self.submit(opened, ids[1:2], self.voter, "ALREADY_VOTED")
        history = request("/api/votes?scope=voted", token=self.voter)["items"]
        self.assertIn(opened["poll"]["id"], [item["id"] for item in history])

    def test_result_visibility_anonymity_and_ties(self):
        opened = self.publish(self.create(maxChoices=2, visibility="AFTER_VOTE"))
        path = self.path(opened)
        zero = request(path, token=self.owner)
        self.assertEqual([x["percentage"] for x in zero["options"]], [0, 0, 0])
        self.assertFalse(any(x["leading"] for x in zero["options"]))
        hidden = request(path, token=self.voter)
        self.assertFalse(hidden["resultsVisible"])
        self.assertIsNone(hidden["ballots"])
        self.assertTrue(all(x["votes"] is None for x in hidden["options"]))
        first, second, third = self.choices(opened)
        self.submit(opened, [first, first], self.voter, "INVALID_CHOICES")
        receipt = self.submit(opened, [first, second], self.voter)
        self.assertIsNone(receipt["voters"])
        self.assertEqual([x["leading"] for x in receipt["options"]], [True, True, False])
        self.assertEqual([x["percentage"] for x in receipt["options"]], [50, 50, 0])
        self.assertFalse(request(path, token=self.other)["resultsVisible"])
        self.assertIsNone(request(path, opener=self.admin)["voters"])
        third_receipt = self.submit(opened, [third], self.other)
        self.assertEqual([x["percentage"] for x in third_receipt["options"]], [33.3, 33.3, 33.3])
        self.assertEqual((third_receipt["ballots"], third_receipt["selections"]), (2, 3))

    def test_result_policies_and_server_clock(self):
        starts = now_ms() + 300_000
        scheduled = self.publish(self.create(startsAt=starts, endsAt=starts + 300_000))
        self.assertEqual(scheduled["poll"]["state"], "SCHEDULED")
        self.submit(scheduled, self.choices(scheduled)[:1], self.voter, "POLL_NOT_OPEN")
        closing = self.publish(self.create(visibility="AFTER_CLOSE", anonymous=False, endsAt=now_ms() + 2200))
        result = self.submit(closing, self.choices(closing)[:1], self.voter)
        self.assertFalse(result["resultsVisible"])
        deadline = closing["poll"]["endsAt"]
        while now_ms() <= deadline + 50:
            time.sleep(.05)
        result = request(self.path(closing))
        self.assertEqual(result["poll"]["state"], "CLOSED")
        self.assertEqual(result["voters"], [self.prefix + "-voter"])
        self.submit(closing, self.choices(closing)[:1], self.other, "POLL_NOT_OPEN")
        self.assertEqual(self.submit(closing, self.choices(closing)[:1], self.voter)["ballots"], 1)
        owner_only = self.publish(self.create(visibility="OWNER"))
        self.assertFalse(self.submit(owner_only, self.choices(owner_only)[:1], self.voter)["resultsVisible"])
        self.assertTrue(request(self.path(owner_only), token=self.owner)["resultsVisible"])

    def test_concurrent_retries_and_independent_voters(self):
        opened = self.publish(self.create(maxChoices=2))
        ids = self.choices(opened)
        with concurrent.futures.ThreadPoolExecutor(max_workers=10) as pool:
            calls = [pool.submit(self.submit, opened, ids[:2] if i % 2 else ids[:2][::-1], self.voter)
                     for i in range(10)]
            calls += [pool.submit(self.submit, opened, ids[1:], self.other)]
            for call in calls:
                self.assertEqual(len(call.result()["selected"]), 2)
        final = request(self.path(opened))
        self.assertEqual((final["ballots"], final["selections"]), (2, 4))
        self.assertEqual([x["votes"] for x in final["options"]], [1, 2, 1])

    def test_admin_poll_and_notice_management(self):
        request("/api/votes?scope=admin", token=self.owner, expected="FORBIDDEN")
        request("/echarts/getTotal", expected="FORBIDDEN")
        totals = request("/echarts/getTotal", opener=self.admin)
        self.assertEqual(totals["touInfo"], totals["verifiedBallots"] + totals["archivedRecords"])
        request("/toupiaobiaotiInfo/front", expected="FORBIDDEN")
        request("/xinwentongzhiInfo", "POST", {"biaoti": "未授权"}, self.owner, "FORBIDDEN")
        draft = request("/api/votes", "POST", self.draft(), opener=self.admin)
        path = self.path(draft)
        request(path + "/publish", "POST", {}, opener=self.admin)
        result = request(path + "/close", "POST", {}, opener=self.admin)
        self.assertEqual(result["poll"]["state"], "CLOSED")
        request("/toupiaobiaotiInfo/changeStatus/" + str(draft["poll"]["id"]), expected="RETIRED", opener=self.admin)
        notices = "/xinwentongzhiInfo"
        created = request(notices, "POST", dict(biaoti=self.prefix, leibie="验收", neirong="<p>测试公告</p>",
                                                  zhaiyao="公告摘要", status="否"), opener=self.admin)
        self.assertNotIn(self.prefix, [n["title"] for n in request("/api/notices")])
        request("/api/notices/" + str(created["id"]), expected="NOTICE_NOT_FOUND")
        request(notices + "/changeStatus/" + str(created["id"]), opener=self.admin)
        self.assertIn(self.prefix, [n["title"] for n in request("/api/notices")])
        notice = request("/api/notices/" + str(created["id"]))
        self.assertEqual(notice["content"], "<p>测试公告</p>")
        request(notices + "/" + str(created["id"]), "DELETE", opener=self.admin)
        self.assertNotIn(self.prefix, [n["title"] for n in request("/api/notices")])
        request("/api/notices/" + str(created["id"]), expected="NOTICE_NOT_FOUND")

    def test_empty_personal_scope_and_archives(self):
        new_token = member(self.prefix + "-empty")
        self.assertEqual(request("/api/votes?scope=mine", token=new_token), {"items": [], "hasMore": False})
        legacy = request("/api/votes/1")
        self.assertTrue(legacy["poll"]["legacy"])
        self.assertEqual(legacy["poll"]["state"], "CLOSED")
        self.submit(legacy, self.choices(legacy)[:1], self.voter, "POLL_NOT_OPEN")

    def upload_media(self, contents, name, token=None, expected="0"):
        boundary = "bfyp-qa-" + uuid.uuid4().hex
        body = (f"--{boundary}\r\nContent-Disposition: form-data; name=\"file\"; filename=\"{name}\"\r\n"
                "Content-Type: application/octet-stream\r\n\r\n").encode() + contents
        body += f"\r\n--{boundary}--\r\n".encode()
        headers = {"Content-Type": "multipart/form-data; boundary=" + boundary}
        if token:
            headers["Authorization"] = "Bearer " + token
        req = urllib.request.Request(BASE + "/api/vote-media", data=body, headers=headers)
        with urllib.request.urlopen(req, timeout=15) as response:
            payload = json.load(response)
        self.assertEqual(payload["code"], expected, payload)
        return payload["data"]

    def test_media_attachment_privacy_range_and_restore(self):
        image = base64.b64decode("iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+jR1sAAAAASUVORK5CYII=")
        sample = os.environ.get("BFYP_TEST_MP4")
        if sample:
            with open(sample, "rb") as file:
                video = file.read()
        else:
            video = bytes.fromhex("000000186674797069736f6d00000000") + b"isommp42"
        self.upload_media(image, "image.png", expected="SIGN_IN")
        self.upload_media(b"<html>file</html>", "fake.mp4", self.owner, "INVALID_MEDIA")
        photo = self.upload_media(image, "photo.png", self.owner)
        clip = self.upload_media(video, "clip.mp4", self.owner)
        self.assertEqual((photo["kind"], clip["kind"]), ("image", "video"))
        self.assertEqual(clip["size"], len(video))
        unknown = BASE + "/api/vote-media/" + photo["id"]
        with self.assertRaises(urllib.error.HTTPError) as hidden:
            urllib.request.urlopen(unknown, timeout=15)
        self.assertEqual(hidden.exception.code, 404)
        request("/api/votes", "POST", self.draft(mediaIds=[photo["id"]]), self.other, "INVALID_MEDIA")
        draft = self.create(mediaIds=[photo["id"]], optionMediaIds=[None, clip["id"], None])
        self.assertEqual(draft["media"][0]["id"], photo["id"])
        self.assertEqual(draft["options"][1]["media"]["id"], clip["id"])
        own = urllib.request.Request(unknown, headers={"Authorization": "Bearer " + self.owner})
        with urllib.request.urlopen(own, timeout=15) as response:
            self.assertEqual(response.read(), image)
        self.publish(draft)
        with urllib.request.urlopen(unknown, timeout=15) as response:
            self.assertEqual(response.headers.get_content_type(), "image/png")
            self.assertEqual(response.read(), image)
        video_path = BASE + "/api/vote-media/" + clip["id"]
        partial = urllib.request.Request(video_path, headers={"Range": "bytes=0-15"})
        with urllib.request.urlopen(partial, timeout=15) as response:
            self.assertEqual(response.status, 206)
            self.assertEqual(response.read(), video[:16])
            self.assertEqual(response.headers.get_content_type(), "video/mp4")
        path = self.path(draft)
        request(path, "DELETE", token=self.owner, expected="FORBIDDEN")
        request(path, "DELETE", opener=self.admin)
        request(path, token=self.owner, expected="POLL_NOT_FOUND")
        with self.assertRaises(urllib.error.HTTPError) as hidden:
            urllib.request.urlopen(unknown, timeout=15)
        self.assertEqual(hidden.exception.code, 404)
        removed = request("/api/votes?scope=admin&filter=removed", opener=self.admin)["items"]
        self.assertIn(draft["poll"]["id"], [item["id"] for item in removed])
        request(path + "/restore", "POST", {}, opener=self.admin)
        self.assertEqual(request(path)["media"][0]["id"], photo["id"])

    def test_notice_recycle_bin_and_draft_publication(self):
        path = "/api/admin/notices"
        data = {"title": self.prefix + " 内容管理", "summary": "测试", "body": "一行\n文字 <内容>"}
        request(path, "POST", data, token=self.owner, expected="FORBIDDEN")
        notice_id = request(path, "POST", data, opener=self.admin)
        admin_detail = path + "/" + str(notice_id)
        public_detail = "/api/notices/" + str(notice_id)
        request(public_detail, expected="NOTICE_NOT_FOUND")
        request(admin_detail + "/publish", "POST", {}, opener=self.admin)
        self.assertEqual(request(public_detail)["content"], "<p>一行<br>文字 &lt;内容&gt;</p>")
        request(admin_detail, "DELETE", opener=self.admin)
        request(public_detail, expected="NOTICE_NOT_FOUND")
        self.assertIn(notice_id, [item["id"] for item in request(path + "?removed=true", opener=self.admin)])
        request(admin_detail + "/restore", "POST", {}, opener=self.admin)
        self.assertEqual(request(public_detail)["title"], data["title"])

    def test_wechat_requires_server_configuration(self):
        request("/api/members/wechat", "POST", {"code": "test-code"}, expected="WECHAT_UNCONFIGURED")


if __name__ == "__main__":
    unittest.main(verbosity=2)
