from pathlib import Path
from playwright.sync_api import sync_playwright, expect

out = Path("demo-screenshots")
out.mkdir(exist_ok=True)
with sync_playwright() as p:
    browser = p.chromium.launch()
    page = browser.new_page(viewport={"width":1280,"height":920},device_scale_factor=1)
    page.goto("http://127.0.0.1:8082/demo/index.html")
    expect(page.locator("#status")).to_have_text("Not authenticated")
    page.get_by_role("button",name="Create fictional account and sign in").click()
    expect(page.locator("#status")).to_have_text("Authenticated · server session active",timeout=20000)
    expect(page.locator("#account")).to_have_text("Synthetic Demo · own profile verified")
    page.get_by_role("button",name="Explain weighted score").click()
    expect(page.locator("#source")).to_have_text("OFFLINE_DEMO")
    expect(page.locator("#points")).to_contain_text("0.68")
    page.screenshot(path=str(out/"01-authenticated-score.png"),full_page=True)
    page.get_by_role("button",name="Compare models").click()
    expect(page.locator("#summary")).to_contain_text("complexity")
    page.screenshot(path=str(out/"02-model-comparison.png"),full_page=True)
    page.get_by_role("button",name="Sign out").click()
    expect(page.locator("#status")).to_have_text("Not authenticated")
    expect(page.locator("#score")).to_be_disabled()
    browser.close()
