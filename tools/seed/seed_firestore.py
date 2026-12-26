"""Seed UniEats demo data into Firebase (Auth + Firestore) and Cloudinary.

Run once, BEFORE publishing firestore.rules (the strict rules forbid making an account ADMIN):
    set UNIEATS_SEED_PASSWORD, then: python tools/seed/seed_firestore.py

Idempotent: documents use fixed IDs and uploaded image URLs are cached in uploaded.json,
so re-running overwrites the same records instead of duplicating them.
Python 3.8+ standard library only.
"""
import json
import mimetypes
import os
import sys
import time
import urllib.error
import urllib.request
import uuid

HERE = os.path.dirname(os.path.abspath(__file__))
API_KEY = "AIzaSyCrl54yR05wzPD5fwGkMKYq5yt5e9mYaAI"          # from app/google-services.json
PROJECT = "unieats-fa66b"
CLOUD_NAME = "yugz9lo6"
UPLOAD_PRESET = "unieats_unsigned"
PASSWORD = os.environ.get("UNIEATS_SEED_PASSWORD")  # never commit it: one of the accounts is ADMIN
FS = f"https://firestore.googleapis.com/v1/projects/{PROJECT}/databases/(default)/documents"

ACCOUNTS = {
    "admin": ("admin@unieats.app", "Quản trị UniEats", "ADMIN", "0901000001"),
    "mod": ("mod@unieats.app", "Kiểm duyệt viên", "MODERATOR", "0901000004"),
    "user": ("user@unieats.app", "Phương Linh", "USER", "0901000002"),
    "user2": ("user2@unieats.app", "Lê Thu Hà", "USER", "0901000003"),
}

CATEGORIES = [
    (1, "Cơm", "com", "ic_category_rice"),
    (2, "Bún/Phở/Mì", "bun-pho-mi", "ic_category_noodle"),
    (3, "Ăn vặt", "an-vat", "ic_category_snack"),
    (4, "Trà sữa/Cà phê", "tra-sua-ca-phe", "ic_category_coffee"),
    (5, "Lẩu & Nướng", "lau-nuong", "ic_category_bbq"),
]

