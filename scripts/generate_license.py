#!/usr/bin/env python3
"""
Gerador Assimétrico de Chaves Criptográficas Offline (ECDSA P-256 / SHA-256) — Tessera Launcher

A chave privada NUNCA fica no código-fonte ou no APK. Informe via variável de ambiente
`TESSERA_PRIVATE_KEY_PEM` ou parâmetro `--private-key <arquivo.pem>`.

Uso:
  python3 scripts/generate_license.py --gen-keypair --out-dir .tessera-secrets
  python3 scripts/generate_license.py --private-key .tessera-secrets/license_private_pkcs8.pem --type LIFE --count 10
  python3 scripts/generate_license.py --private-key .tessera-secrets/license_private_pkcs8.pem --type GIFT --days 5 --count 25
  python3 scripts/generate_license.py --verify "TESS-LIFE-..." --public-key .tessera-secrets/license_public.pem
"""

import argparse
import csv
import os
import secrets
import subprocess
import sys
import tempfile
from typing import Optional, Tuple

BASE32_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
ECDSA_SIG_BASE32_LEN = 103
KEY_PREFIX = "TESS"

# Chave pública padrão embutida no LicenseManager.kt (X.509 SPKI Base64)
DEFAULT_PUBLIC_KEY_SPKI_B64 = (
    "MFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAEhFEHRHWH4bQ3iUXB1F9emzIbVO2t"
    "A5suIbQLhnsIWjBlN+MF2AZwRP7OXYD627izfTX9iPKveu1UBCgYrFw+Pw=="
)

KEY_TYPES = {
    "GIFT": ("Cortesia (3 a 7 dias)", None),
    "MENS": ("Pro Mensal", 30),
    "SEMS": ("Pro Semestral", 180),
    "ANUL": ("Pro Anual", 365),
    "LIFE": ("Pro Vitalício", None),
    "MSTR": ("Master Desenvolvedor", None),
}

GIFT_MIN_DAYS = 3
GIFT_MAX_DAYS = 7


def encode_base32_sig64(raw64: bytes) -> str:
    if len(raw64) != 64:
        raise ValueError("Assinatura IEEE P1363 deve ter exatamente 64 bytes.")
    out = []
    bit_buf = 0
    bits = 0
    for b in raw64:
        bit_buf = (bit_buf << 8) | b
        bits += 8
        while bits >= 5:
            bits -= 5
            out.append(BASE32_ALPHABET[(bit_buf >> bits) & 0x1F])
    if bits > 0:
        out.append(BASE32_ALPHABET[(bit_buf << (5 - bits)) & 0x1F])
    return "".join(out)


def decode_base32_sig64(sig_b32: str) -> Optional[bytes]:
    if len(sig_b32) != ECDSA_SIG_BASE32_LEN:
        return None
    out = bytearray()
    bit_buf = 0
    bits = 0
    for ch in sig_b32:
        idx = BASE32_ALPHABET.find(ch)
        if idx < 0:
            return None
        bit_buf = (bit_buf << 5) | idx
        bits += 5
        while bits >= 8 and len(out) < 64:
            bits -= 8
            out.append((bit_buf >> bits) & 0xFF)
    if len(out) != 64 or (bit_buf & 0x07) != 0:
        return None
    return bytes(out)


def der_to_p1363(der: bytes) -> bytes:
    if len(der) < 8 or der[0] != 0x30:
        raise ValueError("Assinatura DER inválida.")
    idx = 2 if der[1] < 0x80 else 2 + (der[1] & 0x7F)
    if der[idx] != 0x02:
        raise ValueError("Esperado INTEGER r em DER.")
    r_len = der[idx + 1]
    r_bytes = der[idx + 2 : idx + 2 + r_len].lstrip(b"\x00")
    idx = idx + 2 + r_len
    if der[idx] != 0x02:
        raise ValueError("Esperado INTEGER s em DER.")
    s_len = der[idx + 1]
    s_bytes = der[idx + 2 : idx + 2 + s_len].lstrip(b"\x00")
    if len(r_bytes) > 32 or len(s_bytes) > 32:
        raise ValueError("Componentes r/s maiores que 32 bytes.")
    return r_bytes.rjust(32, b"\x00") + s_bytes.rjust(32, b"\x00")


