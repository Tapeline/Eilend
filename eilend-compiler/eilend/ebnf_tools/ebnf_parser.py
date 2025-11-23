import string
from dataclasses import dataclass
from enum import Enum
from typing import Final

from syntactix.lexical.token import TokenLike, TokenPos
from syntactix.lexical.lexer import LexerBase
from syntactix.parser.parser import ParserBase


class EbnfTokenType(Enum):
    LBRACE = "{"
    RBRACE = "}"
    LBRACKET = "["
    RBRACKET = "]"
    OR = "|"
    SEMICOLON = ";"
    RULE_DELIM = "::="
    LITERAL = "literal"
    TOKEN = "token"
    RULE = "rule"


@dataclass(slots=True, frozen=True)
class EbnfToken(TokenLike[str, EbnfTokenType]):
    type: EbnfTokenType
    lexeme: str
    value: str
    pos: TokenPos


PUNCTUATION: Final = frozenset(
    (
        "{",
        "}",
        "[",
        "]",
        "|",
        ";",
        "::=",
    )
)

ALLOWED_NAME_START_CHARS: Final = string.ascii_letters + "_"
ALLOWED_NAME_CHARS: Final = string.ascii_letters + string.digits + "_"


class EbnfLexer(LexerBase[EbnfToken, EbnfTokenType]):
    @classmethod
    def make_lexer(cls, src: str):
        return EbnfLexer(src, EbnfToken)

    def scan_char(self) -> None:
        ch = self.consume()
        if ch == ":":
            self.require(":=")
            self.add_token(EbnfTokenType.RULE_DELIM)
        elif ch in PUNCTUATION:
            self.add_token(EbnfTokenType(ch))
        elif ch in " \t":
            self.reset_start()
        elif ch in "\r\n":
            self.mark_next_line()
            self.reset_start()
        elif ch == "#":
            self.scan_comment()
        elif ch == '"':
            self.scan_string()
        elif ch in ALLOWED_NAME_START_CHARS:
            self.scan_name()
        else:
            self.unexpected(ch)

    def scan_comment(self) -> None:
        self.consume_while(
            lambda: self.peek not in "\n\r",
            not_at_end=True
        )
        self.reset_start()

    def scan_string(self) -> None:
        value = self.consume_while(
            lambda: self.peek != '"',
            not_at_end=True
        )
        self.require('"')
        self.add_token(EbnfTokenType.LITERAL, value)

    def scan_name(self) -> None:
        name = self.prev + self.consume_while(
            lambda: self.peek in ALLOWED_NAME_CHARS,
            not_at_end=True
        )
        if name.isupper():
            self.add_token(EbnfTokenType.TOKEN, name)
        else:
            self.add_token(EbnfTokenType.RULE, name)


class EbnfNode:
    tok: EbnfToken


@dataclass(frozen=True, slots=True)
class RuleRefNode(EbnfNode):
    tok: EbnfToken
    rule: str


@dataclass(frozen=True, slots=True)
class TokenRefNode(EbnfNode):
    tok: EbnfToken
    token: str


@dataclass(frozen=True, slots=True)
class LiteralNode(EbnfNode):
    tok: EbnfToken
    literal: str


@dataclass(frozen=True, slots=True)
class SequenceNode(EbnfNode):
    tok: EbnfToken
    nodes: list[EbnfNode]


@dataclass(frozen=True, slots=True)
class VariantNode(EbnfNode):
    tok: EbnfToken
    variants: list[EbnfNode]


@dataclass(frozen=True, slots=True)
class OptionalNode(EbnfNode):
    tok: EbnfToken
    term: EbnfNode


@dataclass(frozen=True, slots=True)
class ZeroOrModeNode(EbnfNode):
    tok: EbnfToken
    term: EbnfNode


class EbnfParser(ParserBase[EbnfToken, EbnfTokenType, EbnfNode]):
    def get_all_rules(self) -> dict[str, EbnfNode]:
        rules = {}
        while self.not_at_end:
            rule_name = self.require(EbnfTokenType.RULE).lexeme
            self.require(EbnfTokenType.RULE_DELIM)
            rules[rule_name] = self.parse()
            self.require(EbnfTokenType.SEMICOLON)
        return rules

    def parse(self) -> EbnfNode:
        sequences = []
        while True:
            sequences.append(self.parse_seq())
            if not (variant_tok := self.match(EbnfTokenType.OR)):
                break
        if len(sequences) == 1:
            return sequences[0]
        else:
            return VariantNode(variant_tok, sequences)

    def parse_seq(self) -> EbnfNode:
        seq = []
        seq_tok = self.peek_rq
        while True:
            if tok := self.match(EbnfTokenType.TOKEN):
                seq.append(TokenRefNode(tok, tok.lexeme))
            elif tok := self.match(EbnfTokenType.RULE):
                seq.append(RuleRefNode(tok, tok.lexeme))
            elif tok := self.match(EbnfTokenType.LITERAL):
                seq.append(LiteralNode(tok, tok.value))
            elif tok := self.match(EbnfTokenType.LBRACKET):
                seq.append(OptionalNode(tok, self.parse()))
                self.require(EbnfTokenType.RBRACKET)
            elif tok := self.match(EbnfTokenType.LBRACE):
                seq.append(ZeroOrModeNode(tok, self.parse()))
                self.require(EbnfTokenType.RBRACE)
            else:
                break
        return SequenceNode(seq_tok, seq)


def parse_ebnf(src: str) -> dict[str, EbnfNode]:
    tokens = EbnfLexer.make_lexer(src).scan()
    return EbnfParser(tokens).get_all_rules()
