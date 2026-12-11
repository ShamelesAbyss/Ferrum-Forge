"""One-time owner setup. Keep the keystore and password backup outside the repo."""
import argparse
import base64
import getpass
import hashlib
import json
import os
from pathlib import Path
import re
import ssl
import subprocess

REPO = "ShamelesAbyss/Ferrum-Forge"
SECRET = "FERRUM_APK_SIGNING"
VARIABLE = "FERRUM_SIGNING_CERT_SHA256"

p = argparse.ArgumentParser(description=__doc__)
p.add_argument("--keystore", required=True, type=Path)
p.add_argument("--alias", default="ferrum-ignition")
p.add_argument("--create", action="store_true", help="create a new release key, only if no previous Ferrum release key exists")
ns = p.parse_args()
if not re.fullmatch(r"[A-Za-z0-9_.-]{1,80}", ns.alias):
    p.error("Use an ASCII keystore alias.")
path = ns.keystore.expanduser().resolve()
repo_path = Path(__file__).resolve().parents[1]
if path.is_relative_to(repo_path):
    p.error("Keep the private keystore outside the checkout.")
if ns.create and path.exists():
    p.error("Refusing to overwrite an existing keystore.")
if not ns.create and not path.is_file():
    p.error("Existing keystore not found. Only use --create if there is no prior owner key.")


def github(*argv, input_text=None):
    return subprocess.run(["gh", *argv, "--repo", REPO], input=input_text,
                          capture_output=True, text=True, check=True).stdout


if subprocess.check_output(["gh", "api", "user", "--jq", ".login"], text=True).strip().lower() != REPO.split("/")[0].lower():
    p.error(f"Authenticate GitHub CLI as the owner of {REPO} first.")
def gh_names(resource, jq):
    return set(subprocess.check_output(["gh", "api", "--paginate",
               f"repos/{REPO}/actions/{resource}?per_page=100", "--jq", jq],
               text=True).splitlines())


if SECRET in gh_names("secrets", ".secrets[].name"):
    p.error("Refusing to replace an existing signing secret.")
if VARIABLE in gh_names("variables", ".variables[].name"):
    p.error("Refusing to replace an existing signing fingerprint.")

pw = getpass.getpass("Keystore password (store separately in your password manager): ")
if not re.fullmatch(r"[ -~]{12,128}", pw):
    p.error("Use a 12–128 character printable ASCII password.")
if ns.create and pw != getpass.getpass("Confirm password: "):
    p.error("Passwords differ.")
env = dict(os.environ, FERRUM_SETUP_PASSWORD=pw)
common = ["-storetype", "PKCS12", "-keystore", str(path), "-storepass:env", "FERRUM_SETUP_PASSWORD", "-alias", ns.alias]
if ns.create:
    if input("Type CREATE only if this is the first Ferrum Forge signing key: ").strip() != "CREATE":
        p.error("No keystore was created.")
    os.umask(0o077)
    path.parent.mkdir(mode=0o700, exist_ok=True, parents=True)
    subprocess.run(["keytool", "-genkeypair", "-keyalg", "RSA", "-keysize", "3072", "-validity", "10000",
                    "-dname", "CN=Ferrum Forge Release", *common], env=env, check=True)
certificate = subprocess.check_output(["keytool", "-exportcert", "-rfc", *common], env=env, text=True)
fingerprint = hashlib.sha256(ssl.PEM_cert_to_DER_cert(certificate.strip())).hexdigest()
raw = path.read_bytes()
if not 1000 <= len(raw) <= 24576:
    p.error("This keystore size is not supported by the secure release automation.")
payload = json.dumps({"pkcs12": base64.b64encode(raw).decode(), "alias": ns.alias, "store_password": pw, "key_password": pw})
if input("Back up the keystore and password. Type SAVE to install the signing secret in GitHub Actions: ").strip() != "SAVE":
    p.error("No GitHub settings were changed.")
try:
    github("secret", "set", SECRET, input_text=payload)
    github("variable", "set", VARIABLE, "--body", fingerprint)
except subprocess.CalledProcessError:
    p.error(f"GitHub did not accept the full signing setup. Check whether {SECRET} now exists. "
            f"Use this public certificate digest for {VARIABLE}: {fingerprint}. Do not replace the private key.")
print(f"Configured {REPO}. Public signer SHA-256: {fingerprint}")
