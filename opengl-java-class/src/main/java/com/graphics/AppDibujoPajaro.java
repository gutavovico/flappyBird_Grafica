package com.graphics;

import java.nio.FloatBuffer;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

/**
 * Dibuja el pajaro como pixel art sobre una matriz de 14 x 18.
 *
 * El ancho/alto que llega desde AppFlappyBird es 0.1 x 0.1, igual que el
 * cuadrado original. Ese espacio se divide en 18 columnas y 14 filas.
 *
 * Para modificarlo sin romperlo:
 * - Mantener FILAS y COLUMNAS sincronizados con la cantidad de filas/columnas
 *   de CUERPO_SPRITE y ALA_SPRITE.
 * - Usar solo caracteres conocidos: B, Y, D, W, O, R o punto.
 * - Cambiar colores en las constantes float[] es seguro.
 * - Cambiar el tamano visual debe hacerse desde AppFlappyBird con BIRD_ANCHO
 *   y BIRD_ALTO, no desde esta clase.
 */
public class AppDibujoPajaro {

    // Dimensiones logicas del sprite. Si se cambia una, hay que ajustar todas
    // las filas de CUERPO_SPRITE y ALA_SPRITE a la nueva medida.
    private static final int FILAS = 14;
    private static final int COLUMNAS = 18;

    // Codigos usados en las matrices de pixel art.
    // El punto no dibuja nada; los demas codigos se traducen a colores.
    private static final char TRANSPARENTE = '.';
    private static final char BORDE_ID = 'B';
    private static final char AMARILLO_ID = 'Y';
    private static final char AMARILLO_OSCURO_ID = 'D';
    private static final char BLANCO_ID = 'W';
    private static final char NARANJA_ID = 'O';
    private static final char ROJO_ID = 'R';

    // Paleta base. Se pueden ajustar estos RGB sin afectar la geometria.
    private static final float[] BORDE = { 0.00f, 0.00f, 0.00f };
    private static final float[] AMARILLO = { 1.00f, 0.74f, 0.02f };
    private static final float[] AMARILLO_OSCURO = { 0.91f, 0.67f, 0.02f };
    private static final float[] ROJO_JUGADOR = { 0.88f, 0.08f, 0.06f };
    private static final float[] ROJO_OSCURO_JUGADOR = { 0.55f, 0.02f, 0.03f };
    private static final float[] BLANCO = { 0.96f, 0.96f, 0.94f };
    private static final float[] NARANJA = { 1.00f, 0.30f, 0.12f };
    private static final float[] ROJO = { 1.00f, 0.20f, 0.08f };

    // Matriz principal: cuerpo, cabeza, ojo y pico.
    // Para editar el pixel art, cambia caracteres dentro de estas filas, pero
    // conserva 14 filas y 18 caracteres por fila.
    private static final String[] CUERPO_SPRITE = {
        "......BBBBBBB.....",
        "....BBYYYYYBWB....",
        "...BYYYYYYBWWWB...",
        "..BYYYYYYYBWWBWB..",
        "..BYYYYYYYBWWBWB..",
        "..BYYYYYYYYBWWWB..",
        "..BYYYYYYYYYBBBBBB",
        "..BYYYYYYYYBOOOOOB",
        "..BYYYYYYYBOBBBBBB",
        "..BYYYYYYYYBOOOOB.",
        "...BYYYYYYYYBBBBB.",
        "....BYYYYYYYYYB...",
        ".....BYYYYYYBB....",
        "......BBBBBB......"
    };

    // Matriz independiente del ala. Se dibuja despues del cuerpo para quedar
    // encima, y se desplaza verticalmente para simular aleteo.
    private static final String[] ALA_SPRITE = {
        "..................",
        "..................",
        "..................",
        ".BBBB.............",
        "BWWWWB............",
        "BWWWWWB...........",
        "BWWWWWWB..........",
        ".BYYYYYB..........",
        "..BDYYB...........",
        "...BBB............",
        "..................",
        "..................",
        "..................",
        ".................."
    };

    private final int uOffsetLocation;
    private final int uScaleLocation;
    private final int uColorLocation;

    private final int vao;
    private final int vbo;

