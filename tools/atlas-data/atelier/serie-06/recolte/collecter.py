#!/usr/bin/env python3
"""Lecture uniquement : faits d'API, catégories syntaxiques et métadonnées. Aucun build.sh exécuté.

Usage : PYTHONPATH=<parseurs> python3 collecter.py <sources extraites> <nouveau dossier>
La sélection géométrique et linguistique est ensuite faite par retenir.mjs.
"""
import argparse
import ast
from collections import Counter, defaultdict
import json
from pathlib import Path
import re

from tree_sitter import Language, Parser
import tree_sitter_go
import tree_sitter_java
import tree_sitter_typescript

PARSERS = {lang: Parser(Language(grammar())) for lang, grammar in {
    'go': tree_sitter_go.language,
    'java': tree_sitter_java.language,
    'node': tree_sitter_typescript.language_typescript,
}.items()}


def text(n):
    return n.text.decode() if n is not None else ''


def field(n, key):
    return n.child_by_field_name(key)


def kind(n):
    return n.type if n is not None else ''


def compact(s):
    return re.sub(r'\s+', ' ', s).strip()


def exported(name):
    return bool(name) and name[0].isupper()


def walk(node):
    todo = [node]
    while todo:
        cur = todo.pop()
        yield cur
        todo.extend(reversed(cur.named_children))


# Vocabulary shared by the renderers. Counts are of syntax, not timings or
# observed iterations. No identifier from an implementation body is copied.
CATEGORIES = {
    'condition': 'if_statement switch_statement expression_switch_statement type_switch_statement select_statement switch_expression catch_clause if_expression conditional_expression ternary_expression if_item assert_statement match_statement',
    'boucle': 'for_statement enhanced_for_statement while_statement do_statement list_comprehension set_comprehension dictionary_comprehension generator_expression range_clause',
    'appel': 'call_expression method_invocation explicit_constructor_invocation call',
    'retour': 'return_statement yield_statement yield yield_expression',
    'écriture': 'assignment_statement assignment_expression short_var_declaration increment_expression inc_statement dec_statement augmented_assignment assignment update_expression',
    'déclaration': 'local_variable_declaration var_declaration const_declaration variable_declaration lexical_declaration',
    'création': 'object_creation_expression array_creation_expression composite_literal lambda_expression func_literal arrow_function array_initializer list list_literal dictionary tuple',
    'exception': 'throw_statement try_statement try_with_resources_statement raise_statement try_expression finally_clause',
    'index': 'index_expression slice_expression array_access subscript subscript_expression',
    'sortie': 'break_statement continue_statement goto_statement',
    'calcul': 'binary_expression binary_operator comparison_operator boolean_operator unary_expression unary_operator',
    'concurrence': 'go_statement defer_statement send_statement receive_statement await_expression await synchronized_statement',
    'lecture': 'selector_expression field_access member_expression attribute',
    'valeur': 'decimal_integer_literal decimal_floating_point_literal hex_integer_literal int_literal decimal_floating_literal float_literal string_literal interpreted_string_literal raw_string_literal rune_literal true false null_literal nil null integer float string template_string',
    'bloc': 'block statement_block expression_statement labeled_statement empty_statement',
}
CAT = {k: cat for cat, names in CATEGORIES.items() for k in names.split()}


def body_profile(body):
    if body is None:
        return None
    steps = [n for n in body.named_children if n.type not in ('line_comment', 'block_comment', 'comment')]
    if len(steps) == 1 and steps[0].type == 'statement_list':  # Go
        steps = [n for n in steps[0].named_children if n.type != 'comment']
    if not steps:
        return None
    counts = Counter()
    details = []
    for i, step in enumerate(steps):
        desc = Counter()
        stack = [(step, 0)]
        depth = 0
        while stack:
            node, level = stack.pop()
            c = CAT.get(node.type)
            if c and c != 'bloc':
                desc[c] += 1
                depth = max(depth, level)
            stack.extend((n, level + (c is not None and c != 'bloc')) for n in node.named_children)
        counts.update(desc)
        primary = CAT.get(step.type, 'bloc')
        if primary == 'bloc' and desc:
            primary = next(iter(desc))
        details.append([i + 1, primary, depth, sorted(desc.items())])
    nb = len(details)
    visible = details if nb <= 5 else details[:4] + details[-1:]
    return [nb, visible, sorted(counts.items())]


