from tests.parser.conftest import call_parser, read_test


def test_assignment(snapshot):
    nodes = call_parser(read_test("parser/assignment.elnd"))
    assert nodes == snapshot


def test_for(snapshot):
    nodes = call_parser(read_test("parser/for.elnd"))
    assert nodes == snapshot


def test_function(snapshot):
    nodes = call_parser(read_test("parser/function.elnd"))
    assert nodes == snapshot


def test_if(snapshot):
    nodes = call_parser(read_test("parser/if.elnd"))
    assert nodes == snapshot


def test_instructions(snapshot):
    nodes = call_parser(read_test("parser/instructions.elnd"))
    assert nodes == snapshot


def test_repeat(snapshot):
    nodes = call_parser(read_test("parser/repeat.elnd"))
    assert nodes == snapshot


def test_while(snapshot):
    nodes = call_parser(read_test("parser/while.elnd"))
    assert nodes == snapshot
