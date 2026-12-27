import tempfile
import unittest
from pathlib import Path
import memory_store

class MemoryStoreTests(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.old = memory_store.DB_PATH
        memory_store.DB_PATH = Path(self.tmp.name) / "test.sqlite3"
    def tearDown(self):
        memory_store.DB_PATH = self.old
        self.tmp.cleanup()
    def test_memory_isolated_by_conversation(self):
        memory_store.save_exchange("oi", "olá", "device-a")
        memory_store.save_exchange("hello", "hi", "device-b")
        self.assertEqual(memory_store.recent_messages(conversation_id="device-a")[0]["content"], "oi")
        self.assertEqual(memory_store.recent_messages(conversation_id="device-b")[0]["content"], "hello")
    def test_clear_only_one_conversation(self):
        memory_store.save_exchange("a", "b", "a")
        memory_store.save_exchange("c", "d", "b")
        memory_store.clear_memory("a")
        self.assertEqual(memory_store.memory_status("a")["messages"], 0)
        self.assertEqual(memory_store.memory_status("b")["messages"], 2)
    def test_invalid_conversation_id(self):
        with self.assertRaises(ValueError):
            memory_store.normalize_conversation_id("../other-user")

if __name__ == "__main__":
    unittest.main()
