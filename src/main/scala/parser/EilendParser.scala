package dev.tapeline.eilend
package parser

import lexer.Token
import lexer.Token.*
import parser.Parser

def pFnDef: Parser[FnDef] =
  kw("fn").produces("function def", defTok => for
    id <- tok[ID]
    args <- pArgDefs
    _ <- tok[ARROW]
    ret <- pTyExpr
    _ <- tok[SLASH]
    eff <- pEffTyExpr
    _ <- tok[ASSIGN]
    body <- pExpr
  yield FnDef(defTok.pos, id.id, args, ret, eff, body))

def pTyExpr: Parser[TyExpr] =
  "type expression" rule:
    pTyUnion <|> pTyPrim

def pTyUnion: Parser[TyExpr.Union] =
  twoOrMoreSeparatedBy[TyExpr, PIPE](pTyPrim, tok[PIPE])
    .map(exprs => TyExpr.Union(exprs(0).pos, exprs))

def pTyPrim: Parser[TyExpr] =
  pTyTuple <|> pTyName <|> pTyEmpty

def pTyEmpty: Parser[TyExpr] =
  tok[MINUS]
    .map(tok => TyExpr.Empty(tok.pos))

def pTyTuple: Parser[TyExpr.Tuple] =
  for
    _ <- tok[LPAR]
    exprs <- twoOrMoreSeparatedBy[TyExpr, COMMA](pTyExpr, tok[COMMA])
    _ <- tok[RPAR]
  yield TyExpr.Tuple(exprs(0).pos, exprs)

def pTyFn: Parser[TyExpr.Fn] =
  for
    arg <- pTyTuple <|> pTyName
    _ <- tok[ARROW]
    ret <- pTyExpr
    _ <- tok[SLASH]
    eff <- pEffTyExpr
  yield TyExpr.Fn(
    arg.pos,
    arg match
      case tuple: TyExpr.Tuple => tuple.items
      case anyOther => Array(anyOther),
    ret,
    eff
  )

def pTyName: Parser[TyExpr.Id] =
  tok[ID]
    .map(tok => TyExpr.Id(tok.pos, tok.id))

def pTyDef: Parser[TyDef] =
  kw("type").produces("type def", kwTok => for
    name <- tok[ID]
    _ <- tok[ASSIGN]
    ty <- pTyExpr
  yield TyDef(kwTok.pos, name.id, ty))

def pEffTyExpr: Parser[EffTyExpr] =
  "effect row" rule:
    pEffTyEmpty <|> pEffTyRow <|> pEffTyName

def pEffTyEmpty: Parser[EffTyExpr.Empty] =
  tok[MINUS].map(tok => EffTyExpr.Empty(tok.pos))

def pEffTyRow: Parser[EffTyExpr] =
  (tok[LBRACE] -/> oneOrMoreSeparatedBy[EffTyExpr.Id, COMMA](pEffTyName, tok[COMMA]) </- tok[RBRACE])
    .map(effTys => EffTyExpr.Row(effTys(0).pos, effTys))

def pEffTyName: Parser[EffTyExpr.Id] =
  tok[ID]
    .map(tok => EffTyExpr.Id(tok.pos, tok.id))

def pEffDef: Parser[EffDef] =
  kw("effect").produces("effect def", defTok => for
    id <- tok[ID]
    _ <- tok[ASSIGN]
    ops <- oneOrMoreSeparatedBy[OpDef, PIPE](pOpDef, tok[PIPE])
  yield EffDef(defTok.pos, id.id, ops))

def pOpDef: Parser[OpDef] =
  kw("op").produces("op def", defTok => for
    id <- tok[ID]
    args <- pArgDefs
    _ <- tok[ARROW]
    ret <- pTyExpr
    _ <- tok[SLASH]
    eff <- pEffTyExpr
  yield OpDef(defTok.pos, id.id, args, ret, eff))

def pArgDefs: Parser[Array[ArgDef]] =
  tok[LPAR] -/> zeroOrMoreSeparatedBy[ArgDef, COMMA](pArgDef, tok[COMMA]) </- tok[RPAR]

def pArgDef: Parser[ArgDef] =
  "argument def" rule:
    for
      name <- tok[ID]
      _ <- tok[COLON]
      ty <- pTyExpr
    yield ArgDef(name.pos, name.id, ty)

def pExpr: Parser[Expr] =
  pSeq <|> pIf <|> pWhile <|> pAssign <|> pEquality

