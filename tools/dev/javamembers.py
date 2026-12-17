"""Splits a Java class body into its top-level members (fields, methods, constructors, nested types, initializers).

Small and dependency free: enough for the generators under tools/dev (gen_block_hosts.py), not a Java parser. Strings, character
literals and comments are skipped while counting braces; a member ends at a top-level ';' or at the '}' closing its body (a field
whose initializer holds braces runs on to its ';').
"""

import re


def _skip(text, i):
    """Index after a string, char literal or comment starting at i, or i when none starts there."""
    if text.startswith('"""', i):
        j = text.index('"""', i + 3)
        return j + 3
    c = text[i]
    if c == '"' or c == "'":
        j = i + 1
        while text[j] != c:
            j += 2 if text[j] == '\\' else 1
        return j + 1
    if text.startswith('//', i):
        j = text.find('\n', i)
        return len(text) if j < 0 else j
    if text.startswith('/*', i):
        return text.index('*/', i + 2) + 2
    return i


def class_body(text, class_name):
    """(start, end) of the body of the top-level class named class_name: the text between its '{' and the matching '}'."""
    m = re.search(r'\b(class|interface)\s+' + re.escape(class_name) + r'\b', text)
    i = m.end()
    while text[i] != '{':
        i = _skip(text, i) if _skip(text, i) != i else i + 1
    start = i + 1
    depth, i = 1, start
    while depth:
        j = _skip(text, i)
        if j != i:
            i = j
            continue
        if text[i] == '{':
            depth += 1
        elif text[i] == '}':
            depth -= 1
        i += 1
    return start, i - 1


def members(body):
    """The top-level members of a class body, each with its leading comments and annotations."""
    out, i, start, depth = [], 0, 0, 0
    n = len(body)
    while i < n:
        j = _skip(body, i)
        if j != i:
            i = j
            continue
        c = body[i]
        if c == '{':
            depth += 1
        elif c == '}':
            depth -= 1
            if depth == 0:
                head = _code(body[start:i])
                brace = head.find('{')
                is_field = '=' in head[:brace] if brace >= 0 else False
                if not is_field:
                    out.append(body[start:i + 1])
                    start = i + 1
        elif c == ';' and depth == 0:
            out.append(body[start:i + 1])
            start = i + 1
        i += 1
    rest = body[start:]
    return [m for m in out if m.strip()], rest


def _code(text):
    """The text with comments and string contents blanked (for looking at declarations)."""
    res, i = [], 0
    while i < len(text):
        j = _skip(text, i)
        if j != i:
            res.append(' ' * (j - i))
            i = j
        else:
            res.append(text[i])
            i += 1
    return ''.join(res)


def declaration(member):
    """The member's declaration without leading comments: annotations, modifiers, type, name and parameters, up to '{' or ';' or '='."""
    code = _code(member)
    lead = len(code) - len(code.lstrip())
    end = len(code)
    for ch in '{;=':
        k = code.find(ch, lead)
        if k >= 0:
            end = min(end, k)
    return member[lead:end].strip(), code


def split_params(params):
    """Parameters split at top-level commas (generic type arguments hold commas too)."""
    out, depth, cur = [], 0, ''
    for ch in params:
        if ch == '<':
            depth += 1
        elif ch == '>':
            depth -= 1
        if ch == ',' and depth == 0:
            out.append(cur.strip())
            cur = ''
        else:
            cur += ch
    if cur.strip():
        out.append(cur.strip())
    return out


def method_signature(member):
    """(annotations, modifiers, type params, return type, name, params text) of a method member, or None for other members."""
    decl, _ = declaration(member)
    m = re.match(r'((?:@[\w.]+(?:\([^)]*\))?\s+)*)((?:(?:public|protected|private|static|final|abstract|synchronized|default)\s+)*)'
                 r'(<[^(]*>\s+)?([\w.<>\[\], ?]+?)\s+([\w$]+)\s*\((.*)\)\s*(throws [\w., ]+)?\s*$', decl, re.S)
    if not m:
        return None
    return m.group(1), m.group(2), (m.group(3) or '').strip(), m.group(4).strip(), m.group(5), m.group(6)
