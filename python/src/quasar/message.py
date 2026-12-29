from collections.abc import Sequence

from .errors import UndeterminedError


def get_message(*messages: Sequence[str]) -> str:
    """Rebuild the original message from the partial copy each satellite got."""
    size = min((len(message) for message in messages), default=0)
    if size == 0:
        raise UndeterminedError("every satellite must report a message")

    # The lag adds blanks at the start, so the copies line up at the end.
    if any(word.strip() for message in messages for word in message[:-size]):
        raise UndeterminedError("the messages have incompatible lengths")
    aligned = [message[-size:] for message in messages]

    words = [_merge(candidates) for candidates in zip(*aligned)]

    # Leading positions nobody heard are lag shared by every satellite.
    while words and not words[0]:
        words.pop(0)
    if not words or not all(words):
        raise UndeterminedError("the message has words no satellite received")

    return " ".join(words)


def _merge(candidates: Sequence[str]) -> str:
    """Return the only word heard at a position, or "" if nobody heard it."""
    heard = {word.strip() for word in candidates} - {""}
    if len(heard) > 1:
        raise UndeterminedError("the satellites received different words")
    return heard.pop() if heard else ""
