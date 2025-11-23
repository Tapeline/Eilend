from pathlib import Path
from typing import Any

from eilend.lexer.lexer import Lexer
from eilend.parser.nodes.base import Node
from eilend.parser.parser import Parser


def call_parser(src: str) -> list[Node]:
    tokens = Lexer.make_lexer(src).scan()
    return Parser(tokens).parse()


def assert_node_is(node: Node, node_type: type[Node], **kwargs: Any):
    assert isinstance(node, node_type), f"{node} expected to be a {node_type}"
    for field, value in kwargs.items():
        assert getattr(node, field) == value, f"{node}.{field} != {value}"


def read_test(path: str) -> str:
    return (Path("tests/files") / path).read_text()

