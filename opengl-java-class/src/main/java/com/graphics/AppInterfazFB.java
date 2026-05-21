package com.graphics;

import java.util.HashMap;
import java.util.Map;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

/**
 * Capa de interfaz/HUD para AppFlappyBird.
 *
 * Dibuja texto con una fuente pixel-art simple construida con rectangulos.
 * No usa texturas ni fuentes externas, por lo que funciona con el mismo shader
 * y quad base del resto del proyecto.
 */
public class AppInterfazFB {

    private static final int GLYPH_FILAS = 5;
    private static final int GLYPH_COLUMNAS = 3;
    private static final Map<Character, String[]> GLYPHS = crearGlyphs();
    private static final float INICIO_CONTROLES_P1_Y = -0.11f;
    private static final float INICIO_CONTROLES_PIXEL = 0.019f;
    private static final float HUD_PUNTAJE_PIXEL = 0.018f;
    // Separacion horizontal entre el puntaje y el texto "KO".
    // Aumenta este valor si quieres mas aire; reducelo si el KO queda muy lejos.
    private static final float HUD_KO_SEPARACION_X = 0.08f;
    // Separacion vertical entre "P1 SPACE" y "P2 W UP".
    // Aumenta este valor para alejar mas las lineas; reducelo para acercarlas.
    // Mantenerlo mayor que INICIO_CONTROLES_PIXEL * GLYPH_FILAS evita que se encimen.
    private static final float INICIO_CONTROLES_SEPARACION_Y = 0.14f;

    private final int vao;
    private final int uOffsetLocation;
    private final int uScaleLocation;
    private final int uColorLocation;

    public AppInterfazFB(int vao, int uOffsetLocation, int uScaleLocation, int uColorLocation) {
        this.vao = vao;
        this.uOffsetLocation = uOffsetLocation;
        this.uScaleLocation = uScaleLocation;
        this.uColorLocation = uColorLocation;
    }

    /**
     * HUD permanente durante la partida.
     *
     * Muestra puntajes, velocidad y si algun jugador esta KO. Se dibuja despues del
     * escenario y los jugadores para quedar siempre visible.
     */
    public void dibujarHUD(
            int puntajeP1,
            boolean vivoP1,
            int puntajeP2,
            boolean vivoP2,
            int velocidadPorcentaje) {
        String textoP1 = "P1 " + puntajeP1;
        float textoP1X = -0.93f;
        dibujarTexto(textoP1, textoP1X, 0.925f, HUD_PUNTAJE_PIXEL, 1.00f, 0.84f, 0.18f);
        if (!vivoP1) {
            dibujarTexto("KO", textoP1X + anchoTexto(textoP1, HUD_PUNTAJE_PIXEL) + HUD_KO_SEPARACION_X,
                    0.925f, HUD_PUNTAJE_PIXEL, 1.00f, 0.25f, 0.20f);
        }

        String textoP2 = "P2 " + puntajeP2;
        float textoP2X = 0.47f;
        dibujarTexto(textoP2, textoP2X, 0.925f, HUD_PUNTAJE_PIXEL, 1.00f, 0.28f, 0.22f);
        if (!vivoP2) {
            dibujarTexto("KO", textoP2X + anchoTexto(textoP2, HUD_PUNTAJE_PIXEL) + HUD_KO_SEPARACION_X,
                    0.925f, HUD_PUNTAJE_PIXEL, 1.00f, 0.25f, 0.20f);
        }

        dibujarTextoCentrado(velocidadPorcentaje + "%", 0.0f, 0.925f, HUD_PUNTAJE_PIXEL, 0.86f, 0.98f, 1.00f);
    }

