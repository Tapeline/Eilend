from dataclasses import dataclass
from typing import override

from syntactix.lexical.token import TokenPos
from syntactix.parser.exceptions import ParserError

from eilend.parser.nodes.base import Node


@dataclass
class AssignListLenDiffersError(ParserError):
    pos: TokenPos
    lhs: int
    rhs: int

    @override
    def __str__(self) -> str:
        return (
            f"Assign targets count differs from right-hand side: \n"
            f"{self.lhs} targets = {self.rhs} expressions."
        )


@dataclass
class BadNumberError(ParserError):
    pos: TokenPos
    number: str

    @override
    def __str__(self) -> str:
        return f"Could not parse number {self.number}"


@dataclass
class BadAssignTargetError(ParserError):
    pos: TokenPos
    target: Node

    @override
    def __str__(self) -> str:
        return "Cannot assign to this"


@dataclass
class InconsistentTableError(ParserError):
    pos: TokenPos
    is_positional: bool
    item_no: int

    @override
    def __str__(self) -> str:
        return (
            f"Table is inconsistent, it should either be positional or "
            f"key-value pairs.\n"
            f"Table is inferred as "
            f"{'positional' if self.is_positional else 'key-value'}, but "
            f"{self.item_no + 1} is "
            f"{'positional' if not self.is_positional else 'key-value'}."
        )
