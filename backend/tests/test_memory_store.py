import tempfile
import unittest
from pathlib import Path

import memory_store


class MemoryStoreTests(unittest.TestCase):
    def setUp(self):
        self.tempdir = tempfile.TemporaryDirectory()
        self.original_path = memory_store.DB_PATH
        memory_store.DB_PATH = Path(self.tempdir.name) / "test.sqlite3"

    def tearDown(self):
        memory_store.DB_PATH = self.original_path
        self.tempdir.cleanup()

    def test_memory_is_isolated_by_conversation(self):
        memory_store.save_exchange("oi", "olá", "device-a")
        memory_store.save_exchange("hello", "hi", "device-b")
        self.assertEqual(memory_store.recent_messages(conversation_id="device-a"), [
            {"role": "user", "content": "oi"},
            {"role": "assistant", "content": "olá"},
        ])
        self.assertEqual(memory_store.recent_messages(conversation_id="device-b"), [
            {"role": "user", "content": "hello"},
            {"role": "assistant", "content": "hi"},
        ])

    def test_clear_only_one_conversation(self):
        memory_store.save_exchange("a", "b", "a")
        memory_store.save_exchange("c", "d", "b")
        memory_store.clear_memory("a")
        self.assertEqual(memory_store.memory_status("a")["messages"], 0)
        self.assertEqual(memory_store.memory_status("b")["messages"], 2)

    def test_invalid_conversation_id_rejected(self):
        with self.assertRaises(ValueError):
            memory_store.normalize_conversation_id("../other-user")


if __name__ == "__main__":
    unittest.main()
