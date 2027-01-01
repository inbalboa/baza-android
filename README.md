# Baza

An Android notes app with the storage model and format of [Notable](https://github.com/notable/notable).

## Description

- **Plain Markdown files.** Notes are Markdown files (`.md`, `.markdown`) in `notes/` and its subfolders, with YAML front matter (`title`, `tags`, `created`, `modified`, `favorited`); values are written back under the key the file already uses (`date`, `categories`, …), and keys other apps write (`pinned`, `deleted`, `attachments`, …) are kept as they are. Images, audio and video go to `attachments/` and are linked as `@attachment/<name>`; note templates live in `templates/`, so they sync too. There is no trash: deleting a note removes its file, which stays in the git history.
- **Git sync.** Every change is a commit; sync is fetch → merge → push (on app start, a few seconds after an edit, on pull-to-refresh, or from *Settings → Git sync*). Conflicting hunks keep the local version; the other side stays in the history. HTTPS with a personal access token.
- **Tags, not folders.** `a/b` nests under `a`. Tags can be renamed or removed in every note at once.
- **Reading view.** Rendered natively: tables, task lists, `~~strikethrough~~`, `==highlight==`, GitHub-style alerts (`> [!NOTE]`), code highlighting (offline), Mermaid diagrams (```` ```mermaid ```` or `<pre class="mermaid">`) and images from `attachments/` or the web. Math, footnotes, `++underline++` and other HTML (`<audio>` and `<video>` too) are not rendered; they stay in the file for apps that do.
- **Tech stack.** Jetpack Compose, Material 3, Hilt, MVVM.

## Acknowledgements

Baza is a fork of [OpenNote](https://github.com/YangDai2003/OpenNote-Compose) by Yang Dai; the editor and UI are based on it.

## License

This project is licensed under GPL-3.0; see the [LICENSE](LICENSE) file for details.
