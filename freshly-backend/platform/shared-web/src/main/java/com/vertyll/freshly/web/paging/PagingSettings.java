package com.vertyll.freshly.web.paging;

/**
 * What the links between the pages of a list are made with. The application gives it, since the key is a secret that no
 * module has to read.
 *
 * @param cursorKey the AES key that seals the cursors, 32 random bytes in Base64
 * @param publicUrl where clients reach the API, which the links begin with
 */
public record PagingSettings(String cursorKey, String publicUrl) {
    /** Without the key, so that it reaches no log. */
    @Override
    public String toString() {
        return "PagingSettings[publicUrl=" + publicUrl + "]";
    }
}
