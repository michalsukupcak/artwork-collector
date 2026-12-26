#!/usr/bin/env bash
# Checks the published site from outside, without signing in: it opens, and the bucket is read-only.
set -euo pipefail
cd "$(dirname "$0")"
SITE="https://artwork-collector.web.app/"
FILES="$(python3 -c 'import build; print(build.FILES)')"
answer() { curl --silent --show-error --output /dev/null --write-out '%{http_code}' --retry 3 "$@"; }
expect() { # expect CODE WHAT CURL-ARGUMENTS...
  local want="$1" what="$2" got; shift 2
  got="$(answer "$@")"
  [[ "$got" =~ ^($want)$ ]] || { echo "$what: got $got instead of $want" >&2; exit 1; }
  echo "ok: $what"
}

expect 200 "the site opens" "$SITE"
curl --silent --head "$SITE" | grep -qi '^x-robots-tag: noindex' || { echo "search engines are not told to stay away" >&2; exit 1; }
expect 200 "the collection can be read" "${FILES}v1%2Fcollection.json?alt=media"
curl --silent --compressed "${FILES}v1%2Fcollection.json?alt=media" | cmp - ../_data/collection.json
picture="$(python3 -c 'import build, json; print(next(iter(build.pictures_of(json.load(open("../_data/collection.json"))["artists"]))).replace("/", "%2F"))')"
expect 200 "a picture can be read" "$FILES$picture?alt=media"
expect "401|403" "the bucket cannot be listed" "${FILES%/}"
expect "401|403" "nothing can be uploaded" -X POST -H 'Content-Type: image/webp' --data x "${FILES%/}?name=pictures%2Fintruder.webp"
expect "401|403" "nothing can be deleted" -X DELETE "$FILES$picture"
