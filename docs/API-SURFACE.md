# Paperless-ngx API surface

Based on the Paperless-ngx REST API OpenAPI schema served at
`https://paperless.happyhobo.stream/api/schema/` (schema version `6.0.0 (10)`).

Scope: read/list/search documents, upload a document, tag documents. No
deletions, no bulk edit, no workflows, mail, sharing, OCR editing or config.

All 17 tools below are implemented; tool names are shown next to each endpoint.

All endpoints use `Authorization: Token <PAPERLESS_TOKEN>`.

## Recommended endpoints

### Read / list / search

| # | Method | Endpoint | Purpose | Key parameters |
| --- | --- | --- | --- | --- |
| 1 | `GET` | `/api/status/` | Connectivity and auth diagnostics (`pl_system_status`) | none |
| 2 | `GET` | `/api/documents/` | List and search documents (`pl_list_documents`) | `text`, `title_search`, `query`, `page`, `page_size`, `ordering`, `tags__id__all`, `tags__id__in`, `tags__name__icontains`, `correspondent__id`, `correspondent__name__icontains`, `document_type__id`, `document_type__name__icontains`, `storage_path__id`, `created__date__gte`/`lte`, `added__date__gte`/`lte`, `archive_serial_number`, `is_in_inbox`, `is_tagged`, `has_duplicates` |
| 3 | `GET` | `/api/documents/{id}/` | One document: metadata, OCR `content`, tag ids, correspondent, document type, notes, custom fields (`pl_get_document`) | none |
| 4 | `GET` | `/api/documents/{id}/metadata/` | File metadata: checksums, sizes, MIME type, archive info, barcodes, language (`pl_get_document_metadata`) | none |
| 5 | `GET` | `/api/documents/{id}/download/` | Original or archived file bytes (`pl_download_document`) | `original=true` for original; default archive |
| 6 | `GET` | `/api/documents/{id}/preview/` | Rendered preview (`pl_get_document_preview`) | none |
| 7 | `GET` | `/api/documents/{id}/thumb/` | Thumbnail image (`pl_get_document_thumbnail`) | none |
| 8 | `GET` | `/api/documents/{id}/notes/` | Notes on the document (`pl_list_document_notes`) | none |
| 9 | `GET` | `/api/search/` | Global search across documents and taxonomies (`pl_search`) | `query` (required), `db_only` |
| 10 | `GET` | `/api/tags/` | List/search tags to resolve names to ids (`pl_list_tags`) | `name__icontains`, `page`, `page_size`, `ordering` |
| 11 | `GET` | `/api/correspondents/` | Resolve correspondent names to ids (`pl_list_correspondents`) | `name__icontains`, `page`, `page_size`, `ordering` |
| 12 | `GET` | `/api/document_types/` | Resolve document type names to ids (`pl_list_document_types`) | `name__icontains`, `page`, `page_size`, `ordering` |
| 13 | `GET` | `/api/tasks/` | Follow an upload/consumption task (`pl_list_tasks`) | `task_id`, `status`, `task_type`, `page`, `page_size` |

Notes:

- `/api/documents/` returns paginated results (`count`, `next`, `previous`,
  `results`) with full `Document` objects; `content` is the OCR text and can be
  large, so list tools should project or drop it.
- `/api/documents/` query filters use Django-style names; simple full-text
  search is via `text`, title-only via `title_search`, advanced via `query`
  (Tantivy). The legacy `title_content` parameter is not exposed.
- `/api/documents/{id}/download/`, `preview/` and `thumb/` return binary
  content, which the MCP tools expose as embedded resource/image content.
- `/api/search/` overlaps `/api/documents/?text=...`; use the documents
  endpoint as primary and treat global search as optional.

### Add document and tag

| # | Method | Endpoint | Purpose | Key parameters / body |
| --- | --- | --- | --- | --- |
| 14 | `POST` | `/api/documents/post_document/` | Upload a document (multipart) (`pl_upload_document`) | `document` (file, required), `title`, `created`, `correspondent`, `document_type`, `storage_path`, `tags` (repeated tag ids), `archive_serial_number` |
| 15 | `POST` | `/api/tags/` | Create a tag if missing (`pl_create_tag`) | JSON: `name` (required), `color`, `parent`, `is_inbox_tag`, `match`, `matching_algorithm` |
| 16 | `PATCH` | `/api/documents/{id}/` | Add tags to a document (`pl_tag_document`); reads current tags and sends the merged id array | JSON: `tags` (full id array) |
| 17 | `PATCH` | `/api/documents/{id}/` | Update document metadata (`pl_update_document`): title, created date, correspondent, document type, storage path, archive serial number; clear flags set nullable fields to null | JSON: only the fields being changed |

Upload flow:

1. Resolve tag names via `GET /api/tags/?name__iexact=...`; create missing
   tags with `POST /api/tags/`.
2. `POST /api/documents/post_document/` with `document` plus optional metadata
   and tag ids. It returns a Celery task id (string) and consumption is
   asynchronous.
3. Poll `GET /api/tasks/?task_id=<task_id>` until `status` is `success` or
   `failure`; `related_document_ids` gives the new document id(s).
4. To tag an existing document, read `tags` via `GET /api/documents/{id}/`,
   merge new ids, then `PATCH /api/documents/{id}/` with the full array.

## Explicitly out of scope

- All `DELETE` endpoints, including `/api/documents/{id}/` delete,
  `/api/documents/delete/` bulk delete, `/api/trash/*`, notes delete and
  version/delete endpoints.
- Mutating non-tag endpoints: bulk edit, merge, email, PDF editing, rotate,
  reprocess, share links, workflows, mail accounts/rules, OCR templates,
  users/groups/permissions, config, saved views.
