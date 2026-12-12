#set page(paper: "a4", numbering: "1")
#set text(font: "New Computer Modern", lang: "ru")
#set par(justify: true)
#set heading(numbering: "1.")
#set quote(block: true)



#let eps = $epsilon$
#let judge(name, from, conclusion) = $(from)/(conclusion) quad "[" name "]" \ \ \ $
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
chi ::=& Lambda_"Int" | Lambda_"Float" | Lambda_"Str" | "true" | "false" | "unit" & "literals" \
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
h_"return" ::=& -> X = chi_"ret" \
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
    |& [E, tau_"in" "/" eps_"in"] -> tau_"out" "/" eps_"out" & "handler of E"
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

Contexts are populated before the checking with top-level definitions:

$
"type" T = tau & ==> Delta' = Delta, (T mapsto tau) \
"fn" F (A_1 : tau_1, ..., A_n : tau_n) -> tau_r "/" eps = chi & ==> Gamma' = Gamma, (F mapsto (A_1 : tau_1, ..., A_n : tau_n) -> tau_r "/" eps) \
"effect" E = D_"op"_1 | ... | D_"op"_k & ==> Sigma', (E mapsto {D_"op"_1, ..., D_"op"_k})
$

Function body $chi$ is not checked in the population phase.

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
    "T-Str",
    "",
    hastype Lambda_"Str" : "Str" "/" emptyset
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
    hastype (chi_1, ..., chi_n) : (tau_1, ..., tau_n) "/" union.big_(i=1)^n eps_i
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
    (hastype chi_1 : tau_1 "/" eps_1) tack.l Gamma' \
    Gamma'\;Delta\;Sigma follows {chi_2 space ... space chi_n} : tau_n "/" eps_"rest",
    hastype {chi_1 space chi_2 space ... space chi_n} : tau_n "/" eps_1 union eps_"rest"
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
    "T-Arithmetic",
    hastype chi_1 : tau_1 "/" eps_1 quad hastype chi_2 : tau_2 "/" eps_2 \
    tau_1 equiv tau_2 equiv tau in {"Int", "Float"} quad
    "binop" in {+,-,*,"/"},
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
    (tau_1, ..., tau_n) equiv (tau_A_1, ..., tau_A_n),
    hastype chi_"callee"(chi_A_1, ..., chi_A_n) : tau_r "/" eps_"call" union eps_"expr" union eps_"args"
)
$

== Variable manipulation

$
judge(
    "T-Var-Decl",
    hastype chi : tau "/" eps quad tau equiv tau_"decl",
    hastype ("var" X : tau = chi) : tau_"decl" "/" eps \
    "also" Gamma' = Gamma\, (X mapsto tau_"decl")
)
$
$
judge(
    "T-Inferred-Var-Decl",
    hastype chi : tau "/" eps quad tau,
    hastype ("var" X : tau = chi) : tau "/" eps \
    "also" Gamma' = Gamma\, (X mapsto tau)
)
$
$
judge(
    "T-Var",
    X : tau in Gamma,
    hastype X : tau "/" emptyset
)
$
$
judge(
    "T-Assign",
    Gamma follows X : tau_"var" quad chi : tau "/" eps quad tau equiv tau_"var",
    hastype (X = chi) : tau "/" eps
)
$

== Effect manipulation

