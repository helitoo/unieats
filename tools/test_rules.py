"""Checks firestore.rules against a LOCAL Firestore emulator (never the real project).

    java -jar cloud-firestore-emulator-v1.19.8.jar --host 127.0.0.1 --port 8085
    python tools/test_rules.py [path/to/firestore.rules]

Python 3.8+ standard library only.
"""
import base64
import json
import os
import sys
import urllib.error
import urllib.request

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RULES = sys.argv[1] if len(sys.argv) > 1 else os.path.join(ROOT, "firestore.rules")
HOST = "http://127.0.0.1:8085"
PROJECT = "demo-unieats"
DOCS = f"projects/{PROJECT}/databases/(default)/documents"


def call(method, url, body=None, token="owner"):
    req = urllib.request.Request(HOST + url, method=method, data=json.dumps(body).encode() if body is not None else None,
                                 headers={"Content-Type": "application/json", "Authorization": f"Bearer {token}"})
    try:
        with urllib.request.urlopen(req, timeout=30) as r:
            return r.status, r.read().decode()
    except urllib.error.HTTPError as e:
        return e.code, e.read().decode()


def token(uid):
    part = lambda d: base64.urlsafe_b64encode(json.dumps(d).encode()).decode().rstrip("=")
    return part({"alg": "none", "typ": "JWT"}) + "." + part({"sub": uid, "user_id": uid, "aud": PROJECT, "iat": 0}) + "."


def value(v):
    if isinstance(v, bool): return {"booleanValue": v}
    if isinstance(v, int): return {"integerValue": str(v)}
    if isinstance(v, float): return {"doubleValue": v}
    if isinstance(v, list): return {"arrayValue": {"values": [value(x) for x in v]}}
    return {"stringValue": v}


def put(path, **f): return {"update": {"name": f"{DOCS}/{path}", "fields": {k: value(v) for k, v in f.items()}}}
def upd(path, **f): return {**put(path, **f), "updateMask": {"fieldPaths": list(f)}, "currentDocument": {"exists": True}}
def rm(path): return {"delete": f"{DOCS}/{path}"}


def commit(uid, *writes):
    return call("POST", f"/v1/{DOCS}:commit", {"writes": list(writes)}, token(uid) if uid else "owner")


def review(uid, rid, rating, **more):
    return dict({"userId": uid, "restaurantId": rid, "rating": rating, "comment": "ngon", "photos": [],
                 "likeCount": 0, "likedBy": []}, **more)


def stats(rid, avg, count, review_id): return upd(f"restaurants/{rid}", ratingAvg=float(avg), reviewCount=count, lastReviewId=review_id)


def reset():
    call("DELETE", f"/emulator/v1/{DOCS}")
    users = [put(f"users/{u}", role=r, active=a) for u, r, a in
             [("an", "USER", True), ("binh", "USER", True), ("chu", "USER", True), ("khoa", "USER", False),
              ("mod", "MODERATOR", True), ("admin", "ADMIN", True)]]
    # "ok" has two legacy reviews (random ids, rated 5 and 4) and a stored average of 4.5.
    code, text = commit(None, *users,
                        put("restaurants/ok", createdBy="chu", status="APPROVED", ratingAvg=4.5, reviewCount=2),
                        put("restaurants/khac", createdBy="chu", status="APPROVED", ratingAvg=0.0, reviewCount=0),
                        put("restaurants/cho", createdBy="chu", status="PENDING", ratingAvg=0.0, reviewCount=0),
                        put("reviews/rv1", **review("an", "ok", 5)),
                        put("reviews/rv2", **review("binh", "ok", 4, likeCount=1, likedBy=["chu"])),
                        put("reviews/o1", **review("an", "gone", 5)),
                        put("reviews/k1", **review("khoa", "khac", 5)))
    assert code == 200, text