def location(root, file, n):
    return [file.relative_to(root).as_posix(), n.start_point.row + 1]


def node_pairs(n, java=False):
    out = []
    if n is None:
        return out
    for x in n.named_children:
        tp = field(x, 'type')
        if java and x.type == 'spread_parameter':
            tp = x.named_children[0]
            decl = next((ch for ch in x.named_children if ch.type == 'variable_declarator'), None)
            nom = text(field(decl, 'name')) if decl is not None else ''
        else:
            nom = text(field(x, 'name') or field(x, 'pattern'))
        if not tp and not nom:
            continue
        nom = nom or '·'
        ty = compact(text(tp)).lstrip(': ')
        flags = ('*' if x.type in ('spread_parameter', 'variadic_parameter_declaration') or nom.startswith('...')
                 else '?' if 'optional' in x.type else '')
        if java:
            ty += text(field(x, 'dimensions'))
        if not java and x.type in ('parameter_declaration', 'variadic_parameter_declaration'):
            grouped = [text(z) for z in x.children_by_field_name('name')]
            if grouped:
                out.extend([s, ty, flags] for s in grouped)
                continue
        out.append([nom.removeprefix('...'), ty, flags])
    return out


def one(root, file, n, portee, owner, name, sorte, forms=None, **extra):
    path, line = location(root, file, n)
    return dict(portee=portee, parent=owner, nom=name, sorte=sorte, chemin=path, ligne=line,
                **({'formes': forms} if forms else {}), **extra)


def go_entries(root):
    accept = set('archive bufio bytes cmp compress container context database embed encoding errors expvar flag fmt go hash html image index io iter log maps math mime net os path reflect regexp slices sort strconv strings struct sync testing text time unicode unique weak'.split())
    for file in sorted(root.glob('**/*.go')):
        path = file.relative_to(root)
        if path.parts[0] not in accept or {'internal', 'testdata', 'testexport', 'vendor'}.intersection(path.parts) or file.stem.endswith('_test') or file.stem.startswith(('zsys', 'export_')):
            continue
        if re.search(r'^example|_test_', file.stem):
            continue
        pkg = path.parent.as_posix()
        top = PARSERS['go'].parse(file.read_bytes()).root_node
        for n in top.named_children:
            if n.type in ('method_declaration', 'function_declaration'):
                name = text(field(n, 'name'))
                if not exported(name):
                    continue
                rec = field(n, 'receiver')
                owner = ''
                if rec:
                    raw = text(field(rec.named_children[0], 'type')).lstrip('*')
                    owner = raw.split('[')[0]
                    if not exported(owner):
                        continue
                args = node_pairs(field(n, 'parameters'))
                result = field(n, 'result')
                outs = [t for _, t, _ in node_pairs(result)] if kind(result) == 'parameter_list' else [compact(text(result))] if result else []
                yield one(root, file, n, pkg, owner, name, 'méthode' if rec else 'fonction', [[args, outs]],
                          profil=body_profile(field(n, 'body')))
            elif n.type == 'type_declaration':
                for spec in n.named_children:
                    if not spec.type == 'type_spec':
                        continue
                    name = text(field(spec, 'name'))
                    target = field(spec, 'type')
                    if not exported(name) or kind(target) not in ('struct_type', 'interface_type'):
                        continue
                    membres = []
                    nodes = target.named_children[0].named_children if target.type == 'struct_type' and target.named_children else target.named_children
                    for item in nodes:
                        nm = text(field(item, 'name'))
                        if exported(nm):
                            members_type = field(item, 'type') or field(item, 'result')
                            members_arity = node_pairs(field(item, 'parameters'))
                            membres.append([nm, compact(text(members_type)) or 'signature', len(members_arity)])
                    if membres:
                        yield one(root, file, spec, pkg, '', name, 'type', groupes=[['Champs' if target.type == 'struct_type' else 'Méthodes', membres]])


