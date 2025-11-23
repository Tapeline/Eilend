from tests.parser.conftest import call_parser, read_test


def test_table(snapshot):
    nodes = call_parser(read_test("parser/table.elnd"))
    assert nodes == snapshot


def test_calls(snapshot):
    nodes = call_parser(read_test("parser/calls.elnd"))
    assert nodes == snapshot


def test_compare(snapshot):
    nodes = call_parser(read_test("parser/compare.elnd"))
    assert nodes == snapshot


def test_indexing(snapshot):
    nodes = call_parser(read_test("parser/indexing.elnd"))
    assert nodes == snapshot


def test_lambda_defs(snapshot):
    nodes = call_parser(read_test("parser/lambda_defs.elnd"))
    assert nodes == snapshot


def test_logical(snapshot):
    nodes = call_parser(read_test("parser/logical.elnd"))
    assert nodes == snapshot


def test_unary(snapshot):
    nodes = call_parser(read_test("parser/unary.elnd"))
    assert nodes == snapshot
