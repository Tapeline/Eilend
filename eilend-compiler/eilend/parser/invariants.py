from eilend.parser.exceptions import InconsistentTableError
from eilend.parser.nodes.base import Node, ExprNode
from eilend.parser.nodes.expression import VarNode, FieldAccessNode, IndexNode


def can_be_an_assign_target(node: Node) -> bool:
    return isinstance(node, VarNode | FieldAccessNode | IndexNode)


def check_table_is_inconsistent(
    table_data: list[tuple[ExprNode | None, ExprNode]]
) -> int | None:
    if not table_data:
        return None
    [first_key, _], *other_table = table_data
    i = 1
    table_is_positional = first_key is None
    for key, value in other_table:
        if key is not None and table_is_positional:
            return i
        i += 1
    return None
