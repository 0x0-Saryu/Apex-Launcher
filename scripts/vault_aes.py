#!/usr/bin/env python3
"""
Encrypt and decrypt Apex Launcher secrets (.env or any secret file) using
AES-256-CTR + HMAC-SHA256 (Encrypt-then-MAC) with PBKDF2-HMAC-SHA256 key derivation.

Pure Python 3 standard library implementation (no external packages required).

Examples:
  # Encrypt .env into ./secrets_backup/env.enc (prompts for passphrase securely)
  python3 scripts/vault_aes.py -d ./secrets_backup

  # Encrypt a custom file into <dir> with .enc extension
  python3 scripts/vault_aes.py -i .env -d /sdcard/Download/apex_secrets

  # Decrypt an .enc file back into <dir>
  python3 scripts/vault_aes.py --decrypt -i ./secrets_backup/env.enc -d .
"""

from __future__ import annotations

import argparse
import getpass
import hashlib
import hmac
import os
import secrets
import sys
from pathlib import Path

MAGIC = b"APEXENC1"
SALT_LEN = 16
IV_LEN = 16
TAG_LEN = 32
PBKDF2_ITERATIONS = 600_000

# Standard AES S-Box (FIPS 197)
SBOX = (
    0x63, 0x7C, 0x77, 0x7B, 0xF2, 0x6B, 0x6F, 0xC5, 0x30, 0x01, 0x67, 0x2B, 0xFE, 0xD7, 0xAB, 0x76,
    0xCA, 0x82, 0xC9, 0x7D, 0xFA, 0x59, 0x47, 0xF0, 0xAD, 0xD4, 0xA2, 0xAF, 0x9C, 0xA4, 0x72, 0xC0,
    0xB7, 0xFD, 0x93, 0x26, 0x36, 0x3F, 0xF7, 0xCC, 0x34, 0xA5, 0xE5, 0xF1, 0x71, 0xD8, 0x31, 0x15,
    0x04, 0xC7, 0x23, 0xC3, 0x18, 0x96, 0x05, 0x9A, 0x07, 0x12, 0x80, 0xE2, 0xEB, 0x27, 0xB2, 0x75,
    0x09, 0x83, 0x2C, 0x1A, 0x1B, 0x6E, 0x5A, 0xA0, 0x52, 0x3B, 0xD6, 0xB3, 0x29, 0xE3, 0x2F, 0x84,
    0x53, 0xD1, 0x00, 0xED, 0x20, 0xFC, 0xB1, 0x5B, 0x6A, 0xCB, 0xBE, 0x39, 0x4A, 0x4C, 0x58, 0xCF,
    0xD0, 0xEF, 0xAA, 0xFB, 0x43, 0x4D, 0x33, 0x85, 0x45, 0xF9, 0x02, 0x7F, 0x50, 0x3C, 0x9F, 0xA8,
    0x51, 0xA3, 0x40, 0x8F, 0x92, 0x9D, 0x38, 0xF5, 0xBC, 0xB6, 0xDA, 0x21, 0x10, 0xFF, 0xF3, 0xD2,
    0xCD, 0x0C, 0x13, 0xEC, 0x5F, 0x97, 0x44, 0x17, 0xC4, 0xA7, 0x7E, 0x3D, 0x64, 0x5D, 0x19, 0x73,
    0x60, 0x81, 0x4F, 0xDC, 0x22, 0x2A, 0x90, 0x88, 0x46, 0xEE, 0xB8, 0x14, 0xDE, 0x5E, 0x0B, 0xDB,
    0xE0, 0x32, 0x3A, 0x0A, 0x49, 0x06, 0x24, 0x5C, 0xC2, 0xD3, 0xAC, 0x62, 0x91, 0x95, 0xE4, 0x79,
    0xE7, 0xC8, 0x37, 0x6D, 0x8D, 0xD5, 0x4E, 0xA9, 0x6C, 0x56, 0xF4, 0xEA, 0x65, 0x7A, 0xAE, 0x08,
    0xBA, 0x78, 0x25, 0x2E, 0x1C, 0xA6, 0xB4, 0xC6, 0xE8, 0xDD, 0x74, 0x1F, 0x4B, 0xBD, 0x8B, 0x8A,
    0x70, 0x3E, 0xB5, 0x66, 0x48, 0x03, 0xF6, 0x0E, 0x61, 0x35, 0x57, 0xB9, 0x86, 0xC1, 0x1D, 0x9E,
    0xE1, 0xF8, 0x98, 0x11, 0x69, 0xD9, 0x8E, 0x94, 0x9B, 0x1E, 0x87, 0xE9, 0xCE, 0x55, 0x28, 0xDF,
    0x8C, 0xA1, 0x89, 0x0D, 0xBF, 0xE6, 0x42, 0x68, 0x41, 0x99, 0x2D, 0x0F, 0xB0, 0x54, 0xBB, 0x16,
)