JAVA_MODULES = {'java.base', 'java.compiler', 'java.datatransfer', 'java.desktop', 'java.logging', 'java.management',
                'java.net.http', 'java.prefs', 'java.sql', 'java.sql.rowset', 'java.xml'}
JAVA_ALLOWED = ('java.io', 'java.lang', 'java.math', 'java.net', 'java.nio', 'java.text', 'java.time', 'java.util',
                'java.awt', 'java.beans', 'java.sql', 'javax.lang.model', 'javax.tools', 'javax.swing', 'javax.accessibility',
                'javax.imageio', 'javax.print', 'javax.sound', 'javax.management', 'javax.sql', 'javax.xml', 'org.w3c.dom', 'org.xml.sax')
JAVA_SKIP = ('java.lang.invoke', 'java.lang.foreign', 'java.lang.instrument', 'java.lang.management', 'java.lang.classfile',
             'java.lang.reflect', 'javax.management.remote', 'javax.xml.crypto', 'javax.xml.catalog')
TYPE_JAVA = ('class_declaration', 'interface_declaration', 'enum_declaration', 'record_declaration', 'annotation_type_declaration')


def java_entries(root):
    for module in sorted(JAVA_MODULES):
        mods = root / module / 'share' / 'classes'
        if not mods.exists():
            continue
        exports = set(re.findall(r'\bexports\s+([\w.]+)\s*;', (mods / 'module-info.java').read_text()))
        for file in sorted(mods.rglob('*.java')):
            pkg = '.'.join(file.relative_to(mods).parent.parts)
            if pkg not in exports or not pkg.startswith(JAVA_ALLOWED) or pkg.startswith(JAVA_SKIP):
                continue
            root_node = PARSERS['java'].parse(file.read_bytes()).root_node
            stack = [(n, '', False) for n in root_node.named_children if n.type in TYPE_JAVA]
            while stack:
                n, prefix, implicit = stack.pop()
                name = text(field(n, 'name'))
                if not exported(name) or not visible_java(n, implicit):
                    continue
                owner = f'{prefix}.{name}' if prefix else name
                body = field(n, 'body')
                if body is None:
                    continue
                pub_interface = n.type in ('interface_declaration', 'annotation_type_declaration')
                props = defaultdict(list)
                for x in body.named_children:
                    if x.type == 'enum_body_declarations':
                        props['body'].extend(x.named_children)
                    else:
                        props['body'].append(x)
                groupes = defaultdict(list)
                for x in props['body']:
                    nm = text(field(x, 'name'))
                    if x.type in TYPE_JAVA:
                        stack.append((x, owner, pub_interface))
                    elif x.type in ('method_declaration', 'constructor_declaration', 'compact_constructor_declaration') and visible_java(x, pub_interface):
                        if not nm or nm.endswith('TypeInfo') or nm.startswith('_'):
                            continue
                        args = node_pairs(field(x, 'parameters') or (field(n, 'parameters') if x.type == 'compact_constructor_declaration' else None), java=True)
                        sortie = compact(text(field(x, 'type'))) or owner
                        throws = next((z for z in x.named_children if z.type == 'throws'), None)
                        exceptions = [compact(text(t)) for t in throws.named_children] if throws else []
                        sort = 'méthode' if x.type == 'method_declaration' else 'constructeur'
                        yield one(root, file, x, pkg, owner, nm, sort, [[args, [] if sortie == 'void' else [sortie]]],
                                  profil=body_profile(field(x, 'body')), exceptions=exceptions)
                        groupes['Méthodes' if sort == 'méthode' else 'Constructeurs'].append([nm, sortie, len(args)])
                    elif x.type in ('field_declaration', 'constant_declaration') and visible_java(x, pub_interface):
                        for v in x.named_children:
                            if v.type == 'variable_declarator':
                                groupes['Champs'].append([text(field(v, 'name')), compact(text(field(x, 'type'))), 0])
                    elif x.type == 'enum_constant':
                        groupes['Constantes'].append([nm, 'enum', 0])
                if groupes:
                    parents = [compact(text(k)) for k in n.named_children if k.type in ('superclass', 'super_interfaces', 'extends_interfaces')]
                    yield one(root, file, n, pkg, prefix, name, 'type', groupes=sorted(groupes.items()), herite=parents)


