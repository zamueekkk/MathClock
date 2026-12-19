# Reloj de Álgebra Lineal (widget Android)

Widget de reloj donde cada hora es una expresión de álgebra lineal cuyo resultado es ese número
(det, tr, rango, nulidad, producto punto, norma, distancia, autovalores, producto triple, dim_R(C^k), δ_ij...). 
La expresión de cada hora **cambia cada día** y es estable durante todo el día.

## Compilar
1. Abre la carpeta `MathClock` en Android Studio (Koala o más nuevo).
2. Deja que sincronice Gradle (si te pide actualizar AGP/Gradle, acepta).
3. Run en tu teléfono (Android 8.0+).
4. Mantén pulsada la pantalla de inicio -> Widgets -> "Reloj de Álgebra" -> configúralo.

## Tipos de matemáticas
En la configuración puedes activar y mezclar: Álgebra lineal, Básicas, Álgebra, Cálculo, Física, Trigonometría y geometría, Combinatoria y números.
Cada hora elige un tipo al azar entre los activos. Cada generador está en `Puzzles.kt` (`kindsFor`).

## Uso
- Al añadirlo se abre la configuración: estilo, forma, opacidad, tamaño de texto, números, marcas, hora digital, fecha.
- Toca el widget: muestra las respuestas (1-12) durante 8 segundos. Si está en modo números, muestra las expresiones.
- Mantén pulsado el widget -> Reconfigurar (Android 12+) para cambiar el estilo.
- La hora actual se resalta en el color de acento.
- Estilos: Papel, Pizarra, Neón, Victoriano (sangre y negro), Plano técnico, Obsidiana (negro y oro), Galaxia, Matrix, Aurora boreal y Cristal (transparente).
- Formas: círculo, cuadrado redondeado, hexágono, sin marco.

## Animaciones
- **Widget:** el fondo (fórmulas, marcas) se redibuja cada minuto. Las agujas las dibuja el sistema con un `AnalogClock`
  encima, así que siempre están al segundo; en Android 12+ se agrega el **secundero**. Hay un layout por tema y por
  largo de agujas (`res/layout*/widget_clock_<tema>_<short|long>_<sec|nosec>.xml`, generados con las agujas `drawable/hand_*`).
- **Reloj en vivo:** en la configuración, "Abrir reloj en pantalla completa". Animado con secundero fluido.
  Desliza para cambiar de tema, doble toque para alternar números.
- La vista previa de la configuración también es animada.
- Temas con decoración: Galaxia (estrellas y nebulosa), Matrix (lluvia de símbolos), Aurora boreal, Plano técnico (cuadrícula), Pizarra (polvo de tiza).

## Dónde tocar el código
- `Puzzles.kt`: generadores de expresiones (agrega los tuyos y añádelos a la lista `kinds`).
- `ClockStyle.kt`: paletas/temas (`ClockTheme.palette()`).
- `ClockRenderer.kt`: dibujo del reloj (agujas, marcas, formas).
- `MathLayout.kt`: motor que dibuja matrices, paréntesis, barras, subíndices.
- `ClockWidgetProvider.kt`: actualización cada minuto con AlarmManager.

## Notas
- Los widgets no se pueden animar por segundos; se actualiza cada minuto (sin despertar el teléfono con la pantalla apagada).
- En Android 12+ el permiso de alarmas exactas puede no estar concedido; en ese caso el minuto puede retrasarse unos segundos.
- Para el widget transparente elige "Fantasma" o baja la opacidad a 0.
