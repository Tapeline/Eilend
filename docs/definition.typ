 #set page(paper: "a4", numbering: "1")
#set text(font: "New Computer Modern", lang: "ru")
#set par(justify: true)
#set heading(numbering: "1.")
#set quote(block: true)
#let eps = $epsilon$
#let judge(name, from, conclusion) = $(from)/(conclusion) quad "[" name "]"$
#let follows = $tack.r$
#let hastype = $Gamma;Delta;Sigma follows$

#title[Type-and-effect system for Eilend programming language]
#v(2em)


= Denotation

$
tau & - "stands for any VALUE TYPE or VALUE TYPE EXPRESSION (depends on context)" \
eps & - "stands for any EFFECT TYPE or EFFECT TYPE EXPRESSION (depends on context)" \
chi & - "stands for any EXPRESSION, but not " tau "nor" eps \
Lambda & - "stands for some LITERAL" quad (Lambda subset chi) \
& ==> tau union eps union chi "denote all possible grammar constructions"
$

= Grammar

== Program definition

$
pi ::=& delta_1 ... delta_n & "program" \
\
delta ::=& "fn" F (A_1 : tau_1, ..., A_n : tau_n) -> tau_r "/" eps = chi & "function def" \
    |& "type" T = tau & "type alias def" \
    |& "effect" E = D_"op"_1 | ... | D_"op"_k & "effect def" \
\
delta_"op" ::=& "op" O (A_1 : tau_1, ..., A_n : tau_n) -> tau_r "/" eps & "operation def"
$

== Expressions

$
chi ::=& Lambda_"Int" | Lambda_"Float" | Lambda_"String" | "true" | "false" | "unit" & "literals" \
    |& X & "identifier" \
    |& { chi_1 space chi_2 space ... space chi_n } & "sequence" \
    |& "var" X : tau = chi & "typed var decl" \
    |& "var" X = chi & "inferred var decl" \
    |& X = chi & "assignment" \
    |& "while" chi_"cond" space chi_"body" & "while loop" \
    |& "if" chi_"cond" "then" chi_1 "else" chi_2 & "conditional" \
    |& "do" E."op"(chi_1, ..., chi_n) & "effect operation call" \
    |& "on" E { h_1 space ... space h_k space h_"return" } & "handler declaration" \
    |& "with" chi_"handler" space chi_"effectful" & "effect handling" \
    |& (chi_1, ..., chi_n) & "tuple" \
    |& chi(chi_1, ..., chi_n) & "function call" \
    |& "unop" chi & "unary operation" \
    |& chi_1 "binop" chi_2 & "binary operation" \
$
$
h_i ::=& "op"_i (A_1, ..., A_n) = chi_i \
h_"return" ::=& "return" X = chi_"ret" \
"unop" ::=& - | ! & "negation, logical not" \
"binop" ::=& + | - | * | "/" | == | != | < | > | <= | >= & "arithmetic, equality, comparison"
$

= Types

== Value types

$
tau ::=& "Int" | "Float" | "Bool" & "simple" \
    |& "Unit" & "unit" \
    |& "Bot" & "bottom" \
    |& (tau_1, tau_2, ..., tau_n) & "tuple" \
    |& (tau_1, tau_2, ..., tau_n) -> tau_r "/" eps & "function" \
    |& (tau_1 | tau_2 | ... | tau_n) & "union" \
    |& [E] -> tau_r "/" eps & "handler of E"
$

== Effect types

$
eps ::=& emptyset & "no effects" \
    |& {E_1, E_2, ..., E_n} & "effect row" \
\
&& "where" E - "some user-defined effect" \
$

= Contexts and environments

$
Gamma & - "computation typing context" \
Delta & - "type alias context" \
Sigma & - "effect context"
$

= Typing rules

== Simple

