package com.m1racle.reader.data.local

import java.util.Locale

/**
 * High-level document kind for library list + navigation.
 * Stored as TEXT in Room; Markdown is the default for pre-migration rows.
 */
enum class DocumentType {
    MARKDOWN,
    PDF,
    /** ZIP textbook package (entry Markdown under packages/). Navigates as Markdown. */
    MARKDOWN_PACKAGE,
    EPUB,
    ;

    companion object {
        const val MIME_PDF = "application/pdf"

        const val MIME_EPUB = "application/epub+zip"

        fun fromStorage(value: String?): DocumentType {
            return when (value?.uppercase(Locale.ROOT)) {
                PDF.name -> PDF
                MARKDOWN_PACKAGE.name -> MARKDOWN_PACKAGE
                EPUB.name -> EPUB
                else -> MARKDOWN
            }
        }

        /** Both intake paths store this exact type. Never upgrade a conflicting name to PDF. */
        fun importType(mimeType: String?, displayName: String?, pathSegment: String? = null): DocumentType? {
            val name = displayName?.trim()
            val segment = pathSegment?.substringAfterLast('/')?.trim()
            val mime = mimeType?.substringBefore(';')?.trim()?.lowercase(Locale.ROOT)
            val type = resolve(mime, name, segment)
            if (mime == MIME_EPUB && type != EPUB) return null
            if ((mime == MIME_PDF || mime == "application/x-pdf") && type != PDF) return null
            if (type == PDF && (hasNonPdfExtension(name) || hasNonPdfExtension(segment))) return null
            if (hasNonDocumentExtension(name) || hasNonDocumentExtension(segment)) return null
            if (type == MARKDOWN && !isMarkdownFileName(name) && !isMarkdownFileName(segment) &&
                !mime.orEmpty().startsWith("text/")) return null
            return type
        }

        fun isAllowedImport(mimeType: String?, displayName: String?, pathSegment: String? = null): Boolean =
            importType(mimeType, displayName, pathSegment) != null

        /** True when [name] has an extension and that extension is not pdf. */
        internal fun hasNonPdfExtension(name: String?): Boolean {
            if (name.isNullOrBlank()) return false
            val trimmed = name.trim()
            val dot = trimmed.lastIndexOf('.')
            if (dot <= 0 || dot == trimmed.length - 1) return false
            return !trimmed.endsWith(".pdf", ignoreCase = true)
        }

        /** Extensions that mark content as definitely not reader-readable text. */
        private val NON_DOCUMENT_EXTENSIONS = setOf(
            // raster / vector images
            "jpg", "jpeg", "png", "gif", "bmp", "webp", "heic", "heif", "tiff", "ico", "psd",
            // audio / video
            "mp4", "mov", "avi", "mkv", "webm", "flv", "wmv",
            "mp3", "wav", "ogg", "flac", "m4a", "aac", "wma",
            // archives / disk / executables
            "rar", "7z", "tar", "gz", "bz2", "xz", "iso", "dmg", "apk", "exe", "msi", "bin",
            // office suites
            "doc", "docx", "xls", "xlsx", "ppt", "pptx", "odt", "ods", "odp",
            // unsupported ebook containers
            "mobi", "azw3",
        )

        fun hasNonDocumentExtension(name: String?): Boolean {
            if (name.isNullOrBlank()) return false
            val trimmed = name.trim()
            val dot = trimmed.lastIndexOf('.')
            if (dot < 0 || dot == trimmed.length - 1) return false
            val ext = trimmed.substring(dot + 1).lowercase(Locale.ROOT)
            return ext in NON_DOCUMENT_EXTENSIONS
        }

        /** A named PDF or EPUB remains readable even when its provider reports ZIP. */
        fun resolve(mimeType: String?, displayName: String?, pathSegment: String? = null): DocumentType {
            val mime = mimeType?.substringBefore(';')?.trim()?.lowercase(Locale.ROOT)
            return namedType(displayName?.trim()) ?: namedType(pathSegment?.trim()) ?: when {
                mime == MIME_PDF || mime == "application/x-pdf" -> PDF
                mime == MIME_EPUB -> EPUB
                isZipMime(mime) -> MARKDOWN_PACKAGE
                else -> MARKDOWN
            }
        }

        private fun namedType(name: String?): DocumentType? = when {
            hasPdfExtension(name) -> PDF
            isEpubFileName(name) -> EPUB
            isMarkdownFileName(name) -> MARKDOWN
            isZipFileName(name) -> MARKDOWN_PACKAGE
            else -> null
        }

        fun isEpubFileName(name: String?): Boolean = name?.endsWith(".epub", ignoreCase = true) == true

        fun isZipFileName(name: String?): Boolean {
            if (name.isNullOrBlank()) return false
            return name.lowercase(Locale.ROOT).endsWith(".zip")
        }

        fun isZipMime(mimeType: String?): Boolean {
            val mime = mimeType?.lowercase(Locale.ROOT)?.trim().orEmpty()
            return mime == "application/zip" ||
                mime == "application/x-zip-compressed" ||
                mime == "application/x-zip"
        }

        fun isMarkdownFileName(name: String?): Boolean {
            if (name.isNullOrBlank()) return false
            val lower = name.lowercase(Locale.ROOT)
            return lower.endsWith(".md") ||
                lower.endsWith(".markdown") ||
                lower.endsWith(".txt")
        }

        fun hasPdfExtension(name: String?): Boolean {
            if (name.isNullOrBlank()) return false
            return name.lowercase(Locale.ROOT).endsWith(".pdf")
        }
    }
}
