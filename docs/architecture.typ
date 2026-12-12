#set page(paper: "a4", numbering: "1")
#set text(font: "New Computer Modern", lang: "ru")
#set par(justify: true)
#set heading(numbering: "1.")
#set quote(block: true)


#title[Architecture of the Eilend compiler]

= Architecture overview

Input program is a single textual file with an Eilend
source code. It is then transformed as follows:

#table(
    columns: (8em, auto, auto),
    table.header(
        [Stage], [Transformation], [Description]
    ),
    [Reading], [input file $->$ text], [],

    [Lexical analysis], [text $->$ token seq.], [at this point, source code formatting and comments are lost],

    [Parsing], [token seq. $->$ program AST], [],

    [Type checking & enrichment],
    [program AST $->$ typed AST],
    [
        this stage both checks type of expressions and functions,
        as well as preserves checked types in nodes for further use
    ],

    [Control flow graph construction],
    [typed AST $->$ CFG],
    [

    ],

    [Control flow graph optimisation],
    [CFG $-> "CFG"_"optimised"$],
    [],

    [Control flow graph layout],
    [CFG $->$ high-level VM ops seq.],
    [this stage places all ops in line, but uses symbolic labels to jump],

    [Freezing & assignation],
    [high-level VM ops seq. $->$ low-level VM ops seq.],
    [
        this stage fills in actual offset and addresses for
        jumps as well as assigns constant pool loading
    ],

    [Bytecode emission],
    [low-level VM ops seq. $->$ binary representation],
    [this stage maps low-level VM ops over to their binary representation],

    [Writing],
    [binary representation $->$ output file],
    []
)

= Program representations

During the compilation process Eilend program will be represented in
various ways.

Location of some representation in original source code ---
absolute position in charceter offset from beginning, absolute position
in line offset from 1st line and relative line position from 1st char
in line --- is henceforth referred to as "location" or "position".

== Eilend source code

The actual text user writes and submits to compiler.

== Token and token sequence

A token is a "word" in a sense of minimally valuable unit
in the Eilend grammar (as per Grammar definition).

Examples of what is considered a single token include:

- identifier, like `foo` or `foo_bar`
- literal value, like `1000`, `3.14`, `false`, `"foo"` or `unit`
- keyword, like `if`
- delimiters, like `(`, `,`, `:`
- operators, like `+`, `!`, `>`, as well as multi-char operators like `>=`, `!=`

Each token carries info about its position.

Example of token transformation:

$
#[`var x = 5 + 7`] ->
"Keyword"("var"), "Id"("x"), =, "Int"(5), +, "Int"(7)
$

== AST

Abstract syntax tree represents parsed program structure.
For further reference on program structure consult Grammar definition.

Each node of the AST knows its position according to token it was derived from.

If the node is represented by multiple tokens, the position of the node
is determined by the first meaningful token that rises this syntactic
construction. E.g. for $"Int"(5), +, "Int"(7)$ the position of
$"binary operation"(+, Lambda_"Int"(5), Lambda_"Int"(7))$ node is
determined by the $+$ token.

Example of AST transformation:

$
"Int"(1), +, "Int"(2), *, "Int"(3) ->
"binary operation"(+, Lambda_"Int"(1), "binary operation"(*, Lambda_"Int"(2), Lambda_"Int"(3)))
$

Or more conveniently, with a graph:

