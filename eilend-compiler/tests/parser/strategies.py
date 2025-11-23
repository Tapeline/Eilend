from hypothesis import strategies, assume


@strategies.composite
def valid_bool_literal(draw):
    return draw(strategies.from_regex(
        r"true|false",
        fullmatch=True
    ))
