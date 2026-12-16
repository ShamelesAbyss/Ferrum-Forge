#!/usr/bin/env python3
"""Check repository-owned Academy snippets. Never use this to run learner input."""
from argparse import ArgumentParser
from collections import Counter
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
import tempfile
import textwrap

ROOT = Path(__file__).resolve().parents[1]
LESSONS = ROOT / 'docs/curriculum/lessons.json'
LEDGER = ROOT / 'docs/curriculum/verification.json'
EDITION = '2024'
PINNED = re.search(r'^channel\s*=\s*"([^"]+)"',
                   (ROOT / 'rust-toolchain.toml').read_text(encoding='utf-8'), re.M)[1]


def verify_bellatrix_walkthrough(rustc: str, env: dict) -> None:
    source_file = ROOT / ('app/src/main/java/com/shamelessabyss/ferrumforge/data/'
                          'BellatrixWalkthrough.kt')
    snippets = re.findall(r'"""(.*?)"""\.trimIndent\(\)',
                          source_file.read_text(encoding='utf-8'), flags=re.S)
    if len(snippets) != 2:
        raise ValueError('Expected exactly two Bellatrix E0382 display examples')
    with tempfile.TemporaryDirectory(prefix='bellatrix-e0382-') as tmp:
        work = Path(tmp)
        source = work / 'main.rs'
        binary = work / 'example'
        broken, fixed = (textwrap.dedent(code).strip() + '\n' for code in snippets)
        source.write_text(broken, encoding='utf-8')
        args = [rustc, f'--edition={EDITION}', '--error-format=json', str(source), '-o', str(binary)]
        result = subprocess.run(args, cwd=tmp, env=env, capture_output=True, text=True, timeout=20)
        errors = (json.loads(line) for line in result.stderr.splitlines())
        if result.returncode == 0 or not any(
            (error.get('code') or {}).get('code') == 'E0382' for error in errors
        ):
            raise ValueError(f'Bellatrix example must fail with E0382: {result.stderr}')
        source.write_text(fixed, encoding='utf-8')
        invoke(args, work, env)
        output = invoke([str(binary)], work, env)
        if output != 'forge\nforge\n':
            raise ValueError(f'Bellatrix solution returned unexpected stdout: {output!r}')
    print('Bellatrix: exact E0382 example and working repair checked with rustc')


def unique_object(pairs):
    result = {}
    for key, value in pairs:
        if key in result:
            raise ValueError(f'duplicate JSON key: {key}')
        result[key] = value
    return result


def load(path):
    return json.loads(path.read_text(encoding='utf-8'), object_pairs_hook=unique_object)


def inventory():
    lessons = load(LESSONS)
    ledger = load(LEDGER)
    ids = [row['id'] for row in lessons]
    if len(ids) != len(set(ids)) or set(ids) != ledger.keys():
        raise ValueError('duplicate lesson ID or missing/extra verification record')
    for row in lessons:
        options = row['quizOptions']
        if (len(options) < 2 or len(set(options)) != len(options) or
            any(not choice.strip() for choice in options) or
            type(row['correctOption']) is not int or
            not 0 <= row['correctOption'] < len(options)):
            raise ValueError(f'{row["id"]}: invalid quiz choice data')
    return lessons, ledger


def invoke(argv, cwd, env):
    result = subprocess.run(argv, cwd=cwd, env=env, capture_output=True,
                            text=True, timeout=20, errors='replace')
    if result.returncode:
        # rustdoc and Cargo test harness diagnostics can appear on stdout.
        raise RuntimeError(f'{argv[0]} exited {result.returncode}: {result.stderr}{result.stdout}')
    return result.stdout


