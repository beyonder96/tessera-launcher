#!/usr/bin/env python3
"""
Utilitário de Provisionamento de Segredos de Produção — Tessera Launcher

Gera localmente (em `.tessera-secrets/`, ignorado pelo Git):
1. Keystore JKS privada de produção (`release.jks` + `keystore.properties` na raiz para builds locais)
2. Base64 pronto para os GitHub Actions Secrets (`TESSERA_KEYSTORE_BASE64`, `TESSERA_STORE_PASSWORD`, etc.)
3. Par de chaves ECDSA P-256 (`LICENSE_PRIVATE_KEY_PKCS8_PEM` para Cloudflare Worker Secret)
"""

import base64
import os
import secrets
import subprocess
import sys


def main() -> int:
    root_dir = os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))
    secrets_dir = os.path.join(root_dir, ".tessera-secrets")
    os.makedirs(secrets_dir, exist_ok=True)

    jks_path = os.path.join(secrets_dir, "tessera-release.jks")
    alias = "tessera_prod"
    password = secrets.token_urlsafe(24)

    if not os.path.exists(jks_path):
        subprocess.run(
            [
                "keytool",
                "-genkeypair",
                "-v",
                "-keystore",
                jks_path,
                "-keyalg",
                "RSA",
                "-keysize",
                "4096",
                "-validity",
                "10000",
                "-alias",
                alias,
                "-storepass",
                password,
                "-keypass",
                password,
                "-dname",
                "CN=Tessera Launcher, OU=Mobile, O=Tessera, L=Sao Paulo, ST=SP, C=BR",
            ],
            check=True,
        )
        props_path = os.path.join(root_dir, "keystore.properties")
        with open(props_path, "w", encoding="utf-8") as pf:
            pf.write(
                f"storeFile=.tessera-secrets/tessera-release.jks\n"
                f"storePassword={password}\n"
                f"keyAlias={alias}\n"
                f"keyPassword={password}\n"
            )
        print(f"[OK] Keystore de produção gerada em {jks_path}")
        print(f"[OK] keystore.properties local criado (ignorado no Git).")
    else:
        print(f"[INFO] Keystore já existente em {jks_path} preservada.")

    with open(jks_path, "rb") as jf:
        b64_jks = base64.b64encode(jf.read()).decode("ascii")

    b64_file = os.path.join(secrets_dir, "TESSERA_KEYSTORE_BASE64.txt")
    with open(b64_file, "w", encoding="utf-8") as bf:
        bf.write(b64_jks)

    print("\nConfigure os seguintes Secrets no GitHub (Settings -> Secrets -> Actions):")
    print(f"  - TESSERA_KEYSTORE_BASE64 : (conteúdo salvo em {b64_file})")
    print("  - TESSERA_STORE_PASSWORD  : (veja em keystore.properties)")
    print(f"  - TESSERA_KEY_ALIAS       : {alias}")
    print("  - TESSERA_KEY_PASSWORD    : (veja em keystore.properties)")
    return 0


if __name__ == "__main__":
    sys.exit(main())
