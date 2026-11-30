#!/usr/bin/env bash
set -eu

cd -- "$(dirname -- "$0")/.."
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT

javac --release 17 -encoding UTF-8 -d "$tmp" src/translator/*.java

cli() {
    java -cp "$tmp" translator.Main "$@"
}

reject() {
    local status=0
    cli "$@" >"$tmp/out" 2>"$tmp/err" || status=$?
    if [[ "$status" != 1 || -s "$tmp/out" || ! -s "$tmp/err" ]]; then
        echo "Ожидались код 1, пустой stdout и сообщение в stderr: $*" >&2
        exit 1
    fi
}

check_value() {
    printf '%s\n' "$1" >"$tmp/input"
    printf '%s' "$2" >"$tmp/expected"
    cli --input "$tmp/input" >"$tmp/out"
    diff -u "$tmp/expected" "$tmp/out"
}

for file in examples/*.cfg; do
    cli --input "$file" >"$tmp/out"
    diff -u "${file%.cfg}.toml" "$tmp/out"
done

while IFS= read -r source || [[ -n "$source" ]]; do
    printf '%s\n' "$source" >"$tmp/input"
    reject --input "$tmp/input"
    grep -Eq '^Ошибка: [0-9]+:[0-9]+:' "$tmp/err"
done < tests/invalid.txt

reject
reject --input "$tmp/absent"
reject --other "$tmp/input"
reject --input "$tmp/input" extra

: >"$tmp/input"
reject --input "$tmp/input"

printf 'table([\r\n; комментарий\r\n  Bad = 0o1])' >"$tmp/input"
reject --input "$tmp/input"
grep -q '^Ошибка: 3:3:' "$tmp/err"

check_value 'table([]); конец' ''
check_value 'n: ^{- 0 7} table([x = ^{/ n 2}, y = ^{mod n 2}])' $'x = -3\ny = -1\n'
check_value 'table([x = ^{sqrt 15}])' $'x = 3\n'
check_value 'table([a = table([b = table([c = 0O17])])])' $'a = {b = {c = 15}}\n'
check_value 'n: ^{+ 0o7 1} table([n = ^{n}])' $'n = 8\n'

echo 'Все тесты пройдены.'