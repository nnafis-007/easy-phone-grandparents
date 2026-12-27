"""Writes made-up people and one open-licensed film into an emulator's app data."""
import json
from xml.sax.saxutils import quoteattr
people = [
    ("Rahim", "01700000001", "01700000001", "sample.rahim"), ("Salma", "01700000002", "01700000002", ""),
    ("Tanvir", "01700000003", "01700000003", "sample.tanvir"), ("Nadia", "01700000004", "", "sample.nadia"),
    ("Karim", "01700000005", "01700000005", "")]
P = json.dumps([dict(id=i + 1, name=n, phone=p, whatsapp=w, messenger=m) for i, (n, p, w, m) in enumerate(people)])
V = json.dumps([dict(id=101, title="Big Buck Bunny", url="https://www.youtube.com/watch?v=aqz-KE-bpKQ")])
for lang in ("en", "bn"):
    open(f"seed-{lang}.xml", "w").write(
        "<?xml version='1.0' encoding='utf-8' standalone='yes' ?>\n<map>"
        + "".join(f"<string name={quoteattr(k)}>{v.replace('&', '&amp;')}</string>"
                  for k, v in dict(people=P, videos=V, pin="1234", lang=lang).items())
        + '<long name="help" value="2" /></map>')
