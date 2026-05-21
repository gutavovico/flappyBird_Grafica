package com.graphics;

import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

import org.lwjgl.BufferUtils;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;


/**
 * AppFlappyBird:
 * Mini-juego estilo Flappy Bird con OpenGL 2D (NDC directo, sin texturas).
 *
 * Estructura del juego:
 * - Jugador (pajaro) representado por varias figuras geometricas.
 * - Obstaculos (tuberias) como rectangulos superior/inferior.
 * - Fisica basica: gravedad + impulso al saltar.
 * - Colision AABB simplificada.
 * - Puntuacion por cada tuberia superada.
 *
 * Nota didactica:
 * Para simplificar la clase, se usa un solo "quad base" (2 triangulos)
 * y se dibuja cualquier rectangulo con uniforms de offset/scale/color.
 */
public class AppFlappyBird {

    // Tamano inicial de ventana.
    private static final int ANCHO = 900;
    private static final int ALTO = 700;

    // Posiciones fijas iniciales de cada pajaro en NDC.
    // Para separar mas a los jugadores, cambia BIRD1_X/BIRD2_X; si cambias
    // BIRD_ANCHO tambien revisa colisionaConTuberia porque usa esa caja.
    private static final float BIRD1_X = -0.48f;
    private static final float BIRD2_X = -0.36f;
    private static final float BIRD3_X = -0.58f;
    private static final float BIRD1_Y_INICIAL = 0.14f;
    private static final float BIRD2_Y_INICIAL = -0.14f;
    // Tamano del pajaro.
    private static final float BIRD_ANCHO = 0.10f;
    private static final float BIRD_ALTO = 0.10f;
    // Fisica vertical.
    private static final float GRAVEDAD = -1.9f;
    private static final float IMPULSO_SALTO = 0.85f;
    private static final float VELOCIDAD_MAX_CAIDA = -1.8f;

    // Parametros de tuberias.
    private static final float TUBERIA_ANCHO = 0.18f;
    private static final float GAP_ALTO = 0.48f;
    private static final float VELOCIDAD_TUBERIAS = 0.62f;
    private static final float TIEMPO_ENTRE_TUBERIAS = 1.5f;
    private static final float VELOCIDAD_MAX_TUBERIAS = 1.20f;
    private static final float TIEMPO_MIN_ENTRE_TUBERIAS = 0.85f;
    private static final float AUMENTO_VELOCIDAD_POR_PUNTO = 0.05f;
    private static final float REDUCCION_SPAWN_POR_PUNTO = 0.035f;
    private static final float GAP_MIN_CENTRO = -0.45f;
    private static final float GAP_MAX_CENTRO = 0.45f;

    // Recursos OpenGL basicos.
    private long window;
    private int programa;
    private int vao;
    private int vbo;
    private AppDibujoPajaro dibujoPajaro;
    private AppBackgroundFB backgroundFB;
    private AppInterfazFB interfazFB;
    // Uniforms de transformacion y color.
    private int uOffsetLocation;
    private int uScaleLocation;
    private int uColorLocation;

    // Estado de jugadores/juego.
    // Cada jugador guarda su propia fisica, puntaje y estado de vida. Las
    // tuberias siguen siendo compartidas por ambos.
    private final Jugador jugador1 = new Jugador("P1", BIRD1_X, BIRD1_Y_INICIAL, false);
    private final Jugador jugador2 = new Jugador("P2", BIRD2_X, BIRD2_Y_INICIAL, true);
    private final Jugador jugador3 = new Jugador("P2", BIRD3_X, BIRD2_Y_INICIAL, false);
    private float timerSpawn;

    private boolean started;
    private boolean gameOver;
    private boolean prevSpace;
    private boolean prevP2Salto;
    private boolean prevP3Salto;
    private boolean prevR;

    // Lista de obstaculos activos.
    private final List<Tuberia> tuberias = new ArrayList<>();
    // RNG para variar la posicion del gap.
    private final Random random = new Random();

    /**
     * Modelo de una tuberia compartida:
     * x: posicion horizontal comun para parte superior/inferior,
     * gapCentroY: centro vertical del hueco,
     * puntuadaJ1/puntuadaJ2: evita sumar dos veces la misma tuberia.
     *
     * Para modificar sin romper:
     * - Si agregas un tercer jugador, agrega otra marca de puntaje o usa un
     *   arreglo boolean[].
     * - No reemplaces x por una posicion por jugador; las tuberias deben ser
     *   compartidas para el modo simultaneo.
     */
    static class Tuberia {
        float x;
        float gapCentroY;
        boolean puntuadaJ1;
        boolean puntuadaJ2;

