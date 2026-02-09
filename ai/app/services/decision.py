from __future__ import annotations

import re
from typing import Iterable, List, Tuple

from app.schemas.decision import AiDecisionRequest
from app.services.llm import get_llm


MAX_CHATS = 50
MAX_LINE_LEN = 200
MAX_HIGHLIGHTS = 4
EXCLUDED_CHAT_TYPES = {"QUESTION"}


def _format_chat_line(idx: int, chat) -> str:
    user = f"user:{chat.userId}"
    ctype = chat.chatType or "UNKNOWN"
    content = chat.content.replace("\n", " ").strip()
    if chat.sendAt:
        return f"{idx}. [{chat.sendAt.isoformat()}] {user} ({ctype}): {content}"
    return f"{idx}. {user} ({ctype}): {content}"


def _tokenize(text: str) -> List[str]:
    parts = re.split(r"[^A-Za-z0-9가-힣]+", text.lower())
    return [p for p in parts if len(p) >= 2]


def _score_chat(chat, issue_tokens: List[str], branch_tokens: List[str]) -> int:
    content = chat.content.lower()
    score = 0
    for t in issue_tokens:
        if t and t in content:
            score += 2
    for t in branch_tokens:
        if t and t in content:
            score += 3
    return score


def _format_highlight(chat) -> str:
    ctype = chat.chatType or "UNKNOWN"
    content = chat.content.replace("\n", " ").strip()
    if len(content) > MAX_LINE_LEN:
        content = content[: MAX_LINE_LEN - 3].rstrip() + "..."
    return f"[{ctype}] {content}"


def _select_highlights(req: AiDecisionRequest) -> List[str]:
    issue_tokens = _tokenize(req.issueName)
    branch_tokens = _tokenize(" ".join(req.branches))

    chats = req.commitChats[:]
    chats.sort(key=lambda c: (c.sendAt is None, c.sendAt))

    if len(chats) > MAX_CHATS:
        chats = chats[-MAX_CHATS:]

    scored: List[Tuple[int, object]] = []
    for c in chats:
        if c.chatType and c.chatType.upper() in EXCLUDED_CHAT_TYPES:
            continue
        if not c.content or not c.content.strip():
            continue
        scored.append((_score_chat(c, issue_tokens, branch_tokens), c))

    scored.sort(
        key=lambda t: (
            -t[0],
            t[1].sendAt is None,
            t[1].sendAt,
        )
    )

    selected = []
    used_ids = set()
    for score, chat in scored:
        if score <= 0:
            break
        selected.append(chat)
        if chat.id is not None:
            used_ids.add(chat.id)
        if len(selected) >= MAX_HIGHLIGHTS:
            break

    if len(selected) < MAX_HIGHLIGHTS:
        remaining = [
            c
            for c in chats
            if (c.id is None or c.id not in used_ids)
            and c.content
            and c.content.strip()
        ]
        remaining.sort(key=lambda c: (c.sendAt is None, c.sendAt), reverse=True)
        for c in remaining:
            selected.append(c)
            if len(selected) >= MAX_HIGHLIGHTS:
                break

    return [_format_highlight(c) for c in selected]


def _build_prompt(req: AiDecisionRequest) -> str:
    branches = ", ".join(req.branches)
    highlights = _select_highlights(req)
    if highlights:
        highlight_lines = "\n".join(highlights)
    else:
        highlight_lines = "(no commit chat messages provided)"

    prompt = (
        "You are an engineering assistant. Produce output in the exact format below.\n"
        "Requirements:\n"
        "- Respond in Korean only (all output, including SUMMARY)\n"
        "- Copy highlight lines verbatim (do not rephrase, do not reorder)\n"
        "- One chat per line, format: [chatType] message\n"
        "- After highlights, add a blank line, then a SUMMARY section\n"
        "- SUMMARY must be 2 to 3 lines, each line starts with '- '\n"
        "- Do not include author names\n"
        "- SUMMARY must paraphrase; do NOT repeat highlight sentences verbatim\n"
        "- SUMMARY should mention if notable questions/answers were discussed\n\n"
        "Output format:\n"
        "[chatType] message\n"
        "[chatType] message\n"
        "\n"
        "#### SUMMARY\n"
        "- ...\n"
        "- ...\n\n"
        f"Issue: {req.issueName}\n"
        f"Branches: {branches}\n\n"
        "Highlights to use (copy exactly, keep order):\n"
        f"{highlight_lines}\n"
    )
    return prompt


async def generate_decision_summary(req: AiDecisionRequest) -> str:
    llm = get_llm()
    fallback_lines = _select_highlights(req)
    fallback = "\n".join(fallback_lines)
    if fallback:
        fallback = fallback + "\n\n#### SUMMARY\n- (summary unavailable)"
    prompt = _build_prompt(req)
    res = await llm.ainvoke(prompt)
    content = (res.content or "").strip()
    return content if content else fallback
