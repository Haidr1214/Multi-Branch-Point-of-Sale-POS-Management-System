#!/usr/bin/env bash
# Commits and lines of code per author, for the presentation slide "Git Version Control".
# Run inside the repository after everything is merged:  bash tools/git/stats.sh
# Generated demo data (V2__demo_data.sql), images, and merge commits are not counted as LOC.
set -euo pipefail
echo "Commits per author (merge commits excluded):"
git shortlog -sne --no-merges HEAD
echo
printf "%-34s %8s %8s %8s\n" "Author" "Commits" "Added" "Deleted"
git log --no-merges --format='%aN' | sort -u | while read -r author; do
  commits=$(git log --no-merges --author="$author" --format='%h' | wc -l)
  read -r add del < <(git log --no-merges --author="$author" --pretty=tformat: --numstat -- . \
      ':(exclude)src/main/resources/db/V2__demo_data.sql' ':(exclude)*.png' ':(exclude)*.jpg' ':(exclude)*.jpeg' \
    | awk '$1 ~ /^[0-9]+$/ {a+=$1; d+=$2} END {print a+0, d+0}')
  printf "%-34s %8s %8s %8s\n" "$author" "$commits" "$add" "$del"
done
echo
echo "Branches:"; git branch -a --format='%(refname:short)'