def p1363_to_der(raw64: bytes) -> bytes:
    def enc_int(b: bytes) -> bytes:
        stripped = b.lstrip(b"\x00") or b"\x00"
        if stripped[0] & 0x80:
            stripped = b"\x00" + stripped
        return bytes([0x02, len(stripped)]) + stripped

    r_der = enc_int(raw64[:32])
    s_der = enc_int(raw64[32:])
    body = r_der + s_der
    return bytes([0x30, len(body)]) + body


def sign_ecdsa_p1363(private_pem: str, message: bytes) -> bytes:
    with tempfile.NamedTemporaryFile("w", suffix=".pem", delete=False) as kf:
        kf.write(private_pem)
        key_path = kf.name
    try:
        proc = subprocess.run(
            ["openssl", "dgst", "-sha256", "-sign", key_path],
            input=message,
            capture_output=True,
            check=True,
        )
        return der_to_p1363(proc.stdout)
    finally:
        if os.path.exists(key_path):
            os.remove(key_path)


def verify_ecdsa_p1363(public_pem: str, message: bytes, raw64: bytes) -> bool:
    der = p1363_to_der(raw64)
    with tempfile.NamedTemporaryFile("w", suffix=".pem", delete=False) as kf, tempfile.NamedTemporaryFile(
        "wb", suffix=".sig", delete=False
    ) as sf:
        kf.write(public_pem)
        key_path = kf.name
        sf.write(der)
        sig_path = sf.name
    try:
        proc = subprocess.run(
            ["openssl", "dgst", "-sha256", "-verify", key_path, "-signature", sig_path],
            input=message,
            capture_output=True,
        )
        return proc.returncode == 0
    finally:
        for p in (key_path, sig_path):
            if os.path.exists(p):
                os.remove(p)


def generate_keypair_files(out_dir: str) -> None:
    os.makedirs(out_dir, exist_ok=True)
    ec_raw = os.path.join(out_dir, "ec_raw.pem")
    priv_pkcs8 = os.path.join(out_dir, "license_private_pkcs8.pem")
    pub_spki = os.path.join(out_dir, "license_public.pem")
    subprocess.run(["openssl", "ecparam", "-name", "prime256v1", "-genkey", "-noout", "-out", ec_raw], check=True)
    subprocess.run(["openssl", "pkcs8", "-topk8", "-nocrypt", "-in", ec_raw, "-out", priv_pkcs8], check=True)
    subprocess.run(["openssl", "ec", "-in", ec_raw, "-pubout", "-out", pub_spki], check=True)
    os.remove(ec_raw)
    with open(pub_spki, "r", encoding="utf-8") as f:
        pub_b64 = "".join(line.strip() for line in f if not line.startswith("-----"))
    print(f"Chave privada PKCS#8 salva em: {priv_pkcs8} (NUNCA versione no Git!)")
    print(f"Chave pública X.509 salva em : {pub_spki}")
    print(f"\nPUBLIC_KEY_SPKI_B64 para LicenseManager.kt:\n{pub_b64}")


def generate_key(private_pem: str, key_type: str, gift_days: Optional[int] = None) -> Tuple[str, Optional[int]]:
    key_type = key_type.upper()
    if key_type not in KEY_TYPES:
        raise ValueError(f"Tipo inválido '{key_type}'.")

    if key_type == "GIFT":
        days = 7 if gift_days is None else gift_days
        if days < GIFT_MIN_DAYS or days > GIFT_MAX_DAYS:
            raise ValueError(f"Chaves GIFT devem ter entre {GIFT_MIN_DAYS} e {GIFT_MAX_DAYS} dias.")
        data4 = str(days) + "".join(secrets.choice(BASE32_ALPHABET) for _ in range(3))
        duration = days
    else:
        if gift_days is not None:
            raise ValueError("--days só é aceito com --type GIFT.")
        data4 = "".join(secrets.choice(BASE32_ALPHABET) for _ in range(4))
        duration = KEY_TYPES[key_type][1]

    signed_payload = f"{KEY_PREFIX}-{key_type}-{data4}".encode("utf-8")
    raw64 = sign_ecdsa_p1363(private_pem, signed_payload)
    sig_b32 = encode_base32_sig64(raw64)
    return f"{KEY_PREFIX}-{key_type}-{data4}-{sig_b32}", duration


