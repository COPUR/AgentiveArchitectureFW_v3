#!/usr/bin/env python3
"""Automated CI governance checks for EAF-US-024 (XBF-16).

Stdlib-only Python 3 verifier for:
1. Markdown relative links across all tracked .md files (--check-markdown)
2. PlantUML .svg/.png render presence, format validity, and SHA-256 manifest sync (--check-puml-sync)
3. Anonymized DORA & token telemetry CI gate (--emit-telemetry-check)
"""

from __future__ import annotations

import argparse
import hashlib
import json
import pathlib
import re
import sys
import urllib.parse

MD_LINK_RE = re.compile(r"!?\[[^\]]*\]\(([^)\s]+)(?:\s+\"[^\"]*\")?\)")
EMAIL_RE = re.compile(r"[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}")
HOST_PATH_RE = re.compile(r"(?:/(?:home|Users)/[^\s'\"`)]+)|(?:~/[^\s'\"`)]+)")
ROLE_RE = re.compile(r"^[a-z][a-z0-9_-]{1,31}$")
PNG_MAGIC = b"\x89PNG\r\n\x1a\n"
EXCLUDED_PARTS = frozenset({".git", "target", "node_modules"})


def check_markdown_links(repo_root: pathlib.Path) -> tuple[int, list[str]]:
    root = repo_root.resolve()
    total = 0
    broken: list[str] = []
    for md in sorted(root.rglob("*.md")):
        rel_parts = md.relative_to(root).parts
        if any(p in EXCLUDED_PARTS for p in rel_parts):
            continue
        in_fence = False
        rel_md = md.relative_to(root).as_posix()
        for lineno, line in enumerate(md.read_text(encoding="utf-8", errors="replace").splitlines(), start=1):
            if line.lstrip().startswith("```"):
                in_fence = not in_fence
                continue
            if in_fence:
                continue
            for m in MD_LINK_RE.finditer(line):
                raw = m.group(1)
                low = raw.lower()
                if low.startswith(("http://", "https://", "mailto:", "#", "data:")):
                    continue
                bare = raw.split("#", 1)[0]
                if not bare.strip():
                    continue
                total += 1
                decoded = urllib.parse.unquote(bare)
                target = (md.parent / decoded).resolve()
                try:
                    target.relative_to(root)
                except ValueError:
                    broken.append(f"{rel_md}:{lineno} escapes repository root -> {raw}")
                    continue
                if not target.exists():
                    broken.append(f"{rel_md}:{lineno} missing target -> {raw}")
    return total, broken


def check_puml_sync(diagram_dir: pathlib.Path, manifest_path: pathlib.Path) -> tuple[int, list[str]]:
    issues: list[str] = []
    expected: dict[str, str] = {}
    if not manifest_path.is_file():
        issues.append(f"checksum manifest missing: {manifest_path.name}")
    else:
        for raw in manifest_path.read_text(encoding="utf-8").splitlines():
            line = raw.strip()
            if not line or line.startswith("#"):
                continue
            parts = line.split(None, 1)
            if len(parts) == 2:
                expected[parts[1].strip()] = parts[0].strip().lower()

    pumls = sorted(diagram_dir.glob("*.puml"))
    for puml in pumls:
        stem = puml.stem
        svg = puml.with_suffix(".svg")
        png = puml.with_suffix(".png")
        if not svg.is_file():
            issues.append(f"{svg.name} missing for {puml.name}")
        elif "<svg" not in svg.read_text(encoding="utf-8", errors="replace"):
            issues.append(f"{svg.name} invalid SVG content")

        if not png.is_file():
            issues.append(f"{png.name} missing for {puml.name}")
        elif not png.read_bytes().startswith(PNG_MAGIC):
            issues.append(f"{png.name} invalid PNG header")

        actual = hashlib.sha256(puml.read_bytes()).hexdigest().lower()
        exp = expected.get(puml.name)
        if exp is None:
            issues.append(f"{puml.name} missing from {manifest_path.name}")
        elif exp != actual:
            issues.append(f"{puml.name} checksum mismatch (renders out of sync with .puml source)")
    return len(pumls), issues


def emit_telemetry_check(card_key: str, actor_role: str) -> tuple[dict[str, object], list[str]]:
    violations: list[str] = []
    if not ROLE_RE.match(actor_role):
        violations.append("actor_role must be an anonymized logical role")
    payload: dict[str, object] = {
        "card_key": card_key,
        "actor_role": actor_role,
        "dora": {
            "deployment_frequency_events": 1,
            "lead_time_seconds": 0,
            "change_failure_rate": 0.0,
            "mttr_seconds": 0.0,
        },
        "tokens": {
            "input": 0,
            "output": 0,
            "thinking": 0,
            "total": 0,
            "estimated_cost_usd": 0.0,
        },
    }
    serialized = json.dumps(payload, sort_keys=True)
    if EMAIL_RE.search(serialized):
        violations.append("telemetry payload contains email address")
    if HOST_PATH_RE.search(serialized):
        violations.append("telemetry payload contains host path")
    return payload, violations


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="XBF-16 CI governance checks")
    parser.add_argument("--repo-root", default=str(pathlib.Path(__file__).resolve().parents[1]))
    parser.add_argument("--check-markdown", action="store_true")
    parser.add_argument("--check-puml-sync", action="store_true")
    parser.add_argument("--emit-telemetry-check", action="store_true")
    parser.add_argument("--all", action="store_true")
    parser.add_argument("--card-key", default="XBF-16")
    parser.add_argument("--actor-role", default="ci_governance_agent")
    args = parser.parse_args(argv)

    root = pathlib.Path(args.repo_root).resolve()
    run_md = args.all or args.check_markdown
    run_puml = args.all or args.check_puml_sync
    run_tel = args.all or args.emit_telemetry_check
    if not (run_md or run_puml or run_tel):
        run_md = run_puml = run_tel = True

    failed = False
    if run_md:
        total, broken = check_markdown_links(root)
        if broken:
            failed = True
            print(f"MARKDOWN_LINKS_FAIL checked={total} broken={len(broken)}", file=sys.stderr)
            for item in broken:
                print(f"  - {item}", file=sys.stderr)
        else:
            print(f"MARKDOWN_LINKS_OK checked={total}")

    if run_puml:
        diag_dir = root / "x_bank-core"
        manifest = diag_dir / "puml-sync.sha256"
        total_d, issues = check_puml_sync(diag_dir, manifest)
        if issues:
            failed = True
            print(f"PUML_SYNC_FAIL diagrams={total_d} issues={len(issues)}", file=sys.stderr)
            for item in issues:
                print(f"  - {item}", file=sys.stderr)
        else:
            print(f"PUML_SYNC_OK diagrams={total_d}")

    if run_tel:
        payload, violations = emit_telemetry_check(args.card_key, args.actor_role)
        if violations:
            failed = True
            print(f"TELEMETRY_CHECK_FAIL violations={len(violations)}", file=sys.stderr)
            for item in violations:
                print(f"  - {item}", file=sys.stderr)
        else:
            print(f"TELEMETRY_CHECK_OK {json.dumps(payload, sort_keys=True)}")

    return 1 if failed else 0


if __name__ == "__main__":
    raise SystemExit(main())
