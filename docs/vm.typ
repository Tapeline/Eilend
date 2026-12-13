#import "common.typ": doc-style, title
#show: doc-style

#title[Eilend virtual machine definition]

= Value stack

Eilend virtual machine is a stack-based virtual machine.

All operations with values happen on *value stack*.

Value stack size is limited to a certain length, that is
once determined upon EVM startup.

Value stack is henceforth referred usually just as "stack",
or "value stack" if ambiguous.

= Call stack

Call stack is a separate from value stack structure that
tracks execution of functions.

Each frame includes:

- a pointer to a bytecode sequence executing in that frame
- an instruction pointer --- the current location in bytecode
- local variable table

== Local vars

Variable memory cells are supported only in local scope,
any shared between stack frames memory is immutable.

Within a single stack frame there is a finite, determined
at compilation time, array of mutable cells, indexed from 0.

Local variables are stored and loaded using corresponding opcode.

Local variables include passed function arguments as well
as user-defined new variables in the function body with
`var` keyword.

== Call stack extraction and injection

Upon a `do` request, the execution of the program should
suspend up to the nearest above `with` clause, as per
Operational semantics.

All stack frames that lie between the requesting and the
handling frame including the requesting frame are extracted
from the stack and saved in a computation object for further reuse.

When the handling frame decides to resume execution of
the computation object, the stack frames saved in said
object are injected back to the call stack and program
execution proceeds where it left from.

For optimisation reasons, the call stack is therefore
not a contiguous array, but a linked list of stack frame
heap objects, so that packing and unpacking many of
these in a computation object does not severely damage
performance of the VM.

= Constant pool

Constant pool is a program-wide (global) table matching
indicies to string constants:

- function names
- effect names
- operation names
- string literals

All these string values for now are treated equally.

= Opcodes

== Data types

For the purposes of further sections:

- $"i64"$ --- a 64-bit signed integer
- $"f64"$ --- a 64-bit IEEE-754 float
- $"bool"$ --- true or false
- $"cpref"$ --- an integer reference to a constant pool entry
- $"varred"$ --- an integer reference to a local variable
- $arrow(tau)$ --- a reference to a heap object of type $tau$
- $?$ --- anything

== Data loading and stack manipulations

#table(
    columns: (auto, 6em, auto, auto),
    table.header(
        [Opcode], [String mnemonic], [Stack signature], [Description]
    ),
    $"push int"(x: "i64")$, [`pushint`], $- () + ("i64")$,
    [Pushes $x$ to the stack],
    $"push float"(x: "f64")$, [`pushfloat`], $- () + ("f64")$,
    [Pushes $x$ to the stack],
    $"push bool"(x: "bool")$, [`pushbool`], $- () + ("bool")$,
    [Pushes $x$ to the stack],
    $"push unit"$, [`pushunit`], $- () + ("unit")$,
    [Pushes $"unit"$ to the stack],
    $"push str"(c: "cpref")$, [`pushstr`], $- () + (arrow("Str"))$,
    [Pushes referenced constant as a string value to the stack],
    $"push fn"(c: "cpref")$, [`pushfn`], $- () + (arrow(? -> ? "/" ?))$,
    [Pushes referenced constant as a function with this name to the stack],
    $"pop"$, [`pop`], $- (?) + ()$,
    [Removes any single value from the stack],
)

== Variables

#table(
    columns: (auto, 6em, auto, auto),
    table.header(
        [Opcode], [String mnemonic], [Stack signature], [Description]
    ),
    $"load"(v: "varref")$, [`load`], [$- () + (?)$],
    [Pushes some value from referenced variable from the stack],
    $"store"(v: "varref")$, [`store`], [$- (?) + ()$],
    [Pops some value from stack and stores it in the referenced variable],
)

== Operations

#let iarith(sym, mnem, optBody: []) = (
$sym_"int"$, [`i`#mnem], $- ("i64", "i64") + ("i64")$,
[Pops $a, b$; pushes result of $a sym b$. #optBody]
)
#let farith(sym, mnem, optBody: []) = (
$sym_"float"$, [`f`#mnem], $- ("f64", "f64") + ("f64")$,
[Pops $a, b$; pushes result of $a sym b$. #optBody]
)
#let icmp(sym, mnem, optBody: []) = (
$sym_"int"$, [`icmp`#mnem], $- ("i64", "i64") + ("bool")$,
[Pops $a, b$; pushes result of $a sym b$. #optBody]
)
#let fcmp(sym, mnem, optBody: []) = (
$sym_"float"$, [`fcmp`#mnem], $- ("f64", "f64") + ("bool")$,
[Pops $a, b$; pushes result of $a sym b$. #optBody]
)
#let eqneq(ty, shortTy, tyName, optBody: []) = (
$=_ty$, [#shortTy`cmpeq`], $- (tyName, tyName) + ("bool")$,
[Pops $a, b$; pushes result of $a = b$. #optBody],
$!=_ty$, [#shortTy`cmpneq`], $- (tyName, tyName) + ("bool")$,
[Pops $a, b$; pushes result of $a != b$. #optBody]
)

#table(
    columns: (auto, 6em, auto, auto),
    table.header(
        [Opcode], [String mnemonic], [Stack signature], [Description]
    ),
    ..iarith($+$, `add`),
    ..iarith($-$, `sub`),
    ..iarith($*$, `mul`),
    ..iarith($"/"$, `div`),
    ..farith($+$, `add`),
    ..farith($-$, `sub`),
    ..farith($*$, `mul`),
    ..farith($"/"$, `div`),
    ..icmp($>$, `gt`),
    ..icmp($>=$, `gte`),
    ..icmp($<$, `lt`),
    ..icmp($<=$, `lte`),
    ..icmp($=$, `eq`),
    ..icmp($!=$, `neq`),
    ..fcmp($>$, `gt`),
    ..fcmp($>=$, `gte`),
    ..fcmp($<$, `lt`),
    ..fcmp($<=$, `lte`),
    ..fcmp($=$, `eq`),
    ..fcmp($!=$, `neq`),
    ..eqneq("bool", "b", "bool"),
    ..eqneq("str", "s", $arrow("Str")$)
)

= Objects and values