#!/usr/bin/env bash
set -euo pipefail

: "${IMAGE:?IMAGE is required}"
: "${DIGEST:?DIGEST is required}"
: "${SOURCE_SHA:?SOURCE_SHA is required}"
[[ "$DIGEST" =~ ^sha256:[0-9a-f]{64}$ ]] || {
  echo "Invalid published image digest: $DIGEST" >&2
  exit 1
}
[[ "$SOURCE_SHA" =~ ^[0-9a-f]{40}$ ]] || {
  echo "Invalid source commit: $SOURCE_SHA" >&2
  exit 1
}

git config user.name "github-actions[bot]"
git config user.email "41898282+github-actions[bot]@users.noreply.github.com"

for attempt in 1 2 3; do
  git fetch origin refs/heads/main
  git checkout -B gitops-image-update FETCH_HEAD

  file=deploy/kustomization.yaml
  sources=deploy/.image-sources.yaml
  if ! git merge-base --is-ancestor "$SOURCE_SHA" HEAD; then
    echo "Source commit is not an ancestor of main: $SOURCE_SHA" >&2
    exit 1
  fi
  previous=$(yq -r '.images[strenv(IMAGE)] // ""' "$sources")
  if [[ -n "$previous" ]]; then
    if ! [[ "$previous" =~ ^[0-9a-f]{40}$ ]] || ! git merge-base --is-ancestor "$previous" "$SOURCE_SHA"; then
      echo "Refusing stale or unrelated source commit $SOURCE_SHA; last source for $IMAGE is $previous" >&2
      exit 1
    fi
  fi

  count=$(yq '[.images[] | select(.name == strenv(IMAGE))] | length' "$file")
  if [[ "$count" != 1 ]]; then
    echo "Expected exactly one image entry for $IMAGE, found $count" >&2
    exit 1
  fi

  current=$(yq '[.images[] | select(.name == strenv(IMAGE) and .digest == strenv(DIGEST) and (has("newTag") | not))] | length' "$file")
  if [[ "$previous" == "$SOURCE_SHA" && "$current" == 1 ]]; then
    echo "Image is already up to date"
    exit 0
  fi

  before=$(mktemp)
  yq -o=json "$file" >"$before"
  yq -i '(.images[] | select(.name == strenv(IMAGE))) |= (del(.newTag) | .digest = strenv(DIGEST))' "$file"
  yq -o=json "$file" | jq -e --slurpfile before "$before" --arg image "$IMAGE" --arg digest "$DIGEST" \
    '. == ($before[0] | (.images[] | select(.name == $image)) |= (del(.newTag) | .digest = $digest))' >/dev/null
  rm "$before"

  yq -i '.images[strenv(IMAGE)] = strenv(SOURCE_SHA)' "$sources"
  if git diff --quiet -- "$file" "$sources"; then
    echo "Image is already up to date"
    exit 0
  fi

  git add "$file" "$sources"
  git commit -m "chore: update ${IMAGE##*/} deployment image"
  if git push origin HEAD:refs/heads/main; then
    exit 0
  fi
  echo "Push failed on attempt $attempt; fetching main and reapplying" >&2
done

echo "Unable to push image update after 3 attempts; check branch protection and token permissions" >&2
exit 1