def visible_java(n, implicit):
    modifiers = next((x for x in n.named_children if x.type == 'modifiers'), None)
    # Inspect modifier tokens only; annotation arguments do not make a symbol public.
    tokens = {x.type for x in modifiers.children} if modifiers else set()
    deprecie = modifiers is not None and any(re.match(r'@(?:java\.lang\.)?Deprecated\b', text(x)) for x in modifiers.named_children)
    return not deprecie and ('public' in tokens or (implicit and not {'private', 'protected'}.intersection(tokens)))


NODE_MODULES = set('assert assert/strict async_hooks buffer buffer.buffer child_process console diagnostics_channel events fs fs/promises http http2 https module os path perf_hooks process querystring readline readline/promises sqlite stream stream/consumers stream/promises stream/web string_decoder test timers timers/promises url util worker_threads zlib'.split())
TYPE_TS = ('class_declaration', 'abstract_class_declaration', 'interface_declaration')


def node_entries(root):
    for module in sorted(NODE_MODULES):
        file = root / f'{module}.d.ts'
        if not file.exists():
            continue
        tree = PARSERS['node'].parse(file.read_bytes()).root_node
        front = []
        for amb in (n for n in tree.named_children if n.type == 'ambient_declaration'):
            m = next((x for x in amb.named_children if x.type == 'module'), None)
            if m is None or text(field(m, 'name')).strip('\'"') != module:
                continue
            front.extend(field(m, 'body').named_children)
        for n in front:
            n = next((x for x in n.named_children if x.type != 'comment'), n) if n.type == 'export_statement' else n
            name = text(field(n, 'name'))
            if not name or name.startswith('_'):
                continue
            if n.type == 'function_signature':
                args = node_pairs(field(n, 'parameters'))
                res = compact(text(field(n, 'return_type'))).lstrip(': ')
                yield one(root, file, n, module, '', name, 'fonction', [[args, [] if res == 'void' or not res else [res]]])
            elif n.type in TYPE_TS:
                groups = defaultdict(list)
                for x in field(n, 'body').named_children:
                    nm = text(field(x, 'name')).strip('\'"')
                    if not re.fullmatch(r'[a-zA-Z][\w]*', nm or '') or {'private', 'protected'}.intersection(c.type for c in x.children):
                        continue
                    if x.type in ('method_signature', 'abstract_method_signature'):
                        args = node_pairs(field(x, 'parameters'))
                        res = compact(text(field(x, 'return_type'))).lstrip(': ')
                        yield one(root, file, x, module, name, nm, 'méthode', [[args, [] if res == 'void' or not res else [res]]])
                        groups['Méthodes'].append([nm, res, len(args)])
                    elif x.type in ('property_signature', 'public_field_definition'):
                        groups['Champs'].append([nm, compact(text(field(x, 'type'))).lstrip(': '), 0])
                if groups:
                    parents = [compact(text(ch)) for ch in n.named_children if ch.type in ('extends_type_clause', 'class_heritage')]
                    yield one(root, file, n, module, '', name, 'type', groupes=sorted(groups.items()), herite=parents)


PY_SKIP = set('aifc allos antigravity asyncore bdb code codeop cgitb cgi crypt ctypes dbm distutils ensurepip ftplib gc gdb inspect ipaddress lib2to3 mailcap msilib nis nntplib ossaudiodev parser pickle pickletools pkgutil poplib profile pydoc runpy security secrets shelve smtpd smtplib spwd ssl sys syslog telnetlib traceback tracemalloc turtle turtledemo uu warnings winreg xdrlib'.split())
PY_DECL = re.compile(r'^(\s*)\.\. (class|function|method|classmethod|staticmethod|exception|attribute|data|property)::\s+(.+)$')


