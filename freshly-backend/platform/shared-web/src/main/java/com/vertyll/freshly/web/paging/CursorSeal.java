package com.vertyll.freshly.web.paging;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.stereotype.Component;

import com.vertyll.freshly.lang.page.PageCursor;

/**
 * Turns a cursor into the text a client gets, and back.
 *
 * <p>
 * The text is encrypted, so a client cannot build on what is inside, and bound to the list it was given for: with
 * another path, filter or order it no longer opens.
 */
@Component
final class CursorSeal {

    static final String CURSOR = "cursor";

    private static final String KEY_ALGORITHM = "AES";
    private static final int KEY_BYTES = 32;
    private static final String CIPHER = "AES/GCM/NoPadding";
    private static final int IV_BYTES = 12;
    private static final int TAG_BITS = 128;

    /** The parameters that say which page of the list is asked for, not what the list holds. */
    private static final Set<String> PAGE = Set.of(CURSOR, "limit");

    private final SecretKey key;
    private final SecureRandom random = new SecureRandom();

    CursorSeal(PagingSettings settings) {
        byte[] bytes = Base64.getDecoder().decode(settings.cursorKey());
        if (bytes.length != KEY_BYTES) {
            throw new IllegalArgumentException("application.paging.cursor-key is not %d bytes".formatted(KEY_BYTES));
        }
        key = new SecretKeySpec(bytes, KEY_ALGORITHM);
    }

    String seal(PageCursor cursor, HttpServletRequest list) {
        byte[] iv = new byte[IV_BYTES];
        random.nextBytes(iv);
        try {
            byte[] sealed = cipher(Cipher.ENCRYPT_MODE, iv, list).doFinal(CursorKeys.write(cursor));
            byte[] text = ByteBuffer.allocate(iv.length + sealed.length).put(iv).put(sealed).array();
            return Base64.getUrlEncoder().withoutPadding().encodeToString(text);
        } catch (GeneralSecurityException | IOException exception) {
            throw new IllegalStateException("A cursor cannot be sealed", exception);
        }
    }

    PageCursor open(String text, HttpServletRequest list) {
        byte[] bytes = Base64.getUrlDecoder().decode(text);
        if (bytes.length <= IV_BYTES) {
            throw new IllegalArgumentException("Not a cursor");
        }
        try {
            Cipher cipher = cipher(Cipher.DECRYPT_MODE, Arrays.copyOf(bytes, IV_BYTES), list);
            return CursorKeys.read(cipher.doFinal(bytes, IV_BYTES, bytes.length - IV_BYTES));
        } catch (GeneralSecurityException | IOException exception) {
            throw new IllegalArgumentException("Not a cursor of this list", exception);
        }
    }

    private Cipher cipher(int mode, byte[] iv, HttpServletRequest list) throws GeneralSecurityException {
        Cipher cipher = Cipher.getInstance(CIPHER);
        cipher.init(mode, key, new GCMParameterSpec(TAG_BITS, iv));
        cipher.updateAAD(nameOf(list).getBytes(StandardCharsets.UTF_8));
        return cipher;
    }

    /** The path with the filters and the order, which together say what the list holds. */
    private static String nameOf(HttpServletRequest list) {
        Map<String, String[]> parameters = new TreeMap<>(list.getParameterMap());
        parameters.keySet().removeAll(PAGE);
        return parameters.entrySet()
            .stream()
            .map(parameter -> parameter.getKey() + '=' + Arrays.toString(parameter.getValue()))
            .collect(Collectors.joining("&", list.getRequestURI() + '?', ""));
    }
}