def verify_key(raw_key: str, public_pem: str) -> Tuple[bool, str]:
    cleaned = "".join(c for c in raw_key.strip().upper() if c.isalnum())
    total_len = 4 + 4 + 4 + ECDSA_SIG_BASE32_LEN
    if len(cleaned) == total_len and cleaned.startswith(KEY_PREFIX):
        normalized = f"{cleaned[:4]}-{cleaned[4:8]}-{cleaned[8:12]}-{cleaned[12:]}"
    else:
        normalized = raw_key.strip().upper()

    parts = normalized.split("-")
    if len(parts) != 4 or parts[0] != KEY_PREFIX:
        return False, "Formato inválido."

    key_type, data4, sig_b32 = parts[1], parts[2], parts[3]
    if key_type not in KEY_TYPES or len(data4) != 4 or len(sig_b32) != ECDSA_SIG_BASE32_LEN:
        return False, "Estrutura de chave inválida."

    raw64 = decode_base32_sig64(sig_b32)
    if raw64 is None:
        return False, "Assinatura Base32 malformada."

    msg = f"{KEY_PREFIX}-{key_type}-{data4}".encode("utf-8")
    if not verify_ecdsa_p1363(public_pem, msg, raw64):
        return False, "Assinatura ECDSA P-256 inválida."

    if key_type == "GIFT":
        if data4[0] not in ("3", "4", "5", "6", "7"):
            return False, "Duração GIFT fora da faixa (3..7 dias)."
        return True, f"VÁLIDA | {key_type} ({data4[0]} dias)"

    label, duration = KEY_TYPES[key_type]
    dur_str = f"{duration} dias" if duration is not None else "Vitalício"
    return True, f"VÁLIDA | {label} ({dur_str})"


def main() -> int:
    parser = argparse.ArgumentParser(description="Gerador ECDSA P-256 — Tessera Launcher")
    parser.add_argument("--gen-keypair", action="store_true", help="Gera novo par de chaves ECDSA P-256")
    parser.add_argument("--out-dir", type=str, default=".tessera-secrets", help="Diretório para --gen-keypair")
    parser.add_argument("--private-key", type=str, default=None, help="Caminho do arquivo PKCS#8 PEM privado")
    parser.add_argument("--public-key", type=str, default=None, help="Caminho do arquivo PEM público para --verify")
    parser.add_argument("--type", choices=list(KEY_TYPES.keys()), default="LIFE", help="Tipo de licença")
    parser.add_argument("--days", type=int, default=None, help="Dias de cortesia (3 a 7, apenas GIFT)")
    parser.add_argument("--count", type=int, default=1, help="Quantidade de chaves")
    parser.add_argument("--format", choices=["text", "csv"], default="text")
    parser.add_argument("--out", type=str, default=None)
    parser.add_argument("--verify", type=str, default=None)
    args = parser.parse_args()

    if args.gen_keypair:
        generate_keypair_files(args.out_dir)
        return 0

    if args.verify:
        if args.public_key and os.path.exists(args.public_key):
            with open(args.public_key, "r", encoding="utf-8") as f:
                pub_pem = f.read()
        else:
            pub_pem = f"-----BEGIN PUBLIC KEY-----\n{DEFAULT_PUBLIC_KEY_SPKI_B64}\n-----END PUBLIC KEY-----\n"
        ok, msg = verify_key(args.verify, pub_pem)
        print(msg)
        return 0 if ok else 1

    priv_pem = os.environ.get("TESSERA_PRIVATE_KEY_PEM", "").strip()
    if not priv_pem and args.private_key and os.path.exists(args.private_key):
        with open(args.private_key, "r", encoding="utf-8") as f:
            priv_pem = f.read()

    if not priv_pem:
        print(
            "Erro: informe --private-key <pkcs8.pem> ou defina TESSERA_PRIVATE_KEY_PEM.",
            file=sys.stderr,
        )
        return 2

    rows = []
    for _ in range(max(1, args.count)):
        key, duration = generate_key(priv_pem, args.type, args.days)
        rows.append((key, args.type, duration if duration is not None else "LIFETIME"))

    if args.out:
        with open(args.out, "w", newline="", encoding="utf-8") as f:
            if args.format == "csv":
                writer = csv.writer(f)
                writer.writerow(["key", "type", "duration_days"])
                writer.writerows(rows)
            else:
                for key, _, _ in rows:
                    f.write(f"{key}\n")
        print(f"{len(rows)} chave(s) ECDSA P-256 salva(s) em {args.out}.")
    else:
        if args.format == "csv":
            writer = csv.writer(sys.stdout)
            writer.writerow(["key", "type", "duration_days"])
            writer.writerows(rows)
        else:
            for key, _, _ in rows:
                print(key)
    return 0


if __name__ == "__main__":
    sys.exit(main())
