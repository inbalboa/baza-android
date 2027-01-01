# Baza

An Android notes app with the storage model and format of [Notable](https://github.com/notable/notable).

## Description

- **Plain Markdown files.** Notes live in `notes/*.md` with YAML front matter (`title`, `tags`, `created`, `modified`); keys other apps write (`pinned`, `favorited`, `deleted`, `attachments`, …) are kept as they are. Images, audio and video go to `attachments/` and are linked as `@attachment/<name>`.
- **Git sync.** Every change is a commit; sync is fetch → merge → push (on app start, a few seconds after an edit, on pull-to-refresh, or from *Settings → Git sync*). Conflicting hunks keep the local version; the other side stays in the history. HTTPS with a personal access token.
- **Tags, not folders.** `a/b` nests under `a`. Tags can be renamed or removed in every note at once.
- **Reading view.** Supports KaTeX math (`$…$`, `$$…$$`), Mermaid diagrams (`<pre class="mermaid">`), Prism code highlighting (languages load from jsDelivr), tables, task lists, footnotes, `==highlight==`, `++underline++` and GitHub-style alerts (`> [!NOTE]`).
- **Tech stack.** Jetpack Compose, Material 3, Hilt, MVVM.

## Acknowledgements

Baza is a fork of [OpenNote](https://github.com/YangDai2003/OpenNote-Compose) by Yang Dai; the editor and UI are based on it.

## License

This project is licensed under GPL-3.0; see the [LICENSE](LICENSE) file for details.
