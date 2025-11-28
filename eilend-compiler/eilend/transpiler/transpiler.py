import textwrap

from eilend.parser.nodes.base import ExprNode, Node
from eilend.parser.nodes.control import (
    BreakNode, ForEachNode,
    ForNode,
    IfNode,
    RepeatUntilNode,
    ReturnNode, WhileNode,
)
from eilend.parser.nodes.expression import (
    BinOp,
    BinOpNode,
    CallNode,
    FieldAccessNode,
    IndexNode,
    LambdaNode,
    LiteralFloat,
    LiteralInt,
    LiteralNil,
    LiteralStr,
    MethCallNode,
    TableNode, UnOp,
    UnOpNode,
    VarNode,
)
from eilend.parser.nodes.stmt import (
    AssignNode,
    BlockNode, FuncDefNode,
    LocalAssignNode,
    LocalDefNode, LocalFuncDefNode,
)


class Transpiler:
    def __init__(self, nodes: list[Node]) -> None:
        self.nodes = nodes

    def transpile(self) -> str:
        return "\n".join(map(self.visit, self.nodes))

    def visit(self, node: Node) -> str:
        meth = f"_visit_{type(node).__name__}"
        if not hasattr(self, meth):
            raise NotImplementedError(
                f"Visitor not implemented for {type(node).__name__}"
            )
        return getattr(self, meth)(node)

    def _visit_LiteralNil(self, node: LiteralNil) -> str:
        return "nil"

    def _visit_LiteralInt(self, node: LiteralInt) -> str:
        return str(node.value)

    def _visit_LiteralFloat(self, node: LiteralFloat) -> str:
        return str(node.value)

    def _visit_LiteralStr(self, node: LiteralStr) -> str:
        return repr(node.value)

    def _visit_VarNode(self, node: VarNode) -> str:
        return node.name

    def _visit_LambdaNode(self, node: LambdaNode) -> str:
        return (
            "function (" + ", ".join(node.args) + ")\n" +
            textwrap.indent(self.visit(node.body), "  ") + "\nend"
        )

    def _visit_FieldAccessNode(self, node: FieldAccessNode) -> str:
        return f"{self.visit(node.parent)}.{node.field}"

    def _visit_IndexNode(self, node: IndexNode) -> str:
        return f"{self.visit(node.parent)}[{self.visit(node.index)}]"

    def _visit_MethCallNode(self, node: MethCallNode) -> str:
        return (
            f"{self.visit(node.callee)}:{node.method}(" +
            ", ".join(map(self.visit, node.args)) + ")"
        )

    def _visit_CallNode(self, node: CallNode) -> str:
        return (
            f"{self.visit(node.callee)}(" +
            ", ".join(map(self.visit, node.args)) + ")"
        )

    def _visit_UnOpNode(self, node: UnOpNode) -> str:
        op_str = {
            UnOp.LEN: "#",
            UnOp.NOT: "not",
            UnOp.NEG: "-",
        }[node.op]
        return f"{op_str}({self.visit(node.expr)})"

    def _visit_BinOpNode(self, node: BinOpNode) -> str:
        op_str = {
            BinOp.ADD: "+",
            BinOp.SUB: "-",
            BinOp.MUL: "*",
            BinOp.DIV: "/",
            BinOp.MOD: "%",
            BinOp.LESS: "<",
            BinOp.LESS_EQ: "<=",
            BinOp.GREATER: ">",
            BinOp.GREATER_EQ: ">=",
            BinOp.EQ: "==",
            BinOp.NEQ: "~=",
            BinOp.AND: "and",
            BinOp.OR: "or",
        }[node.op]
        return f"({self.visit(node.l)}){op_str}({self.visit(node.r)})"

    def _visit_TableNode(self, node: TableNode) -> str:
        return (
            "{\n" + textwrap.indent(
                ",\n".join(map(
                    lambda pair: self._visit_table_field(*pair), node.pairs
                )),
                prefix="  "
            ) + "\n}"
        )

    def _visit_table_field(
        self, key: ExprNode | None, value: ExprNode
    ) -> str:
        if not key:
            return self.visit(value)
        else:
            return f"[{self.visit(key)}] = {self.visit(value)}"

    def _visit_IfNode(self, node: IfNode) -> str:
        src = f"if {self.visit(node.condition)} then\n"
        src += textwrap.indent(self.visit(node.if_body), prefix="  ")
        for clause in node.else_if:
            src += f"\nelseif {self.visit(clause.condition)} then\n"
            src += textwrap.indent(self.visit(clause.body), prefix="  ")
        if node.else_body:
            src += "\nelse\n"
            src += textwrap.indent(self.visit(node.else_body), prefix="  ")
        src += "\nend"
        return src

    def _visit_WhileNode(self, node: WhileNode) -> str:
        return (
            f"while {self.visit(node.condition)} do\n" +
            textwrap.indent(self.visit(node.body), prefix="  ") +
            "\nend"
        )

    def _visit_ForNode(self, node: ForNode) -> str:
        for_range = f"{self.visit(node.start)}, {self.visit(node.end)}"
        if node.step:
            for_range += f", {self.visit(node.step)}"
        return (
            f"for {node.var} = {for_range} do\n" +
            textwrap.indent(self.visit(node.body), prefix="  ") +
            "\nend"
        )

    def _visit_ForEachNode(self, node: ForEachNode) -> str:
        var_list = ", ".join(node.vars)
        return (
            f"for {var_list} in {self.visit(node.collection)} do\n" +
            textwrap.indent(self.visit(node.body), prefix="  ") +
            "\nend"
        )

    def _visit_RepeatUntilNode(self, node: RepeatUntilNode) -> str:
        return (
            f"repeat\n" +
            textwrap.indent(self.visit(node.body), prefix="  ") +
            f"\nuntil {self.visit(node.condition)}"
        )

    def _visit_ReturnNode(self, node: ReturnNode) -> str:
        return f"return {self.visit(node.expr) if node.expr else 'nil'}"

    def _visit_BreakNode(self, node: BreakNode) -> str:
        return "break"

    def _visit_FuncDefNode(self, node: FuncDefNode) -> str:
        args = ", ".join(node.args)
        return (
            f"function {node.qualname.joined}({args})\n" +
            textwrap.indent(self.visit(node.body), prefix="  ") +
            "\nend"
        )

    def _visit_LocalFuncDefNode(self, node: LocalFuncDefNode) -> str:
        args = ", ".join(node.args)
        return (
            f"local function {node.name}({args})\n" +
            textwrap.indent(self.visit(node.body), prefix="  ") +
            "\nend"
        )

    def _visit_AssignNode(self, node: AssignNode) -> str:
        targets, sources = zip(*node.assigns)
        return (
            ", ".join(self.visit(target) for target in targets) +
            " = " +
            ", ".join(self.visit(source) for source in sources)
        )

    def _visit_LocalAssignNode(self, node: LocalAssignNode) -> str:
        targets, sources = zip(*node.assigns)
        return (
            "local " +
            ", ".join(targets) +
            " = " +
            ", ".join(self.visit(source) for source in sources)
        )

    def _visit_LocalDefNode(self, node: LocalDefNode) -> str:
        return "local " + ", ".join(node.names)

    def _visit_BlockNode(self, node: BlockNode) -> str:
        return "\n".join(self.visit(child) for child in node.nodes)
