#!/usr/bin/env python3
"""Measure Alumite's 26.3 class cycles after a Gradle build."""
import re
import subprocess
from collections import defaultdict
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
PACKAGE = "cc.fascinated.fascinatedutils"
GAME = re.compile(r"\b(?:net\.(?:minecraft|fabricmc)|com\.mojang|org\.(?:lwjgl|spongepowered))\.")
DECLARATION = re.compile(r"(?m)^\s*(package|import)\s+(?:static\s+)?([\w.*]+)\s*;")
NON_CODE = re.compile(r'//[^\n]*|/\*.*?\*/|""".*?"""|"(?:\\.|[^"\\])*"|\'(?:\\.|[^\'\\])*\'', re.S)


def top_level(class_name):
    return class_name.split("$", 1)[0]


def compiled_graph(class_dirs):
    graph = {
        top_level(".".join(path.relative_to(classes).with_suffix("").parts)): set()
        for classes in class_dirs
        for path in classes.rglob("*.class")
        if path.name != "package-info.class"
    }
    result = subprocess.run(
        ["jdeps", "-verbose:class", "-filter:none", *class_dirs],
        check=True, capture_output=True, text=True,
    )
    for source, target in re.findall(r"(?m)^\s+(\S+)\s+->\s+(\S+)", result.stdout):
        source, target = top_level(source), top_level(target)
        if source in graph and target in graph and source != target:
            graph[source].add(target)
    return graph


def scan_sources(graph, source_dirs):
    packages = defaultdict(dict)
    for name in graph:
        package, _, simple = name.rpartition(".")
        packages[package][simple] = name

    for directory in source_dirs:
        for path in sorted(directory.rglob("*.java")):
            code = NON_CODE.sub(" ", path.read_text(encoding="utf-8"))
            declarations = DECLARATION.findall(code)
            package = next((name for kind, name in declarations if kind == "package"), "")
            source = f"{package}.{path.stem}"
            if source not in graph:
                continue
            if GAME.search(code):
                yield path.relative_to(ROOT)
            body = DECLARATION.sub(" ", code)
            tokens = set(re.findall(r"\b\w+\b", body))
            # Imports and same-package type names recover references to inlined constants.
            dependencies = set()
            visible = dict(packages[package])
            imports = (name for kind, name in declarations if kind == "import")
            qualified = re.findall(rf"\b{re.escape(PACKAGE)}(?:\.\w+)+", body)
            for name in [*imports, *qualified]:
                if name.endswith(".*"):
                    visible.update(packages[name[:-2]])
                while name:
                    if name in graph:
                        dependencies.add(name)
                        visible[name.rsplit(".", 1)[-1]] = name
                        break
                    name = name.rpartition(".")[0]
            dependencies.update(visible[token] for token in tokens & visible.keys())
            graph[source].update(dependencies - {source})


def largest_component(graph):
    indices = {}
    low = {}
    stack = []
    active = set()
    largest = []

    def visit(node):
        nonlocal largest
        indices[node] = low[node] = len(indices)
        stack.append(node)
        active.add(node)
        for target in sorted(graph[node]):
            if target not in indices:
                visit(target)
                low[node] = min(low[node], low[target])
            elif target in active:
                low[node] = min(low[node], indices[target])
        if low[node] == indices[node]:
            component = []
            while True:
                member = stack.pop()
                active.remove(member)
                component.append(member)
                if member == node:
                    break
            if len(component) > len(largest):
                largest = component

    for node in sorted(graph):
        if node not in indices:
            visit(node)
    return sorted(largest)


def main():
    projects = [ROOT / "core", ROOT / "versions/26.3"]
    class_dirs = [project / "build/classes/java/main" for project in projects]
    if not all(any(directory.rglob("*.class")) for directory in class_dirs):
        raise SystemExit("Build core and 26.3 first with sh ./gradlew classes.")
    graph = compiled_graph(class_dirs)
    source_dirs = [project / "src/main/java" for project in projects]
    source_dirs.append(ROOT / "common/src/main/java")
    source_dirs.extend(sorted((ROOT / "versions").glob("*/src/main/java")))
    game_sources = sorted(set(scan_sources(graph, source_dirs)))
    component = largest_component(graph)
    print(f"Largest strongly connected component: {len(component)} classes")
    print(*component, sep="\n")
    print(f"Source files naming game packages: {len(game_sources)}")
    print(*game_sources, sep="\n")


if __name__ == "__main__":
    main()