NEW = put("reviews/ok_chu", **review("chu", "ok", 3))
CASES = [  # (expected to be allowed, description, uid, writes)
    (True, "post a review with matching stats", "chu", [NEW, stats("ok", 4, 3, "ok_chu")]),
    (True, "first review of a restaurant", "an", [put("reviews/khac_an", **review("an", "khac", 4)), stats("khac", 4, 1, "khac_an")]),
    (True, "edit own legacy review", "an", [upd("reviews/rv1", rating=2, comment="x"), stats("ok", 3, 2, "rv1")]),
    (True, "edit only the comment", "an", [upd("reviews/rv1", rating=5, comment="x"), stats("ok", 4.5, 2, "rv1")]),
    (True, "delete own review", "an", [rm("reviews/rv1"), stats("ok", 4, 1, "rv1")]),
    (True, "delete own review of a restaurant that no longer exists", "an", [rm("reviews/o1")]),
    (True, "moderator deletes a review", "mod", [rm("reviews/rv1"), stats("ok", 4, 1, "rv1")]),
    (True, "like", "an", [upd("reviews/rv2", likedBy=["chu", "an"], likeCount=2)]),
    (True, "unlike", "chu", [upd("reviews/rv2", likedBy=[], likeCount=0)]),
    (True, "moderator approves a restaurant", "mod", [upd("restaurants/cho", status="APPROVED")]),
    (True, "contributor deletes a pending restaurant", "chu", [rm("restaurants/cho")]),

    (False, "set the rating without a review", "an", [upd("restaurants/ok", ratingAvg=5.0)]),
    (False, "set the rating pointing at an old review", "an", [stats("ok", 5, 2, "rv1")]),
    (False, "raise the count pointing at an old review", "an", [stats("ok", 4.5, 3, "rv1")]),
    (False, "point at a missing review", "an", [stats("ok", 5, 3, "nope")]),
    (False, "review with an inflated average", "chu", [NEW, stats("ok", 5, 3, "ok_chu")]),
    (False, "review without updating the stats", "chu", [NEW]),
    (False, "edit the rating without updating the stats", "an", [upd("reviews/rv1", rating=1)]),
    (False, "delete a review without updating the stats", "an", [rm("reviews/rv1")]),
    (False, "count one review on two restaurants", "chu", [NEW, stats("ok", 4, 3, "ok_chu"), stats("khac", 3, 1, "ok_chu")]),
    (False, "second review under another id", "an", [put("reviews/zzz", **review("an", "ok", 5)), stats("ok", 14 / 3, 3, "zzz")]),
    (False, "review a pending restaurant", "an", [put("reviews/cho_an", **review("an", "cho", 5)), stats("cho", 5, 1, "cho_an")]),
    (False, "review in someone else's name", "an", [NEW, stats("ok", 4, 3, "ok_chu")]),
    (False, "rating of 100", "chu", [put("reviews/ok_chu", **review("chu", "ok", 100)), stats("ok", 109 / 3, 3, "ok_chu")]),
    (False, "new review with fake likes", "chu", [put("reviews/ok_chu", **review("chu", "ok", 3, likedBy=["x", "y"])), stats("ok", 4, 3, "ok_chu")]),
    (False, "edit someone else's review", "an", [upd("reviews/rv2", rating=1, comment="x"), stats("ok", 3, 2, "rv2")]),
    (False, "like count of 9999", "an", [upd("reviews/rv2", likeCount=9999)]),
    (False, "like for someone else", "an", [upd("reviews/rv2", likedBy=["chu", "binh"], likeCount=2)]),
    (False, "remove someone else's like", "an", [upd("reviews/rv2", likedBy=[], likeCount=0)]),
    (False, "like twice", "an", [upd("reviews/rv2", likedBy=["chu", "an", "an"], likeCount=3)]),
    (False, "contributor deletes a published restaurant", "chu", [rm("restaurants/ok")]),
    (False, "contributor deletes one bad review", "chu", [rm("reviews/rv2"), stats("ok", 5, 1, "rv2")]),
    (False, "disabled account likes", "khoa", [upd("reviews/rv2", likedBy=["chu", "khoa"], likeCount=2)]),
    (False, "disabled account deletes its review", "khoa", [rm("reviews/k1"), stats("khac", 0, 0, "k1")]),
    (False, "user approves a restaurant", "chu", [upd("restaurants/cho", status="APPROVED")]),
]


def main():
    source = open(RULES, encoding="utf-8").read()
    code, text = call("PUT", f"/emulator/v1/projects/{PROJECT}:securityRules",
                      {"rules": {"files": [{"name": "firestore.rules", "content": source}]}})
    if code != 200 or "error" in text.lower():
        sys.exit(f"Rules do not compile: {text}")
    failed = 0
    for allowed, name, uid, writes in CASES:
        reset()
        code, text = commit(uid, *writes)
        ok = code == (200 if allowed else 403)
        failed += not ok
        print("%s %-5s %s%s" % ("PASS" if ok else "FAIL", "allow" if allowed else "deny", name, "" if ok else f"  -> HTTP {code} {text[:300]}"))

    # A contributor deletes a pending restaurant that somehow already has someone's review.
    reset()
    commit(None, put("reviews/c1", **review("an", "cho", 5)))
    code, text = commit("chu", rm("reviews/c1"), rm("restaurants/cho"))
    failed += code != 200
    print("PASS" if code == 200 else f"FAIL {text[:300]}", "allow pending restaurant deleted together with its reviews")

    print(f"{len(CASES) + 1 - failed}/{len(CASES) + 1} passed")
    sys.exit(1 if failed else 0)


if __name__ == "__main__":
    main()