def ast_profil(body):
    """Adapt the subset of ast used by body_profile without a second grammar."""
    noms = {'If':'if_statement', 'For':'for_statement', 'AsyncFor':'for_statement', 'While':'while_statement',
            'IfExp':'conditional_expression', 'Return':'return_statement', 'Call':'call', 'Raise':'raise_statement',
            'Yield':'yield', 'YieldFrom':'yield_expression', 'Try':'try_statement', 'TryStar':'try_statement',
            'Assign':'assignment', 'AnnAssign':'assignment', 'AugAssign':'augmented_assignment', 'Attribute':'attribute',
            'Match':'match_statement', 'BinOp':'binary_operator', 'Compare':'comparison_operator', 'BoolOp':'boolean_operator',
            'Await':'await_expression', 'Break':'break_statement', 'Continue':'continue_statement', 'ListComp':'list_comprehension',
            'DictComp':'dictionary_comprehension', 'SetComp':'set_comprehension', 'Constant':'string', 'List':'list',
            'Dict':'dictionary', 'Tuple':'tuple', 'Subscript':'subscript', 'GeneratorExp':'generator_expression',
            'Assert':'assert_statement', 'Lambda':'lambda_expression', 'ExceptHandler':'catch_clause'}

    class Node:
        def __init__(self, a):
            self.type = noms.get(type(a).__name__, 'block')
            self.named_children = [Node(n) for n in ast.iter_child_nodes(a)]
    suite = ast.Module(body=body, type_ignores=[])
    return body_profile(Node(suite))


def python_index(src, mod):
    source = src / ('Lib/' + mod.replace('.', '/') + '.py')
    if not source.is_file():
        source = src / ('Lib/' + mod.replace('.', '/') + '/__init__.py')
    if not source.is_file():
        return {}
    try:
        root = ast.parse(source.read_text(encoding='utf8'))
    except (SyntaxError, UnicodeDecodeError):  # Running collection on older Python
        return {}
    out = {}

    def collect(body, prefix):
        for n in body:
            if isinstance(n, (ast.FunctionDef, ast.AsyncFunctionDef)):
                b = n.body
                if b and isinstance(b[0], ast.Expr) and isinstance(b[0].value, ast.Constant) and isinstance(b[0].value.value, str):
                    b = b[1:]
                out[prefix+n.name] = (ast_profil(b), source.relative_to(src).as_posix(), n.lineno)
            elif isinstance(n, ast.ClassDef):
                collect(n.body, prefix + n.name + '.')
    collect(root.body, '')
    return out


def python_forms(rest):
    if not rest.startswith('(') or ')' not in rest:
        return None
    parts = re.search(r'^\((.*)\)(?:\s*->\s*(.*))?$', rest)
    if not parts:
        return None
    sig, result = parts.groups()
    args = []
    # Python docs write some arguments as [x, y]; keep the optionality, but
    # never evaluate defaults or type expressions.
    for src in re.split(r',\s*(?![^\(]*\))', sig):
        arg = src.strip(' []')
        if not arg or arg in ('*', '/'):
            continue
        m = re.fullmatch(r'(\*{0,2})([A-Za-z_]\w*)(?::\s*([^=]+))?(?:\s*=\s*(.*))?', arg)
        if not m:
            return None
        stars, nm, ty, value = m.groups()
        if value is not None:
            value = value.strip()
        flag = '*' if stars else '?' if '[' in src or value is not None else ''
        if ty:
            ty = ty.strip()
        elif value in ('True', 'False'):
            ty = 'bool'
        elif value and re.fullmatch(r'-?\d+', value):
            ty = 'int'
        elif value and re.fullmatch('[\'"].*[\'"]', value):
            ty = 'str'
        args.append([nm, ty or '', flag])
    return [args, [result] if result and result != 'None' else []]