def pSeq: Parser[Expr.Seq] =
  for
    beginTok <- tok[LBRACE]
    seq <- zeroOrMore[Expr](pExpr <|> pVarDecl)
    _ <- tok[RBRACE]
  yield Expr.Seq(beginTok.pos, seq)

def pVarDecl: Parser[Expr.VarDecl | Expr.InferringVarDecl] =
  kw("var").produces("var decl", declTok => for
    id <- tok[ID]
    ty <- tok[COLON] -/> pTyExpr <|? None
    _ <- tok[ASSIGN]
    expr <- pExpr
  yield ty match
    case None => Expr.InferringVarDecl(declTok.pos, id.id, expr)
    case some: TyExpr => Expr.VarDecl(declTok.pos, id.id, some, expr))

def pWhile: Parser[Expr.While] =
  kw("while").produces("while loop", whileTok => for
    cond <- pExpr
    body <- pExpr
  yield Expr.While(whileTok.pos, cond, body))

def pIf: Parser[Expr.If] =
  kw("if").produces("if-then-else", ifTok => for
    cond <- pExpr
    _ <- kw("then")
    thenBranch <- pExpr
    _ <- kw("else")
    elseBranch <- pExpr
  yield Expr.If(ifTok.pos, cond, thenBranch, elseBranch))

def pAssign: Parser[Expr.Assign] =
  for
    target <- tok[ID]
    tok <- tok[ASSIGN]
    expr <- pEquality
  yield Expr.Assign(tok.pos, target.id, expr)

def pEquality: Parser[Expr] =
  (pComparison -+> zeroOrMore[(EQ | NEQ, Expr)]((tok[NEQ] <|> tok[EQ]) -+> pComparison))
    .map {
      case (lhs, other) => other.foldLeft(lhs) {
        case (acc, (op: EQ, rhs)) => Expr.Binary(op.pos, BinOp.EQ, acc, rhs)
        case (acc, (op: NEQ, rhs)) => Expr.Binary(op.pos, BinOp.NEQ, acc, rhs)
      }
    }

def pComparison: Parser[Expr] =
  (pTerm -+> zeroOrMore[(GT | GTE | LT | LTE, Expr)]((tok[GT] <|> tok[GTE] <|> tok[LT] <|> tok[LTE]) -+> pTerm))
    .map {
      case (lhs, other) => other.foldLeft(lhs) {
        case (acc, (op: GT, rhs)) => Expr.Binary(op.pos, BinOp.GT, acc, rhs)
        case (acc, (op: GTE, rhs)) => Expr.Binary(op.pos, BinOp.GTE, acc, rhs)
        case (acc, (op: LT, rhs)) => Expr.Binary(op.pos, BinOp.LT, acc, rhs)
        case (acc, (op: LTE, rhs)) => Expr.Binary(op.pos, BinOp.LTE, acc, rhs)
      }
    }

def pTerm: Parser[Expr] =
  (pFactor -+> zeroOrMore[(PLUS | MINUS, Expr)]((tok[PLUS] <|> tok[MINUS]) -+> pFactor))
    .map {
      case (lhs, other) => other.foldLeft(lhs) {
        case (acc, (op: PLUS, rhs)) => Expr.Binary(op.pos, BinOp.ADD, acc, rhs)
        case (acc, (op: MINUS, rhs)) => Expr.Binary(op.pos, BinOp.SUB, acc, rhs)
      }
    }

def pFactor: Parser[Expr] =
  (pUnary -+> zeroOrMore[(STAR | SLASH, Expr)]((tok[STAR] <|> tok[SLASH]) -+> pUnary))
    .map {
      case (lhs, other) => other.foldLeft(lhs) {
        case (acc, (op: STAR, rhs)) => Expr.Binary(op.pos, BinOp.MUL, acc, rhs)
        case (acc, (op: SLASH, rhs)) => Expr.Binary(op.pos, BinOp.DIV, acc, rhs)
      }
    }

lazy val pUnary: Parser[Expr] =
  defer(pUnaryNegation <|> pUnaryNot <|> pCall)

def pUnaryNegation: Parser[Expr.Unary] =
  for
    op <- tok[MINUS]
    expr <- pUnary
  yield Expr.Unary(op.pos, UnOp.NEGATE, expr)

