#!/usr/bin/env python3
"""LLM-driven refactoring pipeline using Gemini APIs and Designite outputs."""

from __future__ import annotations

import argparse
import csv
import datetime as dt
import json
import os
import re
import subprocess
import sys
import textwrap
import time
from pathlib import Path
from typing import Dict, List, Optional, Tuple
from urllib import request
from urllib import error as url_error


DEFAULT_DESIGNITE_DIR = "our_work_38/designite"
DEFAULT_SOURCE_ROOT = "app/src/main/java"
DEFAULT_SCOPE_ROOT = "app/src/main/java/org/apache/roller/weblogger"
DEFAULT_OUTPUT_DIR = ".llm-refactor"
DEFAULT_MODEL = "gemini-2.5-flash-lite"
DEFAULT_MAX_CHARS = 12000
DEFAULT_OVERLAP = 800
DEFAULT_DESIGNITE_JAR = "DesigniteJava.jar"


def log(message: str) -> None:
    print(message, flush=True)


def read_csv(path: Path) -> List[dict]:
    if not path.exists():
        return []
    with path.open("r", encoding="utf-8", newline="") as handle:
        reader = csv.DictReader(handle)
        return [row for row in reader]


def package_to_path(package: str) -> str:
    return package.replace(".", "/")


def resolve_java_file(root: Path, package: str, type_name: str) -> Path:
    return root / package_to_path(package) / f"{type_name}.java"


def run_designite(designite_jar: Path, source_root: Path, output_dir: Path) -> bool:
    """Run Designite analysis on source code."""
    if not designite_jar.exists():
        log(f"Designite JAR not found: {designite_jar}")
        return False
    
    output_dir.mkdir(parents=True, exist_ok=True)
    cmd = ["java", "-jar", str(designite_jar), "-i", str(source_root), "-o", str(output_dir)]
    log(f"Running Designite: {' '.join(cmd)}")
    proc = subprocess.run(cmd, capture_output=True, text=True)
    if proc.returncode != 0:
        log(f"Designite failed: {proc.stderr}")
        return False
    log("Designite analysis complete.")
    return True


def run_tests(project_root: Path) -> bool:
    """Run Maven tests to ensure functionality is preserved."""
    log("Running Maven tests...")
    cmd = ["mvn", "-V", "-ntp", "test", "-DskipITs=true"]
    proc = subprocess.run(cmd, cwd=project_root, capture_output=True, text=True)
    if proc.returncode != 0:
        log(f"Tests failed:\n{proc.stdout[-2000:]}\n{proc.stderr[-2000:]}")
        return False
    log("All tests passed.")
    return True


def load_smells(designite_dir: Path, source_root: Path, scope_root: Path) -> Dict[Path, dict]:
    data: Dict[Path, dict] = {}

    design_smells = read_csv(designite_dir / "designCodeSmells.csv")
    impl_smells = read_csv(designite_dir / "implementationCodeSmells.csv")
    method_metrics = read_csv(designite_dir / "methodMetrics.csv")
    type_metrics = read_csv(designite_dir / "typeMetrics.csv")

    def ensure_file(path: Path) -> dict:
        if path not in data:
            data[path] = {
                "design_smells": [],
                "implementation_smells": [],
                "type_metrics": [],
                "method_metrics": [],
            }
        return data[path]

    for row in design_smells:
        java_path = resolve_java_file(source_root, row["Package Name"], row["Type Name"])
        if not str(java_path).startswith(str(scope_root)):
            continue
        ensure_file(java_path)["design_smells"].append(row)

    for row in impl_smells:
        java_path = resolve_java_file(source_root, row["Package Name"], row["Type Name"])
        if not str(java_path).startswith(str(scope_root)):
            continue
        ensure_file(java_path)["implementation_smells"].append(row)

    for row in type_metrics:
        java_path = resolve_java_file(source_root, row["Package Name"], row["Type Name"])
        if not str(java_path).startswith(str(scope_root)):
            continue
        ensure_file(java_path)["type_metrics"].append(row)

    for row in method_metrics:
        java_path = resolve_java_file(source_root, row["Package Name"], row["Type Name"])
        if not str(java_path).startswith(str(scope_root)):
            continue
        ensure_file(java_path)["method_metrics"].append(row)

    return {k: v for k, v in data.items() if v["design_smells"] or v["implementation_smells"]}


