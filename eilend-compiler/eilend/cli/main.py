import sys
from eilend.lexer.lexer import Lexer
from syntactix.lexical.exceptions import LexerError
from syntactix.parser.exceptions import ParserError
from syntactix.error_formatter import format_exception

import click

from eilend.lexer.token import TokenType
from eilend.parser.parser import Parser
from eilend.transpiler.transpiler import Transpiler


def err_exit(text: str) -> None:
    """Print error and exit."""
    click.echo(
        click.style(text, fg="red"),
        err=True,
        color=True
    )
    raise click.exceptions.Exit(1)


@click.command()
def eilend():
    click.echo("Eilend v0.0.0")


@click.group()
def eilend_group():
    """Eilend CLI tool."""


@eilend_group.command("compile")
@click.argument("input", type=click.File("r"))
@click.argument("output", type=click.File("w"))
def compile_command(input, output):
    src = input.read()
    lexer = Lexer.make_lexer(src)
    try:
        tokens = lexer.scan()
        tokens = [
            token for token in tokens if token.type != TokenType.COMMENT
        ]
        parser = Parser(tokens)
        nodes = parser.parse()
        transpiler = Transpiler(nodes)
        res_src = transpiler.transpile()
        output.write(res_src)
    except (LexerError, ParserError) as exc:
        err_exit(format_exception(exc, src, input.name))


_SUBCOMMANDS = frozenset((
    "compile",
))


def main():
    """Entrypoint."""
    if len(sys.argv) > 1 and sys.argv[1] not in _SUBCOMMANDS:
        eilend()
    else:
        eilend_group()


if __name__ == '__main__':
    main()
