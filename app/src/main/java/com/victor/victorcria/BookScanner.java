package com.victor.victorcria;

/** Varredura recursiva da pasta de livros (PDFs) via SAF. */
public final class BookScanner {
    private BookScanner() { }

    public static java.util.List<ViewHolders.ScannedBook> scanTree(android.content.Context ctx, android.net.Uri treeUri, java.util.function.IntSupplier generation, int expectedGeneration) {
        java.util.List<ViewHolders.ScannedBook> result = new java.util.ArrayList<>();
        java.util.ArrayDeque<String[]> stack = new java.util.ArrayDeque<>();
        try {
            stack.push(new String[]{android.provider.DocumentsContract.getTreeDocumentId(treeUri), ""});
        } catch (Exception e) {
            return null; // erro de leitura não é pasta vazia
        }
        java.util.Set<String> visited = new java.util.HashSet<>();
        String[] cols = {"document_id", "_display_name", "mime_type", "_size", "last_modified"};
        while (!stack.isEmpty()) {
            if (generation.getAsInt() != expectedGeneration) return null;
            String[] cur = stack.pop();
            String docId = cur[0], path = cur[1];
            if (!visited.add(docId)) continue;
            android.database.Cursor cursor = null;
            try {
                cursor = ctx.getContentResolver().query(
                    android.provider.DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId),
                    cols, null, null, null);
                if (cursor == null) return null;
                while (cursor.moveToNext()) {
                    String childId = cursor.getString(0);
                    String name = cursor.getString(1);
                    String mime = cursor.getString(2);
                    if (childId == null || name == null) continue;
                    if ("vnd.android.document/directory".equals(mime)) {
                        stack.push(new String[]{childId, path.isEmpty() ? name : path + "/" + name});
                    } else if ("application/pdf".equals(mime) || name.toLowerCase(java.util.Locale.ROOT).endsWith(".pdf")) {
                        ViewHolders.ScannedBook b = new ViewHolders.ScannedBook();
                        b.documentId = childId;
                        b.id = childId;
                        b.title = name.replaceAll("(?i)\\.pdf$", "");
                        b.uri = android.provider.DocumentsContract.buildDocumentUriUsingTree(treeUri, childId).toString();
                        b.folderPath = path;
                        try { b.size = cursor.isNull(3) ? 0 : cursor.getLong(3); } catch (Exception ignored) { }
                        try { b.modified = cursor.isNull(4) ? 0 : cursor.getLong(4); } catch (Exception ignored) { }
                        if (visited.add("book:" + childId)) result.add(b);
                    }
                }
            } catch (Exception e) {
                // falha parcial não pode apagar livros da biblioteca
                if (cursor != null) cursor.close();
                return null;
            } finally {
                if (cursor != null) cursor.close();
            }
        }
        result.sort((a, b) -> a.title.compareToIgnoreCase(b.title));
        return result;
    }
}