def _to_number(value: str) -> float:
    try:
        return float(value)
    except (TypeError, ValueError):
        return 0.0


def compute_metric_score(metrics: dict) -> float:
    """Compute a size/complexity score for prioritization."""
    type_metrics = metrics.get("type_metrics") or []
    if not type_metrics:
        return 0.0
    metric_row = type_metrics[0]
    loc = _to_number(metric_row.get("LOC"))
    wmc = _to_number(metric_row.get("WMC"))
    lcom = _to_number(metric_row.get("LCOM"))
    fanout = _to_number(metric_row.get("FANOUT"))
    return (loc * 0.1) + (wmc * 2.0) + (lcom * 1.5) + (fanout * 1.0)


def smell_priority(smell_name: str) -> int:
    """Higher number means higher priority."""
    priorities = {
        "god class": 100,
        "blob": 95,
        "feature envy": 92,
        "long method": 90,
        "shotgun surgery": 88,
        "message chain": 85,
        "excessive coupling": 82,
        "high coupling": 82,
        "duplicate code": 80,
        "data class": 75,
        "lazy class": 70,
        "speculative generality": 68,
        "temporary field": 65,
        "unutilized abstraction": 60,
    }
    name = (smell_name or "").strip().lower()
    return priorities.get(name, 50)


def call_gemini_with_fallback(prompt: str, api_key: str, model: str) -> str:
    """Call Gemini API with retry logic and model fallback."""
    models = [model, "gemini-2.5-flash", "gemini-3-flash"]
    
    for model_name in models:
        for attempt in range(2):
            try:
                url = f"https://generativelanguage.googleapis.com/v1beta/models/{model_name}:generateContent?key={api_key}"
                payload = json.dumps({
                    "contents": [{"parts": [{"text": prompt}]}],
                    "generationConfig": {
                        "temperature": 0.2,
                        "maxOutputTokens": 8192,
                    }
                }).encode("utf-8")

                req = request.Request(url, data=payload, method="POST")
                req.add_header("Content-Type", "application/json")

                with request.urlopen(req, timeout=120) as response:
                    result = json.loads(response.read().decode("utf-8"))
                    return result["candidates"][0]["content"]["parts"][0]["text"]

            except url_error.HTTPError as e:
                error_body = e.read().decode("utf-8") if hasattr(e, 'read') else str(e)
                if e.code == 429:
                    wait_time = 30 * (attempt + 1)
                    log(f"Rate limit hit for {model_name}, waiting {wait_time}s...")
                    time.sleep(wait_time)
                    continue
                else:
                    log(f"HTTP error {e.code} with {model_name}: {error_body}")
                    break
            except Exception as e:
                log(f"Error with {model_name}: {e}")
                break
        
        log(f"Failed with {model_name}, trying next model...")
    
    raise RuntimeError("All Gemini models failed")


def chunk_text(text: str, max_chars: int, overlap: int) -> List[str]:
    """Split text into overlapping chunks."""
    if len(text) <= max_chars:
        return [text]
    
    chunks = []
    start = 0
    while start < len(text):
        end = start + max_chars
        if end >= len(text):
            chunks.append(text[start:])
            break
        
        # Try to break at a reasonable point
        chunk = text[start:end]
        last_newline = chunk.rfind('\n')
        if last_newline > max_chars // 2:
            end = start + last_newline
        
        chunks.append(text[start:end])
        start = end - overlap
    
    return chunks


def find_method_blocks(content: str, method_names: List[str]) -> List[Tuple[int, int]]:
    """Find character ranges for methods."""
    blocks = []
    for method_name in method_names:
        pattern = rf'\b{re.escape(method_name)}\s*\('
        for match in re.finditer(pattern, content):
            start = match.start()
            brace_count = 0
            in_method = False
            end = start
            
            for i in range(start, len(content)):
                if content[i] == '{':
                    brace_count += 1
                    in_method = True
                elif content[i] == '}':
                    brace_count -= 1
                    if in_method and brace_count == 0:
                        end = i + 1
                        break
            
            if end > start:
                blocks.append((start, end))
                break
    
    return blocks


def find_class_block(content: str, class_name: str) -> Optional[Tuple[int, int]]:
    """Find character range for a class."""
    pattern = rf'\bclass\s+{re.escape(class_name)}\b'
    match = re.search(pattern, content)
    if not match:
        return None
    
    start = match.start()
    brace_count = 0
    found_first_brace = False
    
    for i in range(start, len(content)):
        if content[i] == '{':
            brace_count += 1
            found_first_brace = True
        elif content[i] == '}':
            brace_count -= 1
            if found_first_brace and brace_count == 0:
                return (start, i + 1)
    
    return None


