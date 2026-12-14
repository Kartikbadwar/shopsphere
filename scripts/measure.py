#!/usr/bin/env python3
"""
Measures two things on a running ShopSphere (standard library only, Python 3.8+).

1. Overselling: BUYERS users (default 300) all check out at the same time for a product that has STOCK units
   (default 100). Exactly STOCK orders must succeed and the stock must end at 0.
2. Search latency: the first request for each product page (cache miss) against repeated requests (Redis hit).

Before you run it
  - Start the app (docker compose up --build) with the 50,000 demo products, see "Measuring" in README.md.
  - Flush Redis so the first requests are real cache misses:  docker compose exec redis redis-cli FLUSHALL

Run
  python scripts/measure.py
Optional settings (environment variables): BASE_URL, ADMIN_EMAIL, ADMIN_PASSWORD, BUYERS, STOCK, THREADS
"""
import json
import os
import re
import statistics
import time
import urllib.error
import urllib.request
import uuid
from concurrent.futures import ThreadPoolExecutor

BASE = os.environ.get("BASE_URL", "http://localhost:8080").rstrip("/")
ADMIN_EMAIL = os.environ.get("ADMIN_EMAIL", "admin@shop.com")
ADMIN_PASSWORD = os.environ.get("ADMIN_PASSWORD", "Admin@12345")
BUYERS = int(os.environ.get("BUYERS", "300"))
STOCK = int(os.environ.get("STOCK", "100"))
THREADS = int(os.environ.get("THREADS", "100"))
CHECKOUT = {"fullName": "Load Test", "phone": "9876543210", "addressLine": "12 MG Road",
            "city": "Pune", "state": "Maharashtra", "pincode": "411001"}


def call(method, path, token=None, body=None):
    data = json.dumps(body).encode() if body is not None else None
    req = urllib.request.Request(BASE + path, data=data, method=method)
    req.add_header("Content-Type", "application/json")
    if token:
        req.add_header("Authorization", "Bearer " + token)
    try:
        with urllib.request.urlopen(req, timeout=60) as r:
            return r.status, r.read().decode()
    except urllib.error.HTTPError as e:
        return e.code, e.read().decode()


def find(text, pattern):
    m = re.search(pattern, text)
    if not m:
        raise SystemExit("Unexpected response, pattern %s not found in: %s" % (pattern, text[:300]))
    return m.group(1)


def token_of(body):
    return find(body, r'"accessToken"\s*:\s*"([^"]+)"')


def register_and_add_to_cart(product_id):
    status, body = call("POST", "/api/auth/register", body={
        "name": "Load Test", "email": "load-%s@test.com" % uuid.uuid4(), "password": "Password@123"})
    if status >= 300:
        raise SystemExit("register failed (%s): %s" % (status, body[:200]))
    token = token_of(body)
    status, body = call("POST", "/api/cart/items", token, {"productId": product_id, "quantity": 1})
    if status >= 300:
        raise SystemExit("add to cart failed (%s): %s" % (status, body[:200]))
    return token


def overselling():
    status, body = call("POST", "/api/auth/login", body={"email": ADMIN_EMAIL, "password": ADMIN_PASSWORD})
    if status >= 300:
        raise SystemExit("admin login failed (%s). Set ADMIN_EMAIL / ADMIN_PASSWORD." % status)
    admin = token_of(body)
    category = find(call("GET", "/api/products?size=1")[1], r'"categoryId"\s*:\s*(\d+)')
    status, body = call("POST", "/api/products", admin, {
        "name": "Oversell test %s" % uuid.uuid4().hex[:6], "description": "load test",
        "price": 100.00, "stock": STOCK, "categoryId": int(category)})
    if status >= 300:
        raise SystemExit("create product failed (%s): %s" % (status, body[:200]))
    product_id = int(find(body, r'"id"\s*:\s*(\d+)'))

    print("Preparing %d buyers (register + add to cart)..." % BUYERS)
    with ThreadPoolExecutor(max_workers=20) as pool:
        tokens = list(pool.map(lambda _: register_and_add_to_cart(product_id), range(BUYERS)))

    print("Checking out: %d requests, %d at a time, stock %d..." % (BUYERS, THREADS, STOCK))
    with ThreadPoolExecutor(max_workers=THREADS) as pool:
        results = list(pool.map(lambda t: call("POST", "/api/orders", t, CHECKOUT)[0], tokens))
    created = sum(1 for s in results if 200 <= s < 300)
    final_stock = int(find(call("GET", "/api/products/%d" % product_id)[1], r'"stock"\s*:\s*(-?\d+)'))
    ok = created == STOCK and final_stock == 0
    print("\nOVERSELLING TEST")
    print("  buyers: %d   starting stock: %d" % (BUYERS, STOCK))
    print("  orders created: %d   final stock: %d   rejected: %d" % (created, final_stock, BUYERS - created))
    print("  RESULT: %s" % ("PASS - no overselling" if ok else "FAIL"))


def timed_get(path):
    start = time.perf_counter()
    status, _ = call("GET", path)
    return (time.perf_counter() - start) * 1000.0, status


def latency(pages=40, repeats=5):
    total = find(call("GET", "/api/products?size=1")[1], r'"totalElements"\s*:\s*(\d+)')
    paths = ["/api/products?size=20&page=%d" % i for i in range(pages)]
    cold = [timed_get(p)[0] for p in paths]                                # first request per page: cache miss
    warm = [timed_get(p)[0] for _ in range(repeats) for p in paths]        # same pages again: cache hit
    c, w = statistics.median(cold), statistics.median(warm)
    print("\nSEARCH LATENCY (product list pages)")
    print("  products in database: %s   pages tested: %d" % (total, pages))
    print("  median, first request (cache miss): %.1f ms" % c)
    print("  median, repeated request (cache hit): %.1f ms" % w)
    print("  improvement: %.0f%%" % (100.0 * (c - w) / c if c else 0.0))
    if int(total) < 50000:
        print("  NOTE: only %s products. Seed 50,000 first if you want to quote that number." % total)


if __name__ == "__main__":
    overselling()
    latency()