def check(row, contract, work, rustc, cargo, env):
    code = row['example']
    mode = contract['kind']
    exe = work / ('lesson.exe' if os.name == 'nt' else 'lesson')
    source = work / 'lesson.rs'
    native = [rustc, '--edition=' + EDITION, '--crate-name=ferrum_lesson']
    if mode == 'dependency':
        # An explicitly mixed TOML/source fragment with an unlocked dependency.
        if 'serde' not in code or '[dependencies]' not in code:
            raise ValueError('expected documented serde declaration')
        return 'dependency: inventory only (not compiled)'
    if mode in {'cargo', 'integration', 'doctest', 'profile'}:
        (work / 'src').mkdir()
        manifest = '[package]\nname = "ferrum_forge"\nversion = "0.1.0"\nedition = "2024"\n'
        if mode == 'cargo':
            manifest, code = code.removeprefix('# Cargo.toml\n').split('# src/main.rs\n', 1)
            (work / 'src/main.rs').write_text(code, encoding='utf-8')
        elif mode == 'profile':
            code, profile = code.split('# Cargo.toml\n', 1)
            manifest += '\n' + profile
            (work / 'src/main.rs').write_text(code, encoding='utf-8')
        else:
            if mode == 'integration':
                code, test = code.removeprefix('// src/lib.rs\n').split('// tests/public_api.rs\n', 1)
                (work / 'tests').mkdir()
                (work / 'tests/public_api.rs').write_text(test, encoding='utf-8')
            else:
                code = code.replace('my_library::', 'ferrum_forge::')
            (work / 'src/lib.rs').write_text(code, encoding='utf-8')
        (work / 'Cargo.toml').write_text(manifest, encoding='utf-8')
        invoke([cargo, 'test', '--offline'], work, env)
        if mode == 'cargo' and invoke([cargo, 'run', '--offline', '--quiet'], work, env) != 'Hello\n':
            raise ValueError('Cargo binary output mismatch')
        if mode == 'profile' and invoke([cargo, 'run', '--release', '--offline', '--quiet'], work, env) != 'Hello from the selected Cargo profile\n':
            raise ValueError('release profile output mismatch')
        return f'{mode}: offline Cargo tests passed'
    if mode == 'modules':
        code, module = code.removeprefix('// src/main.rs\n').split('// src/garden.rs\n', 1)
        (work / 'garden.rs').write_text(module, encoding='utf-8')
    if mode in {'statements', 'environment'}:
        code = 'fn main() {\n' + code + '\n}\n'
    source.write_text(code, encoding='utf-8')
    if mode in {'library', 'foreign-link'}:
        invoke(native + ['--crate-type=lib', '--emit=metadata', str(source)], work, env)
        return f'{mode}: compile only'
    if mode not in {'program', 'statements', 'modules', 'test', 'unsafe', 'timing', 'environment', 'arguments'}:
        raise ValueError(f'unknown verification mode {mode!r}')
    if mode == 'test':
        native.append('--test')
    invoke(native + [str(source), '-o', str(exe)], work, env)
    args = ['specimen.txt'] if mode == 'arguments' else []
    actual = invoke([str(exe), *args], work, env)
    expected = dict(arguments='Reading specimen.txt\n',
                    environment='Service credential is not configured.\n').get(mode, contract.get('stdout'))
    if mode == 'timing' and not re.fullmatch(r'sum=100000, elapsed=.+\n', actual):
        raise ValueError('timing lesson arithmetic produced unexpected output')
    if expected is not None and actual != expected:
        raise ValueError(f'expected stdout {expected!r}, got {actual!r}')
    return f'{mode}: ' + ('compiled and output checked' if expected is not None or mode == 'timing'
                          else 'compiled and exited successfully')


