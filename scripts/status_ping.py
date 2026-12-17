#!/usr/bin/env python3
"""Minecraft Java Edition Server List Ping (MC 26.4, protocol 778 by default).

只使用标准库，方便在没有客户端的情况下验证服务端 MOTD：

    python scripts/status_ping.py --host 127.0.0.1 --port 25565

输出完整的 Server List Ping JSON（description / players / version / ...）。
加 --ping-check 会额外发一次 Ping Request 并校验 Pong 回包。
"""

from __future__ import annotations

import argparse
import json
import socket
import struct
import sys
import time
from pathlib import Path


def write_varint(value: int) -> bytes:
    out = bytearray()
    while True:
        byte = value & 0x7F
        value >>= 7
        if value:
            out.append(byte | 0x80)
        else:
            out.append(byte)
            return bytes(out)


def pack_string(value: str) -> bytes:
    data = value.encode("utf-8")
    return write_varint(len(data)) + data


class Reader:
    def __init__(self, data: bytes) -> None:
        self.data = data
        self.pos = 0

    def read_varint(self) -> int:
        value = 0
        for shift in range(0, 35, 7):
            if self.pos >= len(self.data):
                raise EOFError("packet ended inside a VarInt")
            byte = self.data[self.pos]
            self.pos += 1
            value |= (byte & 0x7F) << shift
            if not byte & 0x80:
                return value
        raise ValueError("VarInt is too long")

    def read_string(self) -> str:
        length = self.read_varint()
        if self.pos + length > len(self.data):
            raise EOFError("packet ended inside a string")
        raw = self.data[self.pos:self.pos + length]
        self.pos += length
        return raw.decode("utf-8")

    def read_long(self) -> int:
        if self.pos + 8 > len(self.data):
            raise EOFError("packet ended inside a long")
        value = struct.unpack(">q", self.data[self.pos:self.pos + 8])[0]
        self.pos += 8
        return value


def read_exact(sock: socket.socket, length: int) -> bytes:
    data = bytearray()
    while len(data) < length:
        chunk = sock.recv(length - len(data))
        if not chunk:
            raise ConnectionError("connection closed by server")
        data.extend(chunk)
    return bytes(data)


def read_varint(sock: socket.socket) -> int:
    value = 0
    for shift in range(0, 35, 7):
        byte = read_exact(sock, 1)[0]
        value |= (byte & 0x7F) << shift
        if not byte & 0x80:
            return value
    raise ValueError("VarInt is too long")


def read_packet(sock: socket.socket) -> bytes:
    length = read_varint(sock)
    return read_exact(sock, length)


def query(host: str, port: int, protocol: int, timeout: float, ping_check: bool) -> dict:
    with socket.create_connection((host, port), timeout=timeout) as sock:
        sock.settimeout(timeout)

        handshake = (
            write_varint(0x00)
            + write_varint(protocol)
            + pack_string(host)
            + struct.pack(">H", port)
            + write_varint(1)  # next state: status
        )
        sock.sendall(write_varint(len(handshake)) + handshake)

        request = write_varint(0x00)
        sock.sendall(write_varint(len(request)) + request)

        reader = Reader(read_packet(sock))
        packet_id = reader.read_varint()
        if packet_id != 0x00:
            raise ValueError(f"unexpected status response packet id: {packet_id}")
        status = json.loads(reader.read_string())

        if ping_check:
            payload = write_varint(0x01) + struct.pack(">q", int(time.time() * 1000))
            sock.sendall(write_varint(len(payload)) + payload)
            pong = Reader(read_packet(sock))
            pong_id = pong.read_varint()
            if pong_id != 0x01:
                raise ValueError(f"unexpected pong packet id: {pong_id}")
            pong.read_long()
    return status


def main() -> int:
    parser = argparse.ArgumentParser(description="Minecraft Server List Ping helper")
    parser.add_argument("--host", default="127.0.0.1")
    parser.add_argument("--port", type=int, default=25565)
    parser.add_argument("--protocol", type=int, default=778,
                        help="handshake protocol version (default: 778 for MC 26.4)")
    parser.add_argument("--timeout", type=float, default=10.0)
    parser.add_argument("--ping-check", action="store_true", help="also verify a Ping/Pong round trip")
    parser.add_argument("--output", help="write the JSON to this UTF-8 file instead of stdout")
    args = parser.parse_args()

    try:
        status = query(args.host, args.port, args.protocol, args.timeout, args.ping_check)
    except Exception as exc:  # noqa: BLE001 - CLI should report any network/protocol failure
        print(f"status ping failed: {exc}", file=sys.stderr)
        return 1

    text = json.dumps(status, ensure_ascii=False, indent=2) + "\n"
    if args.output:
        Path(args.output).write_text(text, encoding="utf-8")
    else:
        sys.stdout.reconfigure(encoding="utf-8")
        print(text, end="")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
