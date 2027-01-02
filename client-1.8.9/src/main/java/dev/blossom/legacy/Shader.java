package dev.blossom.legacy;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/** A small program for the graphics card. */
final class Shader {
    private final int program;
    private final Map<String, Integer> places = new HashMap<String, Integer>();

    Shader(String vertex, String fragment) {
        int v = compile(GL20.GL_VERTEX_SHADER, vertex), f = compile(GL20.GL_FRAGMENT_SHADER, fragment);
        program = GL20.glCreateProgram();
        GL20.glAttachShader(program, v);
        GL20.glAttachShader(program, f);
        GL20.glLinkProgram(program);
        GL20.glDeleteShader(v);
        GL20.glDeleteShader(f);
        if (GL20.glGetProgrami(program, GL20.GL_LINK_STATUS) == 0) throw new IllegalStateException(GL20.glGetProgramInfoLog(program, 2000));
    }

    private static int compile(int kind, String source) {
        int shader = GL20.glCreateShader(kind);
        GL20.glShaderSource(shader, source);
        GL20.glCompileShader(shader);
        if (GL20.glGetShaderi(shader, GL20.GL_COMPILE_STATUS) == 0) throw new IllegalStateException(GL20.glGetShaderInfoLog(shader, 2000));
        return shader;
    }

    void use() { GL20.glUseProgram(program); }

    int at(String name) {
        Integer known = places.get(name);
        if (known == null) places.put(name, known = GL20.glGetUniformLocation(program, name));
        return known;
    }

    /** The whole picture, once. The caller has saved the state. */
    static void cover() {
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glVertex2f(-1f, -1f);
        GL11.glVertex2f(1f, -1f);
        GL11.glVertex2f(1f, 1f);
        GL11.glVertex2f(-1f, 1f);
        GL11.glEnd();
    }

    static String file(String path) throws IOException {
        try (InputStream in = Shader.class.getResourceAsStream("/assets/blossom/" + path)) {
            if (in == null) throw new IOException(path + " is missing");
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] part = new byte[8192];
            for (int n; (n = in.read(part)) > 0; ) out.write(part, 0, n);
            return new String(out.toByteArray(), "UTF-8");
        }
    }
}
