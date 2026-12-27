# SpriteCook skills

The `spritecook-*` folders here are SpriteCook's own skills, copied unchanged from https://github.com/SpriteCook/skills at commit `1d08cd444205d5d56fb9734d554b6ff1ea2758b0` (21 December 2026).

- **Why they're copied:** cloud sessions ignore plugins listed in a project's settings, so `/plugin install` can't share them.
- **Left out:** `spritecook-use-assets-in-godot` and `spritecook-use-dual-grid-tilesets`, which are for other kinds of game, and the settings files for OpenAI's tools.
- **To update:** copy the folders again, read what changed, and put the new commit above. Keep this project's own rules in `.claude/agents/artist.md`, not in these folders.
- **To connect:** add `https://mcp.spritecook.ai/mcp/claude` as a custom connector at https://claude.ai/customize/connectors, and sign in to SpriteCook. New sessions then have its tools. Don't also list that address in a `.mcp.json` here: it could be used in place of the signed-in connector.

## License

MIT License

Copyright (c) 2025 SpriteCook

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
