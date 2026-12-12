package com.safemode.llconnect.ui.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PickedFileTest {

    @Test fun knownMimeTypeDecidesTheExtension() {
        assertEquals("pdf", uploadExtension("invoice.pdf", "application/pdf"))
        assertEquals("jpg", uploadExtension("IMG_0042.JPEG", "image/jpeg"))
        // Some gallery providers hand out a bare id with no extension.
        assertEquals("png", uploadExtension("1000012345", "image/png"))
    }

    @Test fun genericMimeTypeFallsBackToTheFileName() {
        assertEquals("pdf", uploadExtension("Invoice.PDF", "application/octet-stream"))
        assertEquals("docx", uploadExtension("quote.docx", null))
    }

    @Test fun unsupportedTypesAreRejected() {
        assertNull(uploadExtension("clip.mp4", "video/mp4"))
        assertNull(uploadExtension("noextension", null))
    }

    @Test fun extensionMapsBackToItsMimeType() {
        assertEquals("image/jpeg", uploadMimeType("jpg"))
        assertEquals("application/pdf", uploadMimeType("pdf"))
    }
}