def verify_ownership_observatory(rustc: str, env: dict) -> None:
    # Extract the exact statements shown to learners rather than checking copies.
    ui = ROOT / ('app/src/main/java/com/shamelessabyss/ferrumforge/ui/'
                 'OwnershipObservatory.kt')
    rows = re.findall(r'Trace\("([^"]+)", """(.*?)"""\.trimIndent\(\), (true|false),',
                      ui.read_text(encoding='utf-8'), flags=re.S)
    expected = {'Move': False, 'Copy': True, 'Clone': True}
    if len(rows) != len(expected) or {name: usable == 'true' for name, _, usable in rows} != expected:
        raise ValueError('Ownership Observatory scenario contract changed')
    for name, code, _ in rows:
        with tempfile.TemporaryDirectory(prefix='academy-ownership-') as tmp:
            source = Path(tmp) / 'main.rs'
            for binding in ('first', 'second'):
                source.write_text(f'fn main() {{\n{code}\nprintln!("{{}}", {binding});\n}}\n',
                                  encoding='utf-8')
                result = subprocess.run(
                    [rustc, f'--edition={EDITION}', '--error-format=json', '--emit=metadata', str(source)],
                    cwd=tmp, env=env, capture_output=True, text=True, timeout=20,
                )
                if name == 'Move' and binding == 'first':
                    errors = [json.loads(line) for line in result.stderr.splitlines()]
                    if result.returncode == 0 or not any(
                        (error.get('code') or {}).get('code') == 'E0382' for error in errors
                    ):
                        raise ValueError(f'Moved binding must fail with E0382: {result.stderr}')
                elif result.returncode != 0:
                    raise ValueError(f'{name}: {binding} should be usable: {result.stderr}')
    print('Ownership Observatory: six binding-use contracts checked with rustc')
    excerpt = ui.read_text(encoding='utf-8')
    with tempfile.TemporaryDirectory(prefix='academy-borrowing-') as tmp:
        work = Path(tmp)
        source = work / 'main.rs'
        executable = work / ('borrow.exe' if os.name == 'nt' else 'borrow')
        for variable in ('readThenWrite', 'writeThenRead'):
            found = re.search(rf'private val {variable} = """(.*?)"""\.trimIndent\(\)', excerpt, re.S)
            if not found:
                raise ValueError(f'Cannot find displayed Borrowing Laboratory sample {variable}')
            source.write_text('fn main() {\n' + found[1] + '\n}\n', encoding='utf-8')
            command = [rustc, f'--edition={EDITION}', '--error-format=json', str(source), '-o', str(executable)]
            if variable == 'readThenWrite':
                invoke(command, work, env)
                if invoke([str(executable)], work, env) != 'ore\nore!\n':
                    raise ValueError('Valid borrowing example produced unexpected output')
            else:
                result = subprocess.run(command, cwd=work, env=env, capture_output=True, text=True, timeout=20)
                errors = [json.loads(line) for line in result.stderr.splitlines()]
                if result.returncode == 0 or not any(
                    (error.get('code') or {}).get('code') == 'E0502' for error in errors
                ):
                    raise ValueError(f'Overlapping borrows must fail with E0502: {result.stderr}')
    print('Borrowing Laboratory: read-then-write output and write-then-read E0502 verified')



def verify_iterator_trace(rustc: str, env: dict) -> None:
    ui = ROOT / 'app/src/main/java/com/shamelessabyss/ferrumforge/ui/IteratorTrace.kt'
    content = ui.read_text(encoding='utf-8')
    program = re.search(r'private val iteratorProgram = """(.*?)"""\.trimIndent\(\)', content, re.S)
    rows = re.findall(r'^\s*IteratorStep\("[^"]+", "([^"]+)",', content, re.M)
    if not program or len(rows) != 3:
        raise ValueError('Iterator Trace must show one program and three output steps')
    expected = 'ready\nmap 1\nSome(2)\nmap 2\nmap 3\n[4, 6]\n'
    if ''.join(row.replace(r'\n', '\n') + '\n' for row in rows) != expected:
        raise ValueError('Iterator Trace step outputs no longer match the expected lazy sequence')
    with tempfile.TemporaryDirectory(prefix='academy-iterator-') as tmp:
        work = Path(tmp)
        source = work / 'main.rs'
        exe = work / ('trace.exe' if os.name == 'nt' else 'trace')
        source.write_text('fn main() {\n' + program[1] + '\n}\n', encoding='utf-8')
        invoke([rustc, f'--edition={EDITION}', str(source), '-o', str(exe)], work, env)
        actual = invoke([str(exe)], work, env)
        if actual != expected:
            raise ValueError(f'Iterator Trace output mismatch: {actual!r}')
    print('Iterator Trace: exact displayed sample compiled and ordered output checked')