RCON = (0x00, 0x01, 0x02, 0x04, 0x08, 0x10, 0x20, 0x40, 0x80, 0x1B, 0x36)


def _xtime(a: int) -> int:
    return ((a << 1) ^ 0x1B) & 0xFF if (a & 0x80) else ((a << 1) & 0xFF)


def _aes256_expand_key(key: bytes) -> list[list[int]]:
    if len(key) != 32:
        raise ValueError("AES-256 requires a 32-byte key")
    nk = 8
    nr = 14
    w: list[list[int]] = [list(key[4 * i : 4 * i + 4]) for i in range(nk)]
    for i in range(nk, 4 * (nr + 1)):
        temp = list(w[i - 1])
        if i % nk == 0:
            temp = [SBOX[temp[1]] ^ RCON[i // nk], SBOX[temp[2]], SBOX[temp[3]], SBOX[temp[0]]]
        elif i % nk == 4:
            temp = [SBOX[b] for b in temp]
        prev = w[i - nk]
        w.append([prev[j] ^ temp[j] for j in range(4)])
    return w


def _aes256_encrypt_block(block: bytes, round_words: list[list[int]]) -> bytes:
    state = [
        [block[0], block[4], block[8], block[12]],
        [block[1], block[5], block[9], block[13]],
        [block[2], block[6], block[10], block[14]],
        [block[3], block[7], block[11], block[15]],
    ]

    def add_round_key(round_idx: int) -> None:
        base = round_idx * 4
        for c in range(4):
            w = round_words[base + c]
            for r in range(4):
                state[r][c] ^= w[r]

    add_round_key(0)
    for rnd in range(1, 14):
        for r in range(4):
            for c in range(4):
                state[r][c] = SBOX[state[r][c]]
        state[1] = state[1][1:] + state[1][:1]
        state[2] = state[2][2:] + state[2][:2]
        state[3] = state[3][3:] + state[3][:3]
        for c in range(4):
            a0, a1, a2, a3 = state[0][c], state[1][c], state[2][c], state[3][c]
            t = a0 ^ a1 ^ a2 ^ a3
            state[0][c] ^= t ^ _xtime(a0 ^ a1)
            state[1][c] ^= t ^ _xtime(a1 ^ a2)
            state[2][c] ^= t ^ _xtime(a2 ^ a3)
            state[3][c] ^= t ^ _xtime(a3 ^ a0)
        add_round_key(rnd)

    for r in range(4):
        for c in range(4):
            state[r][c] = SBOX[state[r][c]]
    state[1] = state[1][1:] + state[1][:1]
    state[2] = state[2][2:] + state[2][:2]
    state[3] = state[3][3:] + state[3][:3]
    add_round_key(14)

    return bytes(state[r][c] for c in range(4) for r in range(4))


def _aes256_ctr(data: bytes, key: bytes, iv: bytes) -> bytes:
    round_words = _aes256_expand_key(key)
    counter = int.from_bytes(iv, "big")
    out = bytearray(len(data))
    for offset in range(0, len(data), 16):
        ctr_block = (counter & ((1 << 128) - 1)).to_bytes(16, "big")
        keystream = _aes256_encrypt_block(ctr_block, round_words)
        chunk = data[offset : offset + 16]
        for i, b in enumerate(chunk):
            out[offset + i] = b ^ keystream[i]
        counter += 1
    return bytes(out)


def _derive_keys(passphrase: str, salt: bytes) -> tuple[bytes, bytes]:
    master = hashlib.pbkdf2_hmac(
        "sha256",
        passphrase.encode("utf-8"),
        salt,
        PBKDF2_ITERATIONS,
        dklen=64,
    )
    return master[:32], master[32:]


def encrypt_bytes(plaintext: bytes, passphrase: str) -> bytes:
    if not passphrase:
        raise ValueError("Passphrase cannot be empty.")
    salt = secrets.token_bytes(SALT_LEN)
    iv = secrets.token_bytes(IV_LEN)
    enc_key, mac_key = _derive_keys(passphrase, salt)
    ciphertext = _aes256_ctr(plaintext, enc_key, iv)
    header_and_body = MAGIC + salt + iv + ciphertext
    tag = hmac.new(mac_key, header_and_body, hashlib.sha256).digest()
    return header_and_body + tag


def decrypt_bytes(blob: bytes, passphrase: str) -> bytes:
    min_len = len(MAGIC) + SALT_LEN + IV_LEN + TAG_LEN
    if len(blob) < min_len:
        raise ValueError("Encrypted payload is truncated or invalid.")
    if blob[: len(MAGIC)] != MAGIC:
        raise ValueError("Unsupported file format (missing APEXENC1 header).")
    header_and_body = blob[:-TAG_LEN]
    tag = blob[-TAG_LEN:]
    salt_start = len(MAGIC)
    iv_start = salt_start + SALT_LEN
    ct_start = iv_start + IV_LEN
    salt = blob[salt_start:iv_start]
    iv = blob[iv_start:ct_start]
    ciphertext = blob[ct_start:-TAG_LEN]

    enc_key, mac_key = _derive_keys(passphrase, salt)
    expected_tag = hmac.new(mac_key, header_and_body, hashlib.sha256).digest()
    if not hmac.compare_digest(tag, expected_tag):
        raise ValueError("Wrong passphrase or corrupted/tampered .enc file.")
    return _aes256_ctr(ciphertext, enc_key, iv)


def _default_output_name(input_path: Path, decrypt: bool) -> str:
    if decrypt:
        name = input_path.name
        if name.endswith(".enc"):
            stripped = name[:-4]
            return ".env" if stripped == "env" else stripped
        return f"{name}.dec"
    base = "env" if input_path.name == ".env" else input_path.name
    return f"{base}.enc"


def _resolve_passphrase(args: argparse.Namespace) -> str:
    if args.passphrase:
        return args.passphrase
    if args.passphrase_env:
        val = os.environ.get(args.passphrase_env, "")
        if not val:
            raise SystemExit(f"Environment variable {args.passphrase_env} is empty or unset.")
        return val
    first = getpass.getpass("Passphrase: ")
    if not first:
        raise SystemExit("Passphrase cannot be empty.")
    if not args.decrypt:
        confirm = getpass.getpass("Confirm passphrase: ")
        if first != confirm:
            raise SystemExit("Passphrases do not match.")
    return first


def main() -> int:
    parser = argparse.ArgumentParser(
        description="Encrypt/decrypt Apex Launcher secrets with AES-256-CTR + HMAC-SHA256 (.enc)."
    )
    parser.add_argument(
        "-i", "--input",
        default=".env",
        help="Input secret file path (default: .env)",
    )
    parser.add_argument(
        "-d", "--dir",
        required=True,
        help="Target output directory where .enc (or decrypted) file will be written",
    )
    parser.add_argument(
        "-x", "--decrypt",
        action="store_true",
        help="Decrypt an .enc file into -d <dir>",
    )
    parser.add_argument(
        "-p", "--passphrase",
        default="",
        help="Passphrase (optional; if omitted, prompts securely without echoing)",
    )
    parser.add_argument(
        "--passphrase-env",
        default="",
        help="Read passphrase from the named environment variable",
    )
    args = parser.parse_args()

    input_path = Path(args.input).expanduser().resolve()
    if not input_path.is_file():
        print(f"Error: input file not found: {input_path}", file=sys.stderr)
        return 1

    out_dir = Path(args.dir).expanduser().resolve()
    out_dir.mkdir(parents=True, exist_ok=True)
    out_path = out_dir / _default_output_name(input_path, args.decrypt)

    passphrase = _resolve_passphrase(args)
    raw = input_path.read_bytes()

    try:
        result = decrypt_bytes(raw, passphrase) if args.decrypt else encrypt_bytes(raw, passphrase)
    except ValueError as exc:
        print(f"Error: {exc}", file=sys.stderr)
        return 1

    out_path.write_bytes(result)
    try:
        os.chmod(out_path, 0o600)
    except OSError:
        pass

    action = "Decrypted" if args.decrypt else "Encrypted"
    print(f"{action}: {input_path} -> {out_path} ({len(result)} bytes)")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
