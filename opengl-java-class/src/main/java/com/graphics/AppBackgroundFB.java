package com.graphics;

import java.util.List;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

/**
 * Dibuja el fondo y las tuberias de AppFlappyBird.
 *
 * Esta clase es solo visual: no decide colisiones, puntajes, spawn ni velocidad.
 * Reutiliza el shader y el quad base creados en AppFlappyBird, por eso recibe
 * el VAO y las ubicaciones de uniforms en el constructor.
 */
public class AppBackgroundFB {

    private static final float TUBERIA_TAPA_ALTO = 0.075f;
    private static final float TUBERIA_TAPA_ANCHO_EXTRA = 0.055f;

    private static final float SUELO_CENTRO_Y = -0.96f;
    private static final float SUELO_ALTO = 0.08f;
    private static final int FRANJAS_DEGRADADO_CIELO = 14;

    private final int vao;
    private final int uOffsetLocation;
    private final int uScaleLocation;
    private final int uColorLocation;
    private final float tuberiaAncho;
    private final float gapAlto;

    public AppBackgroundFB(
            int vao,
            int uOffsetLocation,
            int uScaleLocation,
            int uColorLocation,
            float tuberiaAncho,
            float gapAlto) {
        this.vao = vao;
        this.uOffsetLocation = uOffsetLocation;
        this.uScaleLocation = uScaleLocation;
        this.uColorLocation = uColorLocation;
        this.tuberiaAncho = tuberiaAncho;
        this.gapAlto = gapAlto;
    }

    /**
     * Dibuja el escenario decorativo: cielo, montanas, nubes y suelo.
     *
     * Debe llamarse antes de dibujar tuberias y jugadores.
     */
    public void dibujarFondo(float tiempo) {
        dibujarCieloDegradado();
        dibujarMontanas();
        dibujarNubes(tiempo);
        dibujarSuelo();
    }

    /**
     * Dibuja todas las tuberias activas.
     *
     * Recibe la lista desde AppFlappyBird, pero solo lee x/gapCentroY. La logica
     * de movimiento, colision y puntaje sigue en AppFlappyBird.
     */
    public void dibujarTuberias(List<AppFlappyBird.Tuberia> tuberias) {
        for (AppFlappyBird.Tuberia t : tuberias) {
            float gapTop = t.gapCentroY + (gapAlto * 0.5f);
            float gapBottom = t.gapCentroY - (gapAlto * 0.5f);

            float altoSuperior = 1.0f - gapTop;
            if (altoSuperior > 0.0f) {
                float yCentroSup = gapTop + (altoSuperior * 0.5f);
                dibujarTuberia(t.x, yCentroSup, altoSuperior, true);
            }

            float altoInferior = gapBottom + 1.0f;
            if (altoInferior > 0.0f) {
                float yCentroInf = -1.0f + (altoInferior * 0.5f);
                dibujarTuberia(t.x, yCentroInf, altoInferior, false);
            }
        }
    }

    /**
     * Dibuja una tuberia con borde, volumen, brillo y tapa.
     *
     * La tapa es mas ancha que el cuerpo solo visualmente. La colision real en
     * AppFlappyBird sigue usando tuberiaAncho para mantener el juego justo.
     */
    private void dibujarTuberia(float x, float yCentro, float alto, boolean superior) {
        if (alto <= 0.0f) {
            return;
        }

        dibujarRect(x + 0.010f, yCentro, tuberiaAncho + 0.030f, alto, 0.03f, 0.10f, 0.08f);
        dibujarRect(x, yCentro, tuberiaAncho, alto, 0.02f, 0.18f, 0.08f);
        dibujarRect(x, yCentro, tuberiaAncho - 0.026f, alto, 0.36f, 0.76f, 0.16f);

        dibujarRect(x - tuberiaAncho * 0.26f, yCentro, 0.018f, alto, 0.68f, 0.94f, 0.28f);
        dibujarRect(x + tuberiaAncho * 0.29f, yCentro, 0.020f, alto, 0.18f, 0.48f, 0.12f);

        dibujarRect(x - tuberiaAncho * 0.06f, yCentro, 0.008f, alto, 0.48f, 0.84f, 0.18f);
        dibujarRect(x + tuberiaAncho * 0.18f, yCentro, 0.006f, alto, 0.24f, 0.58f, 0.12f);

        dibujarTapaTuberia(x, yCentro, alto, superior);
    }

    private void dibujarTapaTuberia(float x, float yCentro, float alto, boolean superior) {
        float anchoTapa = tuberiaAncho + TUBERIA_TAPA_ANCHO_EXTRA;
        float yBordeHueco = superior
                ? yCentro - alto * 0.5f + TUBERIA_TAPA_ALTO * 0.5f
                : yCentro + alto * 0.5f - TUBERIA_TAPA_ALTO * 0.5f;

        dibujarRect(x + 0.010f, yBordeHueco - 0.006f, anchoTapa + 0.030f, TUBERIA_TAPA_ALTO + 0.018f,
                0.02f, 0.10f, 0.07f);
        dibujarRect(x, yBordeHueco, anchoTapa, TUBERIA_TAPA_ALTO, 0.02f, 0.18f, 0.08f);
        dibujarRect(x, yBordeHueco, anchoTapa - 0.026f, TUBERIA_TAPA_ALTO - 0.020f,
                0.52f, 0.86f, 0.22f);
        dibujarRect(x - anchoTapa * 0.31f, yBordeHueco, 0.018f, TUBERIA_TAPA_ALTO - 0.018f,
                0.78f, 0.98f, 0.36f);
        dibujarRect(x + anchoTapa * 0.28f, yBordeHueco, 0.020f, TUBERIA_TAPA_ALTO - 0.018f,
                0.21f, 0.54f, 0.12f);

        float yLinea = superior
                ? yBordeHueco - TUBERIA_TAPA_ALTO * 0.5f + 0.006f
                : yBordeHueco + TUBERIA_TAPA_ALTO * 0.5f - 0.006f;
        dibujarRect(x, yLinea, anchoTapa, 0.012f, 0.02f, 0.11f, 0.07f);
    }