def verify_question_mark_diagnostic(rustc: str, env: dict) -> None:
    ui = ROOT / 'app/src/main/java/com/shamelessabyss/ferrumforge/ui/QuestionMarkDiagnostic.kt'
    content = ui.read_text(encoding='utf-8')
    with tempfile.TemporaryDirectory(prefix='academy-question-mark-') as tmp:
        work = Path(tmp)
        source = work / 'main.rs'
        exe = work / ('diagnostic.exe' if os.name == 'nt' else 'diagnostic')
        for name in ('brokenQuestionMark', 'repairedQuestionMark'):
            program = re.search(rf'private val {name} = """(.*?)"""\.trimIndent\(\)', content, re.S)
            if not program:
                raise ValueError(f'Cannot find displayed question-mark specimen {name}')
            caller = r"""
fn main() {
    for input in ["9", "ore"] {
        match read_level(input) {
            Ok(level) => println!("Ok({level})"),
            Err(_) => println!("Err"),
        }
    }
}
"""
            source.write_text(program[1] + (caller if name == 'repairedQuestionMark' else '\nfn main() {}\n'),
                              encoding='utf-8')
            command = [rustc, f'--edition={EDITION}', '--error-format=json', str(source), '-o', str(exe)]
            if name == 'brokenQuestionMark':
                result = subprocess.run(command, cwd=work, env=env, capture_output=True, text=True, timeout=20)
                errors = [json.loads(line) for line in result.stderr.splitlines()]
                if result.returncode == 0 or not any(
                    (error.get('code') or {}).get('code') == 'E0277' for error in errors
                ):
                    raise ValueError(f'Broken question-mark example must produce E0277: {result.stderr}')
            else:
                invoke(command, work, env)
                if invoke([str(exe)], work, env) != 'Ok(9)\nErr\n':
                    raise ValueError('Question-mark repair returned an unexpected caller result')
    print('Diagnostic Lab: E0277 and repaired success/error paths verified')


def verify_boundary_workshop(rustc: str, env: dict) -> None:
    data = ROOT / 'app/src/main/java/com/shamelessabyss/ferrumforge/data/BoundaryWorkshop.kt'
    content = data.read_text(encoding='utf-8')

    def shown(name):
        found = re.search(rf'internal val {name} = """(.*?)"""\.trimIndent\(\)', content, re.S)
        if not found:
            raise ValueError(f'Boundary workshop is missing the shown fixture {name}')
        return found[1]

    original = shown('boundaryBuggyExample')
    smoke = shown('boundaryStarterTest')
    boundary_tests = r"""
#[test]
fn upper_edge() {
    for (raw, expected) in [(99, 99), (100, 100), (101, 100), (i32::MAX, 100)] {
        assert_eq!(display_percent(raw), expected);
    }
}

#[test]
fn lower_edge() {
    for (raw, expected) in [(i32::MIN, 0), (-1, 0), (0, 0), (1, 1)] {
        assert_eq!(display_percent(raw), expected);
    }
}
"""
    cases = [
        ('shown starter misses the defect', original, smoke, True),
        ('learner boundary tests reject starter', original, smoke + boundary_tests, False),
        ('learner boundary tests reject upper overrun', original.replace('clamp(0, 99)', 'clamp(0, 101)'), smoke + boundary_tests, False),
        ('learner boundary tests reject lower overrun', original.replace('clamp(0, 99)', 'clamp(1, 100)'), smoke + boundary_tests, False),
        ('learner boundary tests accept spec', original.replace('clamp(0, 99)', 'clamp(0, 100)'), smoke + boundary_tests, True),
    ]
    with tempfile.TemporaryDirectory(prefix='academy-boundary-') as tmp:
        work = Path(tmp)
        source = work / 'fixture.rs'
        exe = work / ('fixture.exe' if os.name == 'nt' else 'fixture')
        for name, rust, tests, expected in cases:
            source.write_text(rust + '\n' + tests, encoding='utf-8')
            invoke([rustc, f'--edition={EDITION}', '--test', str(source), '-o', str(exe)], work, env)
            result = subprocess.run([str(exe)], cwd=work, env=env, capture_output=True, text=True, timeout=20)
            if (result.returncode == 0) != expected or not expected and '2 passed; 1 failed' not in result.stdout:
                raise ValueError(f'Boundary workshop check {name!r} failed: {result.stdout}{result.stderr}')
    print('Boundary workshop: passing smoke test, rejecting three defective implementations, accepting specification')