        /**
         * Crea una tuberia compartida por ambos jugadores.
         *
         * Para modificar sin romper:
         * - x debe iniciar fuera del borde derecho para que aparezca entrando.
         * - gapCentroY debe mantenerse dentro de GAP_MIN_CENTRO/GAP_MAX_CENTRO.
         */
        Tuberia(float x, float gapCentroY) {
            this.x = x;
            this.gapCentroY = gapCentroY;
        }
    }

    /**
     * Estado independiente de un jugador.
     *
     * Contiene posicion, velocidad vertical, puntaje y si sigue vivo. Esto evita
     * duplicar variables como birdY/birdVelY para cada jugador.
     *
     * Para modificar sin romper:
     * - Agrega controles fuera de esta clase, en procesarInput().
     * - Si agregas mas fisica, pon los valores dinamicos aqui y actualizalos en
     *   actualizarJugador().
     * - Mantener x final evita que la posicion horizontal cambie accidentalmente.
     */
    private static class Jugador {
        final String nombre;
        final float x;
        final float yInicial;
        final boolean rojo;
        float y;
        float velY;
        int puntaje;
        boolean vivo;

        Jugador(String nombre, float x, float yInicial, boolean rojo) {
            this.nombre = nombre;
            this.x = x;
            this.yInicial = yInicial;
            this.rojo = rojo;
        }

        /**
         * Vuelve al jugador a su estado inicial de una nueva partida.
         *
         * Para modificar sin romper:
         * - No dejes vivo=false aqui, porque resetGame espera que ambos vuelvan
         *   disponibles.
         * - Si agregas mas estado al jugador, reinicialo aqui tambien.
         */
        void reset() {
            y = yInicial;
            velY = 0.0f;
            puntaje = 0;
            vivo = true;
        }
    }

    // Flujo principal de la aplicacion.
    public void run() {
        init();
        // Estado inicial listo para jugar.
        resetGame();
        loop();
        cleanup();
    }

    // Inicializa GLFW/OpenGL + shaders + geometria base.
    private void init() {
        // Arranque de GLFW.
        if (!GLFW.glfwInit()) {
            throw new IllegalStateException("No se pudo iniciar GLFW");
        }

        // Config de ventana/contexto.
        GLFW.glfwDefaultWindowHints();
        GLFW.glfwWindowHint(GLFW.GLFW_VISIBLE, GLFW.GLFW_FALSE);
        GLFW.glfwWindowHint(GLFW.GLFW_RESIZABLE, GLFW.GLFW_TRUE);
        GLFW.glfwWindowHint(GLFW.GLFW_CONTEXT_VERSION_MAJOR, 3);
        GLFW.glfwWindowHint(GLFW.GLFW_CONTEXT_VERSION_MINOR, 3);
        GLFW.glfwWindowHint(GLFW.GLFW_OPENGL_PROFILE, GLFW.GLFW_OPENGL_CORE_PROFILE);
        GLFW.glfwWindowHint(GLFW.GLFW_OPENGL_FORWARD_COMPAT, GLFW.GLFW_TRUE);

        // Crear ventana.
        window = GLFW.glfwCreateWindow(ANCHO, ALTO, "Flappy Bird OpenGL", 0, 0);
        if (window == 0) {
            throw new RuntimeException("No se pudo crear la ventana");
        }

        // Contexto + VSync + mostrar.
        GLFW.glfwMakeContextCurrent(window);
        GLFW.glfwSwapInterval(1);
        GLFW.glfwShowWindow(window);
        // Cargar funciones OpenGL.
        GL.createCapabilities();

        // Crear pipeline y quad unitario reutilizable.
        crearShaders();
        crearQuadBase();
        backgroundFB = new AppBackgroundFB(vao, uOffsetLocation, uScaleLocation, uColorLocation,
                TUBERIA_ANCHO, GAP_ALTO);
        interfazFB = new AppInterfazFB(vao, uOffsetLocation, uScaleLocation, uColorLocation);
        dibujoPajaro = new AppDibujoPajaro(uOffsetLocation, uScaleLocation, uColorLocation);
    }

