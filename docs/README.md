# Documentation

| Folder | Content |
|---|---|
| [`diagram/`](diagram/) | Mermaid sources (`.mmd`), the editable version of every diagram |
| [`img/`](img/) | SVG exports used by the main README |
| [`backlog/`](backlog/) | Product backlog and user stories |

When a diagram changes, edit the `.mmd` file and export it again so that both versions stay aligned:

```bash
npx -p @mermaid-js/mermaid-cli mmdc -i docs/diagram/<name>.mmd -o docs/img/<name>.svg -b white
```
