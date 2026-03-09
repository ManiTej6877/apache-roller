#!/usr/bin/env python3
"""Create a PR from refactoring changes if tests passed."""

from __future__ import annotations

import argparse
import datetime as dt
import json
import os
import subprocess
from pathlib import Path
from urllib import request


def log(message: str) -> None:
    print(message, flush=True)


def run(cmd: list[str], check: bool = True) -> subprocess.CompletedProcess:
    return subprocess.run(cmd, check=check, text=True, capture_output=True)


def get_repo_slug() -> str:
    env_slug = os.getenv("GITHUB_REPOSITORY")
    if env_slug:
        return env_slug
    remote = run(["git", "config", "--get", "remote.origin.url"]).stdout.strip()
    if remote.endswith(".git"):
        remote = remote[:-4]
    if remote.startswith("git@github.com:"):
        return remote.split("git@github.com:")[-1]
    if remote.startswith("https://github.com/"):
        return remote.split("https://github.com/")[-1]
    raise RuntimeError("Unable to resolve repository slug")


def create_pr(repo_slug: str, title: str, body: str, head: str, base: str) -> None:
    token = os.getenv("GITHUB_TOKEN")
    if not token:
        raise RuntimeError("GITHUB_TOKEN is required to create PR")

    url = f"https://api.github.com/repos/{repo_slug}/pulls"
    payload = json.dumps(
        {
            "title": title,
            "body": body,
            "head": head,
            "base": base,
        }
    ).encode("utf-8")

    req = request.Request(url, data=payload, method="POST")
    req.add_header("Authorization", f"Bearer {token}")
    req.add_header("Accept", "application/vnd.github+json")
    req.add_header("Content-Type", "application/json")

    try:
        with request.urlopen(req, timeout=60) as resp:
            response = json.loads(resp.read().decode("utf-8"))
        log(f"✅ Created PR: {response.get('html_url', 'unknown')}")
    except Exception as e:
        log(f"❌ Failed to create PR via GitHub API: {e}")
        if hasattr(e, 'read'):
            error_detail = e.read().decode('utf-8')
            log(f"API Error Details: {error_detail}")
        raise


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--output-dir", default=".llm-refactor")
    parser.add_argument("--base", default="master")
    args = parser.parse_args()

    output_dir = Path(args.output_dir)
    title_path = output_dir / "pr_title.txt"
    body_path = output_dir / "pr_body.md"
    if not title_path.exists() or not body_path.exists():
        log("PR metadata not found. Skipping PR creation.")
        return 0

    status = run(["git", "status", "--porcelain"]).stdout.strip()
    if not status:
        log("No changes to commit.")
        return 0

    branch = f"llm-refactor-{dt.datetime.now(dt.UTC).strftime('%Y%m%d%H%M%S')}"
    run(["git", "checkout", "-b", branch])
    run(["git", "add", "-A"])
    title = title_path.read_text(encoding="utf-8").strip()
    body = body_path.read_text(encoding="utf-8")
    run(["git", "commit", "-m", title])
    run(["git", "push", "origin", branch])

    repo_slug = get_repo_slug()
    create_pr(repo_slug, title, body, head=branch, base=args.base)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
