"""Passes if a pull request's description (BODY) has the agreement from CONTRIBUTING.md, word for word."""
import os, re, sys

def words(text):
    return " ".join(re.sub(r"<!--.*?(-->|$)|[>*_`]", " ", text, flags=re.S).split()).lower()

guide = open("CONTRIBUTING.md", encoding="utf-8").read()
agreement = words(" ".join(re.findall(r"^>.*", guide, re.M)))
if not agreement: sys.exit("CONTRIBUTING.md has no line that starts with '>', so there's no agreement to look for")
if agreement in words(os.environ.get("BODY", "")): sys.exit(print("The agreement is there. Thank you!"))
print("::error::Something is missing from your pull request's description. Please read 'What you agree to' in CONTRIBUTING.md, then edit the description.")
sys.exit(1)
