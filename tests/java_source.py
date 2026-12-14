"""Extract an indented block from the Java sources used in JVM harnesses."""


def java_block(source, signature, after=""):
    start = source.index(signature, source.index(after))
    line = source[source.rfind("\n", 0, start) + 1:start]
    indent = line[:len(line) - len(line.lstrip())]
    end = source.index("\n" + indent + "}", source.index("{", start))
    return source[start:end + len(indent) + 2]