$
judge(
    "T-Handler",
    Sigma follows E = {"op"_1 (tau_1_1, ..., tau_1_m_1) -> tau_1_"ret" "/" eps_1, ...,
        "op"_k (tau_k_1, ..., tau_k_m_k) -> tau_k_"ret" "/" eps_k} \
    forall i in 1...k: h_i = ("op"_i (A_i_1, ..., A_i_m_i) = chi_(h i)) quad
        Gamma'_i\;Delta\;Sigma follows chi_(h i) : tau_"out" "/" eps_(h i) \
    "where" Gamma'_i = (Gamma, A_i_1 : tau_i_1, ..., A_i_m_i : tau_i_m_i,
        "resume" : ((tau_i_"ret") -> tau_"out" "/" (eps_"in" union eps_"on handle"))) \
    h_"return" = (-> X = chi_"return") quad
        (Gamma, X : tau_"in")\; Delta\; Sigma follows chi_"return" : tau_"out" "/" eps_"ret" \
    eps_"ret" union union.big_(i=1)^k eps_(h i) subset.eq eps_"on handle",
    ///
    hastype "on" E { h_1 space ... space h_k space h_"return" } :
        ([E, tau_"in" "/" eps_"in"] -> tau_"out" "/" eps_"on handle") "/" emptyset
)
$
$
judge(
    "T-Handle",
    hastype chi_"handler" : ([E, tau_"in" "/" eps_"in") -> tau_"out" "/" eps_"on handle") "/" eps_"handler" \
    hastype chi_"eff" : tau_"res" "/" eps_"eff" quad
    tau_"res" equiv tau_"in" quad
    eps_"eff" subset.eq eps_"in",
    hastype "with" chi_"handler" space chi_"eff" : tau_"out" "/" (eps_"eff" backslash {E}) union eps_"handler" union eps_"on handle"
)
$

$
judge(
    "T-Do",
    Sigma follows E."op" : (tau_1, ..., tau_n) -> tau_"res" "/" eps_"eff" \
    hastype (chi_A_1, ..., chi_A_n) : (tau_A_1, ..., tau_A_n) "/" eps_"args" quad
    (tau_A_1, ..., tau_A_n) equiv (tau_1, ..., tau_n),
    hastype "do" E."op"( chi_A_1, ..., chi_A_n ) : tau_"res" "/" eps_"eff" union eps_"args" union {E}
)
$

= Subtyping relations

For the purposes of subtyping relations definitions, $s$ and $tau$ both denote types.

== Base axiomatic

$
judge(
    "Sub-Refl",
    forall tau,
    tau <: tau
)
$
$
judge(
    "Sub-Trans",
    tau_1 <: tau_2 quad tau_2 <: tau_3,
    tau_1 <: tau_3
)
$
$
judge(
    "Sub-Bot",
    forall tau,
    "Bot" <: tau
)
$

== Value subtyping

$
judge(
    "Sub-Fn",
    forall i in 1...n: s_i <: tau_i quad
    eps_1 subset.eq eps_2 quad s_r <: tau_r,
    ((tau_1, ..., tau_n) -> s_r "/" eps_1) <: ((s_1, ..., s_n) -> tau_r "/" eps_2)
)
$
$
judge(
    "Sub-Handler",
    "",
    ""
)
$
$
judge(
    "Sub-Tuple",
    forall i in 1...n: s_i <: tau_i,
    (s_1,...,s_n) <: (tau_1,...tau_n)
)
$
$
judge(
    "Sub-Union",
    forall i in 1...n: s_i <: tau,
    (s_1 | ... | s_n) <: tau
)
$
$
judge(
    "Sub-Union-Single",
    exists tau_i in {tau_1, ..., tau_n}: s <: tau_i,
    s <: (tau_1 | ... | tau_n)
)
$

= Equivalence relations

== Base axiomatic

$
judge(
    "Eqv-Refl",
    forall tau,
    tau equiv tau
)
$
$
judge(
    "Eqv-Symm",
    tau_1 equiv tau_2,
    tau_2 equiv tau_1
)
$
$
judge(
    "Eqv-Trans",
    tau_1 equiv tau_2 quad tau_2 equiv tau_3,
    tau_1 equiv tau_3
)
$


== Type equivalence

$
judge(
    "Eqv-Union",
    {tau_A_1, ..., tau_A_n} = {tau_B_1, ..., tau_B_m},
    (tau_A_1 | ... | tau_A_n) equiv (tau_B_1 | ... | tau_B_n)
)
$
$
judge(
    "Eqv-Tuple",
    forall i in 1...n: tau_A_i equiv tau_B_i quad eps_A = eps_B,
    (tau_A_1, ..., tau_A_n) equiv (tau_B_1, ..., tau_B_n)
)
$

= Operational semantics

To be defined at some point later.

= Notes