def python_entries(root, src):
    for file in sorted(root.glob('*.rst')):
        mod = file.stem.replace('-', '.')
        if mod in PY_SKIP or mod.startswith('_') or (mod != 'functions' and not re.search(r'^\.\. (?:module|currentmodule)::', file.read_text(encoding='utf8'), re.M)):
            continue
        index = python_index(src, mod)
        pending = []
        scope = []
        for line, row in enumerate(file.read_text(encoding='utf8').splitlines(), 1):
            ctx = re.search(r'^\.\. (?:module|currentmodule)::\s+([.\w]+)', row)
            if ctx:
                mod = ctx[1]
                index = python_index(src, mod)
                scope.clear()
            d = PY_DECL.fullmatch(row)
            if not d or mod in PY_SKIP or mod.startswith('_'):
                continue
            margin, directive, exp = d.groups()
            depth = len(margin)
            while scope and depth <= scope[-1][0]:
                scope.pop()
            match = re.match(r'([.\w]+)(.*)', exp)
            if not match:
                continue
            qual, rest = match.groups()
            owner, _, name = qual.rpartition('.')
            if not owner and scope:
                owner = scope[-1][1]
            if directive == 'class':
                scope.append((depth, (owner + '.' if owner else '') + name))
            if (not name or name.startswith('_') or any(x.startswith('_') for x in owner.split('.')) or
                    directive in ('exception', 'data') or not re.fullmatch(r'[a-zA-Z]\w*', name)):
                continue
            forms = python_forms(rest)
            if forms is None and directive not in ('attribute', 'property'):
                continue
            sorte = {'class': 'constructeur', 'function': 'fonction', 'attribute': 'propriété', 'property': 'propriété'}.get(directive, 'méthode')
            profile, impl, debut = index.get((owner + '.' if owner else '') + name, (None, '', 0))
            d0 = dict(portee=mod if mod != 'functions' else 'builtins', parent=owner, nom=name, sorte=sorte,
                      chemin=file.name, ligne=line, formes=[forms] if forms else [], profil=profile)
            if profile:
                d0.update(implementation=impl, debut=debut)
            pending.append(d0)
        yield from pending


# Do not catalogue pentest/audit toolchains. Positive subject selection, followed
# by checks on package names, vocabulary and dependencies. No URL or command body
# taken from recipes. Dependency names must be static, no evaluation/substitution.
ROLE_TERMUX = {
    'Langages et compilation': r'language|compiler|linker|build system|programming|toolchain|development|source code|syntax|parser|runtime|linter|debugger|headers|bytecode|programs?',
    'Fichiers et formats': r'files?|directory|directories|archive|archiving|tarball|file system|json|yaml|xml|csv|storage|backup|compression|compress|document|filetype|format|filesystem|checksum|unicode',
    'Audio, image et vidéo': r'image|photo|video|audio|music|sound|font|pixel|graphics|graphic|drawing|artwork|codec|render|multimedia|pdf|svg|camera',
    'Shell et interface': r'shell|terminal|repl|command[- ]line|console|text editor|tui|graphical|editor|toolkit|line editor',
    'Calcul et données': r'database|math|scientific|numerical|precision|algebra|calculation|calculator|matrix|vector|statistical|plotting|statistics|visualization|signal processing|simulation|query|sqlite|sort|search|index',
    'Échanges et documentation': r'web browser|http client|manual page|documentation|reference|git|version control|translation|dictionary|printing|localization|spell|http server|package manager|unicode',
}
SKIP_TERMUX = re.compile(r'\b(?:penetration|pentest|exploit|malware|forensic|network scanner|network scan|port scan|brute.force|packet sniff|wireless sniff|offensive|nmap|masscan|aircrack|metasploit|sqlmap|hashcat|radare2|rizin|hydra|john.the.ripper|netcat|tcpdump|bettercap|socat|wireshark|hping|nikto|wpscan|reaver|ophcrack|netdiscover|ipv6toolkit|yersinia|zmap|zgrab|dsniff|fping|sshpass|proxychains|pwntools|subfinder|ffuf|gobuster|dirbuster|mitmproxy|password crack|packet crafting|packet manipulation|keylogger)\b', re.I)
TERMUX_VARIANTS = re.compile(r'-(?:dev|static|dbg|doc|locale|devel|esr|lts|ce|compat|data|common|nox|headless|x11|gtk[2-4]|qt[5-6]|minimal|tset|nightly|legacy|legacy[0-9]+)$')


