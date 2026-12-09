Digger extracts contribution metadata from Git history for CI and reporting workflows.
**Use `--format=json` for automation** and text mode when writing output files.

Typical build script usage:

```
digger current-contribution-data --format=json path/to/repo
digger all-contribution-data --format=json path/to/repo
```

| Command                     | Purpose                                             |
|-----------------------------|-----------------------------------------------------|
| `current-contribution-data` | Data since the latest version tag                   |
| `all-contribution-data`     | Data grouped across all tagged contribution windows |
| `generate-settings-file`    | Print or write a `.digger` file of default settings |
| `guide`                     | Fit-check, best practices, and workflow philosophy  |

For fit assessment and philosophy: digger guide