    /**
     * Crea shaders 2D:
     * - Vertex: transforma quad base con escala y offset.
     * - Fragment: color uniforme.
     */
    private void crearShaders() {
        String vertexSrc = """
            #version 330 core
            layout (location = 0) in vec3 aPos;
            uniform vec2 uOffset;
            uniform vec2 uScale;
            void main() {
                vec2 finalPos = aPos.xy * uScale + uOffset;
                gl_Position = vec4(finalPos, aPos.z, 1.0);
            }
            """;

        // Color solido por objeto.
        String fragmentSrc = """
            #version 330 core
            uniform vec3 uColor;
            out vec4 fragColor;
            void main() {
                fragColor = vec4(uColor, 1.0);
            }
            """;

        // Compilar vertex shader.
        int vertexShader = GL20.glCreateShader(GL20.GL_VERTEX_SHADER);
        GL20.glShaderSource(vertexShader, vertexSrc);
        GL20.glCompileShader(vertexShader);
        comprobarShader(vertexShader, "Vertex");

        // Compilar fragment shader.
        int fragmentShader = GL20.glCreateShader(GL20.GL_FRAGMENT_SHADER);
        GL20.glShaderSource(fragmentShader, fragmentSrc);
        GL20.glCompileShader(fragmentShader);
        comprobarShader(fragmentShader, "Fragment");

        // Link de programa.
        programa = GL20.glCreateProgram();
        GL20.glAttachShader(programa, vertexShader);
        GL20.glAttachShader(programa, fragmentShader);
        GL20.glLinkProgram(programa);

        if (GL20.glGetProgrami(programa, GL20.GL_LINK_STATUS) == GL11.GL_FALSE) {
            throw new RuntimeException("Error al enlazar programa: " + GL20.glGetProgramInfoLog(programa));
        }

        // Resolver uniforms.
        uOffsetLocation = GL20.glGetUniformLocation(programa, "uOffset");
        uScaleLocation = GL20.glGetUniformLocation(programa, "uScale");
        uColorLocation = GL20.glGetUniformLocation(programa, "uColor");
        if (uOffsetLocation == -1 || uScaleLocation == -1 || uColorLocation == -1) {
            throw new RuntimeException("No se pudieron obtener uniforms del shader");
        }

        // Limpiar objetos shader temporales.
        GL20.glDeleteShader(vertexShader);
        GL20.glDeleteShader(fragmentShader);
    }

    // Verificacion de compilacion GLSL.
    private void comprobarShader(int shader, String tipo) {
        if (GL20.glGetShaderi(shader, GL20.GL_COMPILE_STATUS) == GL11.GL_FALSE) {
            throw new RuntimeException(tipo + " shader: " + GL20.glGetShaderInfoLog(shader));
        }
    }

    /**
     * Crea un rectangulo unitario centrado en origen:
     * - Rango x,y de -0.5 a +0.5.
     * - 2 triangulos (6 vertices).
     * Cualquier objeto 2D se dibuja escalando y moviendo este quad.
     */
    private void crearQuadBase() {
        float[] vertices = {
            //triangulo inferior
            -0.5f, -0.5f, 0.0f, //abajo izquierda
             0.5f, -0.5f, 0.0f, //abajo derecha
             0.5f,  0.5f, 0.0f, //arriba derecha
            // triangulo superior
            -0.5f, -0.5f, 0.0f, //abajo izquierda
             0.5f,  0.5f, 0.0f, //arriba derecha
            -0.5f,  0.5f, 0.0f //arriba izquierda
        };

        // VAO.
        vao = GL30.glGenVertexArrays();
        GL30.glBindVertexArray(vao);

        // VBO.
        vbo = GL15.glGenBuffers();
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo);

