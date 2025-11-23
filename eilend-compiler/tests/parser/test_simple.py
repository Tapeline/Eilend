import pytest
from hypothesis import given, example

from eilend.parser.nodes.expression import (
    LiteralBool,
    LiteralFloat,
    LiteralInt,
    LiteralNil, LiteralStr, VarNode,
)
from tests.lexer.strategies import (
    valid_float_literal,
    valid_identifier, valid_int_literal,
    valid_string_literal,
)
from tests.parser.conftest import assert_node_is, call_parser
from tests.parser.strategies import valid_bool_literal


@example("1234")
@given(src=valid_int_literal())
def test_int_parsed(src: str):
    [node] = call_parser(src)
    assert_node_is(node, LiteralInt, value=int(src))


@example("3.14")
@given(src=valid_float_literal())
def test_float_parsed(src: str):
    [node] = call_parser(src)
    assert_node_is(node, LiteralFloat, value=float(src))


@example('"hello"')
@example('"\\n"')
@example('""')
@given(src=valid_string_literal())
def test_string_parsed(src: str):
    [node] = call_parser(src)
    assert_node_is(node, LiteralStr, value=eval(src))


@given(src=valid_bool_literal())
def test_bool_parsed(src: str):
    [node] = call_parser(src)
    assert_node_is(node, LiteralBool, value=src == "true")


def test_nil_parsed():
    [node] = call_parser("nil")
    assert_node_is(node, LiteralNil)


@example("abc")
@example("my_name")
@example("NameWithNumbers1234AndUpperCase")
@given(src=valid_identifier())
def test_name_parsed(src: str):
    [node] = call_parser(src)
    assert_node_is(node, VarNode, name=src)
