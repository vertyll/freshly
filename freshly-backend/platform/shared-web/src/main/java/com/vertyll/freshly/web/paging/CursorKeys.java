package com.vertyll.freshly.web.paging;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.vertyll.freshly.lang.page.PageCursor;

/** Writes a cursor as bytes, each value with its type, and reads it back. */
final class CursorKeys {

    private static final char TEXT = 'T';
    private static final char ID = 'I';
    private static final char TIME = 'M';

    private CursorKeys() {
    }

    static byte[] write(PageCursor cursor) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            out.writeBoolean(cursor.backward());
            out.writeByte(cursor.keys().size());
            for (Map.Entry<String, Object> key : cursor.keys().entrySet()) {
                out.writeUTF(key.getKey());
                out.writeChar(typeOf(key.getValue()));
                out.writeUTF(key.getValue().toString());
            }
        }
        return bytes.toByteArray();
    }

    static PageCursor read(byte[] bytes) throws IOException {
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(bytes))) {
            boolean backward = in.readBoolean();
            int count = in.readByte();
            Map<String, Object> keys = HashMap.newHashMap(count);
            for (int i = 0; i < count; i++) {
                String name = in.readUTF();
                keys.put(name, parse(in.readChar(), in.readUTF()));
            }
            return new PageCursor(backward, keys);
        }
    }

    private static char typeOf(Object value) {
        return switch (value) {
            case String _ -> TEXT;
            case UUID _ -> ID;
            case Instant _ -> TIME;
            default -> throw new IllegalArgumentException("A list cannot be sorted by " + value.getClass());
        };
    }

    private static Object parse(char type, String text) {
        return switch (type) {
            case TEXT -> text;
            case ID -> UUID.fromString(text);
            case TIME -> Instant.parse(text);
            default -> throw new IllegalArgumentException("Not a type of a value: " + type);
        };
    }
}