        // Subida de vertices.
        FloatBuffer buffer = BufferUtils.createFloatBuffer(vertices.length);
        buffer.put(vertices).flip();
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, buffer, GL15.GL_STATIC_DRAW);

        // Atributo posicion.
        GL20.glVertexAttribPointer(0, 3, GL11.GL_FLOAT, false, 3 * Float.BYTES, 0);
        GL20.glEnableVertexAttribArray(0);

        // Desbind.
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
        GL30.glBindVertexArray(0);

    }

    /**
     * Reinicia estado de partida.
     * Se usa al iniciar app y al reiniciar tras game over.
     */
    private void resetGame() {
        // Reinicia a ambos jugadores, pero mantiene la configuracion fija
        // definida en el constructor de cada Jugador.
        jugador1.reset();
        jugador2.reset();
        jugador3.reset();
        timerSpawn = 0.0f;
        started = false;
        gameOver = false;
        tuberias.clear();
        actualizarTitulo();
    }

    /**
     * Input del jugador:
     * - ESC: salir.
     * - SPACE: jugador 1 empieza/salta.
     * - W o flecha ARRIBA: jugador 2 empieza/salta.
     * - R: reset manual (solo en game over).
     *
     * Se usa deteccion de flanco (prevSpace/prevR) para no disparar
     * multiples acciones mientras tecla permanece presionada.
     *
     * Para modificar sin romper:
     * - Agrega nuevas teclas creando otra variable prev... para detectar flanco.
     * - No llames directo a jugador.velY aqui; usa saltarJugador() para que
     *   reinicio y estado vivo se respeten igual en ambos jugadores.
     */
    private void procesarInput() {
        if (GLFW.glfwGetKey(window, GLFW.GLFW_KEY_ESCAPE) == GLFW.GLFW_PRESS) {
            GLFW.glfwSetWindowShouldClose(window, true);
        }

        boolean spaceAhora = GLFW.glfwGetKey(window, GLFW.GLFW_KEY_SPACE) == GLFW.GLFW_PRESS;
        if (spaceAhora && !prevSpace) {
            saltarJugador(jugador1);
        }
        prevSpace = spaceAhora;

        // Jugador 2 acepta W o flecha arriba. Ambas teclas comparten el mismo
        // prevP2Salto para que mantener una pulsada no genere saltos infinitos.
        boolean p2SaltoAhora = GLFW.glfwGetKey(window, GLFW.GLFW_KEY_W) == GLFW.GLFW_PRESS
                || GLFW.glfwGetKey(window, GLFW.GLFW_KEY_UP) == GLFW.GLFW_PRESS;
        if (p2SaltoAhora && !prevP2Salto) {
            saltarJugador(jugador2);
        }
        prevP2Salto = p2SaltoAhora;

        // jugador 3 juega con P
        boolean p3SaltoAhora = GLFW.glfwGetKey(window, GLFW.GLFW_KEY_P) == GLFW.GLFW_PRESS;
        if (p3SaltoAhora && !prevP3Salto) {
            saltarJugador(jugador3);
        }
        prevP3Salto = p3SaltoAhora;

        boolean rAhora = GLFW.glfwGetKey(window, GLFW.GLFW_KEY_R) == GLFW.GLFW_PRESS;
        if (rAhora && !prevR && gameOver) {
            resetGame();
        }
        prevR = rAhora;
    }

    /**
     * Aplica el impulso de salto al jugador indicado.
     *
     * Tambien centraliza la regla de reinicio: si la partida termino, una tecla
     * de salto reinicia antes de aplicar el impulso.
     *
     * Para modificar sin romper:
     * - Cambia IMPULSO_SALTO para ajustar fuerza, no el valor asignado aqui.
     * - Mantener el chequeo jugador.vivo evita que un jugador KO siga jugando.
     */
    private void saltarJugador(Jugador jugador) {
        // Si la partida ya termino, cualquier tecla de salto reinicia primero.
        // Despues se aplica el salto al jugador que presiono su control.
        if (gameOver) {
            resetGame();
        }
        // Un jugador KO no puede seguir saltando mientras el otro sigue vivo.
        if (!jugador.vivo) {
            return;
        }
        started = true;
        jugador.velY = IMPULSO_SALTO;
        actualizarTitulo();
    }

    /**
     * Actualizacion de logica por frame (dt en segundos):
     * - fisica vertical,
     * - spawn y movimiento de tuberias,
     * - puntaje y colisiones.
     *
     * Para modificar sin romper:
     * - La fisica individual debe ir en actualizarJugador().
     * - Las tuberias deben moverse una sola vez por frame, no una vez por
     *   jugador, porque son compartidas.
     * - El juego solo termina cuando finalizarSiAmbosMuertos() devuelve true.
     * - La dificultad se recalcula desde los puntajes antes de mover/spawnear
     *   tuberias; para cambiar la curva, ajusta los helpers de dificultad.
     */
    private void actualizar(float dt) {
        // Si aun no inicio o ambos jugadores ya terminaron, no avanza simulacion.
        if (!started || gameOver) {
            return;
        }

        actualizarJugador(jugador1, dt);
        actualizarJugador(jugador2, dt);
        actualizarJugador(jugador3, dt);
        if (finalizarSiAmbosMuertos() || jugador1.puntaje == 1 || jugador2.puntaje == 10 || jugador3.puntaje == 4) {
            return;
        }

        float intervaloSpawnActual = tiempoEntreTuberiasActual();
        float velocidadActual = velocidadTuberiasActual();

        // Temporizador para generar nuevas tuberias.
        timerSpawn += dt;
        if (timerSpawn >= intervaloSpawnActual) {
            timerSpawn = 0.0f;
            spawnTuberia();
        }

        Iterator<Tuberia> it = tuberias.iterator();
        while (it.hasNext()) {
            Tuberia t = it.next();
            // Avance horizontal de obstaculos (derecha -> izquierda).
            t.x -= velocidadActual * dt;

            actualizarPuntaje(t, jugador1);
            actualizarPuntaje(t, jugador2);
            actualizarPuntaje(t, jugador3);

            revisarColisionConTuberia(jugador1, t);
            revisarColisionConTuberia(jugador2, t);
            revisarColisionConTuberia(jugador3, t);
            if (finalizarSiAmbosMuertos()) {
                return;
            }

            // Remover tuberias fuera de pantalla para no acumular memoria.
            if (t.x + (TUBERIA_ANCHO * 0.5f) < -1.3f) {
                it.remove();
            }
        }
    }

    /**
     * Actualiza fisica y colision contra techo/suelo para un jugador.
     *
     * Para modificar sin romper:
     * - Cualquier nueva fuerza vertical debe sumarse antes de actualizar y.
     * - Mantener el limite VELOCIDAD_MAX_CAIDA evita saltos de simulacion muy
     *   bruscos.
     * - La muerte aqui debe afectar solo al jugador recibido.
     */
    private void actualizarJugador(Jugador jugador, float dt) {
        // Los jugadores muertos dejan de simular fisica; quedan en su ultima
        // posicion hasta que la partida se reinicie.
        if (!jugador.vivo) {
            return;
        }

        jugador.velY += GRAVEDAD * dt;
        if (jugador.velY < VELOCIDAD_MAX_CAIDA) {
            jugador.velY = VELOCIDAD_MAX_CAIDA;
        }
        jugador.y += jugador.velY * dt;

        float birdTop = jugador.y + (BIRD_ALTO * 0.5f);
        float birdBottom = jugador.y - (BIRD_ALTO * 0.5f);
        if (birdTop >= 1.0f || birdBottom <= -1.0f) {
            // Chocar con techo/suelo elimina solo a este jugador. La partida
            // puede continuar si el otro jugador sigue vivo.
            jugador.vivo = false;
            jugador.velY = 0.0f;
            actualizarTitulo();
        }
    }

    /**
     * Suma punto al jugador cuando supera una tuberia compartida.
     *
     * Para modificar sin romper:
     * - Cada jugador necesita su propia marca de "ya puntuo" en la tuberia.
     * - Si se agregan mas jugadores, reemplaza puntuadaJ1/puntuadaJ2 por una
     *   estructura indexada por jugador.
     */
    private void actualizarPuntaje(Tuberia tuberia, Jugador jugador) {
        // Solo puntuan jugadores vivos. Si un jugador muere antes de superar
        // una tuberia, no recibe ese punto despues.
        if (!jugador.vivo) {
            return;
        }

        // Cada tuberia recuerda si ya fue puntuada por cada jugador. Esto es
        // necesario porque ambos pueden cruzarla en momentos distintos.
        boolean yaPuntuo = jugador == jugador1 ? tuberia.puntuadaJ1 : tuberia.puntuadaJ2;
        if (tuberia.x + (TUBERIA_ANCHO * 0.5f) < jugador.x && !yaPuntuo) {
            if (jugador == jugador1) {
                tuberia.puntuadaJ1 = true;
            } else {
                tuberia.puntuadaJ2 = true;
            }
            jugador.puntaje++;
            actualizarTitulo();
        }
    }

    /**
     * Revisa si un jugador choco con una tuberia.
     *
     * Para modificar sin romper:
     * - No marques gameOver aqui; el modo de dos jugadores requiere esperar a
     *   que ambos esten muertos.
     * - Si cambias el tipo de colision, hazlo en colisionaConTuberia().
     */
    private void revisarColisionConTuberia(Jugador jugador, Tuberia tuberia) {
        // Una colision afecta solo al jugador recibido. No se marca gameOver
        // aqui porque todavia puede quedar vivo el otro jugador.
        if (jugador.vivo && colisionaConTuberia(jugador, tuberia)) {
            jugador.vivo = false;
            jugador.velY = 0.0f;
            actualizarTitulo();
        }
    }

    /**
     * Evalua la condicion final de la partida multijugador.
     *
     * Para modificar sin romper:
     * - Para modo cooperativo actual, debe requerir que ambos esten muertos.
     * - Para volver a modo un jugador, esta regla tendria que cambiar junto con
     *   el input, puntaje y render.
     */
    private boolean finalizarSiAmbosMuertos() {
        // Punto central de la regla de modo dos jugadores: la partida termina
        // solamente cuando ya no queda ningun jugador vivo.
        if (!jugador1.vivo && !jugador2.vivo && !jugador3.vivo) {
            gameOver = true;
            actualizarTitulo();
            return true;
        }
        return false;
    }

    /**
     * Puntaje usado para escalar dificultad.
     *
     * Se usa el mayor puntaje entre ambos jugadores porque las tuberias son
     * compartidas: si cualquiera va avanzando, el escenario completo sube de
     * dificultad.
     *
     * Ejemplo:
     * - P1 = 4 puntos, P2 = 2 puntos -> dificultad usa 4.
     * - P1 = 1 punto, P2 = 6 puntos -> dificultad usa 6.
     *
     * Para modificar sin romper:
     * - Usa Math.max para dificultad competitiva.
     * - Usa jugador1.puntaje + jugador2.puntaje si quieres dificultad cooperativa
     *   mas agresiva.
     * - No cambies los puntajes de los jugadores dentro de este metodo; solo debe
     *   leerlos y devolver un valor para la curva de dificultad.
     */
    private int puntajeDificultadActual() {
        return Math.max(jugador1.puntaje, jugador2.puntaje);
    }

    /**
     * Nivel visible de dificultad.
     *
     * La velocidad crece de forma continua por punto, pero el nivel se muestra
     * agrupado cada 3 puntos para que sea legible en el titulo.
     *
     * Formula actual:
     * - nivel = 1 + (puntajeDificultadActual / 3)
     * - Como es division entera, los niveles cambian cada 3 puntos:
     *   0-2 puntos -> nivel 1, 3-5 -> nivel 2, 6-8 -> nivel 3.
     *
     * Para modificar sin romper:
     * - Cambia el divisor 3 si quieres niveles mas rapidos o mas lentos.
     * - Este metodo solo afecta lo que se muestra en la interfaz; la velocidad
     *   real se calcula en velocidadTuberiasActual().
     * - Mantener el +1 evita mostrar "Nivel 0" al inicio.
     */
    private int nivelDificultadActual() {
        return 1 + (puntajeDificultadActual() / 3);
    }

    /**
     * Velocidad actual de las tuberias.
     *
     * Crece linealmente con el puntaje y se limita con VELOCIDAD_MAX_TUBERIAS
     * para que el juego siga siendo jugable.
     *
     * Formula actual:
     * - velocidad = VELOCIDAD_TUBERIAS
     *              + puntajeDificultadActual * AUMENTO_VELOCIDAD_POR_PUNTO
     * - Math.min evita pasar de VELOCIDAD_MAX_TUBERIAS.
     *
     * Para modificar sin romper:
     * - Sube AUMENTO_VELOCIDAD_POR_PUNTO para que la dificultad crezca mas rapido.
     * - Baja AUMENTO_VELOCIDAD_POR_PUNTO para una curva mas suave.
     * - Ajusta VELOCIDAD_MAX_TUBERIAS para cambiar el limite final.
     * - No devuelvas valores negativos o cero; las tuberias dejarian de avanzar
     *   correctamente hacia la izquierda.
     */
    private float velocidadTuberiasActual() {
        float velocidad = VELOCIDAD_TUBERIAS + puntajeDificultadActual() * AUMENTO_VELOCIDAD_POR_PUNTO;
        return Math.min(velocidad, VELOCIDAD_MAX_TUBERIAS);
    }

    /**
     * Intervalo actual entre nuevas tuberias.
     *
     * Baja gradualmente con el puntaje y se limita con TIEMPO_MIN_ENTRE_TUBERIAS
     * para no saturar la pantalla de obstaculos.
     *
     * Formula actual:
     * - intervalo = TIEMPO_ENTRE_TUBERIAS
     *              - puntajeDificultadActual * REDUCCION_SPAWN_POR_PUNTO
     * - Math.max evita bajar de TIEMPO_MIN_ENTRE_TUBERIAS.
     *
     * Para modificar sin romper:
     * - Sube REDUCCION_SPAWN_POR_PUNTO para que aparezcan tuberias mas seguido.
     * - Baja REDUCCION_SPAWN_POR_PUNTO para que el cambio sea menos agresivo.
     * - Ajusta TIEMPO_MIN_ENTRE_TUBERIAS para definir el limite de densidad.
     * - No permitas intervalos demasiado bajos, porque varias tuberias pueden
     *   encimarse y volver la partida injusta.
     */
    private float tiempoEntreTuberiasActual() {
        float intervalo = TIEMPO_ENTRE_TUBERIAS - puntajeDificultadActual() * REDUCCION_SPAWN_POR_PUNTO;
        return Math.max(intervalo, TIEMPO_MIN_ENTRE_TUBERIAS);
    }

    private int porcentajeVelocidadActual() {
        return Math.round((velocidadTuberiasActual() / VELOCIDAD_TUBERIAS) * 100.0f);
    }

    // Crea tuberia nueva en borde derecho con gap vertical aleatorio.
    private void spawnTuberia() {
        float gapCentro = GAP_MIN_CENTRO + random.nextFloat() * (GAP_MAX_CENTRO - GAP_MIN_CENTRO);
        tuberias.add(new Tuberia(1.2f, gapCentro));
    }

    /**
     * Colision AABB simplificada:
     * 1) Si no hay overlap horizontal, no colisiona.
     * 2) Si hay overlap horizontal, colisiona si el pajaro esta fuera del gap.
     */
    private boolean colisionaConTuberia(Jugador jugador, Tuberia t) {
        // Caja AABB del jugador actual. Si cambias el dibujo del pajaro para
        // que ocupe otro tamano real, actualiza BIRD_ANCHO/BIRD_ALTO o estos
        // calculos para que la colision coincida con lo visible.
        float birdLeft = jugador.x - (BIRD_ANCHO * 0.5f);
        float birdRight = jugador.x + (BIRD_ANCHO * 0.5f);
        float birdBottom = jugador.y - (BIRD_ALTO * 0.5f);
        float birdTop = jugador.y + (BIRD_ALTO * 0.5f);

        float pipeLeft = t.x - (TUBERIA_ANCHO * 0.5f);
        float pipeRight = t.x + (TUBERIA_ANCHO * 0.5f);
        boolean overlapX = birdRight > pipeLeft && birdLeft < pipeRight;
        if (!overlapX) {
            return false;
        }

        float gapTop = t.gapCentroY + (GAP_ALTO * 0.5f);
        float gapBottom = t.gapCentroY - (GAP_ALTO * 0.5f);
        return birdTop > gapTop || birdBottom < gapBottom;
    }

    /**
     * Render del frame:
     * - fondo decorativo,
     * - tuberias,
     * - jugadores,
     * - HUD/pantallas de interfaz.
     */
    private void render() {
        // Limpia con un color base; el degradado real se dibuja luego con
        // rectangulos para que sea compatible con el shader simple de la clase.
        GL11.glClearColor(0.44f, 0.75f, 0.95f, 1.0f);
        GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);

        // Activar pipeline y malla base.
        GL20.glUseProgram(programa);
        GL30.glBindVertexArray(vao);

        float tiempo = (float) GLFW.glfwGetTime();
        backgroundFB.dibujarFondo(tiempo);
        backgroundFB.dibujarTuberias(tuberias);

        // Dibujar ambos jugadores: P1 amarillo, P2 rojo.
        dibujarJugador(jugador1, tiempo);
        dibujarJugador(jugador2, tiempo);
        dibujarJugador(jugador3, tiempo);

        interfazFB.dibujarHUD3(jugador1.puntaje, jugador1.vivo, jugador2.puntaje, jugador2.vivo,jugador3.puntaje,jugador3.vivo, 
                porcentajeVelocidadActual());
        if (!started) {
            interfazFB.dibujarPantallaInicio();
        }
        if (gameOver) {
            interfazFB.dibujarPantallaGameOver(jugador1.puntaje, jugador2.puntaje);
        }
    }

    /**
     * Dibuja un jugador usando su estado actual.
     *
     * Para modificar sin romper:
     * - El tamano visual debe seguir usando BIRD_ANCHO/BIRD_ALTO para coincidir
     *   con la caja de colision.
     * - jugador.rojo solo cambia la paleta, no la matriz del sprite.
     */
    private void dibujarJugador(Jugador jugador, float tiempo) {
        // AppDibujoPajaro recibe jugador.rojo para reutilizar el mismo sprite
        // con otra paleta. Para mas colores, conviene reemplazar el boolean por
        // un enum o por una paleta.
        dibujoPajaro.dibujar(jugador.x, jugador.y, BIRD_ANCHO, BIRD_ALTO, jugador.velY, IMPULSO_SALTO, tiempo,
                jugador.rojo);
    }

    // Helper de dibujo parametrico de rectangulos.
    private void dibujarRect(float x, float y, float ancho, float alto, float r, float g, float b) {
        GL30.glBindVertexArray(vao);
        // Traslacion del quad.
        GL20.glUniform2f(uOffsetLocation, x, y);
        // Escala del quad.
        GL20.glUniform2f(uScaleLocation, ancho, alto);
        // Color.
        GL20.glUniform3f(uColorLocation, r, g, b);
        // Dibujar 2 triangulos.
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 6);
    }

    // Actualiza feedback visual en barra de titulo.
    private void actualizarTitulo() {
        // Se usa el titulo de la ventana como panel simple de puntaje. Para una
        // UI dentro del framebuffer, habria que implementar texto o dibujar
        // marcadores con geometria.
        int velocidadPorcentaje = porcentajeVelocidadActual();
        String spawnTexto = String.format(java.util.Locale.US, "%.2fs", tiempoEntreTuberiasActual());
        String tituloBase = "Flappy Bird OpenGL | " + jugador1.nombre + " amarillo: " + jugador1.puntaje + " "
                + estado(jugador1) + " | " + jugador2.nombre + " rojo: " + jugador2.puntaje + " "
                + estado(jugador2) + " | Vel: " + velocidadPorcentaje + "% | Spawn: " + spawnTexto;
        if (!started) {
            GLFW.glfwSetWindowTitle(window, tituloBase + " | P1 SPACE, P2 W/UP para empezar");
        } else if (gameOver) {
            GLFW.glfwSetWindowTitle(window, tituloBase + " | GAME OVER - SPACE/W/UP o R para reiniciar");
        } else {
            GLFW.glfwSetWindowTitle(window, tituloBase);
        }
    }

    /**
     * Devuelve una etiqueta corta para el estado del jugador en el titulo.
     *
     * Para modificar sin romper:
     * - Este texto solo afecta feedback visual, no la logica del juego.
     */
    private String estado(Jugador jugador) {
        // Texto corto para distinguir rapidamente quien sigue participando.
        // Si quieres otro idioma o simbolo, cambia solo estos textos.
        return jugador.vivo ? "vivo" : "KO";
    }

    /**
     * Bucle principal:
     * - calcula dt,
     * - procesa input,
     * - actualiza logica,
     * - renderiza,
     * - swap/poll.
     */
    private void loop() {
        float ultimoTiempo = (float) GLFW.glfwGetTime();
        while (!GLFW.glfwWindowShouldClose(window)) {
            float ahora = (float) GLFW.glfwGetTime();
            float dt = ahora - ultimoTiempo;
            ultimoTiempo = ahora;
            // Limite de dt para evitar "saltos" grandes si el frame se congela.
            if (dt > 0.033f) {
                dt = 0.033f;
            }

            procesarInput();
            actualizar(dt);
            render();

            // Presentar frame y leer eventos.
            GLFW.glfwSwapBuffers(window);
            GLFW.glfwPollEvents();
        }
    }

    // Liberacion de recursos.
    private void cleanup() {
        GL30.glDeleteVertexArrays(vao);
        GL15.glDeleteBuffers(vbo);
        dibujoPajaro.cleanup();
        GL20.glDeleteProgram(programa);
        GLFW.glfwDestroyWindow(window);
        GLFW.glfwTerminate();
    }

    // Entry point.
    public static void main(String[] args) {
        new AppFlappyBird().run();
    }
}
