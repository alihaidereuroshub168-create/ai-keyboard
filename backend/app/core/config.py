import os

from dotenv import load_dotenv

load_dotenv()

# Gemini key SIRF server par rahegi, app mein kabhi nahi jayegi.
GEMINI_API_KEY = os.environ.get("GEMINI_API_KEY", "")
GEMINI_MODEL = os.environ.get("GEMINI_MODEL", "gemini-3.5-flash-lite")

# App ko backend se baat karne ke liye ye token chahiye hoga.
APP_TOKEN = os.environ.get("APP_TOKEN", "")

# Ek user roz kitni AI calls kar sakta hai.
DAILY_LIMIT = int(os.environ.get("DAILY_LIMIT", "50"))