    /**
     * Crea los recursos OpenGL usados para dibujar cada celda del sprite.
     *
     * Recibe las ubicaciones de uniforms del shader principal de AppFlappyBird.
     * No crea shaders propios: reutiliza el programa ya activo del juego.
     *
     * Para modificar sin romper:
     * - No cambies el layout de vertices: el shader espera location 0 como vec3.
     * - Si cambias la cantidad de floats por vertice, actualiza glVertexAttribPointer.
     * - Validar los sprites aqui ayuda a detectar filas mal dimensionadas al iniciar.
     */
    public AppDibujoPajaro(int uOffsetLocation, int uScaleLocation, int uColorLocation) {
        this.uOffsetLocation = uOffsetLocation;
        this.uScaleLocation = uScaleLocation;
        this.uColorLocation = uColorLocation;
        validarSprite(CUERPO_SPRITE, "cuerpo");
        validarSprite(ALA_SPRITE, "ala");

        vao = GL30.glGenVertexArrays();
        GL30.glBindVertexArray(vao);

        vbo = GL15.glGenBuffers();
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo);

        FloatBuffer buffer = BufferUtils.createFloatBuffer(18);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, buffer, GL15.GL_DYNAMIC_DRAW);

        GL20.glVertexAttribPointer(0, 3, GL11.GL_FLOAT, false, 3 * Float.BYTES, 0);
        GL20.glEnableVertexAttribArray(0);

        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
        GL30.glBindVertexArray(0);
    }

    /**
     * Dibuja el pajaro con la paleta amarilla por defecto.
     *
     * Este overload mantiene compatibilidad con llamadas que no necesitan elegir
     * color de jugador. Internamente llama al metodo completo con jugadorRojo=false.
     *
     * Para modificar sin romper:
     * - Conserva esta version si otras clases aun llaman a dibujar sin color.
     * - Cambios visuales importantes deben hacerse en el metodo con jugadorRojo.
     */
    public void dibujar(
            float x,
            float y,
            float ancho,
            float alto,
            float velocidadY,
            float impulsoSalto,
            float tiempoAnimacion) {
        dibujar(x, y, ancho, alto, velocidadY, impulsoSalto, tiempoAnimacion, false);
    }

    /**
     * Dibuja el sprite completo del pajaro.
     *
     * Divide el ancho/alto recibido en una grilla de 18 x 14, calcula la
     * inclinacion segun velocidad vertical y calcula el desplazamiento del ala.
     * Luego dibuja primero el cuerpo y despues el ala, para que el ala quede
     * visualmente encima.
     *
     * Para modificar sin romper:
     * - Si quieres mas o menos inclinacion, cambia el factor 0.22f o los limites.
     * - Si quieres aleteo mas rapido, cambia 18.0f; si quieres mas amplitud,
     *   cambia los multiplicadores 0.90f o 1.10f.
     * - No uses ancho/alto fijos aqui; deben venir desde AppFlappyBird para que
     *   colision y dibujo sigan usando el mismo tamano general.
     */
    public void dibujar(
            float x,
            float y,
            float ancho,
            float alto,
            float velocidadY,
            float impulsoSalto,
            float tiempoAnimacion,
            boolean jugadorRojo) {
        float celdaAncho = ancho / COLUMNAS;
        float celdaAlto = alto / FILAS;
        float rotacion = limitar(velocidadY * 0.22f, -0.38f, 0.30f);
        float impulsoNormalizado = limitar(velocidadY / impulsoSalto, 0.0f, 1.0f);
        float oscilacionAla = (float) Math.sin(tiempoAnimacion * 18.0f) * celdaAlto * 0.90f;
        float alaOffsetY = oscilacionAla + impulsoNormalizado * celdaAlto * 1.10f;

        GL30.glBindVertexArray(vao);
        dibujarSprite(CUERPO_SPRITE, x, y, celdaAncho, celdaAlto, rotacion, 0.0f, 0.0f, jugadorRojo);
        dibujarSprite(ALA_SPRITE, x, y, celdaAncho, celdaAlto, rotacion, 0.0f, alaOffsetY, jugadorRojo);
    }

    public void dibujarB(
            float x,
            float y,
            float ancho,
            float alto,
            float velocidadY,
            float impulsoSalto,
            float tiempoAnimacion,
            boolean jugadorOrange) {
        float celdaAncho = ancho / COLUMNAS;
        float celdaAlto = alto / FILAS;
        float rotacion = limitar(velocidadY * 0.22f, -0.38f, 0.30f);
        float impulsoNormalizado = limitar(velocidadY / impulsoSalto, 0.0f, 1.0f);
        float oscilacionAla = (float) Math.sin(tiempoAnimacion * 18.0f) * celdaAlto * 0.90f;
        float alaOffsetY = oscilacionAla + impulsoNormalizado * celdaAlto * 1.10f;

        GL30.glBindVertexArray(vao);
        dibujarSprite(CUERPO_SPRITE, x, y, celdaAncho, celdaAlto, rotacion, 0.0f, 0.0f, jugadorOrange);
        dibujarSprite(ALA_SPRITE, x, y, celdaAncho, celdaAlto, rotacion, 0.0f, alaOffsetY, jugadorOrange);
    }

    /**
     * Recorre una matriz de caracteres y dibuja cada celda visible.
     *
     * offsetX/offsetY permiten mover una capa completa. Actualmente se usan para
     * animar el ala, pero tambien sirven para colocar accesorios encima del cuerpo.
     *
     * Para modificar sin romper:
     * - No alteres el orden cuerpo -> ala si quieres que el ala quede encima.
     * - Si agregas otra capa, validala con validarSprite antes de dibujarla.
     */
    private void dibujarSprite(
            String[] sprite,
            float x,
            float y,
            float celdaAncho,
            float celdaAlto,
            float rotacion,
            float offsetX,
            float offsetY,
            boolean jugadorRojo) {
        for (int fila = 0; fila < FILAS; fila++) {
            for (int columna = 0; columna < COLUMNAS; columna++) {
                char pixel = sprite[fila].charAt(columna);
                if (pixel != TRANSPARENTE) {
                    dibujarCelda(x, y, fila, columna, celdaAncho, celdaAlto, rotacion, offsetX, offsetY,
                            colorDe(pixel, jugadorRojo));
                }
            }
        }
    }

    /**
     * Libera los recursos OpenGL creados por esta clase.
     *
     * Para modificar sin romper:
     * - Todo glGen... agregado en el constructor debe tener su glDelete...
     *   correspondiente aqui.
     * - Este metodo debe llamarse antes de destruir la ventana GLFW.
     */
    public void cleanup() {
        GL30.glDeleteVertexArrays(vao);
        GL15.glDeleteBuffers(vbo);
    }

    /**
     * Dibuja una celda individual del pixel art.
     *
     * En vez de mover solo el centro con uniforms, calcula los 6 vertices del
     * quad ya rotados. Esto permite que la inclinacion afecte a toda la figura
     * de manera coherente.
     *
     * Para modificar sin romper:
     * - Mantener 6 vertices y 18 floats porque se dibujan dos triangulos.
     * - Si se cambia la rotacion, hacerlo en escribirVertice para que todas las
     *   celdas se transformen igual.
     * - uScale queda en 1.0 porque el tamano ya esta incluido en los vertices.
     */
    private void dibujarCelda(
            float origenX,
            float origenY,
            int fila,
            int columna,
            float celdaAncho,
            float celdaAlto,
            float rotacion,
            float offsetX,
            float offsetY,
            float[] color) {
        float centroX = (columna - (COLUMNAS * 0.5f) + 0.5f) * celdaAncho + offsetX;
        float centroY = ((FILAS * 0.5f) - fila - 0.5f) * celdaAlto + offsetY;
        float mitadAncho = celdaAncho * 0.5f;
        float mitadAlto = celdaAlto * 0.5f;

        float[] vertices = new float[18];
        escribirVertice(vertices, 0, origenX, origenY,
                centroX - mitadAncho, centroY - mitadAlto, rotacion);
        escribirVertice(vertices, 3, origenX, origenY,
                centroX + mitadAncho, centroY - mitadAlto, rotacion);
        escribirVertice(vertices, 6, origenX, origenY,
                centroX + mitadAncho, centroY + mitadAlto, rotacion);
        escribirVertice(vertices, 9, origenX, origenY,
                centroX - mitadAncho, centroY - mitadAlto, rotacion);
        escribirVertice(vertices, 12, origenX, origenY,
                centroX + mitadAncho, centroY + mitadAlto, rotacion);
        escribirVertice(vertices, 15, origenX, origenY,
                centroX - mitadAncho, centroY + mitadAlto, rotacion);

        FloatBuffer buffer = BufferUtils.createFloatBuffer(vertices.length);
        buffer.put(vertices).flip();
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, buffer, GL15.GL_DYNAMIC_DRAW);

        GL20.glUniform2f(uOffsetLocation, 0.0f, 0.0f);
        GL20.glUniform2f(uScaleLocation, 1.0f, 1.0f);
        GL20.glUniform3f(uColorLocation, color[0], color[1], color[2]);
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 6);
    }

    /**
     * Escribe un vertice transformado por rotacion alrededor del origen del pajaro.
     *
     * localX/localY son coordenadas relativas al centro del sprite. La rotacion
     * se aplica antes de sumar origenX/origenY, por eso todo el pajaro se inclina
     * como una sola pieza.
     *
     * Para modificar sin romper:
     * - Si quieres rotar desde otro pivote, ajusta localX/localY antes de llamar.
     * - No cambies vertices[indice + 2] salvo que el shader empiece a usar Z.
     */
    private void escribirVertice(
            float[] vertices,
            int indice,
            float origenX,
            float origenY,
            float localX,
            float localY,
            float rotacion) {
        float cos = (float) Math.cos(rotacion);
        float sin = (float) Math.sin(rotacion);
        vertices[indice] = origenX + localX * cos - localY * sin;
        vertices[indice + 1] = origenY + localX * sin + localY * cos;
        vertices[indice + 2] = 0.0f;
    }

    /**
     * Convierte el caracter de la matriz en color RGB.
     *
     * jugadorRojo cambia los tonos amarillos del sprite por rojos para el segundo
     * jugador, reutilizando exactamente la misma matriz de pixel art.
     *
     * Para modificar sin romper:
     * - Si agregas un caracter nuevo a las matrices, agrega tambien su case aqui.
     * - Mantener el default con excepcion ayuda a detectar errores de escritura.
     */
    private float[] colorDe(char pixel, boolean jugadorRojo) {
        return switch (pixel) {
            case BORDE_ID -> BORDE;
            case AMARILLO_ID -> jugadorRojo ? ROJO_JUGADOR : AMARILLO;
            case AMARILLO_OSCURO_ID -> jugadorRojo ? ROJO_OSCURO_JUGADOR : AMARILLO_OSCURO;
            case BLANCO_ID -> BLANCO;
            case NARANJA_ID -> NARANJA;
            case ROJO_ID -> ROJO;
            default -> throw new IllegalArgumentException("Pixel no soportado: " + pixel);
        };
    }

    /**
     * Verifica que una matriz de sprite tenga la forma esperada.
     *
     * Esto evita errores silenciosos: si una fila tiene menos o mas caracteres,
     * el juego falla al iniciar con un mensaje claro en vez de dibujar mal.
     *
     * Para modificar sin romper:
     * - Si cambias FILAS o COLUMNAS, actualiza todas las matrices.
     * - Llama a este metodo para cualquier nueva capa de sprite.
     */
    private void validarSprite(String[] sprite, String nombre) {
        if (sprite.length != FILAS) {
            throw new IllegalStateException("El sprite " + nombre + " debe tener " + FILAS + " filas");
        }
        for (String fila : sprite) {
            if (fila.length() != COLUMNAS) {
                throw new IllegalStateException(
                        "Cada fila del sprite " + nombre + " debe tener " + COLUMNAS + " columnas");
            }
        }
    }

    /**
     * Limita un valor a un rango minimo/maximo.
     *
     * Se usa para que la inclinacion y el impulso visual no se vuelvan extremos.
     *
     * Para modificar sin romper:
     * - Cambia los limites desde el lugar donde se llama, no aqui.
     * - Este helper debe seguir siendo generico.
     */
    private float limitar(float valor, float minimo, float maximo) {
        return Math.max(minimo, Math.min(maximo, valor));
    }
}