def build_prompt(file_path: Path, code_chunk: str, chunk_id: str, smells: dict, metrics: dict) -> str:
    """Build prompt for Gemini API."""
    smell_descriptions = []
    
    for smell in smells.get("design_smells", []):
        smell_descriptions.append(f"- {smell['Code Smell']}: {smell['Type Name']} (Design Smell)")
    
    for smell in smells.get("implementation_smells", []):
        smell_descriptions.append(f"- {smell['Code Smell']}: {smell['Method Name']} (Implementation Smell)")
    
    smells_text = "\n".join(smell_descriptions) if smell_descriptions else "None detected"
    
    prompt = f"""You are a Java refactoring expert. Your task is to refactor code to resolve design smells while STRICTLY preserving all existing functionality.

FILE: {file_path.name}
CHUNK ID: {chunk_id}

DESIGN SMELLS DETECTED:
{smells_text}

CODE TO REFACTOR:
```java
{code_chunk}
```

CRITICAL REQUIREMENTS:
1. PRESERVE ALL FUNCTIONALITY - Do NOT change behavior, logic, or method signatures
2. Fix ONLY the detected design smells listed above
3. Add JavaDoc comments and inline documentation to improve clarity
4. Keep all existing public/protected APIs unchanged
5. Maintain backward compatibility
6. Do NOT remove any methods, fields, or classes
7. Do NOT change method return types or parameters
8. Focus on improving code structure and documentation rather than changing logic

REFACTORING APPROACH:
- For "Unutilized Abstraction": Add comprehensive JavaDoc explaining the class/method purpose and usage examples
- For other smells: Make minimal structural changes while preserving exact behavior
- Add clarifying comments where the design pattern or purpose isn't obvious

OUTPUT FORMAT:
---BEGIN CODE---
<complete refactored code with package declaration - ENTIRE FILE content>
---END CODE---

---BEGIN SUMMARY---
<brief description of changes made>
---END SUMMARY---

IMPORTANT: Return the COMPLETE file content, not just the changed parts. All code must be included."""

    return prompt


def extract_diff_and_summary(response_text: str) -> Tuple[Optional[str], Optional[str]]:
    """Extract refactored code and summary from Gemini response."""
    code_match = re.search(r'---BEGIN CODE---\s*```java\s*(.*?)\s*```\s*---END CODE---', response_text, re.DOTALL)
    if not code_match:
        code_match = re.search(r'---BEGIN CODE---\s*(.*?)\s*---END CODE---', response_text, re.DOTALL)
    
    summary_match = re.search(r'---BEGIN SUMMARY---\s*(.*?)\s*---END SUMMARY---', response_text, re.DOTALL)
    
    code = code_match.group(1).strip() if code_match else None
    summary = summary_match.group(1).strip() if summary_match else None
    
    return code, summary


def apply_refactored_code(file_path: Path, refactored_code: str) -> bool:
    """Apply refactored code to file."""
    try:
        # Clean up the code
        refactored_code = refactored_code.strip()
        
        # Write the refactored code
        file_path.write_text(refactored_code, encoding="utf-8")
        log(f"Successfully applied refactoring to {file_path.name}")
        return True
    except Exception as e:
        log(f"Failed to apply refactoring to {file_path.name}: {e}")
        return False


