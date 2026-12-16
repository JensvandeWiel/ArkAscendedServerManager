#!/usr/bin/env python3
"""Minimal Source RCON client for the AASM verification probe.

Requires no third-party packages. Example:

    python tools/verification/probe-client.py \
        --host 127.0.0.1 --port 27020 --password admin \
        --nonce test-nonce dump

The server must be running with AASM_VERIFY_PROBE_NONCE set and the probe
plugin installed under ArkApi/Plugins/AasmVerificationProbe.
"""

from __future__ import annotations

import argparse
import json
import os
import socket
import struct
import sys

SERVERDATA_RESPONSE_VALUE = 0
SERVERDATA_AUTH_RESPONSE = 2
SERVERDATA_EXECCOMMAND = 2
SERVERDATA_AUTH = 3


def encode_packet(request_id: int, packet_type: int, body: str) -> bytes:
    payload = body.encode("utf-8")
    size = 4 + 4 + len(payload) + 2
    return struct.pack("<iii", size, request_id, packet_type) + payload + b"\x00\x00"


def read_exactly(sock: socket.socket, count: int) -> bytes:
    chunks = bytearray()
    while len(chunks) < count:
        chunk = sock.recv(count - len(chunks))
        if not chunk:
            raise ConnectionError("RCON connection closed while reading packet")
        chunks.extend(chunk)
    return bytes(chunks)


def read_packet(sock: socket.socket) -> tuple[int, int, str]:
    (size,) = struct.unpack("<i", read_exactly(sock, 4))
    if not 10 <= size <= 4096 * 16:
        raise ValueError(f"invalid RCON packet size: {size}")
    payload = read_exactly(sock, size)
    request_id, packet_type = struct.unpack("<ii", payload[:8])
    body_bytes = payload[8:]
    terminator = body_bytes.find(b"\x00")
    if terminator < 0:
        raise ValueError("malformed RCON packet: missing body terminator")
    return request_id, packet_type, body_bytes[:terminator].decode("utf-8", errors="replace")


def execute(host: str, port: int, password: str, command: str, timeout: float = 10.0) -> str:
    with socket.create_connection((host, port), timeout=timeout) as sock:
        sock.settimeout(timeout)
        auth_id = 1
        sock.sendall(encode_packet(auth_id, SERVERDATA_AUTH, password))

        while True:
            response_id, packet_type, _ = read_packet(sock)
            if packet_type != SERVERDATA_AUTH_RESPONSE:
                continue
            if response_id == -1:
                raise PermissionError("RCON authentication failed")
            break

        command_id = 2
        sock.sendall(encode_packet(command_id, SERVERDATA_EXECCOMMAND, command))
        while True:
            response_id, packet_type, body = read_packet(sock)
            if packet_type == SERVERDATA_RESPONSE_VALUE and response_id == command_id:
                return body
            if packet_type == SERVERDATA_AUTH_RESPONSE and response_id == -1:
                raise PermissionError("RCON authentication expired")


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--host", default="127.0.0.1")
    parser.add_argument("--port", type=int, default=27020)
    parser.add_argument("--password", required=True)
    parser.add_argument("--nonce", default=os.environ.get("AASM_VERIFY_PROBE_NONCE", ""))
    parser.add_argument("action", nargs="?", default="dump", choices=("ping", "dump"))
    parser.add_argument("--pretty", action="store_true", help="pretty-print JSON output")
    parser.add_argument("--timeout", type=float, default=10.0)
    args = parser.parse_args()

    nonce = args.nonce or ""
    if not nonce:
        parser.error("--nonce is required (or set AASM_VERIFY_PROBE_NONCE)")

    try:
        reply = execute(args.host, args.port, args.password, f"aasm.probe {nonce} {args.action}", args.timeout)
    except Exception as error:
        print(f"probe request failed: {error}", file=sys.stderr)
        return 1

    try:
        parsed = json.loads(reply)
    except json.JSONDecodeError:
        print(reply)
        return 0

    print(json.dumps(parsed, indent=2 if args.pretty else None, sort_keys=True))
    return 0 if parsed.get("ok") else 2


if __name__ == "__main__":
    sys.exit(main())
