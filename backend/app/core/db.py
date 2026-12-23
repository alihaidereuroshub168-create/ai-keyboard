 
import os
from datetime import date

import psycopg
from dotenv import load_dotenv

load_dotenv()

DATABASE_URL = os.environ.get("DATABASE_URL", "")


def _connect():
    return psycopg.connect(DATABASE_URL)


def init_db():
    with _connect() as conn:
        conn.execute(
            """
            CREATE TABLE IF NOT EXISTS usage (
                user_id TEXT NOT NULL,
                day DATE NOT NULL,
                count INT NOT NULL DEFAULT 0,
                PRIMARY KEY (user_id, day)
            )
            """
        )


def get_count(user_id: str) -> int:
    with _connect() as conn:
        row = conn.execute(
            "SELECT count FROM usage WHERE user_id = %s AND day = %s",
            (user_id, date.today()),
        ).fetchone()
    return row[0] if row else 0


def increment(user_id: str) -> int:
    with _connect() as conn:
        row = conn.execute(
            """
            INSERT INTO usage (user_id, day, count) VALUES (%s, %s, 1)
            ON CONFLICT (user_id, day)
            DO UPDATE SET count = usage.count + 1
            RETURNING count
            """,
            (user_id, date.today()),
        ).fetchone()
    return row[0]