def verify_log_inspector(cargo: str, env: dict) -> None:
    bundle = ROOT / 'app/src/main/assets/academy/practice/log-inspector'
    expected = {'Cargo.toml', 'README.md', 'sample.log', 'src/lib.rs', 'tests/acceptance.rs'}
    if {p.relative_to(bundle).as_posix() for p in bundle.rglob('*') if p.is_file()} != expected:
        raise ValueError('Unexpected Log Inspector starter files')
    ui = ROOT / 'app/src/main/java/com/shamelessabyss/ferrumforge/ui/LogInspectorPath.kt'
    export = re.search(r'private val logInspectorFiles = listOf\(([^\n]+)\)', ui.read_text(encoding='utf-8'))
    if not export or set(re.findall(r'"([^"]+)"', export[1])) != expected:
        raise ValueError('Log Inspector export does not match the verified starter')
    with tempfile.TemporaryDirectory(prefix='academy-log-inspector-') as tmp:
        work = Path(tmp) / 'starter'
        shutil.copytree(bundle, work)
        command = [cargo, 'test', '--offline', '--test', 'acceptance']
        starter = subprocess.run(command, cwd=work, env=env, capture_output=True, text=True, timeout=60)
        if starter.returncode == 0 or '1 passed; 4 failed' not in starter.stdout:
            raise ValueError('Starter must compile and expose incomplete stages: ' + starter.stdout + starter.stderr)
        path = work / 'src/lib.rs'
        header = path.read_text(encoding='utf-8').split('pub fn parse_line(', 1)[0]
        reference = (ROOT / 'tools/fixtures/log-inspector-implementation.rs').read_text(encoding='utf-8')
        path.write_text(header + reference, encoding='utf-8')
        for stage, count in (('stage1', 2), ('stage2', 1), ('stage3', 2)):
            output = invoke(command + [stage], work, env)
            if f'{count} passed; 0 failed' not in output:
                raise ValueError(f'Acceptance stage {stage} did not run {count} checks: {output}')
        output = invoke(command, work, env)
        if '5 passed; 0 failed' not in output:
            raise ValueError(f'Log Inspector acceptance run did not exercise all five tests: {output}')
    print('Log Inspector: starter incomplete as designed; all five staged acceptance checks pass on reference')


