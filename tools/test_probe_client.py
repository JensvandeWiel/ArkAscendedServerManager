"""Tests for tools/verification/probe-client.py."""

from __future__ import annotations

import importlib.util
import struct
import unittest
from pathlib import Path

MODULE_PATH = Path(__file__).with_name("verification") / "probe-client.py"
_spec = importlib.util.spec_from_file_location("probe_client", MODULE_PATH)
client = importlib.util.module_from_spec(_spec)
assert _spec.loader is not None
_spec.loader.exec_module(client)


class FakeSocket:
    def __init__(self, data: bytes):
        self._data = data

    def recv(self, count: int) -> bytes:
        chunk = self._data[:count]
        self._data = self._data[count:]
        return chunk


class ProbeClientTest(unittest.TestCase):
    def test_encode_packet(self):
        packet = client.encode_packet(7, client.SERVERDATA_EXECCOMMAND, "aasm.probe n dump")
        size, request_id, packet_type = struct.unpack("<iii", packet[:12])
        self.assertEqual(size, len(packet) - 4)
        self.assertEqual((request_id, packet_type), (7, client.SERVERDATA_EXECCOMMAND))
        self.assertTrue(packet.endswith(b"\x00\x00"))
        self.assertIn(b"aasm.probe n dump", packet)

    def test_read_packet(self):
        packet = client.encode_packet(3, client.SERVERDATA_RESPONSE_VALUE, '{"ok":true}')
        fake = FakeSocket(packet)
        request_id, packet_type, body = client.read_packet(fake)
        self.assertEqual(request_id, 3)
        self.assertEqual(packet_type, client.SERVERDATA_RESPONSE_VALUE)
        self.assertEqual(body, '{"ok":true}')

    def test_read_packet_rejects_truncation(self):
        fake = FakeSocket(b"\x0a\x00\x00\x00")
        with self.assertRaises(ConnectionError):
            client.read_packet(fake)


if __name__ == "__main__":
    unittest.main()