# id, name, address, lat, lng, min, max, open, close, categoryId, status, cover, menu (name, desc, price, image)
RESTAURANTS = [
    ("com-nha-goc-san-truong", "Cơm nhà Góc Sân Trường", "Khu Phố 6, Linh Trung, Thủ Đức, TP.HCM", 10.870020, 106.803110,
     25000, 45000, "06:30", "21:30", 1, "APPROVED", "img_com_nha_goc_san_truong.jpg",
     ("Cơm Tấm Sườn Bì Chả", "Sườn nướng mật ong, bì, chả trứng", 35000, "menu_com_tam_suon.png")),
    ("bun-bo-co-ba", "Bún bò Cô Ba", "Làng Đại Học, Đông Hòa, Dĩ An, Bình Dương", 10.875510, 106.799020,
     30000, 45000, "07:00", "21:00", 2, "APPROVED", "img_bun_bo_co_ba.jpg",
     ("Bún Bò Huế Đặc Biệt", "Bắp bò, chả cua, giò heo, nước dùng đậm đà", 40000, "menu_bun_bo_hue.jpg")),
    ("tra-sua-gong-cha", "Trà sữa Gong Cha", "Đường Võ Văn Ngân, Linh Chiểu, Thủ Đức, TP.HCM", 10.850610, 106.772050,
     35000, 60000, "08:00", "22:30", 4, "APPROVED", "img_tra_sua_gong_cha.jpg",
     ("Trà Sữa Trân Châu Đường Đen", "Sữa tươi thanh trùng kết hợp trân châu đường đen", 38000, "menu_tra_sua_tran_chau.jpg")),
    ("bun-dau-mam-tom-pho-co", "Bún đậu Mắm Tôm Phố Cổ", "Đường Đặng Văn Bi, Bình Thọ, Thủ Đức, TP.HCM", 10.848030, 106.760070,
     35000, 70000, "10:00", "22:00", 2, "PENDING", "img_bun_dau_pho_co.jpg",
     ("Bún Đậu Mắm Tôm Thập Cẩm", "Đậu hũ chiên giòn, chả cốm, nem chua rán, thịt luộc", 55000, "menu_bun_dau_thap_cam.jpg")),
    ("com-tam-ba-ghien", "Cơm Tấm Ba Ghiền", "Xa Lộ Hà Nội, Hiệp Phú, Thủ Đức, TP.HCM", 10.858010, 106.786040,
     40000, 75000, "06:00", "22:00", 1, "APPROVED", "img_com_tam_ba_ghien.jpg",
     ("Cơm Tấm Sườn Bì Chả", "Sườn nướng, bì, chả, trứng ốp la", 55000, "menu_com_tam_suon.png")),
    ("lau-thai-xom-tro", "Lẩu Thái Xóm Trọ", "45 Đường Số 8, Linh Trung, Thủ Đức, TP.HCM", 10.865040, 106.778020,
     70000, 150000, "10:00", "22:00", 5, "REJECTED", "img_lau_thai_xom_tro.jpg",
     ("Lẩu Thái Hải Sản", "Tôm, mực, nghêu, nấm và rau ăn kèm", 129000, "menu_lau_thai_hai_san.jpg")),
    ("ga-ran-cho-dem", "Gà Rán Chợ Đêm", "Cổng A Làng Đại Học, Linh Trung, Thủ Đức, TP.HCM", 10.877030, 106.801050,
     30000, 60000, "15:00", "23:00", 3, "PENDING", "img_ga_ran_cho_dem.jpg",
     ("Gà Rán Giòn Cay", "Đùi gà chiên giòn rụm kèm khoai tây chiên", 39000, "menu_ga_ran_gion.jpg")),
    ("lau-sinh-vien-99k", "Quán Lẩu Sinh Viên 99k", "Làng Đại Học, Linh Trung, Thủ Đức, TP.HCM", 10.874060, 106.800030,
     99000, 199000, "10:00", "22:00", 5, "APPROVED", "img_lau_sinh_vien_99k.jpg",
     ("Lẩu Thái Hải Sản", "Nồi lẩu cho 2–3 người kèm rau, nấm", 129000, "menu_lau_thai_hai_san.jpg")),
]
SHARED_PHOTOS = ["photo_menu_1.jpg", "photo_menu_2.jpg", "photo_space_1.jpg"]

# reviewId, author key, restaurantId, rating, comment, photos
REVIEWS = [
    ("rv-001", "user", "com-nha-goc-san-truong", 5, "Phục vụ nhanh, cơm tấm sườn nướng mỡ hành thơm phức, chuẩn vị Sài Gòn!", ["photo_1.jpg", "photo_2.jpg"]),
    ("rv-002", "user2", "com-nha-goc-san-truong", 5, "Món ăn ngon hợp vị sinh viên, giá rẻ và chất lượng.", []),
    ("rv-003", "user2", "bun-bo-co-ba", 4, "Nước dùng đậm đà, chả cua ngon. Giờ trưa hơi đông.", []),
    ("rv-004", "user", "tra-sua-gong-cha", 4, "Trà sữa đậm vị, trân châu dẻo. Không gian ngồi học được.", []),
    ("rv-005", "user2", "com-tam-ba-ghien", 5, "Sườn to, mềm, nước mắm vừa miệng. Đáng tiền!", []),
    ("rv-006", "user", "com-tam-ba-ghien", 4, "Không gian quán sạch sẽ, thái độ nhân viên nhiệt tình.", []),
    ("rv-007", "user", "lau-sinh-vien-99k", 4, "Lẩu đủ cho 3 người, nước lẩu chua cay vừa phải.", []),
]
CONTRIBUTOR = "user"      # PENDING/REJECTED restaurants are contributions from this account
SAVED = {"user": ["com-nha-goc-san-truong", "bun-bo-co-ba"]}


