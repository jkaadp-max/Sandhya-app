from __future__ import annotations

import random
import re
from typing import Literal

from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware
from pydantic import BaseModel, Field

app = FastAPI(
    title="Sandhya Seekho API",
    description="Math practice, answer checking and bilingual explanations.",
    version="1.0.0",
)

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_methods=["GET", "POST"],
    allow_headers=["Content-Type"],
)


class ChatRequest(BaseModel):
    message: str = Field(min_length=1, max_length=1000)
    assistant: str = "sandhya-maths"


class QuestionRequest(BaseModel):
    operation: Literal["addition", "subtraction", "multiplication"] = "addition"
    difficulty: Literal["easy", "medium", "hard"] = "easy"


class CheckRequest(BaseModel):
    left: int
    right: int
    operation: Literal["addition", "subtraction", "multiplication"]
    answer: int


def calculate(left: int, right: int, operation: str) -> int:
    if operation == "addition":
        return left + right
    if operation == "subtraction":
        return left - right
    return left * right


def explain(left: int, right: int, operation: str, hindi: bool = False) -> str:
    result = calculate(left, right, operation)
    if operation == "addition":
        if hindi:
            return f"{left} में {right} जोड़ें। इकाई और दहाई के स्थान जोड़कर उत्तर {result} आता है। इसलिए {left} + {right} = {result}।"
        return f"Add {right} to {left}. Combine the place values to get {result}. So {left} + {right} = {result}."
    if operation == "subtraction":
        if hindi:
            return f"{left} में से {right} घटाएँ। अंतर {result} है। इसलिए {left} − {right} = {result}।"
        return f"Subtract {right} from {left}. The difference is {result}. So {left} - {right} = {result}."
    if hindi:
        return f"{left} × {right} का अर्थ है {left} को {right} बार जोड़ना। उत्तर {result} है।"
    return f"{left} × {right} means adding {left}, {right} times. The answer is {result}."


def solve_expression(message: str):
    normalized = message.lower().replace("×", "*").replace("x", "*").replace("÷", "/")
    match = re.search(r"(-?\d+)\s*([+*/\-])\s*(-?\d+)", normalized)
    if not match:
        return None
    a, symbol, b = int(match.group(1)), match.group(2), int(match.group(3))
    if symbol == "+":
        op = "addition"
    elif symbol == "-":
        op = "subtraction"
    elif symbol == "*":
        op = "multiplication"
    else:
        if b == 0:
            return "शून्य से भाग नहीं कर सकते। You cannot divide by zero."
        value = a / b
        return f"{a} ÷ {b} = {value:g}. भाग देने पर यह उत्तर मिलता है।"
    return explain(a, b, op, hindi=bool(re.search(r"[\u0900-\u097f]", message)))


@app.get("/")
def root():
    return {"name": "Sandhya Seekho API", "status": "online", "version": "1.0.0"}


@app.get("/health")
def health():
    return {"status": "ok", "service": "sandhya-seekho-api"}


@app.post("/api/chat")
def chat(payload: ChatRequest):
    message = payload.message.strip()
    answer = solve_expression(message)
    if answer:
        return {"reply": answer, "source": "sandhya-maths-api"}

    hindi = bool(re.search(r"[\u0900-\u097f]", message))
    lower = message.lower()
    if any(word in lower for word in ["hello", "hi", "नमस्ते", "हेलो"]):
        reply = "नमस्ते! मैं संध्या हूँ। आज हम कौन-सा गणित सीखें?" if hindi else "Hello! I'm Sandhya. What maths topic shall we learn today?"
    elif any(word in lower for word in ["addition", "जोड़", "जोड़ना"]):
        reply = "जोड़ का मतलब दो या अधिक संख्याओं को मिलाना है। उदाहरण: 12 + 5 = 17।" if hindi else "Addition means combining numbers. Example: 12 + 5 = 17."
    elif any(word in lower for word in ["subtraction", "घटाना", "घटाव"]):
        reply = "घटाव का मतलब एक संख्या में से दूसरी संख्या कम करना है। उदाहरण: 12 − 5 = 7।" if hindi else "Subtraction means taking one number away from another. Example: 12 - 5 = 7."
    elif any(word in lower for word in ["multiplication", "गुणा"]):
        reply = "गुणा बार-बार जोड़ने का छोटा तरीका है। उदाहरण: 4 × 3 = 4 + 4 + 4 = 12।" if hindi else "Multiplication is repeated addition. Example: 4 × 3 = 4 + 4 + 4 = 12."
    else:
        reply = "कृपया गणित का सवाल लिखें, जैसे 25 + 17, या जोड़, घटाव और गुणा के बारे में पूछें।" if hindi else "Please send a maths problem such as 25 + 17, or ask me about addition, subtraction or multiplication."
    return {"reply": reply, "source": "sandhya-maths-api"}


@app.post("/api/question")
def question(payload: QuestionRequest):
    limit = {"easy": 10, "medium": 50, "hard": 100}[payload.difficulty]
    if payload.operation == "multiplication":
        factor_limit = {"easy": 5, "medium": 12, "hard": 20}[payload.difficulty]
        left, right = random.randint(1, factor_limit), random.randint(1, factor_limit)
    else:
        left, right = random.randint(1, limit), random.randint(1, limit)
        if payload.operation == "subtraction" and right > left:
            left, right = right, left
    return {
        "left": left,
        "right": right,
        "operation": payload.operation,
        "symbol": {"addition": "+", "subtraction": "−", "multiplication": "×"}[payload.operation],
    }


@app.post("/api/check")
def check_answer(payload: CheckRequest):
    correct = calculate(payload.left, payload.right, payload.operation)
    return {
        "correct": payload.answer == correct,
        "correct_answer": correct,
        "explanation": explain(payload.left, payload.right, payload.operation),
    }
