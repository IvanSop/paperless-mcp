# paperless-mcp

MCP server that exposes a curated Paperless-ngx toolset to LLM clients.

- Java 25 (Gradle toolchain)
- Gradle 9.9.4 (wrapper included)
- Spring Boot 4.2.1
- Spring AI 2.1.1 (MCP server, WebMVC, streamable HTTP)

## Status

17 tools are implemented (read/list/search, add a document, update metadata,
tag it; no deletions). The API mapping is documented in
[docs/API-SURFACE.md](docs/API-SURFACE.md).

| Tool | Endpoint(s) | Purpose |
| --- | --- | --- |
| `pl_system_status` | `GET /api/status/` | Connectivity, auth and component health |
| `pl_list_documents` | `GET /api/documents/` | List, filter, full-text search documents; paginated |
| `pl_get_document` | `GET /api/documents/{id}/` | Document detail with OCR content, tags, notes |
| `pl_get_document_metadata` | `GET /api/documents/{id}/metadata/` | Checksums, sizes, MIME, archive info, barcodes |
| `pl_list_document_notes` | `GET /api/documents/{id}/notes/` | Notes on one document |
| `pl_download_document` | `GET /api/documents/{id}/download/` | Original or archived file as embedded resource |
| `pl_get_document_preview` | `GET /api/documents/{id}/preview/` | Rendered preview as embedded resource |
| `pl_get_document_thumbnail` | `GET /api/documents/{id}/thumb/` | Thumbnail as embedded resource |
| `pl_search` | `GET /api/search/` | Global search across documents and taxonomies |
| `pl_list_tags` | `GET /api/tags/` | List/search tags; paginated |
| `pl_list_correspondents` | `GET /api/correspondents/` | List/search correspondents; paginated |
| `pl_list_document_types` | `GET /api/document_types/` | List/search document types; paginated |
| `pl_create_tag` | `POST /api/tags/` | Create a tag |
| `pl_list_tasks` | `GET /api/tasks/` | Follow async consumption; paginated |
| `pl_upload_document` | `POST /api/documents/post_document/` | Multipart upload, optional metadata and tags |
| `pl_tag_document` | `GET` + `PATCH /api/documents/{id}/` | Add tags to an existing document |
| `pl_update_document` | `PATCH /api/documents/{id}/` | Update title, created date and other metadata |

There is no delete tool and `PaperlessClient` has no delete method.

### Pagination

Every list tool accepts `page` (default 1) and `pageSize` (default 25, max
100). Responses contain `results` plus `pagination` with `count`, `page`,
`pageSize`, `itemsOnPage`, `totalPages`, `hasNext`, `hasPrevious`, `nextPage`,
`previousPage` and a ready-to-relay `message`, for example:

`Page 1 of 3. 25 of 60 documents on this page. More results are available: request page 2.`

The message explicitly says when this is the last page. Models should relay
that message to the user when more results exist.

### Upload and tagging

- `pl_upload_document` accepts `contentBase64` with `filename` (portable over
  HTTP and STDIO) or `filePath` (a file on the MCP server's filesystem, e.g.
  local or mounted in Docker). Optional fields: `title`, `created`,
  `correspondentId`, `documentTypeId`, `storagePathId`, `archiveSerialNumber`,
  `tagNames`, `tagIds`, `createMissingTags`, `waitSeconds`.
- Upload returns `taskId`; consumption is asynchronous. Poll
  `pl_list_tasks(taskId=...)` until `status` is `success` or `failure`.
  `relatedDocumentIds` gives the new document id(s). `waitSeconds` (max 30)
  waits inline for the task and returns the new document summary on success.
- `pl_tag_document` resolves `tagNames`/`tagIds`, reads current tags, merges
  and PATCHes the full tag list. Existing tags are never removed.
- `tagNames` match case-insensitively. Missing names fail unless
  `createMissingTags=true` or the tag is created with `pl_create_tag`.

## Configure

Set environment variables:

| Variable | Required | Default | Description |
| --- | --- | --- | --- |
| `MCP_AUTH_TOKEN` | HTTP only | none | Bearer token that HTTP MCP clients must send; not needed for STDIO |
| `PAPERLESS_URL` | no | `http://localhost:8000` | Base URL of the Paperless-ngx instance |
| `PAPERLESS_PUBLIC_URL` | no | value of `PAPERLESS_URL` | Browser-facing base URL of Paperless-ngx, used in returned document links and `pl_system_status.url`. Set this when the MCP server reaches Paperless directly (e.g. `http://localhost:8000`) while clients use a reverse proxy (e.g. `https://paperless.example.com`) |
| `PAPERLESS_TOKEN` | yes | none | Paperless API token, sent as `Authorization: Token <token>` |
| `SERVER_PORT` | no | `8080` | HTTP port for the MCP server |

These are two separate secrets:

- `MCP_AUTH_TOKEN` protects this server: every inbound HTTP request must send
  `Authorization: Bearer <MCP_AUTH_TOKEN>`. Requests without it get 401.