$
judge(
    "T-Int",
    "",
    hastype Lambda_"Int" : "Int" "/" emptyset
)
$
$
judge(
    "T-Float",
    "",
    hastype Lambda_"Float" : "Float" "/" emptyset
)
$
$
judge(
    "T-String",
    "",
    hastype Lambda_"String" : "String" "/" emptyset
)
$
$
judge(
    "T-True",
    "",
    hastype "true" : "Bool" "/" emptyset
) quad judge(
    "T-False",
    "",
    hastype "false" : "Bool" "/" emptyset
)
$
$
judge(
    "T-Unit",
    "",
    hastype "unit" : "Unit" "/" emptyset
)
$
$
judge(
    "T-Tuple",
    hastype chi_1 : tau_1 "/" eps_1 space ... space hastype chi_n : tau_n "/" eps_n,
    hastype (chi_1, ..., chi_n) : (tau_1, ..., tau_n) "/" union.big_(i=1)^n eps_n
)
$

== Conventional control flow

$
judge(
    "T-If",
    hastype chi_"cond" : "Bool" "/" eps_"cond" quad hastype chi_1 : tau_1 "/" eps_1 quad hastype chi_2 : tau_2 "/" eps_2,
    hastype "if" chi_"cond" "then" chi_1 "else" chi_2 : (tau_1 | tau_2) "/" eps_"cond" union eps_1 union eps_2
)
$
$
judge(
    "T-While",
    hastype chi_"cond" : "Bool" "/" eps_"cond" quad hastype chi_"body" : tau_"body" "/" eps_"body",
    hastype "while" chi_"cond" space chi_"body" : "Unit" "/" eps_"cond" union eps_"body"
)
$
$
judge(
    "T-Seq",
    hastype chi_1 : tau_1 "/" eps_1 space ... space hastype chi_n : tau_n "/" eps_n,
    hastype {chi_1 space chi_2 space ... space chi_n} : tau_n "/" union.big_(i=1)^n eps_n
)
$

== Operators

$
judge(
    "T-Negate",
    hastype chi : tau "/" eps quad tau in {"Int", "Float"},
    hastype -chi : tau "/" eps
)
$
$
judge(
    "T-Invert",
    hastype chi : "Bool" "/" eps,
    hastype !chi : "Bool" "/" eps
)
$
$
judge(
    "T-Arithmentic",
    hastype chi_1 : tau_1 "/" eps_1 quad hastype chi_2 : tau_2 "/" eps_2 quad \ tau in {"Int", "Float"} quad "binop" in {+,-,*,"/"},
    hastype chi_1 "binop" chi_2 : tau "/" eps_1 union eps_2
)
$
$
judge(
    "T-Concat",
    hastype chi_1 : "Str" "/" eps_1 quad hastype chi_2 : "Str" "/" eps_2 quad ,
    hastype chi_1 + chi_2 : "Str" "/" eps_1 union eps_2
)
$
$
judge(
    "T-Num-Compare",
    hastype chi_1 : tau_1 "/" eps_1 quad hastype chi_2 : tau_2 "/" eps_2 quad \ tau in {"Int", "Float"} quad "binop" in {>, >=, <, <=},
    hastype chi_1 "binop" chi_2 : "Bool" "/" eps_1 union eps_2
)
$
$
judge(
    "T-Any-Compare",
    hastype chi_1 : tau_1 "/" eps_1 quad hastype chi_2 : tau_2 "/" eps_2  quad "binop" in {=, !=},
    hastype chi_1 "binop" chi_2 : "Bool" "/" eps_1 union eps_2
)
$
$
judge(
    "T-Call",
    hastype chi_"callee" : ((tau_1, ..., tau_n) -> tau_r "/" eps_"call") "/" eps_"expr" \
    hastype (chi_A_1, ..., chi_A_n) : (tau_A_1, ..., tau_A_n) "/" eps_"args" \
    (tau_1, ..., tau_n) = (tau_A_1, ..., tau_A_n),
    chi_"callee"(chi_A_1, ..., chi_A_n) : tau_r "/" eps_"call" union eps_"expr" union eps_"args"
)
$

== Variable manipulation