    public void dibujarHUD3(
            int puntajeP1,
            boolean vivoP1,
            int puntajeP2,
            boolean vivoP2,
            int puntajeP3,
            boolean vivoP3,
            int velocidadPorcentaje) {
        String textoP1 = "P1 " + puntajeP1;
        float textoP1X = -0.93f;
        dibujarTexto(textoP1, textoP1X, 0.925f, HUD_PUNTAJE_PIXEL, 1.00f, 0.84f, 0.18f);
        if (!vivoP1) {
            dibujarTexto("KO", textoP1X + anchoTexto(textoP1, HUD_PUNTAJE_PIXEL) + HUD_KO_SEPARACION_X,
                    0.925f, HUD_PUNTAJE_PIXEL, 1.00f, 0.25f, 0.20f);
        }

        String textoP2 = "P2 " + puntajeP2;
        float textoP2X = 0.47f;
        dibujarTexto(textoP2, textoP2X, 0.925f, HUD_PUNTAJE_PIXEL, 1.00f, 0.28f, 0.22f);
        if (!vivoP2) {
            dibujarTexto("KO", textoP2X + anchoTexto(textoP2, HUD_PUNTAJE_PIXEL) + HUD_KO_SEPARACION_X,
                    0.925f, HUD_PUNTAJE_PIXEL, 1.00f, 0.25f, 0.20f);
        }


        String textoP3 = "P3 " + puntajeP3;
        float textoP3X = -0.93f;
        dibujarTexto(textoP3, textoP3X, 0.825f, HUD_PUNTAJE_PIXEL, 1.00f, 0.28f, 0.22f);
        if (!vivoP3) {
            dibujarTexto("KO", textoP3X + anchoTexto(textoP3, HUD_PUNTAJE_PIXEL) + HUD_KO_SEPARACION_X,
                    0.825f, HUD_PUNTAJE_PIXEL, 1.00f, 0.25f, 0.20f);
        }
        dibujarTextoCentrado(velocidadPorcentaje + "%", 0.0f, 0.925f, HUD_PUNTAJE_PIXEL, 0.86f, 0.98f, 1.00f);
    }
    /**
     * Pantalla de inicio tipo "Get Ready".
     *
     * Se muestra mientras started=false. Es solo visual: los controles siguen
     * manejandose en AppFlappyBird.
     */
    public void dibujarPantallaInicio() {
        dibujarTextoCentrado("GET READY", 0.0f, 0.28f, 0.035f, 1.00f, 0.82f, 0.30f);
        dibujarTextoCentrado("P1 SPACE", 0.0f, INICIO_CONTROLES_P1_Y, INICIO_CONTROLES_PIXEL, 1.0f, 1.0f,
                1.0f);
        dibujarTextoCentrado("P2 W UP", 0.0f, INICIO_CONTROLES_P1_Y - INICIO_CONTROLES_SEPARACION_Y,
                INICIO_CONTROLES_PIXEL, 1.0f, 1.0f, 1.0f);
    }

    /**
     * Pantalla de game over.
     *
     * Muestra el resultado final de ambos jugadores y la indicacion de reinicio.
     */
    public void dibujarPantallaGameOver(int puntajeP1, int puntajeP2) {
        dibujarTextoCentrado("GAME OVER", 0.0f, 0.33f, 0.034f, 1.00f, 0.34f, 0.24f);
        dibujarTextoCentrado("P1 " + puntajeP1 + "  P2 " + puntajeP2, 0.0f, 0.12f, 0.022f, 1.0f, 0.92f, 0.36f);
        dibujarTextoCentrado("R RESTART", 0.0f, -0.05f, 0.020f, 0.86f, 0.98f, 1.0f);
    }

    private void dibujarTextoCentrado(String texto, float centroX, float y, float pixel, float r, float g, float b) {
        float ancho = anchoTexto(texto, pixel);
        dibujarTexto(texto, centroX - ancho * 0.5f, y, pixel, r, g, b);
    }

    private void dibujarTexto(String texto, float x, float y, float pixel, float r, float g, float b) {
        float cursorX = x;
        String mayusculas = texto.toUpperCase();
        for (int i = 0; i < mayusculas.length(); i++) {
            char c = mayusculas.charAt(i);
            if (c == ' ') {
                cursorX += pixel * 2.0f;
                continue;
            }

            String[] glyph = GLYPHS.get(c);
            if (glyph != null) {
                dibujarGlyph(glyph, cursorX, y, pixel, r, g, b);
                cursorX += pixel * (GLYPH_COLUMNAS + 1);
            }
        }
    }

