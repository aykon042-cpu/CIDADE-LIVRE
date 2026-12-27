import os
import re
import sqlite3
from pathlib import Path
from threading import RLock

DB_PATH = Path(os.getenv("NEXUS_MEMORY_DB", "nexus_memory.sqlite3"))
_LOCK = RLock()
DEFAULT_CONVERSATION = "default"

def _connect():
    DB_PATH.parent.mkdir(parents=True, exist_ok=True)
    db = sqlite3.connect(DB_PATH, timeout=15)
    db.row_factory = sqlite3.Row
    db.execute("PRAGMA journal_mode=WAL")
    db.execute("""CREATE TABLE IF NOT EXISTS messages (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        conversation_id TEXT NOT NULL DEFAULT 'default',
        role TEXT NOT NULL CHECK(role IN ('user','assistant')),
        content TEXT NOT NULL,
        created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
    )""")
    columns = {row["name"] for row in db.execute("PRAGMA table_info(messages)")}
    if "conversation_id" not in columns:
        db.execute("ALTER TABLE messages ADD COLUMN conversation_id TEXT NOT NULL DEFAULT 'default'")
    db.execute("CREATE INDEX IF NOT EXISTS idx_messages_conversation ON messages(conversation_id, id)")
    return db

def normalize_conversation_id(value):
    value = (value or DEFAULT_CONVERSATION).strip()
    if not re.fullmatch(r"[A-Za-z0-9._:-]{1,80}", value):
        raise ValueError("conversation_id inválido")
    return value

def recent_messages(limit=12, conversation_id=DEFAULT_CONVERSATION):
    conversation_id = normalize_conversation_id(conversation_id)
    with _LOCK, _connect() as db:
        rows = db.execute(
            "SELECT role, content FROM messages WHERE conversation_id=? ORDER BY id DESC LIMIT ?",
            (conversation_id, max(1, min(int(limit), 40)))
        ).fetchall()
    return [{"role": row["role"], "content": row["content"]} for row in reversed(rows)]

def save_exchange(user_text, assistant_text, conversation_id=DEFAULT_CONVERSATION):
    conversation_id = normalize_conversation_id(conversation_id)
    with _LOCK, _connect() as db:
        db.execute("INSERT INTO messages(conversation_id, role, content) VALUES(?, 'user', ?)", (conversation_id, user_text))
        db.execute("INSERT INTO messages(conversation_id, role, content) VALUES(?, 'assistant', ?)", (conversation_id, assistant_text))

def memory_status(conversation_id=DEFAULT_CONVERSATION):
    conversation_id = normalize_conversation_id(conversation_id)
    with _LOCK, _connect() as db:
        row = db.execute(
            "SELECT COUNT(*) AS total, MAX(created_at) AS latest FROM messages WHERE conversation_id=?",
            (conversation_id,)
        ).fetchone()
    return {"enabled": True, "conversation_id": conversation_id, "messages": row["total"], "latest_message_at": row["latest"]}

def clear_memory(conversation_id=DEFAULT_CONVERSATION):
    conversation_id = normalize_conversation_id(conversation_id)
    with _LOCK, _connect() as db:
        db.execute("DELETE FROM messages WHERE conversation_id=?", (conversation_id,))
    return {"deleted": True, "conversation_id": conversation_id}