def http(method, url, body=None, headers=None, raw=None):
    data = raw if raw is not None else (json.dumps(body).encode() if body is not None else None)
    req = urllib.request.Request(url, data=data, method=method, headers=headers or {})
    if raw is None and body is not None:
        req.add_header("Content-Type", "application/json")
    try:
        with urllib.request.urlopen(req, timeout=60) as r:
            return json.loads(r.read().decode() or "{}")
    except urllib.error.HTTPError as e:
        return {"__error__": e.code, **json.loads(e.read().decode() or "{}")}


def account(email, password):
    base = "https://identitytoolkit.googleapis.com/v1/accounts"
    r = http("POST", f"{base}:signUp?key={API_KEY}", {"email": email, "password": password, "returnSecureToken": True})
    if "__error__" in r:
        r = http("POST", f"{base}:signInWithPassword?key={API_KEY}", {"email": email, "password": password, "returnSecureToken": True})
    if "__error__" in r:
        sys.exit(f"Auth failed for {email}: {r}")
    return r["localId"], r["idToken"]


def fs_value(v):
    if v is None:
        return {"nullValue": None}
    if isinstance(v, bool):
        return {"booleanValue": v}
    if isinstance(v, int):
        return {"integerValue": str(v)}
    if isinstance(v, float):
        return {"doubleValue": v}
    if isinstance(v, str):
        return {"stringValue": v}
    if isinstance(v, list):
        return {"arrayValue": {"values": [fs_value(x) for x in v]}}
    if isinstance(v, dict):
        return {"mapValue": {"fields": {k: fs_value(x) for k, x in v.items()}}}
    raise TypeError(type(v))


def put(token, path, doc):
    r = http("PATCH", f"{FS}/{path}", {"fields": {k: fs_value(v) for k, v in doc.items()}},
             {"Authorization": f"Bearer {token}"})
    if "__error__" in r:
        sys.exit(f"Firestore write failed at {path}: {r}")


def upload(filename, cache):
    if filename in cache:
        return cache[filename]
    path = os.path.join(HERE, "images", filename)
    boundary = uuid.uuid4().hex
    with open(path, "rb") as f:
        content = f.read()
    ctype = mimetypes.guess_type(path)[0] or "application/octet-stream"
    parts = [
        f"--{boundary}\r\nContent-Disposition: form-data; name=\"upload_preset\"\r\n\r\n{UPLOAD_PRESET}\r\n".encode(),
        f"--{boundary}\r\nContent-Disposition: form-data; name=\"folder\"\r\n\r\nunieats/seed\r\n".encode(),
        f"--{boundary}\r\nContent-Disposition: form-data; name=\"file\"; filename=\"{filename}\"\r\nContent-Type: {ctype}\r\n\r\n".encode(),
        content, f"\r\n--{boundary}--\r\n".encode(),
    ]
    r = http("POST", f"https://api.cloudinary.com/v1_1/{CLOUD_NAME}/image/upload", raw=b"".join(parts),
             headers={"Content-Type": f"multipart/form-data; boundary={boundary}"})
    if "secure_url" not in r:
        sys.exit(f"Cloudinary upload failed for {filename}: {r}")
    cache[filename] = r["secure_url"]
    print(f"  uploaded {filename}")
    return cache[filename]


def avg(ratings):
    return sum(ratings) / len(ratings) if ratings else 0.0