    private void dibujarGlyph(String[] glyph, float x, float y, float pixel, float r, float g, float b) {
        // Sombra negra para legibilidad sobre el fondo.
        dibujarGlyphColor(glyph, x + pixel * 0.28f, y - pixel * 0.28f, pixel, 0.02f, 0.04f, 0.05f);
        dibujarGlyphColor(glyph, x, y, pixel, r, g, b);
    }

    private void dibujarGlyphColor(String[] glyph, float x, float y, float pixel, float r, float g, float b) {
        for (int fila = 0; fila < GLYPH_FILAS; fila++) {
            for (int columna = 0; columna < GLYPH_COLUMNAS; columna++) {
                if (glyph[fila].charAt(columna) == '1') {
                    float celdaX = x + columna * pixel;
                    float celdaY = y - fila * pixel;
                    dibujarRect(celdaX, celdaY, pixel, pixel, r, g, b);
                }
            }
        }
    }

    private float anchoTexto(String texto, float pixel) {
        float ancho = 0.0f;
        String mayusculas = texto.toUpperCase();
        for (int i = 0; i < mayusculas.length(); i++) {
            ancho += mayusculas.charAt(i) == ' ' ? pixel * 2.0f : pixel * (GLYPH_COLUMNAS + 1);
        }
        return ancho;
    }

    private void dibujarRect(float x, float y, float ancho, float alto, float r, float g, float b) {
        GL30.glBindVertexArray(vao);
        GL20.glUniform2f(uOffsetLocation, x, y);
        GL20.glUniform2f(uScaleLocation, ancho, alto);
        GL20.glUniform3f(uColorLocation, r, g, b);
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 6);
    }

    private static Map<Character, String[]> crearGlyphs() {
        Map<Character, String[]> glyphs = new HashMap<>();
        glyphs.put('0', new String[] { "111", "101", "101", "101", "111" });
        glyphs.put('1', new String[] { "010", "110", "010", "010", "111" });
        glyphs.put('2', new String[] { "111", "001", "111", "100", "111" });
        glyphs.put('3', new String[] { "111", "001", "111", "001", "111" });
        glyphs.put('4', new String[] { "101", "101", "111", "001", "001" });
        glyphs.put('5', new String[] { "111", "100", "111", "001", "111" });
        glyphs.put('6', new String[] { "111", "100", "111", "101", "111" });
        glyphs.put('7', new String[] { "111", "001", "010", "010", "010" });
        glyphs.put('8', new String[] { "111", "101", "111", "101", "111" });
        glyphs.put('9', new String[] { "111", "101", "111", "001", "111" });
        glyphs.put('%', new String[] { "101", "001", "010", "100", "101" });

        glyphs.put('A', new String[] { "010", "101", "111", "101", "101" });
        glyphs.put('C', new String[] { "111", "100", "100", "100", "111" });
        glyphs.put('D', new String[] { "110", "101", "101", "101", "110" });
        glyphs.put('E', new String[] { "111", "100", "111", "100", "111" });
        glyphs.put('G', new String[] { "111", "100", "101", "101", "111" });
        glyphs.put('I', new String[] { "111", "010", "010", "010", "111" });
        glyphs.put('K', new String[] { "101", "101", "110", "101", "101" });
        glyphs.put('L', new String[] { "100", "100", "100", "100", "111" });
        glyphs.put('M', new String[] { "101", "111", "111", "101", "101" });
        glyphs.put('O', new String[] { "111", "101", "101", "101", "111" });
        glyphs.put('P', new String[] { "111", "101", "111", "100", "100" });
        glyphs.put('R', new String[] { "111", "101", "111", "110", "101" });
        glyphs.put('S', new String[] { "111", "100", "111", "001", "111" });
        glyphs.put('T', new String[] { "111", "010", "010", "010", "010" });
        glyphs.put('U', new String[] { "101", "101", "101", "101", "111" });
        glyphs.put('V', new String[] { "101", "101", "101", "101", "010" });
        glyphs.put('W', new String[] { "101", "101", "101", "111", "101" });
        glyphs.put('Y', new String[] { "101", "101", "010", "010", "010" });
        return glyphs;
    }
}