def pUnaryNot: Parser[Expr.Unary] =
  for
    op <- tok[BANG]
    expr <- pUnary
  yield Expr.Unary(op.pos, UnOp.NOT, expr)

def pCall: Parser[Expr] =
  (
    for
      callee <- pPrimary
      args <- pTuple
    yield Expr.Call(callee.pos, callee, args.items)
    ) <|> pPrimary

def pPrimary: Parser[Expr] =
  pParenthesised <|> pTuple <|> pDo <|> pBool <|> pInt <|> pFloat <|> pStr <|> pUnit <|> pHandlerDecl <|> pHandle <|> pName

def pDo: Parser[Expr.Do] =
  kw("do").produces("effect performance", doTok => for
    eff <- tok[ID]
    _ <- tok[DOT]
    op <- tok[ID]
    args <- pTuple
  yield Expr.Do(doTok.pos, eff.id, op.id, args.items))

def pHandlerDecl: Parser[Expr.HandlerDecl] =
  kw("on").produces("handler declaration", declTok => for
    effName <- tok[ID]
    _ <- tok[ARROW]
    inTyExpr <- pTyExpr
    _ <- tok[SLASH]
    inEffExpr <- pEffTyExpr
    _ <- tok[LBRACE]
    opHandlers <- zeroOrMore[OpHandlerDecl](pOpHandlerDecl)
    retHandler <- pRetHandlerDecl
    _ <- tok[RBRACE]
  yield Expr.HandlerDecl(declTok.pos, effName.id, inTyExpr, inEffExpr, opHandlers, retHandler))

def pOpHandlerDecl: Parser[OpHandlerDecl] =
  for
    opName <- tok[ID]
    args <- (tok[LPAR] -/> zeroOrMoreSeparatedBy[Expr.Id, COMMA](pName, tok[COMMA]) </- tok[RPAR])
    _ <- tok[ASSIGN]
    body <- pExpr
  yield OpHandlerDecl(opName.pos, opName.id, args.collect(_.id), body)

def pRetHandlerDecl: Parser[RetHandlerDecl] =
  for
    declTok <- tok[ARROW]
    id <- tok[ID]
    _ <- tok[ASSIGN]
    body <- pExpr
  yield RetHandlerDecl(declTok.pos, id.id, body)

def pParenthesised: Parser[Expr] =
  tok[LPAR] -/> pExpr </- tok[RPAR]

def pHandle: Parser[Expr.Handle] =
  kw("with").produces("effect handling", handleTok => for
    handlerExpr <- pExpr
    compExpr <- pExpr
  yield Expr.Handle(handleTok.pos, handlerExpr, compExpr))

def pTuple: Parser[Expr.Tuple] =
  for
    beginTok <- tok[LPAR]
    items <- zeroOrMoreSeparatedBy[Expr, COMMA](pExpr, tok[COMMA])
    _ <- tok[RPAR]
  yield Expr.Tuple(beginTok.pos, items)

def pUnit: Parser[Expr.UnitV] =
  kw("unit")
    .map(tok => Expr.UnitV(tok.pos))

def pBool: Parser[Expr.BoolV] =
  tok[BOOL]
    .map(tok => Expr.BoolV(tok.pos, tok.value))

def pInt: Parser[Expr.IntV] =
  tok[INT]
    .map(tok => Expr.IntV(tok.pos, tok.value))

def pFloat: Parser[Expr.FloatV] =
  tok[FLOAT]
    .map(tok => Expr.FloatV(tok.pos, tok.value))

def pStr: Parser[Expr.StrV] =
  tok[STRING]
    .map(tok => Expr.StrV(tok.pos, tok.value))

def pName: Parser[Expr.Id] =
  tok[ID]
    .map(tok => Expr.Id(tok.pos, tok.id))

def pProgramDef: Parser[ProgramDef] =
  zeroOrMore[FnDef | TyDef | EffDef](pFnDef <|> pTyDef <|> pEffDef)
    .map(defs => ProgramDef(
      defs.collect { case d: FnDef => d },
      defs.collect { case d: TyDef => d },
      defs.collect { case d: EffDef => d }
    ))

def runParser(tokens: Array[Token]): Either[ParserError, ProgramDef] =
  pProgramDef.parse(OffsetSource(tokens, 0)) match
    case ParseResult.Success(result, newSrc) => Right(result)
    case ParseResult.Failure(message, pos, trace, committed) => Left(ParserError(pos, message, trace, committed))