def main():
    if not PASSWORD:
        sys.exit("Set the UNIEATS_SEED_PASSWORD environment variable first.")
    now = int(time.time() * 1000)
    cache_path = os.path.join(HERE, "uploaded.json")
    cache = json.load(open(cache_path, encoding="utf-8")) if os.path.exists(cache_path) else {}

    print("1/6 accounts")
    users = {}
    for key, (email, name, role, phone) in ACCOUNTS.items():
        uid, token = account(email, PASSWORD)
        users[key] = {"uid": uid, "token": token, "name": name}
        put(token, f"users/{uid}", {"userId": uid, "name": name, "email": email, "phone": phone, "role": role,
                                     "avatarUrl": None, "active": True, "createdAt": now, "updatedAt": now})
    admin = users["admin"]["token"]

    print("2/6 images -> Cloudinary")
    files = {r[11] for r in RESTAURANTS} | {r[12][3] for r in RESTAURANTS} | set(SHARED_PHOTOS)
    files |= {p for rv in REVIEWS for p in rv[5]}
    for f in sorted(files):
        upload(f, cache)
    json.dump(cache, open(cache_path, "w", encoding="utf-8"), indent=2)

    print("3/6 categories")
    cat_names = {}
    for cid, name, slug, icon in CATEGORIES:
        cat_names[cid] = name
        put(admin, f"categories/{cid}", {"categoryId": cid, "name": name, "slug": slug, "iconUrl": icon, "description": None})

    print("4/6 restaurants + menus + contributions")
    ratings = {}
    for rv in REVIEWS:
        ratings.setdefault(rv[2], []).append(rv[3])
    for i, (rid, name, addr, lat, lng, pmin, pmax, op, cl, cid, status, cover, menu) in enumerate(RESTAURANTS):
        creator = CONTRIBUTOR if status in ("PENDING", "REJECTED") else "admin"
        created = now - (len(RESTAURANTS) - i) * 86_400_000  # spread over past days for "newest first"
        photos = [cache[menu[3]]] + [cache[p] for p in SHARED_PHOTOS]
        put(admin, f"restaurants/{rid}", {
            "restaurantId": rid, "name": name, "slug": rid, "address": addr, "latitude": lat, "longitude": lng,
            "priceRangeMin": float(pmin), "priceRangeMax": float(pmax), "openingTime": op, "closingTime": cl,
            "ratingAvg": avg(ratings.get(rid, [])), "reviewCount": len(ratings.get(rid, [])),
            "coverImageUrl": cache[cover], "status": status, "createdBy": users[creator]["uid"],
            "createdAt": created, "updatedAt": created, "categoryIds": [cid], "tag": cat_names[cid],
            "attachedPhotos": photos})
        put(admin, f"restaurants/{rid}/menus/m1", {
            "menuId": "m1", "restaurantId": rid, "name": menu[0], "description": menu[1], "price": float(menu[2]),
            "imageUrl": cache[menu[3]], "available": True, "categoryId": cid, "createdAt": str(created)})
        if creator == CONTRIBUTOR:
            put(admin, f"contributions/c-{rid}", {
                "contributionId": f"c-{rid}", "userId": users[creator]["uid"], "restaurantId": rid,
                "restaurantName": name, "address": addr, "latitude": lat, "longitude": lng,
                "coverImageUrl": cache[cover], "menuImages": photos, "note": None,
                "status": "REJECTED" if status == "REJECTED" else "PENDING", "createdAt": created})

    print("5/6 reviews")
    by_id = {r[0]: r for r in RESTAURANTS}
    for j, (vid, who, rid, rating, comment, pics) in enumerate(REVIEWS):
        t = now - (len(REVIEWS) - j) * 3_600_000
        put(admin, f"reviews/{vid}", {
            "reviewId": vid, "userId": users[who]["uid"], "userName": users[who]["name"], "restaurantId": rid,
            "restaurantName": by_id[rid][1], "restaurantAddress": by_id[rid][2], "rating": rating,
            "comment": comment, "likeCount": 0, "likedBy": [], "createdAt": t, "updatedAt": t,
            "photos": [{"photoUrl": cache[p]} for p in pics]})

    print("6/6 saved restaurants")
    for who, rids in SAVED.items():
        for k, rid in enumerate(rids):
            put(users[who]["token"], f"users/{users[who]['uid']}/saved_restaurants/{rid}",
                {"restaurantId": rid, "createdAt": now - k})

    print("Done. Accounts (password: UNIEATS_SEED_PASSWORD):")
    for key, (email, _, role, _) in ACCOUNTS.items():
        print(f"  {role:<9} {email}")


if __name__ == "__main__":
    main()
