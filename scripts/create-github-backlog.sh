#!/usr/bin/env bash
# Creates the GitHub label, milestones and user story issues from docs/backlog/user-stories.md.
#
#   bash scripts/create-github-backlog.sh            simulation, changes nothing
#   bash scripts/create-github-backlog.sh --apply    creates the missing items
#
# Safe to run again: existing items are detected by name (issues by their "US-XX:" prefix).
# The body and checkboxes of an existing issue are never modified.
# Requires GitHub CLI (gh), already authenticated with "gh auth login".
set -euo pipefail

REPO="elgmouad/Event-Ticketing"
LABEL="user-story"
APPLY=0
case "${1:-}" in
  "") ;;
  --apply) APPLY=1 ;;
  *) echo "Usage: bash scripts/create-github-backlog.sh [--apply]" >&2; exit 2 ;;
esac

SOURCE="$(cd "$(dirname "$0")/.." && pwd)/docs/backlog/user-stories.md"
[ -f "$SOURCE" ] || { echo "Backlog file not found: $SOURCE" >&2; exit 1; }

WORK="$(mktemp -d)"
trap 'rm -rf -- "$WORK"' EXIT

# ---------------------------------------------------------------- read the backlog
# Writes one body file per story, plus index.tsv (id, priority, milestone, title)
# and milestones.txt. Stops if a story is incomplete.
LC_ALL=C awk -v out="$WORK" '
function fail(msg) { print "Backlog error: " msg > "/dev/stderr"; failed = 1; exit 1 }
function flush(   body) {
  if (id == "") return
  if (text == "" || criteria == "" || tasks == "" || prio == "" || uc == "" || br == "" || dep == "")
    fail(id " is incomplete")
  body = out "/" id ".md"
  printf "## User Story\n\n%s\n\n## Acceptance Criteria\n\n%s\n## Technical Tasks\n\n%s\n", text, criteria, tasks > body
  printf "## Traceability\n\n- Use cases: %s\n- Business rules: %s\n- Milestone: %s\n- Priority (MoSCoW): %s have\n- Depends on: %s\n\n", uc, br, ms, prio, dep > body
  printf "## Definition of Done\n\n- [ ] Acceptance criteria are verified\n- [ ] Technical tasks are complete\n- [ ] Relevant tests pass (once code exists)\n- [ ] Documentation is updated\n- [ ] The Pull Request is merged\n" > body
  close(body)
  printf "%s\t%s\t%s\t%s\n", id, prio, ms, title > (out "/index.tsv")
  id = ""
}
{ sub(/\r$/, "") }
/^## M[1-5] - / { flush(); milestone = substr($0, 4); print milestone > (out "/milestones.txt"); next }
/^### US-[0-9][0-9]: / {
  flush()
  title = substr($0, 5); id = substr(title, 1, 5); ms = milestone
  text = criteria = tasks = prio = uc = br = dep = section = ""
  next
}
id == "" { next }
/^As an? \*\*/ { text = $0; next }
/^\*\*Priority:\*\*/ {
  n = split($0, part, " · ")
  for (i = 1; i <= n; i++) {
    value = part[i]; sub(/^\*\*[^*]+\*\* */, "", value); sub(/ +$/, "", value)
    if (index(part[i], "**Priority:**") == 1) prio = value
    if (index(part[i], "**Use cases:**") == 1) uc = value
    if (index(part[i], "**Business rules:**") == 1) br = value
    if (index(part[i], "**Depends on:**") == 1) dep = value
  }
  next
}
$0 == "**Acceptance criteria**" { section = "c"; next }
$0 == "**Technical tasks**" { section = "t"; next }
/^- \[ \] / { if (section == "c") criteria = criteria $0 "\n"; else if (section == "t") tasks = tasks $0 "\n" }
END { if (!failed) flush() }
' "$SOURCE"

stories=$(wc -l < "$WORK/index.tsv" | tr -d ' ')
milestones=$(wc -l < "$WORK/milestones.txt" | tr -d ' ')
[ "$stories" -eq 25 ] || { echo "Expected 25 stories, found $stories." >&2; exit 1; }
[ "$milestones" -eq 5 ] || { echo "Expected 5 milestones, found $milestones." >&2; exit 1; }

# ---------------------------------------------------------------- check GitHub
command -v gh >/dev/null 2>&1 || { echo "GitHub CLI (gh) not found. Install it, then open a new terminal." >&2; exit 1; }
gh auth status || { echo "Not signed in. Run: gh auth login" >&2; exit 1; }