def build_pr_body(summary: dict) -> str:
    before_smells = summary.get("before_smells", {})
    after_smells = summary.get("after_smells", {})
    techniques = summary.get("techniques", {})
    before_metrics = summary.get("before_metrics", {})
    after_metrics = summary.get("after_metrics", {})
    changes = summary.get("changes", [])
    tests_passed = summary.get("tests_passed", False)
    
    # Only show metrics for changed files
    changed_files_data = {}
    for file_path in changes:
        changed_files_data[file_path] = {
            "before_smells": before_smells.get(file_path, {}),
            "after_smells": after_smells.get(file_path, {}),
            "techniques": techniques.get(file_path, []),
            "before_metrics": before_metrics.get(file_path, {}),
            "after_metrics": after_metrics.get(file_path, {}),
        }
    
    body_parts = [
        "## Automated Refactoring Summary",
        "",
        f"**Tests Status:** {'✅ PASSED' if tests_passed else '❌ FAILED'}",
        f"**Files Changed:** {len(changes)}",
        ""
    ]
    
    for file_path, data in changed_files_data.items():
        body_parts.extend([
            f"### 📄 {file_path}",
            "",
            "**Design Smells Fixed:**",
            "```json",
            json.dumps(data["before_smells"], indent=2),
            "```",
            "",
        ])
        
        # Show if smells were resolved
        after = data["after_smells"]
        if after:
            body_parts.extend([
                "**Remaining Smells:**",
                "```json",
                json.dumps(after, indent=2),
                "```",
                "",
            ])
        else:
            body_parts.extend([
                "✅ **All smells resolved!**",
                "",
            ])
        
        body_parts.extend([
            "**Refactoring Techniques Applied:**",
            "```json",
            json.dumps(data["techniques"], indent=2),
            "```",
            "",
        ])
        
        # Only show relevant metrics changes
        if data["before_metrics"] and data["after_metrics"]:
            body_parts.extend([
                "**Metrics Comparison:**",
                "",
                "| Metric | Before | After |",
                "|--------|--------|-------|",
            ])
            
            # Extract key metrics
            before_type = data["before_metrics"].get("type_metrics", [{}])[0] if data["before_metrics"].get("type_metrics") else {}
            after_type = data["after_metrics"].get("type_metrics", [{}])[0] if data["after_metrics"].get("type_metrics") else {}
            
            for metric in ["LOC", "WMC", "LCOM", "FANOUT"]:
                before_val = before_type.get(metric, "N/A")
                after_val = after_type.get(metric, "N/A")
                body_parts.append(f"| {metric} | {before_val} | {after_val} |")
            
            body_parts.extend(["", ""])
    
    return "\n".join(body_parts)


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--designite-jar", default=DEFAULT_DESIGNITE_JAR)
    parser.add_argument("--designite-dir", default=DEFAULT_DESIGNITE_DIR)
    parser.add_argument("--source-root", default=DEFAULT_SOURCE_ROOT)
    parser.add_argument("--scope-root", default=DEFAULT_SCOPE_ROOT)
    parser.add_argument("--output-dir", default=DEFAULT_OUTPUT_DIR)
    parser.add_argument("--project-root", default=".", help="Maven project root for tests")
    parser.add_argument("--max-chars", type=int, default=DEFAULT_MAX_CHARS)
    parser.add_argument("--overlap", type=int, default=DEFAULT_OVERLAP)
    parser.add_argument("--max-files", type=int, default=10, help="Maximum files to refactor (default: 10)")
    parser.add_argument("--min-smells", type=int, default=3, help="Minimum total smells to attempt this run (default: 3)")
    parser.add_argument("--max-smells", type=int, default=5, help="Maximum total smells to attempt this run (default: 5)")
    parser.add_argument("--skip-designite", action="store_true", help="Skip running Designite")
    parser.add_argument("--skip-tests", action="store_true", help="Skip running tests")
    args = parser.parse_args()

    api_key = os.getenv("GEMINI_API_KEY")
    if not api_key:
        log("GEMINI_API_KEY is required")
        return 2

    model = os.getenv("GEMINI_MODEL", DEFAULT_MODEL)
    designite_jar = Path(args.designite_jar)
    designite_dir = Path(args.designite_dir)
    source_root = Path(args.source_root)
    scope_root = Path(args.scope_root)
    output_dir = Path(args.output_dir)
    project_root = Path(args.project_root)
    output_dir.mkdir(parents=True, exist_ok=True)

    # Step 1: Run Designite to detect smells
    if not args.skip_designite:
        log("Step 1: Running Designite analysis...")
        if not run_designite(designite_jar, source_root, designite_dir):
            log("Failed to run Designite")
            return 1
    else:
        log("Step 1: Skipping Designite (using existing results)...")

    # Step 2: Load smell data
    log("Step 2: Loading smell data...")
    smell_data = load_smells(designite_dir, source_root, scope_root)
    if not smell_data:
        log("No Designite smells found for target scope.")
        return 0

    log(f"Found {len(smell_data)} files with smells.")

    summary = {
        "generated_at": dt.datetime.now(dt.timezone.utc).isoformat().replace("+00:00", "Z"),
        "before_smells": {},
        "before_metrics": {},
        "after_smells": {},
        "after_metrics": {},
        "techniques": {},
        "changes": [],
        "tests_passed": False,
    }
    changed_files = set()
    applied_smell_ids: set[str] = set()

    # Load processed smells set to avoid repeating the same fixes across runs
    processed_file = output_dir / "processed_smells.json"
    try:
        if processed_file.exists():
            processed_smells = set(json.loads(processed_file.read_text(encoding="utf-8")))
        else:
            processed_smells = set()
    except Exception:
        processed_smells = set()

    # Build a flat list of individual smells across files and exclude already-processed ones
    # Each item is (file_path, smell_row, smell_id, score)
    flat_smells = []
    for file_path, data in smell_data.items():
        metric_score = compute_metric_score(data)
        for row in data.get("design_smells", []) + data.get("implementation_smells", []):
            # Construct a stable identifier for a detected smell
            smell_id = "|".join([
                str(file_path),
                row.get("Code Smell", ""),
                row.get("Package Name", ""),
                row.get("Type Name", ""),
                row.get("Method Name", ""),
            ])
            if smell_id in processed_smells:
                continue
            base_priority = smell_priority(row.get("Code Smell", ""))
            score = base_priority + metric_score
            flat_smells.append((file_path, row, smell_id, score))

    if not flat_smells:
        log("No new/unprocessed smells found. Nothing to do.")
        return 0

    # Choose a target total number of smells to attempt this run
    target = min(max(args.min_smells, 1), args.max_smells)
    target = min(target, len(flat_smells))

    # Sort by priority score (desc) then by file path for stability
    flat_smells.sort(key=lambda item: (item[3], str(item[0])), reverse=True)
    selected = flat_smells[:target]

    # Group selected smells by file path
    selected_by_file: Dict[Path, dict] = {}
    for file_path, row, smell_id, _score in selected:
        entry = selected_by_file.setdefault(file_path, {"design_smells": [], "implementation_smells": [], "smell_ids": []})
        # Decide whether the row came from design or implementation lists by presence of Method Name
        if row.get("Method Name"):
            entry["implementation_smells"].append(row)
        else:
            entry["design_smells"].append(row)
        entry["smell_ids"].append(smell_id)

    files_to_process = list(selected_by_file.items())[: args.max_files]
    log(f"Processing {len(files_to_process)} file(s) with {len(selected)} total smell(s)...")

    # Store before state
    for file_path, data in files_to_process:
        original_data = smell_data.get(file_path, {})
        file_smells = {
            "design_smells": data["design_smells"],
            "implementation_smells": data["implementation_smells"],
        }
        summary["before_smells"][str(file_path)] = file_smells
        summary["before_metrics"][str(file_path)] = {
            "type_metrics": original_data.get("type_metrics", []),
            "method_metrics": original_data.get("method_metrics", []),
        }

    # Create a new branch for refactoring
    branch_name = f"llm-refactor-{dt.datetime.now(dt.timezone.utc).strftime('%Y%m%d%H%M%S')}"
    original_branch = subprocess.run(
        ["git", "rev-parse", "--abbrev-ref", "HEAD"],
        capture_output=True, text=True, check=True
    ).stdout.strip()
    
    log(f"\n📌 Creating branch: {branch_name}")
    subprocess.run(["git", "checkout", "-b", branch_name], check=True, capture_output=True)

    # Step 3: Refactor code using Gemini
    log("Step 3: Refactoring code with Gemini...")
    for file_path, data in files_to_process:
        log(f"Processing {file_path.name}...")
        file_smells = {
            "design_smells": data["design_smells"],
            "implementation_smells": data["implementation_smells"],
        }

        if not file_path.exists():
            log(f"File not found: {file_path}")
            continue

        content = file_path.read_text(encoding="utf-8")
        
        # ALWAYS process the complete file to avoid losing code
        # Check if file is too large and needs chunking
        if len(content) > args.max_chars:
            log(f"  Warning: File is large ({len(content)} chars), processing in chunks may be risky")
            # For large files, split but process carefully
            chunks = chunk_text(content, args.max_chars, args.overlap)
        else:
            # For normal-sized files, process the entire file at once
            chunks = [content]

        for idx, chunk in enumerate(chunks, start=1):
            chunk_id = f"{file_path.name}-chunk-{idx}"
            prompt = build_prompt(file_path, chunk, chunk_id, file_smells, summary["before_metrics"][str(file_path)])
            try:
                response_text = call_gemini_with_fallback(prompt, api_key=api_key, model=model)
                refactored_code, chunk_summary = extract_diff_and_summary(response_text)
                if refactored_code:
                    # Only apply if we processed the complete file (single chunk)
                    if len(chunks) == 1:
                        if apply_refactored_code(file_path, refactored_code):
                            changed_files.add(str(file_path))
                            log(f"  Applied refactoring to {file_path.name}")
                            selected_info = selected_by_file.get(file_path)
                            if selected_info:
                                applied_smell_ids.update(selected_info.get("smell_ids", []))
                    else:
                        log(f"  Skipping chunk {idx}/{len(chunks)} - file too large for safe refactoring")
                        log(f"  Recommendation: Reduce file size or use --max-chars flag")
                if chunk_summary:
                    summary["techniques"].setdefault(str(file_path), []).append(chunk_summary)
            except Exception as e:
                log(f"Error processing {file_path.name}: {e}")
            time.sleep(2)  # Rate limit protection

    summary["changes"] = sorted(changed_files)

    # If nothing changed, clean up branch and exit without tests/PR
    if not changed_files:
        log("No refactoring changes applied; cleaning up branch and exiting.")
        summary_path = output_dir / "summary.json"
        summary_path.write_text(json.dumps(summary, indent=2), encoding="utf-8")
        pr_title = f"LLM refactor: Designite smells ({dt.date.today().isoformat()})"
        (output_dir / "pr_title.txt").write_text(pr_title + "\n", encoding="utf-8")
        (output_dir / "pr_body.md").write_text(build_pr_body(summary), encoding="utf-8")
        subprocess.run(["git", "checkout", original_branch], check=True, capture_output=True)
        subprocess.run(["git", "branch", "-D", branch_name], check=True, capture_output=True)
        return 0
    
    # Commit only the changed Java files (not the pipeline script)
    if changed_files:
        log("\n📝 Committing changes...")
        for changed_file in changed_files:
            subprocess.run(["git", "add", changed_file], check=True, capture_output=True)
        commit_msg = f"LLM refactor: Designite smells ({dt.date.today().isoformat()})"
        subprocess.run(["git", "commit", "-m", commit_msg], check=True, capture_output=True)

    # Step 4: Run tests to verify functionality
    tests_passed = True
    if not args.skip_tests:
        log("Step 4: Running tests to verify functionality...")
        tests_passed = run_tests(project_root)
        summary["tests_passed"] = tests_passed
        
        if not tests_passed:
            log("❌ Tests failed! Deleting branch and reverting...")
            subprocess.run(["git", "checkout", original_branch], check=True, capture_output=True)
            subprocess.run(["git", "branch", "-D", branch_name], check=True, capture_output=True)
            summary_path = output_dir / "summary.json"
            summary_path.write_text(json.dumps(summary, indent=2), encoding="utf-8")
            return 1
    else:
        log("Step 4: Skipping tests...")
        summary["tests_passed"] = True

    # Step 5: Re-run Designite to get updated metrics
    if not args.skip_designite:
        log("Step 5: Re-running Designite to get updated metrics...")
        after_dir = designite_dir.parent / "designite_after"
        if run_designite(designite_jar, source_root, after_dir):
            after_data = load_smells(after_dir, source_root, scope_root)
            for file_path, data in after_data.items():
                file_smells = {
                    "design_smells": data["design_smells"],
                    "implementation_smells": data["implementation_smells"],
                }
                summary["after_smells"][str(file_path)] = file_smells
                summary["after_metrics"][str(file_path)] = {
                    "type_metrics": data["type_metrics"],
                    "method_metrics": data["method_metrics"],
                }
            
            # Log metrics comparison for information
            for file_path in changed_files:
                before_smells = summary["before_smells"].get(file_path, {})
                after_smells = summary["after_smells"].get(file_path, {})
                
                before_count = len(before_smells.get("design_smells", [])) + len(before_smells.get("implementation_smells", []))
                after_count = len(after_smells.get("design_smells", [])) + len(after_smells.get("implementation_smells", []))
                
                if after_count < before_count:
                    log(f"✅ Design improved for {Path(file_path).name}: {before_count} → {after_count} smells")
                elif after_count == before_count:
                    log(f"ℹ️ Design unchanged for {Path(file_path).name}: {before_count} smells")
                else:
                    log(f"⚠️ Design metrics for {Path(file_path).name}: {before_count} → {after_count} smells")
    else:
        log("Step 5: Skipping post-refactor Designite analysis...")

    # Step 6: Create PR artifacts
    log("Step 6: Creating PR artifacts...")
    summary_path = output_dir / "summary.json"
    summary_path.write_text(json.dumps(summary, indent=2), encoding="utf-8")

    pr_title = f"LLM refactor: Designite smells ({dt.date.today().isoformat()})"
    (output_dir / "pr_title.txt").write_text(pr_title + "\n", encoding="utf-8")
    (output_dir / "pr_body.md").write_text(build_pr_body(summary), encoding="utf-8")

    # Persist processed smells only if tests passed
    if tests_passed:
        processed_smells.update(applied_smell_ids)
        try:
            processed_file.parent.mkdir(parents=True, exist_ok=True)
            processed_file.write_text(json.dumps(sorted(list(processed_smells))), encoding="utf-8")
            log(f"Saved processed smells to {processed_file}")
        except Exception as e:
            log(f"Warning: failed to save processed smells: {e}")

    log("Pipeline complete!")
    log(f"\nSummary: {len(changed_files)} file(s) changed")
    log(f"✅ Tests passed: {tests_passed}")
    
    # Push branch and create PR if tests passed
    if tests_passed:
        github_token = os.getenv("GITHUB_TOKEN")
        
        # Push the branch
        log(f"\n📤 Pushing branch: {branch_name}")
        try:
            subprocess.run(["git", "push", "origin", branch_name], check=True, capture_output=True)
            log("✅ Branch pushed successfully!")
        except subprocess.CalledProcessError as e:
            log(f"❌ Failed to push branch: {e}")
            log("Deleting local branch...")
            subprocess.run(["git", "checkout", original_branch], check=True, capture_output=True)
            subprocess.run(["git", "branch", "-D", branch_name], check=True, capture_output=True)
            return 1
        
        # Create PR if token available
        if github_token:
            log("\n🔄 Creating pull request...")
            try:
                from urllib import request as req
                repo_slug_result = subprocess.run(
                    ["git", "config", "--get", "remote.origin.url"],
                    capture_output=True, text=True, check=True
                )
                remote = repo_slug_result.stdout.strip()
                if remote.endswith(".git"):
                    remote = remote[:-4]
                if remote.startswith("git@github.com:"):
                    repo_slug = remote.split("git@github.com:")[-1]
                elif remote.startswith("https://github.com/"):
                    repo_slug = remote.split("https://github.com/")[-1]
                else:
                    raise RuntimeError("Unable to resolve repository slug")
                
                url = f"https://api.github.com/repos/{repo_slug}/pulls"
                payload = json.dumps({
                    "title": pr_title,
                    "body": (output_dir / "pr_body.md").read_text(encoding="utf-8"),
                    "head": branch_name,
                    "base": "master",
                }).encode("utf-8")
                
                request_obj = req.Request(url, data=payload, method="POST")
                request_obj.add_header("Authorization", f"Bearer {github_token}")
                request_obj.add_header("Accept", "application/vnd.github+json")
                request_obj.add_header("Content-Type", "application/json")
                
                with req.urlopen(request_obj, timeout=60) as resp:
                    response = json.loads(resp.read().decode("utf-8"))
                log(f"✅ Pull request created: {response.get('html_url', 'unknown')}")
                
                # Switch back to original branch
                subprocess.run(["git", "checkout", original_branch], check=True, capture_output=True)
                
            except Exception as e:
                log(f"⚠️ Failed to create PR: {e}")
                log(f"\n📝 You can manually create the PR from: {branch_name}")
                subprocess.run(["git", "checkout", original_branch], check=True, capture_output=True)
        else:
            log("\n📝 To create a PR, you need to set GITHUB_TOKEN:")
            log("   1. Create a personal access token at: https://github.com/settings/tokens")
            log("      (Select: repo scope for full repository access)")
            log("   2. Export it: export GITHUB_TOKEN=your_token_here")
            log(f"\n   Branch '{branch_name}' is ready for PR on GitHub!")
            subprocess.run(["git", "checkout", original_branch], check=True, capture_output=True)
    else:
        # Tests failed - already handled above with branch cleanup
        pass

    return 0


if __name__ == "__main__":
    raise SystemExit(main())