    private void dibujarCieloDegradado() {
        for (int i = 0; i < FRANJAS_DEGRADADO_CIELO; i++) {
            float t = i / (float) (FRANJAS_DEGRADADO_CIELO - 1);
            float r = mezclar(0.30f, 0.64f, t);
            float g = mezclar(0.68f, 0.86f, t);
            float b = mezclar(0.96f, 0.98f, t);
            float alto = 2.0f / FRANJAS_DEGRADADO_CIELO;
            float y = 1.0f - (alto * 0.5f) - i * alto;
            dibujarRect(0.0f, y, 2.0f, alto + 0.002f, r, g, b);
        }
    }

    private void dibujarMontanas() {
        dibujarRect(0.0f, -0.78f, 2.0f, 0.18f, 0.36f, 0.68f, 0.48f);
        dibujarMontanaEscalonada(-0.72f, -0.88f, 0.055f, 0.055f, 7, 0.35f, 0.50f, 0.64f);
        dibujarMontanaEscalonada(-0.12f, -0.88f, 0.070f, 0.060f, 8, 0.28f, 0.44f, 0.58f);
        dibujarMontanaEscalonada(0.58f, -0.88f, 0.060f, 0.055f, 7, 0.34f, 0.54f, 0.62f);
    }

    private void dibujarMontanaEscalonada(
            float centroX,
            float baseY,
            float anchoCelda,
            float altoCelda,
            int niveles,
            float r,
            float g,
            float b) {
        for (int nivel = 0; nivel < niveles; nivel++) {
            int anchoEnCeldas = (niveles - nivel) * 2 - 1;
            float ancho = anchoEnCeldas * anchoCelda;
            float y = baseY + nivel * altoCelda + altoCelda * 0.5f;
            float sombra = nivel / (float) niveles;
            dibujarRect(centroX, y, ancho, altoCelda + 0.002f,
                    r + sombra * 0.04f, g + sombra * 0.04f, b + sombra * 0.04f);
        }

        float yCima = baseY + (niveles - 1) * altoCelda + altoCelda * 0.5f;
        dibujarRect(centroX, yCima, anchoCelda * 1.8f, altoCelda, 0.86f, 0.93f, 0.94f);
    }

    private void dibujarNubes(float tiempo) {
        dibujarNube(envolverX(-0.80f - tiempo * 0.025f), 0.66f, 0.75f);
        dibujarNube(envolverX(0.18f - tiempo * 0.018f), 0.46f, 0.55f);
        dibujarNube(envolverX(0.92f - tiempo * 0.022f), 0.72f, 0.65f);
    }

    private void dibujarNube(float x, float y, float escala) {
        float sombraR = 0.78f;
        float sombraG = 0.88f;
        float sombraB = 0.95f;
        float blancoR = 0.96f;
        float blancoG = 0.99f;
        float blancoB = 1.0f;

        dibujarRect(x, y - 0.014f * escala, 0.28f * escala, 0.050f * escala, sombraR, sombraG, sombraB);
        dibujarRect(x - 0.060f * escala, y + 0.012f * escala, 0.120f * escala, 0.060f * escala,
                blancoR, blancoG, blancoB);
        dibujarRect(x + 0.020f * escala, y + 0.030f * escala, 0.150f * escala, 0.075f * escala,
                blancoR, blancoG, blancoB);
        dibujarRect(x + 0.105f * escala, y + 0.006f * escala, 0.110f * escala, 0.052f * escala,
                blancoR, blancoG, blancoB);
        dibujarRect(x - 0.110f * escala, y - 0.004f * escala, 0.090f * escala, 0.042f * escala,
                blancoR, blancoG, blancoB);
    }

    private void dibujarSuelo() {
        dibujarRect(0.0f, SUELO_CENTRO_Y, 2.0f, SUELO_ALTO, 0.36f, 0.72f, 0.25f);
        dibujarRect(0.0f, SUELO_CENTRO_Y + 0.035f, 2.0f, 0.018f, 0.54f, 0.84f, 0.25f);
        dibujarRect(0.0f, SUELO_CENTRO_Y - 0.028f, 2.0f, 0.030f, 0.46f, 0.28f, 0.14f);

        for (int i = 0; i < 14; i++) {
            float x = -0.95f + i * 0.15f;
            dibujarRect(x, SUELO_CENTRO_Y + 0.052f, 0.055f, 0.012f, 0.68f, 0.92f, 0.32f);
        }
    }

    private void dibujarRect(float x, float y, float ancho, float alto, float r, float g, float b) {
        GL30.glBindVertexArray(vao);
        GL20.glUniform2f(uOffsetLocation, x, y);
        GL20.glUniform2f(uScaleLocation, ancho, alto);
        GL20.glUniform3f(uColorLocation, r, g, b);
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 6);
    }

    private float envolverX(float x) {
        float rango = 2.8f;
        float minimo = -1.4f;
        float valor = (x - minimo) % rango;
        if (valor < 0.0f) {
            valor += rango;
        }
        return minimo + valor;
    }

    private float mezclar(float a, float b, float t) {
        return a + (b - a) * t;
    }
}