# Everything is read before anything is created: a failed read stops the script.
gh label list --repo "$REPO" --limit 200 --json name --jq '.[].name' | tr -d '\r' > "$WORK/labels.txt"
gh api "repos/$REPO/milestones?state=all&per_page=100" --jq '.[].title' | tr -d '\r' > "$WORK/gh-milestones.txt"
gh issue list --repo "$REPO" --state all --limit 500 --json number,title,milestone,labels \
  --jq '.[] | [(.number|tostring), .title, (.milestone.title // "-"), ("," + ([.labels[].name] | join(",")) + ",")] | @tsv' \
  | tr -d '\r' > "$WORK/gh-issues.tsv"

echo
echo "Repository : $REPO"
if [ "$APPLY" -eq 1 ]; then echo "Mode       : APPLY (GitHub will be modified)"
else echo "Mode       : SIMULATION (nothing will be modified)"; fi
echo

created=0; updated=0; unchanged=0

# Issues matching one story id, one per line
matches() { awk -F '\t' -v p="$1:" 'index($2, p) == 1' "$WORK/gh-issues.tsv"; }

# Stop on duplicates before creating anything
while IFS=$'\t' read -r id prio ms title; do
  n=$(matches "$id" | wc -l | tr -d ' ')
  if [ "$n" -gt 1 ]; then
    echo "$id exists $n times on GitHub. Resolve the duplicate, then run again." >&2
    exit 1
  fi
done < "$WORK/index.tsv"

# ---------------------------------------------------------------- label
if grep -Fxq -- "$LABEL" "$WORK/labels.txt"; then
  echo "[exists] label $LABEL"; unchanged=$((unchanged + 1))
else
  echo "[create] label $LABEL"; created=$((created + 1))
  if [ "$APPLY" -eq 1 ]; then
    gh label create "$LABEL" --repo "$REPO" --color 1D76DB \
      --description "User story with acceptance criteria and technical tasks"
  fi
fi

# ---------------------------------------------------------------- milestones
while IFS= read -r ms; do
  if grep -Fxq -- "$ms" "$WORK/gh-milestones.txt"; then
    echo "[exists] milestone $ms"; unchanged=$((unchanged + 1))
  else
    echo "[create] milestone $ms"; created=$((created + 1))
    if [ "$APPLY" -eq 1 ]; then gh api "repos/$REPO/milestones" -f "title=$ms" --silent < /dev/null; fi
  fi
done < "$WORK/milestones.txt"

# ---------------------------------------------------------------- issues
# The list is read on file descriptor 3 so that gh cannot consume it.
while IFS=$'\t' read -r id prio ms title <&3; do
  found="$(matches "$id")"
  if [ -n "$found" ]; then
    IFS=$'\t' read -r number _ current labels <<< "$found"
    changes=(); notes=""
    if [ "$current" = "-" ]; then
      changes+=(--milestone "$ms"); notes="set milestone $ms"
    elif [ "$current" != "$ms" ]; then
      echo "[warning] #$number $id has milestone '$current' instead of '$ms'. Left unchanged."
    fi
    if [[ "$labels" != *",$LABEL,"* ]]; then
      changes+=(--add-label "$LABEL"); notes="${notes:+$notes, }add label $LABEL"
    fi
    if [ ${#changes[@]} -eq 0 ]; then
      echo "[exists] #$number $title"; unchanged=$((unchanged + 1))
    else
      echo "[update] #$number $id: $notes"; updated=$((updated + 1))
      if [ "$APPLY" -eq 1 ]; then gh issue edit "$number" --repo "$REPO" "${changes[@]}"; fi
    fi
    continue
  fi
  echo "[create] issue $title  (${ms:0:2}, $prio)"; created=$((created + 1))
  if [ "$APPLY" -eq 1 ]; then
    gh issue create --repo "$REPO" --title "$title" --body-file "$WORK/$id.md" \
      --label "$LABEL" --milestone "$ms" --assignee "@me"
    sleep "${ISSUE_DELAY:-2}"   # stay well within GitHub rate limits
  fi
done 3< "$WORK/index.tsv"

echo
echo "Summary: create=$created  update=$updated  unchanged=$unchanged"
if [ "$APPLY" -eq 0 ]; then echo "Simulation only. Review the list, then run again with --apply."; fi
