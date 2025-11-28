from dataclasses import dataclass
from typing import Protocol, final

from syntactix.parser.nodes import NodeLike

from eilend.lexer.token import Token


class Node(NodeLike[Token]):
    token: Token


class ExprNode(Node):
    """Narrows down to expressions."""


@final
class NameQualifierItemAccess:
    DOT = "."
    COLON = ":"


@dataclass(frozen=True, slots=True)
class NameQualifierItem:
    name: str
    access: NameQualifierItemAccess

    @property
    def prefixed(self) -> str:
        if self.access == NameQualifierItemAccess.COLON:
            return f".{self.name}"
        else:
            return f":{self.name}"


@dataclass(frozen=True, slots=True)
class QualName:
    token: Token
    base_name: str
    qualifiers: list[NameQualifierItem]

    @property
    def joined(self) -> str:
        return "".join([
            self.base_name,
            *[qual.prefixed for qual in self.qualifiers]
        ])