def assign(raw, key):
    for line in raw.splitlines():
        st = re.fullmatch(rf'TERMUX_PKG_{key}=(?:"([^"\n]*)"|\'([^\'\n]*)\'|([^ \n\t]+))(?:\s+#.*)?', line)
        if st:
            return next((v for v in st.groups() if v is not None), '')
    return ''


def deps(s):
    names = []
    for entry in s.split(','):
        alternatives = []
        for e in entry.split('|'):
            m = re.fullmatch(r'([a-z0-9][+a-z0-9.-]*)(?:\s*\([^)]*\))?', e.strip())
            if not m or SKIP_TERMUX.search(m[1]):
                alternatives = []
                break
            alternatives.append(m[1])
        if alternatives:
            names.append(' | '.join(alternatives))
    return list(dict.fromkeys(names))


def termux_entries(root):
    packages = {}
    reverse = defaultdict(set)
    stats = {}
    for file in sorted(root.glob('*/build.sh')):
        name = file.parent.name
        doc = file.read_text(encoding='utf8', errors='replace')
        summary = assign(doc, 'DESCRIPTION')
        if not summary or SKIP_TERMUX.search(f'{name} {summary}'):
            continue
        d = {k: deps(assign(doc, k)) for k in ('DEPENDS', 'BUILD_DEPENDS', 'RECOMMENDS', 'SUGGESTS')}
        stats[name] = len(d['DEPENDS'])
        for dep in d['DEPENDS']:
            if ' | ' not in dep:
                reverse[dep].add(name)
        roles = [k for k, motif in ROLE_TERMUX.items() if re.search(r'\b(?:'+motif+r')\b', summary, re.I)]
        if not roles or TERMUX_VARIANTS.search(name):
            continue
        version = assign(doc, 'VERSION')
        if not re.fullmatch('[0-9][a-zA-Z0-9+.:_~-]*', version):
            version = ''
        build = ('Cargo' if 'termux_setup_rust' in doc else 'CMake' if 'TERMUX_PKG_CMAKE_' in doc else
                 'Meson' if 'TERMUX_PKG_MESON_' in doc else 'Go' if 'termux_setup_golang' in doc else
                 'Configure' if 'TERMUX_PKG_EXTRA_CONFIGURE_ARGS' in doc else '')
        licence = assign(doc, 'LICENSE')
        if not re.fullmatch(r'[A-Za-z0-9.+ -]{1,65}', licence) or licence == 'custom':
            licence = ''
        packages[name] = (roles[0], version, build, d, licence)
    for name, (role, version, build, d, licence) in packages.items():
        ajoute = sorted(reverse[name])
        if not any(d.values()) and not ajoute:
            continue
        relations = [['Dépend de', d['DEPENDS']], ['Pour la compilation', d['BUILD_DEPENDS']],
                     ['Recommande', d['RECOMMENDS']], ['Suggère', d['SUGGESTS']], ['Utilisé par', ajoute]]
        liens = {nm: stats[nm] for _, row in relations for nm in row if nm in stats}
        yield dict(nom=name, chemin=f'{name}/build.sh', rubrique=role, version=version, licence=licence,
                   build=build, relations=relations, liens=liens)