def verify_code_review(rustc: str, env: dict) -> None:
    ui = ROOT / 'app/src/main/java/com/shamelessabyss/ferrumforge/ui/CodeReviewPractice.kt'
    content = ui.read_text(encoding='utf-8')

    def displayed(name, pattern):
        match = re.search(pattern.format(name=name), content, re.S)
        if not match:
            raise ValueError(f'Code Review is missing {name}')
        return match[1]

    specimen_pattern = r'private val {name} = """(.*?)"""\.trimIndent\(\)'
    const_pattern = r'private const val {name} = "([^"\n]+)"'
    proposed = displayed('suggestedCode', specimen_pattern)
    repaired = displayed('reviewedCode', specimen_pattern)
    if proposed.count('pages.dedup();') != 1:
        raise ValueError('Expected suggestion to show exactly one dedup call')
    cases = (
        (proposed, displayed('suggestedOutput', const_pattern)),
        (proposed.replace('pages.dedup();', 'pages.sort_unstable(); pages.dedup();'), displayed('sortedOutput', const_pattern)),
        (repaired, displayed('reviewedOutput', const_pattern)),
    )
    if len({output for _, output in cases}) != 3:
        raise ValueError('The review test must distinguish both faults from the repair')
    input_ = displayed('reviewInput', const_pattern)
    with tempfile.TemporaryDirectory(prefix='academy-review-') as tmp:
        work = Path(tmp)
        source = work / 'review.rs'
        exe = work / ('review.exe' if os.name == 'nt' else 'review')
        for code, expected in cases:
            source.write_text(code + '\nfn main() { println!("{:?}", unique_pages(' + input_ + ')); }\n',
                              encoding='utf-8')
            invoke([rustc, f'--edition={EDITION}', str(source), '-o', str(exe)], work, env)
            actual = invoke([str(exe)], work, env)
            if actual != expected + '\n':
                raise ValueError(f'Code Review displayed output {expected!r}, but rustc produced {actual!r}')
    print('Code Review: exact regression distinguishes the adjacent-only and sorted bugs from the repair')


def main():
    parser = ArgumentParser(description=__doc__)
    parser.add_argument('--inventory-only', action='store_true')
    args = parser.parse_args()
    lessons, ledger = inventory()
    if args.inventory_only:
        print(f'{len(lessons)} lessons; {len({row["chapter"] for row in lessons})} stages')
        print(json.dumps(Counter(c['kind'] for c in ledger.values()), sort_keys=True))
        return
    env = dict(os.environ, CARGO_NET_OFFLINE='true')
    env.pop('SERVICE_API_KEY', None)
    env.pop('CARGO_TARGET_DIR', None)

    # Cargo fixtures run outside the repository's rust-toolchain.toml scope.
    # Do not allow the host's default rustdoc or Cargo to mix toolchains there.
    def pinned_tool(name):
        override = env.get(f'FERRUM_{name.upper()}_PATH')
        return override or invoke(['rustup', 'which', '--toolchain', PINNED, name], ROOT, env).strip()

    rustc, cargo, rustdoc = map(pinned_tool, ['rustc', 'cargo', 'rustdoc'])
    env.update(RUSTC=rustc, RUSTDOC=rustdoc, RUSTUP_TOOLCHAIN=PINNED)
    for name, tool in [('rustc', rustc), ('cargo', cargo), ('rustdoc', rustdoc)]:
        if invoke([tool, '--version'], ROOT, env).split()[1] != PINNED:
            raise ValueError(f'Expected {name} {PINNED}')
    verify_ownership_observatory(rustc, env)
    verify_iterator_trace(rustc, env)
    verify_code_review(rustc, env)
    verify_question_mark_diagnostic(rustc, env)
    verify_boundary_workshop(rustc, env)
    verify_log_inspector(cargo, env)
    failures = []
    for i, row in enumerate(lessons):
        try:
            with tempfile.TemporaryDirectory(prefix=f'academy-{i:03d}-') as tmp:
                message = check(row, ledger[row['id']], Path(tmp), rustc, cargo, env)
            print(f'{row["id"]}: {message}')
        except (RuntimeError, ValueError, subprocess.TimeoutExpired) as exc:
            failures.append(f'{row["id"]}: {exc}')
    verify_bellatrix_walkthrough(rustc, env)
    if failures:
        raise SystemExit('\n'.join(failures))
    print(f'{len(lessons)} records checked under Rust {PINNED}, edition {EDITION}')


if __name__ == '__main__':
    main()
