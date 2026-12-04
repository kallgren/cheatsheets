# Cheat Sheets live in one Markdown file in a gist

All Categories and Cheat Sheets come from one file, `cheatsheets.md`, in a GitHub gist. Each `#` heading is a Category, each `##` heading under it is a Cheat Sheet, and a sheet's own headings start at `###`. Document order is display order. Because the file name is fixed, the app fetches its raw-latest URL directly, the same way OnTop fetches its gist files. That means no GitHub API, no rate limit, no file discovery and no ordering scheme. It also keeps the stale-while-revalidate cache, the parse-before-swap rule and the Demo Sheets fallback that OnTop's ADR 0005 already established.

## Considered Options

- **Notion via a serverless proxy.** Editing would be nicer, but the Notion API rejects browser requests and needs a secret token. That means a Vercel function, a second deploy target and a block-to-Markdown conversion, which is more work than the rest of the app combined. UpNote, the author's current notes app, has no public API at all.
- **One gist file per Category** (`cleaning.md`, …). The app would need the Gist API to list unknown file names (rate-limited to 60 requests an hour without a token), and the API sorts files alphabetically, so ordering would need number prefixes in the file names. The gist web editor shows every file on one page anyway, so splitting files doesn't make editing easier.
- **One gist file per Cheat Sheet with the Category in the file name** (`cleaning--kitchen.md`). Same API and ordering problems, plus awkward file names to type on a phone.

## Consequences

- Sheet bodies can't use `#` or `##` headings. Those levels are the structure.
- Routes are slugs built from heading text, so renaming a heading breaks bookmarks to it. That's accepted for now.
- Gist raw URLs are CDN-cached for about 5 minutes, so edits show up with that delay.
- If the Source moves to Notion later, only the fetch-and-parse step changes. Everything else works on a list of Categories with their Cheat Sheets, not on the file.