- `PAPERLESS_TOKEN` is the upstream Paperless API token. It stays on the
  server, is never accepted as a tool argument, and never appears in tool
  output or errors.
- `PAPERLESS_PUBLIC_URL` only affects links returned to clients: each
  `DocumentSummary`/`DocumentDetail` has a `url` such as
  `https://paperless.example.com/documents/123/details`. The MCP server still
  uses `PAPERLESS_URL` for API calls.

Startup fails with a validation error when `PAPERLESS_TOKEN` is empty, or when
`MCP_AUTH_TOKEN` is empty in HTTP mode. The STDIO profile does not require
`MCP_AUTH_TOKEN` because it does not open a network port.

### Local per-user config

`application-<user.name>.yml` in the project root (for example
`application-isop.yml`) is imported automatically as optional config, so a
local machine can keep `paperless.url`, `paperless.token` and `mcp.auth.token`
there instead of exporting env vars. The file is gitignored and excluded from
the Docker build context; an absent file is ignored.

## Run over streamable HTTP

```bash
export PAPERLESS_URL=https://paperless.example.com
export PAPERLESS_TOKEN=...
export MCP_AUTH_TOKEN=...
./gradlew bootRun
```

The MCP endpoint is streamable HTTP at `http://localhost:8080/mcp`.
All requests require the `Authorization: Bearer <MCP_AUTH_TOKEN>` header.

Build and test:

```bash
./gradlew test
./gradlew build
java -jar build/libs/paperless-mcp-0.0.0-dev.jar
```

## Run over STDIO

Build the jar first, then let the MCP host spawn it with the `stdio` profile.
That profile disables the web server and the banner, and routes logs to stderr,
so stdout carries only MCP JSON-RPC messages. `MCP_AUTH_TOKEN` is not required.

```bash
export PAPERLESS_URL=https://paperless.example.com
export PAPERLESS_TOKEN=...
java -jar build/libs/paperless-mcp-0.0.0-dev.jar --spring.profiles.active=stdio
```

MCP client config (use the absolute jar path):

```json
{
  "mcpServers": {
    "paperless": {
      "command": "java",
      "args": [
        "-jar",
        "/absolute/path/to/paperless-mcp/build/libs/paperless-mcp-0.0.0-dev.jar",
        "--spring.profiles.active=stdio"
      ],
      "env": {
        "PAPERLESS_URL": "https://paperless.example.com",
        "PAPERLESS_TOKEN": "<PAPERLESS_TOKEN>"
      }
    }
  }
}
```

Use the packaged jar, not `bootRun`, for STDIO: Gradle writes its own output to
stdout.

## Docker

Build the image (multi-stage, Java 25):

```bash
docker build -t paperless-mcp:latest .
```

### HTTP

```bash
docker run -d --rm --name paperless-mcp \
  -p 8080:8080 \
  -e PAPERLESS_URL=https://paperless.example.com \
  -e PAPERLESS_PUBLIC_URL=https://paperless.example.com \
  -e PAPERLESS_TOKEN=... \
  -e MCP_AUTH_TOKEN=... \
  paperless-mcp:latest
```

### Compose

```bash
cp .env.example .env
# edit .env with the real tokens
docker compose up --build -d
```

`.env` is ignored by git. `MCP_PORT` in `.env` changes the published host port.

### STDIO via Docker

The same image runs as a STDIO MCP server. `-i` keeps stdin open; do not add
`-t` (a TTY would corrupt the JSON-RPC stream). `MCP_AUTH_TOKEN` is not needed.

```bash
docker run -i --rm \
  -e PAPERLESS_URL=https://paperless.example.com \
  -e PAPERLESS_TOKEN=... \
  paperless-mcp:latest --spring.profiles.active=stdio
```

## Project layout

```
src/main/java/stream/happyhobo/paperlessmcp/
  PaperlessMcpApplication.java
  client/PaperlessClient.java            HTTP client: auth, timeouts, JSON, multipart, errors
  client/BinaryResponse.java             raw bytes for download/preview/thumb
  client/PaperlessException.java         tool-safe error (no token)
  config/McpAuthProperties.java          inbound MCP bearer token
  config/PaperlessProperties.java        env/property binding and validation
  security/McpAuthFilter.java            requires Bearer token on inbound requests
  api/                                   Paperless API DTOs (OpenAPI shapes)
  model/                                 MCP response models + pagination metadata
  service/TagResolver.java               tag name -> id resolution/creation
  tools/                                 the 16 MCP tools
docs/API-SURFACE.md                      Paperless API mapping
```

Add a tool by creating a `@Component` with `@McpTool` methods. Spring
AI's annotation scanner registers it automatically. Use `PaperlessClient` for
all HTTP calls. Set `readOnlyHint`, `destructiveHint`, `idempotentHint` and
`openWorldHint` explicitly on every tool.
