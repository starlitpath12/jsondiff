# jsondiff

`jsondiff` is a small Java command-line tool that compares two JSON
documents and reports their semantic differences. It can print a
human-readable summary or emit an RFC 6902 JSON Patch, and exits with a
status code suitable for use in scripts and CI pipelines.

## Features

- Recursive comparison of objects, arrays, and scalar values
- Added (`+`), removed (`-`), and changed (`~`) entries with JSON Pointer paths
- Optional RFC 6902 JSON Patch output (`--patch`)
- Optional compact JSON Patch output (`--compact`, with `--patch`)
- Configurable JSON Patch indentation (`--indent`, with `--patch`)
- Optional unordered array comparison (`--ignore-order`)
- Optional ANSI color output (`--color`) and `--no-color`
- Ignore differences at or under selected JSON Pointer paths (`--ignore`)
- Read ignore paths from a file (`--ignore-file`)
- Prefix all reported JSON Pointer paths (`--base-path`, with aliases)
- Write results to a file (`--output`, `-o`)
- Print only a summary of difference counts (`--summary`, with aliases)
- Reads files or stdin (`-`)
- Print version information (`--version`)
- Exit codes: `0` equal, `1` differences, `2` error

## Requirements

- JDK 17 or newer
- Apache Maven 3.8 or newer

## Build

```bash
mvn -q -DskipTests package
```

This produces `target/jsondiff.jar`, an executable fat jar.

## Run

```bash
java -jar target/jsondiff.jar left.json right.json
```

### Examples

`left.json`:

```json
{
  "name": "app",
  "version": 1,
  "tags": ["a", "b"],
  "meta": { "owner": "alice", "count": 2 }
}
```

`right.json`:

```json
{
  "name": "app",
  "version": 2,
  "tags": ["a", "b", "c"],
  "meta": { "owner": "bob" }
}
```

```bash
$ java -jar target/jsondiff.jar left.json right.json
~ /version: 1 -> 2
+ /tags/2: "c"
~ /meta/owner: "alice" -> "bob"
- /meta/count: 2
```

JSON Patch output:

```bash
$ java -jar target/jsondiff.jar --patch left.json right.json
[
  {
    "op": "replace",
    "path": "/version",
    "value": 2
  },
  {
    "op": "add",
    "path": "/tags/2",
    "value": "c"
  },
  {
    "op": "replace",
    "path": "/meta/owner",
    "value": "bob"
  },
  {
    "op": "remove",
    "path": "/meta/count"
  }
]
```

Compact JSON Patch output:

```bash
$ java -jar target/jsondiff.jar --patch --compact left.json right.json
[{"op":"replace","path":"/version","value":2},{"op":"add","path":"/tags/2","value":"c"},{"op":"replace","path":"/meta/owner","value":"bob"},{"op":"remove","path":"/meta/count"}]
```

Indent JSON Patch output:

```bash
$ java -jar target/jsondiff.jar --patch --indent 4 left.json right.json
```

Ignore volatile fields:

```bash
java -jar target/jsondiff.jar --ignore /meta/updatedAt left.json right.json
```

Read ignore paths from a file:

```bash
printf '%s\n' '/meta/updatedAt' '/meta/requestId' > ignores.txt
java -jar target/jsondiff.jar --ignore-file ignores.txt left.json right.json
```

The ignore file contains one JSON Pointer path per line. Blank lines and
lines beginning with `#` are ignored.

Prefix reported paths for an embedded document:

```bash
java -jar target/jsondiff.jar --base-path /data left.json right.json
```

Write output to a file:

```bash
java -jar target/jsondiff.jar --output diff.txt left.json right.json
java -jar target/jsondiff.jar --patch -o patch.json left.json right.json
```

Print a summary of difference counts:

```bash
java -jar target/jsondiff.jar --summary left.json right.json
java -jar target/jsondiff.jar --count left.json right.json
```

Read from stdin:

```bash
cat right.json | java -jar target/jsondiff.jar left.json -
```

## Tests

```bash
mvn test
```

## Notes and limitations

- Array differences are reported by index. Removing an element from the
  middle of an array shifts later indices, which is reflected in the
  generated paths but may require care when applying patches by hand.
- `--ignore-order` compares arrays as multisets and, when they differ,
  reports a single replacement of the whole array.
- `--ignore` accepts a JSON Pointer path. Differences at or beneath that
  path are omitted from the output. The option may be repeated.
- `--ignore-file` reads one JSON Pointer path per line. Blank lines and
  lines beginning with `#` are ignored.
- `--base-path` prefixes every reported JSON Pointer path. Ignored paths
  are matched against those prefixed paths.
- `--summary` prints the total number of differences and counts of added,
  removed, and changed entries. Its aliases are `--count`, `--stats`, and
  `--totals`.

## License

MIT
