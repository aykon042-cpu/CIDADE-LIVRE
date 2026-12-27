import os
import sqlite3
from pathlib import Path
from threading import Lock

DB_PATH = Path(os.getenv("NEXUS_MEMORY_DB", "nexus_memory.sqlite3"))
_LOCK = Lock()

def _connect():
    DB_PATH.parent.mkdir(parents=True, exist_ok=True)
    db = sqlite3.connect(DB_PATH, timeout=10)
    db.row_factory = sqlite3.Row
    db.execute("""CREATE TABLE IF NOT EXISTS messages (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        role TEXT NOT NULL CHECK(role IN ('user','assistant')),
        content TEXT NOT NULL,
        created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
    )""")
    return db

def recent_messages(limit=12):
    with _LOCK, _connect() as db:
        rows = db.execute(
            "SELECT role, content FROM messages ORDER BY id DESC LIMIT ?",
            (max(1, min(limit, 40)),)
        ).fetchall()
    return [{"role": row["role"], "content": row["content"]} for row in reversed(rows)]

def save_exchange(user_text, assistant_text):
    with _LOCK, _connect() as db:
        db.execute("INSERT INTO messages(role, content) VALUES('user', ?)", (user_text,))
        db.execute("INSERT INTO messages(role, content) VALUES('assistant', ?)", (assistant_text,))

def memory_status():
    with _LOCK, _connect() as db:
        row = db.execute("SELECT COUNT(*) AS total, MAX(created_at) AS latest FROM messages").fetchone()
    return {"enabled": True, "messages": row["total"], "latest_message_at": row["latest"]}

def clear_memory():
    with _LOCK, _connect() as db:
        db.execute("DELETE FROM messages")
        db.execute("DELETE FROM sqlite_sequence WHERE name='messages'")
    return {"deleted": True}