$
judge(
    "T-Var-Decl",
    hastype chi : tau "/" eps quad tau = tau_"decl",
    hastype ("var" X : tau = chi) : tau_"decl" "/" eps \
    "also" Gamma = Gamma union (X mapsto tau_"decl")
)
$
$
judge(
    "T-Inferred-Var-Decl",
    hastype chi : tau "/" eps quad tau,
    hastype ("var" X : tau = chi) : tau "/" eps \
    "also" Gamma = Gamma union (X mapsto tau)
)
$
$
judge(
    "T-Var",
    Gamma follows X : tau,
    Gamma follows X : tau
)
$
$
judge(
    "T-Assign",
    Gamma follows X : tau_"var" quad chi : tau quad tau = tau_"var",
    Gamma follows (X = chi) : tau
)
$

== Effect manipulation (old)

$
judge(
    "T-Do",
    Sigma follows E."op" : (tau_1, ..., tau_n) -> tau_"res" "/" eps_"eff" \
    hastype (chi_A_1, ..., chi_A_n) : (tau_A_1, ..., tau_A_n) "/" eps_"args" quad
    (tau_A_1, ..., tau_A_n) = (tau_1, ..., tau_n),
    hastype "do" E."op"( chi_A_1, ..., chi_A_n ) : tau_"res" "/" eps_"eff" union eps_"args"
)
$
$
judge(
    "T-Handle",
    hastype chi_"handler" : ([E] -> tau_"handler" "/" eps_"on handle") "/" eps_"handler" \
    hastype chi_"eff" : tau_"res" "/" eps_"eff" quad tau_"res" = tau_"handler"  quad E in eps_"eff",
    hastype "with" chi_"handler" space chi_"eff" : tau_"res" "/" eps_"eff" union eps_"handler" union eps_"on handle" backslash E
)
$
$
judge(
    "T-Handler",
    Sigma follows E = {"op"_1(tau_1_1, ..., tau_1_m) -> tau_1_"ret" "/" eps_1, ..., "op"_n(tau_n_1, ..., tau_n_m) -> tau_n_"ret" "/" eps_n} \
    forall i in 1...n: h_i = "op"_i(A_i_1, ..., A_i_m) = chi_(h i) : hastype chi_(h i) : tau_i_"ret" "/" eps_i \
    h_"return" (R) = chi_"return" : hastype chi_"return" : ?,
    hastype
)
$

== Effect manipulation (new)

$
judge(
    "T-Handler",
    Sigma follows E = {"op"_1(tau_(1,1), ..., tau_(1,m_1)) -> tau_(1,"ret") "/" eps_1, ..., "op"_k(tau_(k,1), ..., tau_(k,m_k)) -> tau_(k,"ret") "/" eps_k} \
    forall i in 1...k: Gamma'_i\;Delta\;Sigma follows chi_(h i) : tau_"out" "/" eps_(h i) \
    "where" Gamma'_i = (Gamma, A_(i,1) : tau_(i,1), ..., A_(i,m_i) : tau_(i,m_i), "resume" : ((tau_(i,"ret")) -> tau_"out" "/" (eps_"rest" union eps_"on handle"))) \
    (Gamma, X : tau_"in")\; Delta\; Sigma follows chi_"return" : tau_"out" "/" eps_"ret" quad
    eps_"on handle" = eps_"ret" union union.big_(i=1)^k eps_(h i),
    hastype "on" E { h_1 space ... space h_k space h_"return" } : ([E] (tau_"in" "/" eps_"rest") -> tau_"out" "/" eps_"on handle") "/" emptyset
)
$
$
judge(
    "T-Handle",
    hastype chi_"handler" : ([E] (tau_"in" "/" eps_"rest") -> tau_"out" "/" eps_"on handle") "/" eps_"handler" \
    hastype chi_"eff" : tau_"res" "/" eps_"eff" quad
    tau_"res" = tau_"in" quad
    E in eps_"eff" quad
    eps_"rest" = eps_"eff" backslash {E},
    hastype "with" chi_"handler" space chi_"eff" : tau_"out" "/" (eps_"eff" backslash {E}) union eps_"handler" union eps_"on handle"
)
$

= Subtyping relations

= Operational semantics

= Notes


