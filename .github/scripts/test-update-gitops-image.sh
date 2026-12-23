#!/usr/bin/env bash
set -euo pipefail

project=$(git rev-parse --show-toplevel)
script=$project/.github/scripts/update-gitops-image.sh
root=$(mktemp -d)
trap 'rm -rf "$root"' EXIT
remote=$root/remote.git
backend=ghcr.io/mastercookvn/mastercookvn/backend
web=ghcr.io/mastercookvn/mastercookvn/web
a=sha256:$(printf 'a%.0s' {1..64})
b=sha256:$(printf 'b%.0s' {1..64})
c=sha256:$(printf 'c%.0s' {1..64})

mkdir "$root/seed"
git init --bare --initial-branch=main "$remote" >/dev/null
git -C "$root/seed" init --initial-branch=main >/dev/null
git -C "$root/seed" config user.name Test
git -C "$root/seed" config user.email test@example.invalid
mkdir -p "$root/seed/deploy"
cat >"$root/seed/deploy/kustomization.yaml" <<'YAML'
apiVersion: kustomize.config.k8s.io/v1beta1
kind: Kustomization
images:
  - name: ghcr.io/mastercookvn/mastercookvn/backend
    newTag: release-required
  - name: ghcr.io/mastercookvn/mastercookvn/web
    newTag: release-required
YAML
printf 'images: {}\n' >"$root/seed/deploy/.image-sources.yaml"
git -C "$root/seed" add deploy
git -C "$root/seed" commit -m initial >/dev/null
old=$(git -C "$root/seed" rev-parse HEAD)
git -C "$root/seed" commit --allow-empty -m newer-source >/dev/null
new=$(git -C "$root/seed" rev-parse HEAD)
git -C "$root/seed" commit --allow-empty -m newest-source >/dev/null
newest=$(git -C "$root/seed" rev-parse HEAD)
git -C "$root/seed" remote add origin "$remote"
git -C "$root/seed" push origin main >/dev/null
git clone "$remote" "$root/a" >/dev/null 2>&1
git clone "$remote" "$root/b" >/dev/null 2>&1

update() {
  local clone=$1
  shift
  (cd "$root/$clone" && env "$@" bash "$script")
}

head_of_main() {
  git --git-dir="$remote" rev-parse main
}

assert_images() {
  local backend_digest=$1 web_digest=$2
  git --git-dir="$remote" show main:deploy/kustomization.yaml |
    yq -o=json | jq -e --arg backend "$backend_digest" --arg web "$web_digest" \
    '[.images[] | select(.name | endswith("/backend")) | .digest] == [$backend] and
       ([.images[] | select(.name | endswith("/web")) | .digest] == [$web])' >/dev/null
}

update a IMAGE="$backend" DIGEST="$a" SOURCE_SHA="$old"
update b IMAGE="$web" DIGEST="$b" SOURCE_SHA="$old"
assert_images "$a" "$b"

before=$(head_of_main)
update a IMAGE="$backend" DIGEST="$a" SOURCE_SHA="$old"
test "$before" = "$(head_of_main)"

