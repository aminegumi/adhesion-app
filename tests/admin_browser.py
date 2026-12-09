"""Exercise the actual Angular admin app against disposable Spring/PostgreSQL."""
import os
import re
from pathlib import Path
from playwright.sync_api import sync_playwright, expect

api = "http://localhost:8082/api"
admin_email = os.environ["APP_BOOTSTRAP_ADMIN_EMAIL"]
admin_password = os.environ["APP_BOOTSTRAP_ADMIN_PASSWORD"]
password = "synthetic-patient-only-2026"
out = Path("admin-screenshots")
out.mkdir(exist_ok=True)

with sync_playwright() as p:
    http = p.request.new_context(base_url=api)
    fixtures = []
    for name, consent in [("Consented Fixture", True), ("Restricted Fixture", False)]:
        email = name.replace(" ", ".").lower() + "@example.invalid"
        response = http.post(api + "/auth/register", data={
            "email": email, "password": password, "displayName": name,
            "birthDate": "1990-01-01", "gender": "Unspecified", "consentGiven": consent,
        })
        assert response.ok, f"Registration failed: {response.status}"
        account = response.json()
        fixtures.append((account["id"], email))
    browser = p.chromium.launch()
    page = browser.new_page(viewport={"width": 1440, "height": 960})
    page.set_default_timeout(20000)
    page.goto("http://127.0.0.1:4200/")
    page.wait_for_url(re.compile(r"/login(?:\?.*)?$"))
    page.locator('input[name="email"]').fill(admin_email)
    page.locator('input[name="password"]').fill(admin_password)
    page.get_by_role("button", name="Sign In").click()
    page.wait_for_url("**/dashboard")
    expect(page.get_by_test_id("account-count")).to_have_text("2")
    expect(page.get_by_test_id("active-count")).to_have_text("2")
    expect(page.get_by_test_id("consented-count")).to_have_text("1")
    page.screenshot(path=str(out / "01-dashboard.png"))
    page.get_by_role("link", name="Account administration").click()
    row = page.get_by_test_id(f"account-{fixtures[1][0]}")
    expect(row).to_contain_text("Not granted")
    row.get_by_role("link", name="Details").click()
    expect(page.get_by_test_id("consent-blocked")).to_be_visible()
    page.screenshot(path=str(out / "02-consent-restricted.png"))
    page.get_by_role("link", name="Back to accounts").click()
    row = page.get_by_test_id(f"account-{fixtures[0][0]}")
    row.get_by_role("link", name="Details").click()
    expect(page.get_by_text("No recorded assessments.")).to_be_visible()
    expect(page.get_by_text("No tracking records.")).to_be_visible()
    page.get_by_role("link", name="Back to accounts").click()
    row = page.get_by_test_id(f"account-{fixtures[1][0]}")
    row.get_by_role("button", name="Deactivate").click()
    page.get_by_role("dialog").get_by_role("button", name="Confirm").click()
    expect(row.get_by_role("button", name="Activate", exact=True)).to_be_visible()
    row.get_by_role("button", name="Activate", exact=True).click()
    page.get_by_role("dialog").get_by_role("button", name="Confirm").click()
    expect(row.get_by_role("button", name="Deactivate", exact=True)).to_be_visible()
    page.get_by_role("link", name="Tests", exact=True).click()
    expect(page.get_by_role("heading", name="Assessment catalog")).to_be_visible()
    expect(page.get_by_role("button", name="View questions").first).to_be_visible()
    page.get_by_role("button", name="View questions").first.click()
    expect(page.get_by_role("heading", level=3)).to_be_visible()
    expect(page.get_by_text("Loading questions…")).not_to_be_visible()
    expect(page.get_by_text("Questions unavailable.")).not_to_be_visible()
    page.screenshot(path=str(out / "03-test-catalog.png"))
    page.get_by_role("button", name="Sign out").click()
    page.wait_for_url(re.compile(r"/login(?:\?.*)?$"))
    page.goto("http://127.0.0.1:4200/patients")
    page.wait_for_url(re.compile(r"/login(?:\?.*)?$"))
    browser.close()
    http.dispose()
print("Admin browser contract passed.")