GH_RES = re.compile(r'^/repos/\{owner\}/\{repo\}(?:$|/(?:actions/(?:artifacts|runs|workflows)|branches|checks|check-runs|check-suites|commits|compare|contents|contributors|deployments|events|forks|git/(?:blobs|commits|refs|tags|trees)|issues|labels|languages|milestones|pulls|readme|releases|stats|tags|teams|topics)(?:/|$))')
GH_SKIP = re.compile(r'(?:secrets|credentials|tokens|permissions|protection|rules|dependabot|advisories|alerts|vulnerab|installation|traffic|audit|logs|rerun|download|zip|tarball|members|billing)', re.I)


def github_entries(raw):
    def resolve(x):
        for _ in range(12):
            ref = x.get('$ref')
            if not ref or not ref.startswith('#/'):
                return x
            x = raw
            for bit in ref[2:].split('/'):
                x = x[bit.replace('~1', '/').replace('~0', '~')]
        return {}

    def nature(x):
        x = resolve(x)
        return x.get('type', 'objet' if x.get('properties') else 'combinaison' if x.get('oneOf') or x.get('anyOf') else 'valeur')

    def fields(x):
        x = resolve(x)
        props = x.get('properties', {})
        for a in x.get('allOf', []):
            props = {**props, **resolve(a).get('properties', {})}
        return [[k, nature(v), k in x.get('required', []), len(resolve(v).get('properties', {}))] for k, v in props.items()]

    for path, methods in sorted(raw['paths'].items()):
        op = methods.get('get', {})
        name = op.get('operationId', '')
        if not name or not GH_RES.search(path) or GH_SKIP.search(path+' '+name) or op.get('deprecated'):
            continue
        responses = op['responses']
        schema = responses.get('200', {}).get('content', {}).get('application/json', {}).get('schema')
        if schema is None:
            continue
        res = resolve(schema)
        principal = resolve(res.get('items', {})) if res.get('type') == 'array' else res
        attrs = fields(principal)
        if not attrs and not res.get('additionalProperties'):
            continue
        params = [resolve(p) for p in op.get('parameters', [])]
        query = [[p['name'], nature(p.get('schema', {})), bool(p.get('required'))] for p in params if p.get('in') == 'query']
        options = [str(s) for s in responses if s != 'default']
        yield dict(nom=name, chemin=path, resume=op.get('summary', ''), doc=op.get('externalDocs', {}).get('url', ''),
                   query=query, reponse=nature(res), champs=attrs, codes=options,
                   pagination=any(k.lower() == 'link' for k in responses['200'].get('headers', {})))


def grouper(items):
    out = {}
    for d in items:
        cle = tuple(d[k] for k in ('portee', 'parent', 'nom', 'sorte'))
        if cle not in out:
            out[cle] = d
        else:
            principal = out[cle]
            for form in d.get('formes', []):
                if form not in principal.get('formes', []):
                    principal.setdefault('formes', []).append(form)
            prof = d.get('profil')
            if prof and (not principal.get('profil') or prof[0] > principal['profil'][0]):
                for k in ('profil', 'chemin', 'ligne', 'exceptions', 'implementation', 'debut'):
                    if k in d:
                        principal[k] = d[k]
                if d.get('formes'):
                    f = d['formes'][0]
                    principal['formes'].remove(f)
                    principal['formes'].insert(0, f)
    return out.values()


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument('sources', type=Path)
    p.add_argument('sortie', type=Path)
    args = p.parse_args()
    s = args.sources
    sources = {
        'go': grouper(go_entries(s/'go')),
        'java': grouper(java_entries(s/'java')),
        'node': grouper(node_entries(s/'node')),
        'python': grouper(python_entries(s/'python', s/'pysrc')),
        'termux': termux_entries(s/'termux'),
        'github': github_entries(json.loads((s/'github.json').read_text(encoding='utf8'))),
    }
    args.sortie.mkdir()
    for lang, rows in sources.items():
        data = list(rows)
        (args.sortie/f'{lang}.jsonl').write_text(''.join(json.dumps(row, ensure_ascii=False, separators=(',', ':'))+'\n' for row in data), encoding='utf8')
        print(f'{lang}: {len(data)}', flush=True)


if __name__ == '__main__':
    main()