# Verify the workflows' default gate and exercise their actual update command with a stub.
mkdir -p "$root/gate/.github/scripts"
cat >"$root/gate/.github/scripts/update-gitops-image.sh" <<'HOOK'
#!/usr/bin/env bash
touch invoked
HOOK
for workflow in backend web; do
  file=$project/.github/workflows/$workflow.yaml
  yq -o=json "$file" | jq -e '
    .jobs.release as $job |
    [$job.steps | to_entries[] | select(.value.id == "publish")] as $publish |
    [$job.steps | to_entries[] | select(.value.name == "Update GitOps image")] as $update |
    ($publish | length) == 1 and ($update | length) == 1 and
    $publish[0].key < $update[0].key and
    $publish[0].value.uses == "docker/build-push-action@v6" and
    $publish[0].value.with.push == true and
    ($publish[0].value["continue-on-error"] // false) == false and
    ($job["continue-on-error"] // false) == false and
    $job.concurrency["cancel-in-progress"] == false and
    ($update[0].value | has("if") | not) and
    $update[0].value.env.DIGEST == "${{ steps.publish.outputs.digest }}" and
    $update[0].value.env.SOURCE_SHA == "${{ github.sha }}" and
    $update[0].value.run == "bash .github/scripts/update-gitops-image.sh"
  ' >/dev/null
  test "$(yq -r '.jobs.release.concurrency.group' "$file")" = "gitops-release-$workflow"
  command=$(yq -r '.jobs.release.steps[] | select(.name == "Update GitOps image") | .run' "$file")
  if (exit 42); then
    (cd "$root/gate" && bash -c "$command")
  fi
  test ! -e "$root/gate/invoked"
  test "$before" = "$(head_of_main)"
  if (exit 0); then
    (cd "$root/gate" && bash -c "$command")
  fi
  test -e "$root/gate/invoked"
  rm "$root/gate/invoked"
done

# A slower older backend release loses a push race to a newer source.
cat >"$root/a/.git/hooks/pre-push" <<HOOK
#!/usr/bin/env bash
if [ ! -f '$root/same-race' ]; then
  touch '$root/same-race'
  cd '$root/b'
  IMAGE='$backend' DIGEST='$c' SOURCE_SHA='$new' bash '$script'
fi
HOOK
chmod +x "$root/a/.git/hooks/pre-push"
if update a IMAGE="$backend" DIGEST="$b" SOURCE_SHA="$old" >"$root/stale.log" 2>&1; then
  echo "Stale update unexpectedly succeeded" >&2
  exit 1
fi
test -f "$root/same-race"
grep -q 'Push failed on attempt 1' "$root/stale.log"
grep -q 'Refusing stale or unrelated source commit' "$root/stale.log"
assert_images "$c" "$b"

# A competing web update lands after backend fetch but before its push.
cat >"$root/a/.git/hooks/pre-push" <<HOOK
#!/usr/bin/env bash
if [ ! -f '$root/cross-race' ]; then
  touch '$root/cross-race'
  cd '$root/b'
  IMAGE='$web' DIGEST='$c' SOURCE_SHA='$new' bash '$script'
fi
HOOK
chmod +x "$root/a/.git/hooks/pre-push"
update a IMAGE="$backend" DIGEST="$b" SOURCE_SHA="$new"
assert_images "$b" "$c"

# Even an unchanged digest advances the source watermark, preventing stale releases.
before=$(head_of_main)
update b IMAGE="$web" DIGEST="$c" SOURCE_SHA="$newest"
test "$before" != "$(head_of_main)"
git --git-dir="$remote" show main:deploy/.image-sources.yaml |
  IMAGE="$web" yq -r '.images[strenv(IMAGE)]' | grep -Fx "$newest"
before=$(head_of_main)
if update b IMAGE="$web" DIGEST="$a" SOURCE_SHA="$new" >"$root/stale-noop.log" 2>&1; then
  echo "Stale update after unchanged digest unexpectedly succeeded" >&2
  exit 1
fi
grep -q 'Refusing stale or unrelated source commit' "$root/stale-noop.log"
test "$before" = "$(head_of_main)"
assert_images "$b" "$c"
before=$(head_of_main)
update b IMAGE="$web" DIGEST="$c" SOURCE_SHA="$newest"
test "$before" = "$(head_of_main)"

# Permanent push rejection must fail visibly without moving main.
cat >"$root/a/.git/hooks/pre-push" <<'HOOK'
#!/usr/bin/env bash
exit 1
HOOK
chmod +x "$root/a/.git/hooks/pre-push"
before=$(head_of_main)
if update a IMAGE="$backend" DIGEST="$c" SOURCE_SHA="$new" >"$root/rejected.log" 2>&1; then
  echo "Rejected push unexpectedly succeeded" >&2
  exit 1
fi
grep -q 'Unable to push image update after 3 attempts' "$root/rejected.log"
test "$before" = "$(head_of_main)"

echo "GitOps release update tests passed"
